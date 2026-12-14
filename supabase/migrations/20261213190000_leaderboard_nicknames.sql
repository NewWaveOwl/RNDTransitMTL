-- Main author(s): Artiom (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- Stage the nickname query without exposing it to clients.
create or replace function achievement_private.tracker_rankings()
returns table (trips bigint, walked numeric, metres numeric, badges text[], leaders jsonb, boards jsonb)
language sql stable security definer set search_path = '' as $$
    with riders as (
        select id from auth.users where deleted_at is null and is_anonymous is not true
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
                then nullif(left(btrim(profile.username), 40), '') end,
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
    from (select auth.uid() as id) me
    left join achievement_private.progress p on p.owner_id = me.id;
$$;
-- Defer client access until 20261213194914 installs viewer and opt-out checks.
revoke all on function achievement_private.tracker_rankings() from public, anon, authenticated;

create or replace function public.achievement_tracker()
returns table (trips bigint, walked numeric, metres numeric, badges text[], leaders jsonb, boards jsonb)
language sql stable security invoker set search_path = '' as $$
    select * from achievement_private.tracker_rankings();
$$;
-- Defer client access until 20261213194914 installs viewer and opt-out checks.
revoke all on function public.achievement_tracker() from public, anon, authenticated;
notify pgrst, 'reload schema';

commit;
