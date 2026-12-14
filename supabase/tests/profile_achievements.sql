-- Main author(s): Artiom (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: test code, whole file

-- Run against a disposable, freshly migrated database.
begin;

insert into auth.users (id, is_anonymous) values ('95000000-0000-4000-8000-000000000001', true);
set local role authenticated;
select set_config('request.jwt.claims',
    '{"role":"authenticated","sub":"95000000-0000-4000-8000-000000000001","is_anonymous":true}', true);
do $$
begin
    if (select count(*) from public.profile_achievements() where total_users = 0 and percentage is null) <> 7 then
        raise exception 'Empty population must produce seven unavailable percentages'; end if;
    begin
        perform public.record_wild_mode_completion('95000000-0000-4000-8000-000000000001');
        raise exception 'Anonymous account awarded a Wild Mode badge';
    exception when insufficient_privilege then null;
    end;
end;
$$;
reset role;
insert into auth.users (id, is_anonymous) values
    ('95000000-0000-4000-8000-000000000002', false), ('95000000-0000-4000-8000-000000000003', false);
set local role authenticated;
select set_config('request.jwt.claims',
    '{"role":"authenticated","sub":"95000000-0000-4000-8000-000000000002","is_anonymous":false}', true);
insert into public.trips (id, status, title, description, origin, destination, legs, planned_minutes,
                         transports, routes, attraction_intensity, created_at, cancelled_at)
select gen_random_uuid(), 'cancelled', 'Trip', 'Check', '{}', '{}', '[{"transport_id":"walk","distance_meters":100},{"transport_id":"bus","distance_meters":9900}]',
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
    if (select count(*) from public.profile_achievement_awards(
        array(select id from public.trips))) <> 5 then
        raise exception 'Trip writes did not record the source of each award'; end if;
    if has_table_privilege('authenticated', 'achievement_private.awards', 'INSERT') then
        raise exception 'Client can issue awards'; end if;
end;
$$;

reset role;
do $$
begin
    if (select count(*) from achievement_private.awards) <> 5 or
       (select trips from achievement_private.progress) <> 10 or
       (select metres from achievement_private.progress) <> 100000 then
        raise exception 'Replay duplicated an award or progress'; end if;
end;
$$;
set local role authenticated;
-- Replay the same completed history row after deletion, as an offline import can.
do $$
declare
    saved public.trips;
begin
    select * into strict saved from public.trips limit 1;
    delete from public.trips where id = saved.id;
    insert into public.trips select saved.*;
end;
$$;
reset role;
do $$
begin
    if (select trips from achievement_private.progress) <> 10 or
       (select count(*) from achievement_private.completed_events) <> 10 then
        raise exception 'A replayed trip was counted twice'; end if;
end;
$$;
set local role authenticated;
select set_config('test.award_source_ids', array(select id from public.trips)::text, true);
delete from public.trips;
do $$
begin
    if (select count(*) from public.profile_achievement_awards(
        current_setting('test.award_source_ids')::uuid[])) <> 5 then
        raise exception 'Deleting History also removed the earning-event receipts'; end if;
end;
$$;
select set_config('request.jwt.claims',
    '{"role":"authenticated","sub":"95000000-0000-4000-8000-000000000003","is_anonymous":false}', true);
do $$
begin
    if exists (select 1 from public.profile_achievement_awards(
        current_setting('test.award_source_ids')::uuid[])) then
        raise exception 'Another account can read the earning-event receipts'; end if;
    if (select count(*) from public.profile_achievements() where not earned and earned_users = 1) <> 5 then
        raise exception 'Awards leaked between accounts or were lost when history was deleted'; end if;
end;
$$;
select set_config('request.jwt.claims', '{"role":"anon"}', true);
set local role anon;
do $$
begin
    if (select count(*) from public.profile_achievements() where not earned and earned_users = 1 and percentage = 50) <> 5
        or has_table_privilege('anon', 'achievement_private.awards', 'SELECT') then
        raise exception 'Guest aggregate statistics unavailable or individual awards exposed'; end if;
end;
$$;

-- Exercise the real shared-route schema when the group feature is installed.
reset role;
do $$
declare
    participant uuid := '95000000-0000-4000-8000-000000000003';
    outsider uuid := '95000000-0000-4000-8000-000000000002';
    grp uuid;
    route uuid;
begin
    if to_regclass('public.group_trip_participants') is null then return; end if;
    insert into public.groups(host_id, join_code) values (participant, 'ABCDE2') returning id into grp;
    insert into public.group_trips(group_id, created_by, title, description, origin, destination,
        legs, planned_minutes, transports, routes, attraction_intensity)
    values (grp, participant, 'Shared', 'Test route', '{}', '{}',
        '[{"transport_id":"bus","distance_meters":1200}]', 10, '[{}]', '[]', 50)
    returning id into route;
    insert into public.group_trip_participants(group_trip_id, user_id, display_name)
    values (route, participant, 'Traveller');
    insert into public.trips(id, owner_id, group_trip_id, status, title, description, created_at, completed_at)
    select gen_random_uuid(), owner, route, 'completed', 'Shared', 'Test route', now(), now()
    from (values (participant), (outsider)) input(owner);
    update public.trips set status = 'completed' where group_trip_id = route;
    if (select count(*) from achievement_private.awards where badge = 'group') <> 1 or
       not exists (select 1 from achievement_private.awards where owner_id = participant and badge = 'group') or
       not exists (select 1 from achievement_private.progress where owner_id = participant
                   and trips = 1 and metres = 1200 and walked_metres = 0) or
       exists (select 1 from achievement_private.awards where owner_id = participant and badge = 'first_km') then
       raise exception 'Group participation, route distance or deduplication failed';
    end if;
end;
$$;

set local role authenticated;
select set_config('request.jwt.claims',
    '{"role":"authenticated","sub":"95000000-0000-4000-8000-000000000002","is_anonymous":false}', true);
do $$
begin
    begin
        perform public.record_wild_mode_completion('95000000-0000-4000-8000-000000000003');
        raise exception 'Caller awarded a Wild Mode badge to another account';
    exception when insufficient_privilege then null;
    end;
    if (select earned from public.profile_achievements() where badge = 'first_wild_mode') then
        raise exception 'Ordinary trip completion earned the Wild Mode badge';
    end if;
end;
$$;
select public.record_wild_mode_completion(
    '95000000-0000-4000-8000-000000000002', '95000000-0000-4000-8000-000000000011');
select public.record_wild_mode_completion(
    '95000000-0000-4000-8000-000000000002', '95000000-0000-4000-8000-000000000012');
select public.record_wild_mode_completion('95000000-0000-4000-8000-000000000002');
do $$
begin
    if (select count(*) from public.profile_achievement_awards(
        array['95000000-0000-4000-8000-000000000011'::uuid]) where badge = 'first_wild_mode') <> 1 or
        exists (select 1 from public.profile_achievement_awards(
            array['95000000-0000-4000-8000-000000000012'::uuid])) then
        raise exception 'Wild Mode replay changed the original earning-event receipt'; end if;
end;
$$;
do $$
begin
    if not exists (select 1 from public.profile_achievements()
        where badge = 'first_wild_mode' and earned and earned_users = 1 and total_users = 2 and percentage = 50) then
        raise exception 'Wild Mode award, deduplication, or aggregate count incorrect'; end if;
end;
$$;
select set_config('request.jwt.claims', '{"role":"anon"}', true);
set local role anon;
do $$
begin
    if has_function_privilege('anon', 'public.record_wild_mode_completion(uuid)', 'EXECUTE') or
        has_function_privilege('anon', 'public.record_wild_mode_completion(uuid,uuid)', 'EXECUTE') or
        has_function_privilege('anon', 'public.profile_achievement_awards(uuid[])', 'EXECUTE') or
        not exists (select 1 from public.profile_achievements()
            where badge = 'first_wild_mode' and not earned and earned_users = 1) then
        raise exception 'Public Wild Mode grant or aggregate count incorrect'; end if;
end;
$$;
rollback;
