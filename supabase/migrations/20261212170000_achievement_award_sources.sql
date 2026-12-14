-- Main author(s): Artiom (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- Keep the original earning event even if the trip is removed from History.
-- Existing awards have no source and remain silent when a profile is loaded.
alter table achievement_private.awards add column source_id uuid;

create or replace function achievement_private.record_completion(t public.trips)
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
    insert into achievement_private.awards (owner_id, badge, source_id)
        select t.owner_id, badge, t.id from (values
            ('first_trip', true), ('first_km', totals.walked_metres >= 1000), ('group', confirmed_group),
            ('hundred_km', totals.metres >= 100000), ('ten_trips', totals.trips >= 10),
            ('night', local_hour >= 22 or local_hour < 6)
        ) rule(badge, earned) where earned
        on conflict do nothing;
end;
$$;

create function achievement_private.record_wild_mode_completion(p_owner uuid, p_source_id uuid)
returns void language plpgsql security definer set search_path = '' as $$
begin
    if p_owner is null or p_owner is distinct from (select auth.uid()) or not exists (
        select 1 from auth.users where id = p_owner and is_anonymous is not true and deleted_at is null
    ) then
        raise exception 'Only the signed-in account can record this achievement' using errcode = '42501';
    end if;

    insert into achievement_private.awards (owner_id, badge, source_id)
        values (p_owner, 'first_wild_mode', p_source_id)
        on conflict (owner_id, badge) do nothing;
end;
$$;

-- Retain the existing RPC for older clients and restored writes.
create or replace function achievement_private.record_wild_mode_completion(p_owner uuid)
returns void language sql security invoker set search_path = '' as $$
    select achievement_private.record_wild_mode_completion(p_owner, null::uuid);
$$;

create function public.record_wild_mode_completion(p_owner uuid, p_source_id uuid)
returns void language sql security invoker set search_path = '' as $$
    select achievement_private.record_wild_mode_completion(p_owner, p_source_id);
$$;

create function public.profile_achievement_awards(p_source_ids uuid[])
returns table (badge text)
language sql stable security definer set search_path = '' as $$
    select a.badge from achievement_private.awards a
    where a.owner_id = (select auth.uid()) and a.source_id = any(p_source_ids);
$$;

revoke execute on function achievement_private.record_wild_mode_completion(uuid, uuid),
    public.record_wild_mode_completion(uuid, uuid), public.profile_achievement_awards(uuid[])
    from public, anon, authenticated;
grant execute on function achievement_private.record_wild_mode_completion(uuid, uuid),
    public.record_wild_mode_completion(uuid, uuid), public.profile_achievement_awards(uuid[])
    to authenticated;

notify pgrst, 'reload schema';
commit;
