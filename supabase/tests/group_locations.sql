-- Run against a disposable/local database after all migrations (#90 locations).
-- Requires the administrator role. Fixtures and writes roll back.
-- Each failed expectation raises an exception; run with stop-on-error enabled.
begin;
select set_config('rnd.host', gen_random_uuid()::text, true);
select set_config('rnd.member', gen_random_uuid()::text, true);
select set_config('rnd.leaver', gen_random_uuid()::text, true);
select set_config('rnd.outsider', gen_random_uuid()::text, true);
insert into auth.users(id) values
    (current_setting('rnd.host')::uuid), (current_setting('rnd.member')::uuid),
    (current_setting('rnd.leaver')::uuid), (current_setting('rnd.outsider')::uuid);
-- The member has a blank username, so the server falls back to "Traveller".
insert into public.users(user_id, username) values
    (current_setting('rnd.host')::uuid, 'Host Ana'), (current_setting('rnd.member')::uuid, '  '),
    (current_setting('rnd.leaver')::uuid, 'Lee'), (current_setting('rnd.outsider')::uuid, 'Olu');

set local role authenticated;

-- 11. Live locations (#90): only participants on the current trip share, only current
-- members read, nobody writes directly, and positions end with the trip.
-- The leaver hosts a new group; the earlier host joins it as a member.
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select set_config('rnd.group5', (public.create_group()).id::text, true);
select set_config('rnd.code5', (select join_code from public.groups
    where id = current_setting('rnd.group5')::uuid), true);
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
select public.join_group(current_setting('rnd.code5'));
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select set_config('rnd.trip5', (public.share_group_trip(current_setting('rnd.group5')::uuid, jsonb_build_object(
    'title', 'Lachine walk', 'description', 'Location test route', 'origin', '{}'::jsonb,
    'destination', '{}'::jsonb, 'legs', '[{}]'::jsonb, 'planned_minutes', 20,
    'transports', '[{}]'::jsonb, 'routes', '[]'::jsonb, 'attraction_intensity', 50))).id::text, true);
select public.share_location(current_setting('rnd.group5')::uuid, 45.5017, -73.5673, 8, false);

-- A member who hasn't started the trip can read but not share.
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
do $$
declare target uuid := current_setting('rnd.group5')::uuid;
begin
    if (select count(*) from public.group_member_locations where group_id = target) <> 1 then
        raise exception 'A member could not read the host''s location';
    end if;
    begin
        perform public.share_location(target, 45.5, -73.5, 5, false);
        raise exception 'A member who never started the trip shared a location';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_NOT_SHARING' then raise; end if;
    end;
    begin
        insert into public.group_member_locations(group_id, user_id, latitude, longitude)
        values (target, current_setting('rnd.host')::uuid, 1, 1);
        raise exception 'Direct location insert was allowed';
    exception when insufficient_privilege then null; end;
    begin
        update public.group_member_locations set latitude = 0 where group_id = target;
        raise exception 'Direct location update was allowed';
    exception when insufficient_privilege then null; end;
    begin
        delete from public.group_member_locations where group_id = target;
        raise exception 'Direct location delete was allowed';
    exception when insufficient_privilege then null; end;

    -- After starting, the member shares; a second send overwrites instead of adding.
    perform public.start_group_trip(current_setting('rnd.trip5')::uuid);
    perform public.share_location(target, 45.50, -73.56, 5, true);
    perform public.share_location(target, 45.51, -73.57, 4, true);
    if (select count(*) from public.group_member_locations where group_id = target) <> 2 then
        raise exception 'Sharing again kept a history instead of one row per member';
    end if;
    if not (select simulated from public.group_member_locations
            where group_id = target and user_id = current_setting('rnd.host')::uuid) then
        raise exception 'The simulated flag was lost';
    end if;
    -- Stopping deletes the member's position; sharing again brings it back.
    perform public.stop_sharing_location(target);
    if exists (select 1 from public.group_member_locations
               where group_id = target and user_id = current_setting('rnd.host')::uuid) then
        raise exception 'Stop sharing kept the position';
    end if;
    perform public.share_location(target, 45.52, -73.58, 4, false);
end $$;

-- An outsider reads nothing and can't share.
select set_config('request.jwt.claim.sub', current_setting('rnd.outsider'), true);
do $$
begin
    if exists (select 1 from public.group_member_locations where group_id = current_setting('rnd.group5')::uuid) then
        raise exception 'An outsider can read group locations';
    end if;
    begin
        perform public.share_location(current_setting('rnd.group5')::uuid, 45.5, -73.5, 5, false);
        raise exception 'An outsider shared a location';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_NOT_MEMBER' then raise; end if;
    end;
end $$;

-- The host finishes: their position goes, and they can't share it again.
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select public.finish_group_trip(current_setting('rnd.trip5')::uuid);
do $$
declare target uuid := current_setting('rnd.group5')::uuid;
begin
    if exists (select 1 from public.group_member_locations
               where group_id = target and user_id = current_setting('rnd.leaver')::uuid) then
        raise exception 'Finishing kept the position';
    end if;
    begin
        perform public.share_location(target, 45.5, -73.5, 5, false);
        raise exception 'A participant who finished shared a location';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_NOT_SHARING' then raise; end if;
    end;
end $$;

-- The last member on the trip leaves mid-trip: their position goes, they can't read
-- the group any more, and the group ends with no positions left.
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
select public.leave_group(current_setting('rnd.group5')::uuid);
do $$
begin
    if exists (select 1 from public.group_member_locations where group_id = current_setting('rnd.group5')::uuid) then
        raise exception 'A member who left can still read group locations';
    end if;
end $$;
reset role;
do $$
begin
    if exists (select 1 from public.group_member_locations where group_id = current_setting('rnd.group5')::uuid) then
        raise exception 'Positions survived the group ending';
    end if;
    if (select closed_reason from public.groups where id = current_setting('rnd.group5')::uuid)
        is distinct from 'trip_done' then
        raise exception 'The group did not end when the last member on the trip left';
    end if;
end $$;

-- 11b. A position nobody refreshed for 15 minutes is hidden and deleted (PR #124 review).
set local role authenticated;
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select set_config('rnd.group7', (public.create_group()).id::text, true);
select set_config('rnd.trip7', (public.share_group_trip(current_setting('rnd.group7')::uuid, jsonb_build_object(
    'title', 'Expiry walk', 'description', 'Stale position', 'origin', '{}'::jsonb,
    'destination', '{}'::jsonb, 'legs', '[{}]'::jsonb, 'planned_minutes', 15,
    'transports', '[{}]'::jsonb, 'routes', '[]'::jsonb, 'attraction_intensity', 50))).id::text, true);
select public.share_location(current_setting('rnd.group7')::uuid, 45.46, -73.57, 6, false);
reset role;
update public.group_member_locations set updated_at = now() - interval '16 minutes'
where group_id = current_setting('rnd.group7')::uuid;
set local role authenticated;
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
do $$
begin
    if exists (select 1 from public.group_member_locations where group_id = current_setting('rnd.group7')::uuid) then
        raise exception 'A position older than 15 minutes is still visible';
    end if;
end $$;
-- The next share clears expired positions from the table, then stores a fresh one.
select public.share_location(current_setting('rnd.group7')::uuid, 45.47, -73.58, 6, false);
reset role;
do $$
begin
    if (select count(*) from public.group_member_locations where group_id = current_setting('rnd.group7')::uuid) <> 1
        or exists (select 1 from public.group_member_locations where updated_at < now() - interval '15 minutes') then
        raise exception 'Expired positions were not deleted';
    end if;
end $$;
set local role authenticated;
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select public.leave_group(current_setting('rnd.group7')::uuid);
reset role;

-- 12. The host leaving ends the group at once and deletes every position.
set local role authenticated;
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select set_config('rnd.group6', (public.create_group()).id::text, true);
select set_config('rnd.code6', (select join_code from public.groups
    where id = current_setting('rnd.group6')::uuid), true);
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
select public.join_group(current_setting('rnd.code6'));
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select set_config('rnd.trip6', (public.share_group_trip(current_setting('rnd.group6')::uuid, jsonb_build_object(
    'title', 'Verdun loop', 'description', 'Host leaves', 'origin', '{}'::jsonb,
    'destination', '{}'::jsonb, 'legs', '[{}]'::jsonb, 'planned_minutes', 15,
    'transports', '[{}]'::jsonb, 'routes', '[]'::jsonb, 'attraction_intensity', 50))).id::text, true);
select public.share_location(current_setting('rnd.group6')::uuid, 45.46, -73.57, 6, false);
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
select public.start_group_trip(current_setting('rnd.trip6')::uuid);
select public.share_location(current_setting('rnd.group6')::uuid, 45.47, -73.58, 6, false);
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select public.leave_group(current_setting('rnd.group6')::uuid);
reset role;
do $$
begin
    if exists (select 1 from public.group_member_locations where group_id = current_setting('rnd.group6')::uuid) then
        raise exception 'Positions survived the host leaving';
    end if;
end $$;
rollback;
