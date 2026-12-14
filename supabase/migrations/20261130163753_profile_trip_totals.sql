-- Main author(s): Jimmy (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- Profile describes saved History, so a deleted completion leaves the totals.
-- Achievement progress intentionally retains completion receipts after deletion.
create function public.profile_trip_totals(p_owner uuid)
returns table (completed_trips bigint, distance_km double precision)
language sql stable security invoker set search_path = '' as $$
    select count(*), coalesce(sum(distance.metres), 0) / 1000.0
    from public.trips t
    cross join lateral (
        select sum((leg->>'distance_meters')::double precision) as metres
        from jsonb_array_elements(t.legs) leg
        where jsonb_typeof(leg->'distance_meters') = 'number'
    ) distance
    where t.owner_id = p_owner and p_owner = (select auth.uid())
      and t.status = 'completed';
$$;

revoke execute on function public.profile_trip_totals(uuid) from public, anon, authenticated;
grant execute on function public.profile_trip_totals(uuid) to authenticated;
notify pgrst, 'reload schema';

commit;
