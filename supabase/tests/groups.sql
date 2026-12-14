-- Main author(s): Caio (100%)
-- AI-generated: 100% (source: exempt category)
-- Not counted as human-written code: test code, whole file

-- Run against a disposable/local database after all migrations (#88 live groups, #90 locations).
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

-- 1. The host creates a group with a valid code and is its first member.
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
select set_config('rnd.group', (public.create_group()).id::text, true);
do $$
declare created public.groups;
begin
    select * into created from public.groups where id = current_setting('rnd.group')::uuid;
    if created.join_code !~ '^[A-HJ-NP-Z2-9]{6}$' then
        raise exception 'Join code outside the shared alphabet: %', created.join_code;
    end if;
    perform set_config('rnd.code', created.join_code, true);
    if (select display_name from public.group_members
        where group_id = created.id and user_id = current_setting('rnd.host')::uuid) is distinct from 'Host Ana' then
        raise exception 'Host membership or server-side display name missing';
    end if;
    begin
        perform public.create_group();
        raise exception 'A user in an open group created a second one';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_ALREADY_JOINED' then raise; end if;
    end;
end $$;

-- 2. A member joins with a lower-case, padded code; retrying is idempotent.
select set_config('request.jwt.claim.sub', current_setting('rnd.member'), true);
do $$
declare target_group uuid := current_setting('rnd.group')::uuid;
begin
    perform public.join_group(' ' || lower(current_setting('rnd.code')) || ' ');
    perform public.join_group(current_setting('rnd.code'));
    if (select count(*) from public.group_members as m where m.group_id = target_group) <> 2 then
        raise exception 'Members are not visible to each other, or the retry duplicated a membership';
    end if;
    if (select display_name from public.group_members as m
        where m.group_id = target_group and m.user_id = current_setting('rnd.member')::uuid) <> 'Traveller' then
        raise exception 'Blank username did not fall back to Traveller';
    end if;

    -- Unauthorized updates: tables are read-only for app users.
    begin
        insert into public.group_members(group_id, user_id, display_name)
        values (target_group, current_setting('rnd.outsider')::uuid, 'Spoofed');
        raise exception 'Direct membership insert was allowed';
    exception when insufficient_privilege then null; end;
    begin
        update public.groups set host_id = current_setting('rnd.member')::uuid where id = target_group;
        raise exception 'Direct host change was allowed';
    exception when insufficient_privilege then null; end;
    begin
        delete from public.group_members as m where m.group_id = target_group;
        raise exception 'Direct membership delete was allowed';
    exception when insufficient_privilege then null; end;
    begin
        perform public.share_group_trip(target_group, '{}'::jsonb);
        raise exception 'A member who is not the host shared a trip';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_NOT_HOST' then raise; end if;
    end;
end $$;

-- 3. An outsider can't join with a wrong code and sees nothing of the group.
select set_config('request.jwt.claim.sub', current_setting('rnd.outsider'), true);
do $$
begin
    begin
        -- 0 is never in the alphabet, so this code can't match by chance.
        perform public.join_group('000000');
        raise exception 'An invalid code joined a group';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_CODE_INVALID' then raise; end if;
    end;
    if exists (select 1 from public.groups where id = current_setting('rnd.group')::uuid)
        or exists (select 1 from public.group_members where group_id = current_setting('rnd.group')::uuid) then
        raise exception 'An outsider can read the group';
    end if;
end $$;

-- 4. A member who leaves removes only their own membership.
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select public.join_group(current_setting('rnd.code'));
select public.leave_group(current_setting('rnd.group')::uuid);
select set_config('request.jwt.claim.sub', current_setting('rnd.member'), true);
do $$
begin
    if (select count(*) from public.group_members where group_id = current_setting('rnd.group')::uuid) <> 2 then
        raise exception 'A member leaving changed other memberships';
    end if;
end $$;

-- 5. The host shares a trip; the member starts it and saves History pointing to it.
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
select set_config('rnd.trip', (public.share_group_trip(current_setting('rnd.group')::uuid, jsonb_build_object(
    'title', 'Old Port walk', 'description', 'Shared group route', 'origin', '{}'::jsonb,
    'destination', '{}'::jsonb, 'legs', '[{}]'::jsonb, 'planned_minutes', 30,
    'transports', '[{}]'::jsonb, 'routes', '[]'::jsonb, 'attraction_intensity', 50,
    'group_id', gen_random_uuid(), 'created_by', gen_random_uuid()))).id::text, true);
do $$
declare shared public.group_trips;
begin
    select * into shared from public.group_trips where id = current_setting('rnd.trip')::uuid;
    if shared.group_id <> current_setting('rnd.group')::uuid
        or shared.created_by <> current_setting('rnd.host')::uuid then
        raise exception 'Shared trip accepted a client-supplied group or creator';
    end if;
    if (select current_group_trip_id from public.groups where id = shared.group_id) <> shared.id then
        raise exception 'Shared trip did not become the current group trip';
    end if;
end $$;

-- One group trip at a time: the host can't replace the current trip while it's in progress.
do $$
begin
    perform public.share_group_trip(current_setting('rnd.group')::uuid, jsonb_build_object(
        'title', 'Second route', 'description', 'Too early', 'origin', '{}'::jsonb,
        'destination', '{}'::jsonb, 'legs', '[{}]'::jsonb, 'planned_minutes', 30,
        'transports', '[{}]'::jsonb, 'routes', '[]'::jsonb, 'attraction_intensity', 50));
    raise exception 'A second route replaced the group trip in progress';
exception when raise_exception then
    if sqlerrm <> 'GROUP_TRIP_IN_PROGRESS' then raise; end if;
end $$;

select set_config('request.jwt.claim.sub', current_setting('rnd.member'), true);
do $$
declare trip_id uuid := current_setting('rnd.trip')::uuid;
begin
    perform public.start_group_trip(trip_id);
    perform public.start_group_trip(trip_id);
    if (select count(*) from public.group_trip_participants as p where p.group_trip_id = trip_id) <> 2 then
        raise exception 'Participants are wrong after start and retry';
    end if;

    insert into public.trips(id, owner_id, status, title, description, completed_at, group_trip_id)
    values (gen_random_uuid(), current_setting('rnd.member')::uuid, 'completed',
        'My copy', 'Renamed by me', now(), trip_id);

    -- Released clients (v1.1-beta) need a route on every History row: a group row gets a copy of
    -- the shared route, and a route the client sends is replaced by the shared one.
    if exists (
        select 1 from public.trips
        where owner_id = current_setting('rnd.member')::uuid and group_trip_id = trip_id
          and (origin is null or destination is null or legs is null or planned_minutes is null
               or transports is null or routes is null or attraction_intensity is null)
    ) then
        raise exception 'A group History row has no route for released clients';
    end if;
    insert into public.trips(id, owner_id, status, title, description, origin, destination,
        legs, planned_minutes, transports, routes, attraction_intensity, completed_at, group_trip_id)
    values (gen_random_uuid(), current_setting('rnd.member')::uuid, 'completed', 'Copy',
        'Copied route', '{"x": 1}', '{}', '[{}]', 45, '[{}]', '[]', 0, now(), trip_id);
    if exists (
        select 1 from public.trips
        where owner_id = current_setting('rnd.member')::uuid and group_trip_id = trip_id
          and (planned_minutes <> 30 or origin <> '{}'::jsonb)
    ) then
        raise exception 'A group History row kept a route that differs from the shared one';
    end if;
    begin
        insert into public.trips(id, owner_id, status, title, description, completed_at)
        values (gen_random_uuid(), current_setting('rnd.member')::uuid, 'completed',
            'Solo', 'Missing route', now());
        raise exception 'A solo History row was saved without a route';
    exception when check_violation then null; end;
    begin
        update public.trips set group_trip_id = null
        where owner_id = current_setting('rnd.member')::uuid;
        raise exception 'group_trip_id became editable';
    exception when insufficient_privilege then null; end;
end $$;

-- 6. An outsider can't start the trip, read it, or save History pointing to it.
select set_config('request.jwt.claim.sub', current_setting('rnd.outsider'), true);
do $$
declare trip_id uuid := current_setting('rnd.trip')::uuid;
begin
    begin
        perform public.start_group_trip(trip_id);
        raise exception 'An outsider started the group trip';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_NOT_MEMBER' then raise; end if;
    end;
    if exists (select 1 from public.group_trips where id = trip_id)
        or exists (select 1 from public.group_trip_participants where group_trip_id = trip_id) then
        raise exception 'An outsider can read the group trip';
    end if;
    begin
        insert into public.trips(id, owner_id, status, title, description, completed_at, group_trip_id)
        values (gen_random_uuid(), current_setting('rnd.outsider')::uuid, 'completed',
            'Stolen', 'Not a participant', now(), trip_id);
        raise exception 'A non-participant saved History for the group trip';
    exception when insufficient_privilege then null; end;
end $$;

-- 7. The host leaves: the group closes, memberships end and the code expires.
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
select public.leave_group(current_setting('rnd.group')::uuid);
select set_config('request.jwt.claim.sub', current_setting('rnd.member'), true);
do $$
begin
    if exists (select 1 from public.groups where id = current_setting('rnd.group')::uuid) then
        raise exception 'The member still reads the closed group';
    end if;
    begin
        perform public.join_group(current_setting('rnd.code'));
        raise exception 'An expired code joined a group';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_CODE_INVALID' then raise; end if;
    end;
    -- Participation outlives membership, so History keeps the shared route and team.
    if not exists (select 1 from public.group_trips where id = current_setting('rnd.trip')::uuid) then
        raise exception 'A participant lost the shared route after the group closed';
    end if;
    if (select count(*) from public.group_trip_participants
        where group_trip_id = current_setting('rnd.trip')::uuid) <> 2 then
        raise exception 'A participant lost the team list after the group closed';
    end if;
    begin
        perform public.start_group_trip(current_setting('rnd.trip')::uuid);
        raise exception 'A closed group trip was started';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_NOT_MEMBER' then raise; end if;
    end;
    -- The member is free to host a new group.
    perform public.create_group();
end $$;

-- 8. The expired code can be reserved again by a new open group.
reset role;
do $$
begin
    if (select closed_at from public.groups where id = current_setting('rnd.group')::uuid) is null then
        raise exception 'Host leaving did not close the group';
    end if;
    insert into public.groups(host_id, join_code)
    values (current_setting('rnd.outsider')::uuid, current_setting('rnd.code'));
    if (select closed_reason from public.groups where id = current_setting('rnd.group')::uuid)
        is distinct from 'host_left' then
        raise exception 'Host leaving did not record why the group closed';
    end if;
end $$;

-- 9. A group ends only when every member still in it has finished its trip.
-- The leaver hosts; the outsider and the (earlier) host join as members.
set local role authenticated;
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select set_config('rnd.group2', (public.create_group()).id::text, true);
select set_config('rnd.code2', (select join_code from public.groups
    where id = current_setting('rnd.group2')::uuid), true);
select set_config('request.jwt.claim.sub', current_setting('rnd.outsider'), true);
select public.join_group(current_setting('rnd.code2'));
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
select public.join_group(current_setting('rnd.code2'));
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select set_config('rnd.trip2', (public.share_group_trip(current_setting('rnd.group2')::uuid, jsonb_build_object(
    'title', 'Plateau loop', 'description', 'Second group route', 'origin', '{}'::jsonb,
    'destination', '{}'::jsonb, 'legs', '[{}]'::jsonb, 'planned_minutes', 37,
    'transports', '[{}]'::jsonb, 'routes', '[]'::jsonb, 'attraction_intensity', 50))).id::text, true);
select set_config('request.jwt.claim.sub', current_setting('rnd.outsider'), true);
select public.start_group_trip(current_setting('rnd.trip2')::uuid);

-- Only someone who started the trip can finish it.
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
do $$
begin
    begin
        perform public.finish_group_trip(current_setting('rnd.trip2')::uuid);
        raise exception 'A member who never started the trip finished it';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_TRIP_INVALID' then raise; end if;
    end;
    begin
        perform public.finish_group_trip(gen_random_uuid());
        raise exception 'An unknown group trip was finished';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_TRIP_INVALID' then raise; end if;
    end;
end $$;
select public.start_group_trip(current_setting('rnd.trip2')::uuid);

-- The host and then the outsider finish; the group waits for the third participant.
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select public.finish_group_trip(current_setting('rnd.trip2')::uuid);
select public.finish_group_trip(current_setting('rnd.trip2')::uuid);
select set_config('request.jwt.claim.sub', current_setting('rnd.outsider'), true);
select public.finish_group_trip(current_setting('rnd.trip2')::uuid);
do $$
begin
    if (select closed_at from public.groups where id = current_setting('rnd.group2')::uuid) is not null then
        raise exception 'The group ended before every participant finished';
    end if;
end $$;

-- The last unfinished participant leaves mid-trip, so nobody is left to wait for.
select set_config('request.jwt.claim.sub', current_setting('rnd.host'), true);
select public.leave_group(current_setting('rnd.group2')::uuid);
select set_config('request.jwt.claim.sub', current_setting('rnd.outsider'), true);
do $$
declare ended public.groups;
begin
    select * into ended from public.groups where id = current_setting('rnd.group2')::uuid;
    if ended.closed_at is null or ended.closed_reason is distinct from 'trip_done' then
        raise exception 'A participant leaving mid-trip kept the group open';
    end if;
end $$;

-- 10. The last participant to finish ends the group for everyone, who can still read why.
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select set_config('rnd.group3', (public.create_group()).id::text, true);
select set_config('rnd.code3', (select join_code from public.groups
    where id = current_setting('rnd.group3')::uuid), true);
select set_config('request.jwt.claim.sub', current_setting('rnd.outsider'), true);
select public.join_group(current_setting('rnd.code3'));
select set_config('request.jwt.claim.sub', current_setting('rnd.leaver'), true);
select set_config('rnd.trip3', (public.share_group_trip(current_setting('rnd.group3')::uuid, jsonb_build_object(
    'title', 'Canal ride', 'description', 'Third group route', 'origin', '{}'::jsonb,
    'destination', '{}'::jsonb, 'legs', '[{}]'::jsonb, 'planned_minutes', 45,
    'transports', '[{}]'::jsonb, 'routes', '[]'::jsonb, 'attraction_intensity', 50))).id::text, true);
select public.finish_group_trip(current_setting('rnd.trip3')::uuid);
select set_config('request.jwt.claim.sub', current_setting('rnd.outsider'), true);
select public.start_group_trip(current_setting('rnd.trip3')::uuid);
do $$
begin
    if (select closed_at from public.groups where id = current_setting('rnd.group3')::uuid) is not null then
        raise exception 'The group ended while a participant was still on the trip';
    end if;
end $$;
select public.finish_group_trip(current_setting('rnd.trip3')::uuid);

do $$
declare
    trip_id uuid := current_setting('rnd.trip3')::uuid;
    ended public.groups;
begin
    select * into ended from public.groups where id = current_setting('rnd.group3')::uuid;
    if ended.id is null then
        raise exception 'The member can no longer read the group that ended';
    end if;
    if ended.closed_at is null or ended.closed_reason is distinct from 'trip_done' then
        raise exception 'The last finisher did not end the group with reason trip_done';
    end if;
    begin
        perform public.join_group(current_setting('rnd.code3'));
        raise exception 'The code of a finished group still joins';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_CODE_INVALID' then raise; end if;
    end;
    begin
        perform public.start_group_trip(trip_id);
        raise exception 'The finished group trip was started again';
    exception when raise_exception then
        if sqlerrm <> 'GROUP_TRIP_INVALID' then raise; end if;
    end;
    -- Participants save History for the trip after the group ended.
    insert into public.trips(id, owner_id, status, title, description, completed_at, group_trip_id)
    values (gen_random_uuid(), current_setting('rnd.outsider')::uuid, 'completed',
        'Canal ride', 'Done together', now(), trip_id);
    -- Everyone is back to normal and can host a new group.
    perform public.create_group();
end $$;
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
