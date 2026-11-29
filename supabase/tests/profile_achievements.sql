-- Run against a disposable, freshly migrated database.
begin;

insert into auth.users (id, is_anonymous) values ('95000000-0000-4000-8000-000000000001', true);
set local role authenticated;
select set_config('request.jwt.claim.sub', '95000000-0000-4000-8000-000000000001', true);
do $$
begin
    if (select count(*) from public.profile_achievements() where total_users = 0 and percentage is null) <> 6 then
        raise exception 'Empty population must produce six unavailable percentages'; end if;
end;
$$;
reset role;
insert into auth.users (id, is_anonymous) values
    ('95000000-0000-4000-8000-000000000002', false), ('95000000-0000-4000-8000-000000000003', false);
set local role authenticated;
select set_config('request.jwt.claim.sub', '95000000-0000-4000-8000-000000000002', true);
insert into public.trips (id, status, title, description, origin, destination, legs, planned_minutes,
                         transports, routes, attraction_intensity, created_at, cancelled_at)
select gen_random_uuid(), 'cancelled', 'Trip', 'Check', '{}', '{}', '[{"distance_meters":10000}]',
       10, '[{}]', '[]', 50, '2026-11-01T15:00Z', '2026-11-01T15:10Z' from generate_series(1,10);

do $$
begin
    if exists (select 1 from public.profile_achievements() where earned or earned_users <> 0) then
        raise exception 'Cancelled trips counted'; end if;
end;
$$;
update public.trips set status = 'completed', cancelled_at = null, completed_at = '2026-11-02T03:00Z';
update public.trips set status = 'completed';
do $$
begin
    if (select count(*) from public.profile_achievements()
        where earned and percentage = 50 and total_users = 2 and earned_users = 1 and badge <> 'group') <> 5 then
        raise exception 'Completion rules, night timezone, or aggregate counts incorrect'; end if;
    if has_table_privilege('authenticated', 'achievement_private.awards', 'INSERT') then
        raise exception 'Client can issue awards'; end if;
end;
$$;

reset role;
insert into achievement_private.group_completions (trip_id) select id from public.trips limit 1;
insert into achievement_private.group_completions (trip_id)
    select trip_id from achievement_private.group_completions on conflict do nothing;
do $$
begin
    if (select count(*) from achievement_private.awards) <> 6 or
       (select trips from achievement_private.progress) <> 10 or
       (select metres from achievement_private.progress) <> 100000 then
        raise exception 'Replay duplicated an award or progress'; end if;
end;
$$;
set local role authenticated;
delete from public.trips;
select set_config('request.jwt.claim.sub', '95000000-0000-4000-8000-000000000003', true);
do $$
begin
    if (select count(*) from public.profile_achievements() where not earned and earned_users = 1) <> 6 then
        raise exception 'Awards leaked between accounts or were lost when history was deleted'; end if;
end;
$$;
rollback;
