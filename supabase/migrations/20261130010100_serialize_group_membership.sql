-- Main author(s): Caio (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- create_group and join_group check for an open membership, then insert one. Two sessions signed in
-- to the same account could both pass the check and end up in different groups (PR #122 review).
-- Both now take a transaction lock per account first, so the second waits and then sees the first
-- one's membership. The bodies are otherwise unchanged from 20261127200000_create_groups.sql.

-- Serializes membership changes for one account until the end of the transaction.
create function private.lock_membership_of(p_user uuid)
returns void
language sql
security definer
set search_path = ''
as $$
    select pg_advisory_xact_lock(hashtextextended('group-membership:' || p_user::text, 0));
$$;

revoke all on function private.lock_membership_of(uuid) from public, anon, authenticated;

create or replace function public.create_group()
returns public.groups
language plpgsql
security definer
set search_path = ''
as $$
declare
    alphabet constant text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    caller uuid := (select auth.uid());
    random_bytes bytea;
    code text;
    created public.groups;
begin
    if caller is null then
        raise exception 'GROUP_NOT_SIGNED_IN';
    end if;
    perform private.lock_membership_of(caller);
    if private.open_group_of_caller() is not null then
        raise exception 'GROUP_ALREADY_JOINED';
    end if;

    for attempt_number in 1..10 loop
        -- 32 symbols divide 256 evenly, so each byte maps without bias.
        random_bytes := uuid_send(gen_random_uuid());
        code := '';
        for byte_index in 0..5 loop
            code := code || substr(alphabet, get_byte(random_bytes, byte_index) % 32 + 1, 1);
        end loop;
        begin
            insert into public.groups (host_id, join_code)
            values (caller, code)
            returning * into created;
            exit;
        exception when unique_violation then
            created := null;
        end;
    end loop;

    if created.id is null then
        raise exception 'GROUP_CODE_GENERATION_FAILED';
    end if;

    insert into public.group_members (group_id, user_id, display_name)
    values (created.id, caller, private.display_name());
    return created;
end;
$$;

create or replace function public.join_group(p_code text)
returns public.groups
language plpgsql
security definer
set search_path = ''
as $$
declare
    caller uuid := (select auth.uid());
    target public.groups;
    current_group uuid;
begin
    if caller is null then
        raise exception 'GROUP_NOT_SIGNED_IN';
    end if;
    perform private.lock_membership_of(caller);

    select * into target from public.groups
    where join_code = upper(btrim(coalesce(p_code, ''))) and closed_at is null;
    if not found then
        raise exception 'GROUP_CODE_INVALID';
    end if;

    current_group := private.open_group_of_caller();
    if current_group = target.id then
        return target;
    end if;
    if current_group is not null then
        raise exception 'GROUP_ALREADY_JOINED';
    end if;

    insert into public.group_members (group_id, user_id, display_name)
    values (target.id, caller, private.display_name());
    return target;
end;
$$;

notify pgrst, 'reload schema';
commit;
