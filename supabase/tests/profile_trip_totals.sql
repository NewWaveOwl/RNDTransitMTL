-- Main author(s): Jimmy (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: test code, whole file

-- Run against a disposable, freshly migrated database.
begin;

insert into auth.users (id, is_anonymous) values
    ('96000000-0000-4000-8000-000000000001', false),
    ('96000000-0000-4000-8000-000000000002', false);

insert into public.trips (
    id, owner_id, status, title, description, origin, destination, legs,
    planned_minutes, transports, routes, attraction_intensity, created_at, completed_at, cancelled_at
)
select gen_random_uuid(),
       case when n = 52 then '96000000-0000-4000-8000-000000000002'::uuid
            else '96000000-0000-4000-8000-000000000001'::uuid end,
       case when n = 51 then 'cancelled' else 'completed' end,
       'Trip', 'Profile totals fixture', '{}', '{}',
       '[{"transport_id":"walk","distance_meters":500},{"transport_id":"bus","distance_meters":2000}]',
       10, '[{}]', '[]', 50, '2026-11-01T15:00Z',
       case when n <> 51 then '2026-11-01T15:10Z'::timestamptz end,
       case when n = 51 then '2026-11-01T15:10Z'::timestamptz end
from generate_series(1, 52) n;

set local role authenticated;
select set_config('request.jwt.claims',
    '{"role":"authenticated","sub":"96000000-0000-4000-8000-000000000001","is_anonymous":false}', true);
do $$
declare
    me uuid := '96000000-0000-4000-8000-000000000001';
    other uuid := '96000000-0000-4000-8000-000000000002';
begin
    if not exists (select 1 from public.profile_trip_totals(me) where completed_trips = 50 and distance_km = 125) then
        raise exception 'Totals must include all owned completed trips and all their legs';
    end if;
    if not exists (select 1 from public.profile_trip_totals(other) where completed_trips = 0 and distance_km = 0) then
        raise exception 'Another account’s totals were exposed';
    end if;
    delete from public.trips where id = (
        select id from public.trips where owner_id = me and status = 'completed' limit 1
    );
    if not exists (select 1 from public.profile_trip_totals(me) where completed_trips = 49 and distance_km = 122.5) then
        raise exception 'Removing a completed trip must update Profile totals';
    end if;
    if has_function_privilege('anon', 'public.profile_trip_totals(uuid)', 'EXECUTE') then
        raise exception 'Guest role can call signed-in Profile totals';
    end if;
end;
$$;

rollback;
