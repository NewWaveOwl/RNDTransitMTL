-- Main author(s): Caio (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- The planner moves in 1-minute steps (Trip.PLANNED_MINUTES_STEP), so trips
-- and shared group trips accept any whole minute in 5–360, not only multiples of 5.
alter table public.trips
    drop constraint trips_planned_minutes_check,
    add constraint trips_planned_minutes_check
        check (planned_minutes between 5 and 360);

alter table public.group_trips
    drop constraint group_trips_planned_minutes_check,
    add constraint group_trips_planned_minutes_check
        check (planned_minutes between 5 and 360);

notify pgrst, 'reload schema';
commit;
