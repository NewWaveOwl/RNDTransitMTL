-- Main author(s): Caio (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- Live group locations (#90). One row per member: their latest position while they
-- are on the group trip. No history is kept: the row is overwritten on every send
-- and deleted when they finish, stop sharing, leave, or the group ends. Only current
-- members can read it; every write goes through the functions below.
create table public.group_member_locations (
    group_id uuid not null references public.groups (id) on delete cascade,
    user_id uuid not null references auth.users (id),
    latitude double precision not null check (latitude between -90 and 90),
    longitude double precision not null check (longitude between -180 and 180),
    accuracy_meters real check (accuracy_meters >= 0),
    -- True when the position comes from trip simulation, not a GPS reading.
    simulated boolean not null default false,
    updated_at timestamptz not null default now(),
    primary key (group_id, user_id)
);

alter table public.group_member_locations enable row level security;
revoke all privileges on table public.group_member_locations from public, anon, authenticated;
grant select on table public.group_member_locations to authenticated;

create policy group_member_locations_member_read
    on public.group_member_locations for select to authenticated
    using (private.is_group_member(group_id));

-- Shares the caller's latest position with their group. Only a member who started
-- the open group's current trip and hasn't finished it can share.
-- Errors: GROUP_NOT_MEMBER, GROUP_NOT_SHARING.
create function public.share_location(
    p_group_id uuid,
    p_latitude double precision,
    p_longitude double precision,
    p_accuracy real,
    p_simulated boolean
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
    caller uuid := (select auth.uid());
    target public.groups;
begin
    select * into target from public.groups where id = p_group_id;
    if not found or target.closed_at is not null or not private.is_group_member(p_group_id) then
        raise exception 'GROUP_NOT_MEMBER';
    end if;
    if target.current_group_trip_id is null or not exists (
        select 1 from public.group_trip_participants as participant
        where participant.group_trip_id = target.current_group_trip_id
          and participant.user_id = caller
          and participant.finished_at is null
    ) then
        raise exception 'GROUP_NOT_SHARING';
    end if;

    insert into public.group_member_locations as location
        (group_id, user_id, latitude, longitude, accuracy_meters, simulated, updated_at)
    values (p_group_id, caller, p_latitude, p_longitude, p_accuracy, coalesce(p_simulated, false), now())
    on conflict (group_id, user_id) do update
        set latitude = excluded.latitude,
            longitude = excluded.longitude,
            accuracy_meters = excluded.accuracy_meters,
            simulated = excluded.simulated,
            updated_at = excluded.updated_at;
end;
$$;

-- Stops sharing: deletes the caller's position. Doing it again changes nothing.
create function public.stop_sharing_location(p_group_id uuid)
returns void
language sql
security definer
set search_path = ''
as $$
    delete from public.group_member_locations
    where group_id = p_group_id and user_id = (select auth.uid());
$$;

revoke execute on function public.share_location(uuid, double precision, double precision, real, boolean),
    public.stop_sharing_location(uuid) from public, anon;
grant execute on function public.share_location(uuid, double precision, double precision, real, boolean),
    public.stop_sharing_location(uuid) to authenticated;

-- Positions end with the group trip. Same as before, and also deletes every position
-- of a group that closes.
create or replace function private.close_group_if_trip_done(p_group_id uuid)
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
    if found then
        delete from public.group_member_locations where group_id = p_group_id;
    end if;
end;
$$;

-- Same as before, and deletes the leaver's position (every position when the host leaves).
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
        delete from public.group_member_locations where group_id = p_group_id;
    else
        delete from public.group_members where group_id = p_group_id and user_id = caller;
        delete from public.group_member_locations where group_id = p_group_id and user_id = caller;
        perform private.close_group_if_trip_done(p_group_id);
    end if;
end;
$$;

-- Same as before, and deletes the finisher's position.
create or replace function public.finish_group_trip(p_group_trip_id uuid)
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

    delete from public.group_member_locations where group_id = target_group and user_id = caller;
    perform private.close_group_if_trip_done(target_group);
end;
$$;

-- Live location updates. The publication only exists on Supabase.
do $$
begin
    if exists (select 1 from pg_publication where pubname = 'supabase_realtime') then
        alter publication supabase_realtime add table public.group_member_locations;
    end if;
end $$;

notify pgrst, 'reload schema';
commit;
