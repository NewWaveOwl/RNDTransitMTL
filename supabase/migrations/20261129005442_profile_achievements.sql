-- Main author(s): Artiom (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

create schema if not exists achievement_private;
revoke all on schema achievement_private from public, anon, authenticated;
grant usage on schema achievement_private to anon, authenticated;

create table achievement_private.completed_events (
    owner_id uuid not null references auth.users on delete cascade,
    trip_id uuid not null,
    primary key (owner_id, trip_id)
);
create table achievement_private.progress (
    owner_id uuid primary key references auth.users on delete cascade,
    trips bigint not null,
    walked_metres numeric not null,
    metres numeric not null
);
create table achievement_private.awards (
    owner_id uuid not null references auth.users on delete cascade,
    badge text not null check (badge in ('first_trip','first_km','hundred_km','group','ten_trips','night')),
    primary key (owner_id, badge)
);
alter table achievement_private.completed_events enable row level security;
alter table achievement_private.progress enable row level security;
alter table achievement_private.awards enable row level security;

-- The trip write and its awards commit together. The per-owner upsert serializes
-- distinct concurrent completions; the receipt survives history deletion and re-import.
create function achievement_private.record_completion(t public.trips)
returns void language plpgsql set search_path = '' as $$
declare
    distance numeric;
    walked numeric;
    route_legs jsonb := t.legs;
    -- Solo-only installations predate the optional group_trip_id field.
    shared_route_id uuid := (to_jsonb(t)->>'group_trip_id')::uuid;
    confirmed_group boolean := false;
    totals achievement_private.progress;
    local_hour integer;
begin
    insert into achievement_private.completed_events values (t.owner_id, t.id)
        on conflict do nothing;
    if not found then return; end if;

    if shared_route_id is not null then
        select g.legs into route_legs
        from public.group_trips g join public.group_trip_participants p on p.group_trip_id = g.id
        where g.id = shared_route_id and p.user_id = t.owner_id;
        confirmed_group := found;
    end if;

    select coalesce(sum(metres), 0),
           coalesce(sum(metres) filter (where leg->>'transport_id' in ('walk','walking')), 0)
    into distance, walked
    from jsonb_array_elements(route_legs) leg
    cross join lateral (select greatest(0, (leg->>'distance_meters')::numeric) as metres) m
    where jsonb_typeof(leg->'distance_meters') = 'number';

    insert into achievement_private.progress as p values (t.owner_id, 1, walked, distance)
        on conflict (owner_id) do update
        set trips = p.trips + 1, metres = p.metres + excluded.metres,
            walked_metres = p.walked_metres + excluded.walked_metres
        returning * into totals;

    local_hour := extract(hour from t.completed_at at time zone 'America/Toronto');
    insert into achievement_private.awards (owner_id, badge)
        select t.owner_id, badge from (values
            ('first_trip', true), ('first_km', totals.walked_metres >= 1000), ('group', confirmed_group),
            ('hundred_km', totals.metres >= 100000), ('ten_trips', totals.trips >= 10),
            ('night', local_hour >= 22 or local_hour < 6)
        ) rule(badge, earned) where earned
        on conflict do nothing;
end;
$$;

create function achievement_private.on_completion() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
    perform achievement_private.record_completion(new);
    return null;
end;
$$;

create trigger record_achievement_completion after insert or update of status on public.trips
for each row when (new.status = 'completed') execute function achievement_private.on_completion();

do $$
declare
    t public.trips;
begin
    for t in select * from public.trips where status = 'completed' order by owner_id, completed_at, id
    loop
        perform achievement_private.record_completion(t);
    end loop;
end;
$$;

-- Return only the caller's own badge flags and aggregate counts. Registered
-- accounts with zero trips are in the denominator. Anonymous accounts are excluded.
create function achievement_private.profile_stats()
returns table (badge text, earned boolean, earned_users bigint, total_users bigint, percentage numeric)
language sql stable security definer set search_path = '' as $$
    with registered as (
        select id from auth.users where is_anonymous is not true and deleted_at is null
    ), totals as (
        select count(*) as users from registered
    ), counts as (
        select a.badge, count(*) as users, bool_or(a.owner_id = (select auth.uid())) as mine
        from achievement_private.awards a join registered r on r.id = a.owner_id
        group by a.badge
    )
    select b.badge, coalesce(c.mine, false), coalesce(c.users, 0), t.users,
           round(100.0 * coalesce(c.users, 0) / nullif(t.users, 0), 1)
    from (values ('first_trip'),('first_km'),('hundred_km'),('group'),('ten_trips'),('night')) b(badge)
    cross join totals t left join counts c on c.badge = b.badge;
$$;
create function public.profile_achievements()
returns table (badge text, earned boolean, earned_users bigint, total_users bigint, percentage numeric)
language sql stable security invoker set search_path = '' as $$
    select * from achievement_private.profile_stats();
$$;

revoke all on all tables in schema achievement_private from public, anon, authenticated;
revoke execute on all functions in schema achievement_private from public, anon, authenticated;
revoke execute on function public.profile_achievements() from public, anon, authenticated;
grant execute on function achievement_private.profile_stats(), public.profile_achievements() to anon, authenticated;
notify pgrst, 'reload schema';
commit;
