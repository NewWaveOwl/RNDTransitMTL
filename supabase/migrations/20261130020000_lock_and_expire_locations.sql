-- Main author(s): Caio (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- PR #124 review:
-- 1. share_location checked membership and participation without the group lock that
--    finish_group_trip and leave_group take, so a send could pass the checks and write after their
--    cleanup committed: a member who had finished reappeared with a fresh pin. It now takes the
--    group row lock first (FOR SHARE, which waits for their FOR UPDATE), and validates against what
--    they committed.
-- 2. A position whose sender went offline (for example after a Stop sharing whose delete never
--    reached the server) stayed until the trip ended. Positions not updated for 15 minutes are now
--    hidden from members and deleted.

create or replace function public.share_location(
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
    -- Waits for a finish or leave on this group to commit, so the checks below see it.
    select * into target from public.groups where id = p_group_id for share;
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

    delete from public.group_member_locations where updated_at < now() - interval '15 minutes';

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

drop policy group_member_locations_member_read on public.group_member_locations;
create policy group_member_locations_member_read
    on public.group_member_locations for select to authenticated
    using (private.is_group_member(group_id) and updated_at > now() - interval '15 minutes');

notify pgrst, 'reload schema';
commit;
