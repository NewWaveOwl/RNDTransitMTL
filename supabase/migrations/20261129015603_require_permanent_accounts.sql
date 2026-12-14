-- Main author(s): Artiom (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: backend code, whole file

begin;

-- Both permanent and anonymous sessions use the authenticated role. Require the
-- permanent-account claim in addition to the existing ownership policies.
-- The save and import RPCs run as security invoker and enforce these same policies.
create policy trips_permanent_account
    on public.trips as restrictive for all to authenticated
    using ((select (auth.jwt() ->> 'is_anonymous')::boolean) is false)
    with check ((select (auth.jwt() ->> 'is_anonymous')::boolean) is false);

create policy reviews_permanent_account
    on public.reviews as restrictive for all to authenticated
    using ((select (auth.jwt() ->> 'is_anonymous')::boolean) is false)
    with check ((select (auth.jwt() ->> 'is_anonymous')::boolean) is false);

create policy users_permanent_account
    on public.users as restrictive for all to authenticated
    using ((select (auth.jwt() ->> 'is_anonymous')::boolean) is false)
    with check ((select (auth.jwt() ->> 'is_anonymous')::boolean) is false);

create policy guest_trip_imports_permanent_account
    on public.guest_trip_imports as restrictive for all to authenticated
    using ((select (auth.jwt() ->> 'is_anonymous')::boolean) is false)
    with check ((select (auth.jwt() ->> 'is_anonymous')::boolean) is false);

commit;
