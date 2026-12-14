-- Main author(s): Caio (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- One group trip at a time (PR #122 review): share_group_trip replaced the group's current trip
-- whenever the host shared again, so a host whose finish was recorded (for example a share that
-- landed after their trip ended, saved solo) could share a second route while members were still on
-- the first. A group with a current trip stays open only until everyone has finished it, and then it
-- closes, so an open group with a current trip never takes another share.
-- The body is otherwise unchanged; it now also locks the group row so two shares can't race.
-- Errors: GROUP_NOT_HOST, GROUP_TRIP_IN_PROGRESS.
create or replace function public.share_group_trip(p_group_id uuid, p_trip jsonb)
returns public.group_trips
language plpgsql
security definer
set search_path = ''
as $$
declare
    caller uuid := (select auth.uid());
    target public.groups;
    shared public.group_trips;
begin
    select * into target from public.groups where id = p_group_id for update;
    if not found or target.host_id is distinct from caller or target.closed_at is not null then
        raise exception 'GROUP_NOT_HOST';
    end if;
    if target.current_group_trip_id is not null then
        raise exception 'GROUP_TRIP_IN_PROGRESS';
    end if;

    insert into public.group_trips (
        group_id, created_by, title, description, image_url, origin, destination,
        legs, planned_minutes, transports, routes, attraction_intensity, zone_ids,
        zones_by_transport, routed_duration_seconds, waiting_time_seconds,
        walking_preference, orientation_buffer_seconds, requested_transport_ids, journey
    )
    select
        p_group_id, caller, input.title, input.description, coalesce(input.image_url, ''),
        input.origin, input.destination, input.legs, input.planned_minutes, input.transports,
        input.routes, input.attraction_intensity, coalesce(input.zone_ids, '[]'::jsonb),
        coalesce(input.zones_by_transport, '{}'::jsonb), input.routed_duration_seconds,
        input.waiting_time_seconds, input.walking_preference,
        coalesce(input.orientation_buffer_seconds, 0), input.requested_transport_ids, input.journey
    from jsonb_populate_record(null::public.group_trips, p_trip) as input
    returning * into shared;

    update public.groups set current_group_trip_id = shared.id where id = p_group_id;

    insert into public.group_trip_participants (group_trip_id, user_id, display_name)
    values (shared.id, caller, private.display_name());
    return shared;
end;
$$;

notify pgrst, 'reload schema';
commit;
