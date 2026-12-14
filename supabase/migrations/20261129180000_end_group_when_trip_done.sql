-- Main author(s): Caio (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- Why a group closed, so members can tell "everyone finished the group trip" from
-- "the host left". Groups closed before this column existed keep a null reason.
alter table public.groups
    add column closed_reason text
        constraint groups_closed_reason_valid check (closed_reason in ('host_left', 'trip_done')),
    add constraint groups_closed_reason_needs_closed
        check (closed_reason is null or closed_at is not null);

-- When each participant finished (completed or cancelled) their copy of the trip.
alter table public.group_trip_participants
    add column finished_at timestamptz,
    add constraint group_trip_participants_finished_after_start
        check (finished_at is null or finished_at >= started_at);

-- Ends the group once every member still in it has finished its current trip. A member
-- who hasn't started it yet also holds the group open (the host can always end it by
-- leaving); someone who left the group no longer does. Memberships are kept, so the
-- closed group stays readable to its members and their apps can show why it ended.
create function private.close_group_if_trip_done(p_group_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
    update public.groups as grp
    set closed_at = now(), closed_reason = 'trip_done'
    where grp.id = p_group_id
      and grp.closed_at is null
      and grp.current_group_trip_id is not null
      and not exists (
          select 1
          from public.group_members as member
          left join public.group_trip_participants as participant
              on participant.group_trip_id = grp.current_group_trip_id
              and participant.user_id = member.user_id
          where member.group_id = grp.id
            and participant.finished_at is null
      );
end;
$$;

revoke all on function private.close_group_if_trip_done(uuid) from public, anon, authenticated;

-- Same as before, and records that the host left. A member leaving mid-trip may have
-- been the last one the group was waiting for.
create or replace function public.leave_group(p_group_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
    caller uuid := (select auth.uid());
    target public.groups;
begin
    select * into target from public.groups where id = p_group_id for update;
    if not found or target.closed_at is not null then
        return;
    end if;

    if target.host_id = caller then
        update public.groups set closed_at = now(), closed_reason = 'host_left' where id = p_group_id;
        delete from public.group_members where group_id = p_group_id;
    else
        delete from public.group_members where group_id = p_group_id and user_id = caller;
        perform private.close_group_if_trip_done(p_group_id);
    end if;
end;
$$;

-- A participant finished (completed or cancelled) their copy of a group trip. When
-- everyone has, the group ends for all of them. Calling it again changes nothing.
-- Errors: GROUP_TRIP_INVALID (no such trip, or the caller never started it).
create function public.finish_group_trip(p_group_trip_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
    caller uuid := (select auth.uid());
    target_group uuid;
begin
    select shared.group_id into target_group
    from public.group_trips as shared
    where shared.id = p_group_trip_id;
    if not found then
        raise exception 'GROUP_TRIP_INVALID';
    end if;

    -- Lock the group so two last finishers can't both miss each other.
    perform 1 from public.groups where id = target_group for update;

    update public.group_trip_participants
    set finished_at = coalesce(finished_at, now())
    where group_trip_id = p_group_trip_id and user_id = caller;
    if not found then
        raise exception 'GROUP_TRIP_INVALID';
    end if;

    perform private.close_group_if_trip_done(target_group);
end;
$$;

revoke execute on function public.finish_group_trip(uuid) from public, anon;
grant execute on function public.finish_group_trip(uuid) to authenticated;

notify pgrst, 'reload schema';
commit;
