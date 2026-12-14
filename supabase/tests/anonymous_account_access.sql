-- Main author(s): Artiom (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: test code, whole file

-- Run after all migrations as the database administrator. Fixtures roll back.
begin;

select set_config('rnd.account_id', gen_random_uuid()::text, true);
insert into auth.users (id) values (current_setting('rnd.account_id')::uuid);

set local role authenticated;

do $$
<<anonymous_account_access>>
declare
    account_id uuid := current_setting('rnd.account_id')::uuid;
    trip_id uuid := gen_random_uuid();
    transfer_id uuid := gen_random_uuid();
    claims jsonb := jsonb_build_object('role', 'authenticated', 'sub', account_id);
begin
    perform set_config('request.jwt.claims', (claims || '{"is_anonymous":false}')::text, true);
    insert into public.trips (
        id, status, title, description, origin, destination, legs, planned_minutes,
        transports, routes, attraction_intensity, completed_at
    ) values (trip_id, 'completed', 'Fixture', 'Fixture', '{}', '{}', '[{}]',
        30, '[{}]', '[]', 0, now());

    -- Exercise the same subject under a guest token to exclude ownership as the reason for denial.
    perform set_config('request.jwt.claims', (claims || '{"is_anonymous":true}')::text, true);
    if auth.uid() is distinct from account_id then
        raise exception 'The guest fixture must have the same subject as the trip owner';
    end if;
    if exists (select 1 from public.trips where id = trip_id) then
        raise exception 'Guest can read existing history';
    end if;
    update public.trips set title = 'Guest update' where id = trip_id;
    if found then
        raise exception 'Guest can update existing history';
    end if;
    delete from public.trips where id = trip_id;
    if found then
        raise exception 'Guest can delete existing history';
    end if;
    begin
        insert into public.trips (
            id, status, title, description, origin, destination, legs, planned_minutes,
            transports, routes, attraction_intensity
        ) values (gen_random_uuid(), 'generated', 'Guest', 'Guest', '{}', '{}', '[{}]',
            30, '[{}]', '[]', 0);
        raise exception 'Guest can insert a trip';
    exception when insufficient_privilege then null;
    end;
    begin
        insert into public.reviews (trip_id, overall) values (anonymous_account_access.trip_id, 5);
        raise exception 'Guest can insert a review';
    exception when insufficient_privilege then null;
    end;
    begin
        insert into public.users (user_id, username) values (account_id, 'Guest');
        raise exception 'Guest can insert a profile';
    exception when insufficient_privilege then null;
    end;
    begin
        insert into public.guest_trip_imports (owner_id, transfer_id) values (account_id, anonymous_account_access.transfer_id);
        raise exception 'Guest can insert an import receipt';
    exception when insufficient_privilege then null;
    end;
    begin
        perform public.save_trip_review(trip_id, '{"overall":5,"comment":"","image_url":""}');
        raise exception 'Guest can save a review through the RPC';
    exception when insufficient_privilege then null;
    end;
    begin
        perform public.import_guest_trips(account_id, transfer_id, '[{}]');
        raise exception 'Guest can import trips through the RPC';
    exception when insufficient_privilege then null;
    end;

    perform set_config('request.jwt.claims', claims::text, true);
    begin
        insert into public.users (user_id, username) values (account_id, 'Missing claim');
        raise exception 'Session without is_anonymous can insert a profile';
    exception when insufficient_privilege then null;
    end;

    perform set_config('request.jwt.claims', (claims || '{"is_anonymous":false}')::text, true);
    insert into public.users (user_id, username) values (account_id, 'Permanent account');
    perform public.save_trip_review(trip_id, '{"overall":5,"comment":"","image_url":""}');
    if not exists (select 1 from public.reviews r where r.trip_id = anonymous_account_access.trip_id) then
        raise exception 'Permanent account could not save its review';
    end if;
end;
$$;

rollback;
