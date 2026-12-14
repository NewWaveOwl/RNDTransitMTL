-- Main author(s): Artiom (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

alter table achievement_private.awards
    drop constraint awards_badge_check,
    add constraint awards_badge_check check (
        badge in ('first_trip','first_km','hundred_km','group','ten_trips','night','first_wild_mode')
    );

-- Wild Mode has no routed trip row. The app reports arrival, and the database
-- records this one badge for the caller without storing their location.
create function achievement_private.record_wild_mode_completion(p_owner uuid)
returns void language plpgsql security definer set search_path = '' as $$
begin
    if p_owner is null or p_owner is distinct from (select auth.uid()) or not exists (
        select 1 from auth.users where id = p_owner and is_anonymous is not true and deleted_at is null
    ) then
        raise exception 'Only the signed-in account can record this achievement' using errcode = '42501';
    end if;

    insert into achievement_private.awards (owner_id, badge) values (p_owner, 'first_wild_mode')
        on conflict (owner_id, badge) do nothing;
end;
$$;

create function public.record_wild_mode_completion(p_owner uuid)
returns void language sql security invoker set search_path = '' as $$
    select achievement_private.record_wild_mode_completion(p_owner);
$$;

revoke execute on function achievement_private.record_wild_mode_completion(uuid),
    public.record_wild_mode_completion(uuid) from public, anon, authenticated;
grant execute on function achievement_private.record_wild_mode_completion(uuid),
    public.record_wild_mode_completion(uuid) to authenticated;

create or replace function achievement_private.profile_stats()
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
    from (values ('first_trip'),('first_km'),('hundred_km'),('group'),('ten_trips'),('night'),('first_wild_mode')) b(badge)
    cross join totals t left join counts c on c.badge = b.badge;
$$;

notify pgrst, 'reload schema';
commit;
