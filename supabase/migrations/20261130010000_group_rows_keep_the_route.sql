-- Main author(s): Caio (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- Released clients (v1.1-beta) read every History row's route columns as required and decode the
-- whole list at once, so a group row without a route broke History for the whole account
-- (PR #122 review). A member's group row now gets a copy of the shared route when it's saved. The
-- shared group trip stays the source of truth: new clients send no route and read it from
-- group_trips, and the copy is never edited (group_trip_id can't change, and the route columns
-- aren't in the update grant). The journey stays only on the group trip, as before.
create function private.copy_group_route()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    shared public.group_trips;
begin
    if new.group_trip_id is null then
        return new;
    end if;
    select * into shared from public.group_trips where id = new.group_trip_id;
    if not found then
        -- The foreign key rejects the row.
        return new;
    end if;
    new.origin := shared.origin;
    new.destination := shared.destination;
    new.legs := shared.legs;
    new.planned_minutes := shared.planned_minutes;
    new.transports := shared.transports;
    new.routes := shared.routes;
    new.attraction_intensity := shared.attraction_intensity;
    new.zone_ids := shared.zone_ids;
    new.zones_by_transport := shared.zones_by_transport;
    new.routed_duration_seconds := shared.routed_duration_seconds;
    new.waiting_time_seconds := shared.waiting_time_seconds;
    new.walking_preference := shared.walking_preference;
    new.orientation_buffer_seconds := shared.orientation_buffer_seconds;
    new.requested_transport_ids := shared.requested_transport_ids;
    return new;
end;
$$;

revoke all on function private.copy_group_route() from public, anon, authenticated;

create trigger trips_copy_group_route
    before insert on public.trips
    for each row execute function private.copy_group_route();

-- The old rule said group rows have no route, so it goes before the backfill; the new one, after it.
alter table public.trips drop constraint trips_route_owner;

-- Group rows saved before this migration get their copy now.
update public.trips as trip
set origin = shared.origin,
    destination = shared.destination,
    legs = shared.legs,
    planned_minutes = shared.planned_minutes,
    transports = shared.transports,
    routes = shared.routes,
    attraction_intensity = shared.attraction_intensity,
    zone_ids = shared.zone_ids,
    zones_by_transport = shared.zones_by_transport,
    routed_duration_seconds = shared.routed_duration_seconds,
    waiting_time_seconds = shared.waiting_time_seconds,
    walking_preference = shared.walking_preference,
    orientation_buffer_seconds = shared.orientation_buffer_seconds,
    requested_transport_ids = shared.requested_transport_ids
from public.group_trips as shared
where trip.group_trip_id = shared.id;

-- Every History row has a route again, as released clients expect.
alter table public.trips
    add constraint trips_route_present check (
        origin is not null and destination is not null and legs is not null
        and planned_minutes is not null and transports is not null
        and routes is not null and attraction_intensity is not null
    );

notify pgrst, 'reload schema';
commit;
