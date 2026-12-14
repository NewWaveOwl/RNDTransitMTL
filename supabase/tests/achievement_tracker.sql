-- Main author(s): Artiom (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: test code, whole file

-- Run on a freshly migrated disposable database.
begin;
insert into auth.users(id, is_anonymous)
select ('96000000-0000-4000-8000-' || lpad(i::text, 12, '0'))::uuid, i = 23
from generate_series(1,23) i;
insert into public.users(user_id, username) values
    ('96000000-0000-4000-8000-000000000001', '  Léa  '),
    ('96000000-0000-4000-8000-000000000002', 'hidden@example.test'),
    ('96000000-0000-4000-8000-000000000003', '96000000-0000-4000-8000-000000000003'),
    ('96000000-0000-4000-8000-000000000005', 'LongNickname'),
    ('96000000-0000-4000-8000-000000000006', 'Z'),
    ('96000000-0000-4000-8000-000000000022', 'Blue Owl')
on conflict (user_id) do update set username = excluded.username;
insert into achievement_private.awards(owner_id, badge)
select id, 'first_trip' from auth.users where id::text like '96000000-%';
insert into achievement_private.awards(owner_id, badge)
select id, 'night' from auth.users where id::text like '96000000-%' and id::text not like '%22';
insert into achievement_private.progress values ('96000000-0000-4000-8000-000000000022', 1, 100, 200);
-- This anonymous account would top the badge and activity boards if included.
insert into achievement_private.awards(owner_id, badge)
values ('96000000-0000-4000-8000-000000000023', 'ten_trips');
insert into public.trips (id, owner_id, status, title, description, origin, destination, legs,
    planned_minutes, transports, routes, attraction_intensity, created_at, completed_at, routed_duration_seconds)
select gen_random_uuid(), '96000000-0000-4000-8000-000000000023', 'completed', 'Guest', 'Test',
    '{}', '{}', '[{"transport_id":"walk","distance_meters":99999}]', 10, '[{}]', '[]', 50,
    '2026-12-01T16:00Z', '2026-12-01T16:30Z', 1800
from generate_series(1,3);
set local role anon;
do $$
begin
    if has_function_privilege('public.achievement_tracker()', 'execute')
       or has_function_privilege('achievement_private.tracker_rankings()', 'execute')
       or has_function_privilege('public.leaderboard_preference(boolean)', 'execute')
       or has_function_privilege('achievement_private.leaderboard_preference(boolean)', 'execute') then
        raise exception 'Unsigned callers have leaderboard access';
    end if;
end;
$$;
reset role;
set local role authenticated;
select set_config('request.jwt.claims',
    '{"role":"authenticated","sub":"96000000-0000-4000-8000-000000000023"}', true);
do $$
begin
    begin
        perform * from public.achievement_tracker();
        raise exception 'Anonymous sign-in could read rankings';
    exception when insufficient_privilege then null;
    end;
    begin
        perform public.leaderboard_preference(true);
        raise exception 'Anonymous sign-in could change preferences';
    exception when insufficient_privilege then null;
    end;
end;
$$;
select set_config('request.jwt.claims',
    '{"role":"authenticated","sub":"96000000-0000-4000-8000-000000000001"}', true);
do $$
declare r record;
begin
    if public.leaderboard_preference() is not true then
        raise exception 'Participation should default to on';
    end if;
    select * into strict r from public.achievement_tracker();
    if exists (select 1 from jsonb_each(r.boards) where value <> '[]'::jsonb)
        or r.leaders->0->>'score' is distinct from '2' then
        raise exception 'Anonymous riders must never appear in a ranking';
    end if;
    if r.leaders->0->>'nickname' is distinct from 'Léa'
        or r.leaders->1->>'nickname' is not null or r.leaders->2->>'nickname' is not null
        or r.leaders->3->>'nickname' is not null
        or r.leaders->4->>'nickname' is distinct from 'LongNickname'
        or r.leaders->5->>'nickname' is distinct from 'Z' then
        raise exception 'Missing nickname or unsafe profile fallback';
    end if;
    if r.trips <> 0 or cardinality(r.badges) <> 2 or jsonb_array_length(r.leaders) <> 20
        or r.leaders->19->>'place' <> '1' or r.leaders::text like '%96000000-%' then
        raise exception 'Incorrect rider totals, ties, limit or identity disclosure';
    end if;
end;
$$;
reset role;
set local role authenticated;
select set_config('request.jwt.claims',
    '{"role":"authenticated","sub":"96000000-0000-4000-8000-000000000022"}', true);
do $$
declare r record;
begin
    select * into strict r from public.achievement_tracker();
    if r.trips <> 1 or r.walked <> 100 or r.metres <> 200 or r.badges <> '{first_trip}'
        or jsonb_array_length(r.leaders) <> 21
        or r.leaders->20 <> '{"nickname":"Blue Owl","place":22,"position":22,"mine":true,"score":1}'::jsonb then
        raise exception 'Incorrect owner totals or rank outside top 20';
    end if;
end;
$$;
reset role;

-- One full route, one older route without a stored duration and a cancelled trip.
insert into public.trips (id, owner_id, status, title, description, origin, destination, legs,
    planned_minutes, transports, routes, attraction_intensity, created_at, completed_at,
    cancelled_at, routed_duration_seconds)
select gen_random_uuid(), '96000000-0000-4000-8000-000000000022', status, 'Route', 'Test',
       '{}', '{}', legs::jsonb, 10, '[{}]', '[]', 50, '2026-12-01T16:00Z',
       case when status = 'completed' then timestamptz '2026-12-01T16:30Z' end,
       case when status = 'cancelled' then timestamptz '2026-12-01T16:20Z' end, seconds
from (values
    ('completed', '[{"transport_id":"walk","distance_meters":100,"duration_seconds":30},
                    {"transport_id":"bike","distance_meters":200},
                    {"transport_id":"train","distance_meters":300},
                    {"transport_id":"metro","distance_meters":400},
                    {"transport_id":"bus","distance_meters":500},
                    {"transport_id":"rem","distance_meters":600}]', 900),
    ('completed', '[{"transport_id":"walking","distance_meters":50,"duration_seconds":45}]', null),
    ('cancelled', '[{"transport_id":"bus","distance_meters":99999}]', 123)
) fixture(status, legs, seconds);

set local role authenticated;
do $$
declare b jsonb;
begin
    select boards into strict b from public.achievement_tracker();
    if (select jsonb_object_agg(key, value->0->'score') from jsonb_each(b)) is distinct from
        '{"walk":150,"bike":200,"total":2150,"train":300,"metro":400,"bus":500,"time":945,"trips":2}'::jsonb
        or exists (select 1 from jsonb_each(b) where value->0->>'nickname' is distinct from 'Blue Owl')
        or b->'walk'->0->>'mine' is distinct from 'true' then
        raise exception 'Incorrect activity scores %', b;
    end if;
end;
$$;
do $$
declare r record;
begin
    if public.leaderboard_preference(false) is not false then
        raise exception 'Opt-out failed';
    end if;
    select * into strict r from public.achievement_tracker();
    if r.trips < 1 or cardinality(r.badges) < 1 or jsonb_array_length(r.leaders) <> 20
       or exists (select 1 from jsonb_each(r.boards) where value <> '[]'::jsonb)
       or r.leaders::text like '%Blue%' then
        raise exception 'Opt-out affected personal totals or left scores visible';
    end if;
end;
$$;
select set_config('request.jwt.claims',
    '{"role":"authenticated","sub":"96000000-0000-4000-8000-000000000001"}', true);
do $$
declare r record;
begin
    select * into strict r from public.achievement_tracker();
    if public.leaderboard_preference() is not true
        or exists (select 1 from jsonb_each(r.boards) where value <> '[]'::jsonb) then
        raise exception 'Opt-out not isolated or visible to others';
    end if;
    perform public.leaderboard_preference(false);
    select * into strict r from public.achievement_tracker();
    if r.leaders::text like '%Léa%' or jsonb_array_length(r.leaders) <> 20 then
        raise exception 'Badge opt-out must happen before ranking and limiting';
    end if;
end;
$$;
select set_config('request.jwt.claims',
    '{"role":"authenticated","sub":"96000000-0000-4000-8000-000000000022"}', true);
do $$
declare r record;
begin
    if public.leaderboard_preference() is not false then
        raise exception 'Opt-out did not persist';
    end if;
    perform public.leaderboard_preference(true);
    select * into strict r from public.achievement_tracker();
    if r.boards->'walk'->0->>'nickname' is distinct from 'Blue Owl' then
        raise exception 'Rejoining failed';
    end if;
end;
$$;
rollback;
