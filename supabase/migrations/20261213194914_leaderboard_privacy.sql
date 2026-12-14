-- Main author(s): Artiom (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- An absent row means participation is on, including for existing accounts.
create table achievement_private.leaderboard_opt_out (
    owner_id uuid primary key references auth.users(id) on delete cascade
);
alter table achievement_private.leaderboard_opt_out enable row level security;
revoke all on achievement_private.leaderboard_opt_out from public, anon, authenticated;

-- Supabase anonymous sign-ins also have the authenticated role.
create function achievement_private.registered_viewer() returns uuid
language plpgsql stable security invoker set search_path = '' as $$
declare
    viewer uuid := auth.uid();
begin
    if not exists (select 1 from auth.users where id = viewer
                   and deleted_at is null and is_anonymous is false) then
        raise insufficient_privilege using message = 'Registered account required';
    end if;
    return viewer;
end;
$$;
revoke all on function achievement_private.registered_viewer() from public, anon, authenticated;

-- No owner parameter. Reads and writes are always for the caller.
create function achievement_private.leaderboard_preference(enabled boolean) returns boolean
language plpgsql security definer set search_path = '' as $$
declare
    viewer uuid := achievement_private.registered_viewer();
begin
    if enabled is true then
        delete from achievement_private.leaderboard_opt_out where owner_id = viewer;
    elsif enabled is false then
        insert into achievement_private.leaderboard_opt_out values (viewer) on conflict do nothing;
    end if;
    return not exists (select 1 from achievement_private.leaderboard_opt_out where owner_id = viewer);
end;
$$;

create function public.leaderboard_preference(enabled boolean default null) returns boolean
language sql security invoker set search_path = '' as $$
    select achievement_private.leaderboard_preference(enabled);
$$;
revoke all on function achievement_private.leaderboard_preference(boolean),
    public.leaderboard_preference(boolean) from public, anon;
grant execute on function achievement_private.leaderboard_preference(boolean),
    public.leaderboard_preference(boolean) to authenticated;

create or replace function achievement_private.tracker_rankings()
returns table (trips bigint, walked numeric, metres numeric, badges text[], leaders jsonb, boards jsonb)
language sql stable security definer set search_path = '' as $$
    with riders as (
        select u.id from auth.users u
        where u.deleted_at is null and u.is_anonymous is false
          and not exists (select 1 from achievement_private.leaderboard_opt_out o where o.owner_id = u.id)
    ), totals as (
        -- Aggregate each route before counting trips or adding its duration.
        select t.owner_id, count(*) as trip_count,
               sum(coalesce(t.routed_duration_seconds, d.seconds)) as seconds,
               sum(d.walk) as walk, sum(d.bike) as bike, sum(d.total) as total,
               sum(d.train) as train, sum(d.metro) as metro, sum(d.bus) as bus
        from public.trips t join riders r on r.id = t.owner_id
        cross join lateral (
            select sum(m) filter (where mode in ('walk','walking')) as walk,
                   sum(m) filter (where mode in ('bike','bicycle','cycling')) as bike,
                   sum(m) as total,
                   sum(m) filter (where mode = 'train') as train,
                   sum(m) filter (where mode = 'metro') as metro,
                   sum(m) filter (where mode = 'bus') as bus,
                   sum(case when jsonb_typeof(leg->'duration_seconds') = 'number'
                            then greatest(0, (leg->>'duration_seconds')::numeric) end) as seconds
            from jsonb_array_elements(t.legs) leg
            cross join lateral (
                select leg->>'transport_id' as mode,
                       case when jsonb_typeof(leg->'distance_meters') = 'number'
                            then greatest(0, (leg->>'distance_meters')::numeric) end as m
            ) measurements
        ) d
        where t.status = 'completed'
        group by t.owner_id
    ), scores as (
        select owner_id, category, score
        from totals cross join lateral (values
            ('walk', walk), ('bike', bike), ('total', total), ('train', train),
            ('metro', metro), ('bus', bus), ('time', seconds), ('trips', trip_count)
        ) v(category, score) where score > 0
        union all
        select a.owner_id, 'badges', count(*)
        from achievement_private.awards a join riders r on r.id = a.owner_id
        group by a.owner_id
    ), ranked as (
        select owner_id, category, rank() over (partition by category order by score desc) as place,
               row_number() over (partition by category order by score desc, owner_id) as position,
               owner_id = (select auth.uid()) as mine, score
        from scores
    ), rankings as (
        select category, jsonb_agg(jsonb_build_object(
            'nickname', case when profile.username !~ '@|[[:cntrl:]]'
                and profile.username !~* '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}'
                and char_length(btrim(profile.username)) >= 2
                then left(btrim(profile.username), least(4, char_length(btrim(profile.username)) / 2)) || '…'
                end,
            'place', place, 'position', position, 'mine', coalesce(mine, false), 'score', score
        ) order by position) as entries
        from ranked
        left join public.users profile on profile.user_id = ranked.owner_id
        where position <= 20 or mine group by category
    )
    select coalesce(p.trips, 0), coalesce(p.walked_metres, 0), coalesce(p.metres, 0),
           array(select badge from achievement_private.awards where owner_id = me.id),
           coalesce((select entries from rankings where category = 'badges'), '[]'::jsonb),
           (select jsonb_object_agg(category, coalesce(entries, '[]'::jsonb))
            from unnest(array['walk','bike','total','train','metro','bus','time','trips']) c(category)
            left join rankings using (category))
    from (select achievement_private.registered_viewer() as id) me
    left join achievement_private.progress p on p.owner_id = me.id;
$$;
revoke all on function achievement_private.tracker_rankings(), public.achievement_tracker() from public, anon;
grant execute on function achievement_private.tracker_rankings(), public.achievement_tracker() to authenticated;
notify pgrst, 'reload schema';

commit;
