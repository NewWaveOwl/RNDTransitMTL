#!/bin/sh
# Overlapping requests from two sessions of the same account (PR #122 review): while one session
# creates a group, the other joins a different one. Run against a disposable database with every
# migration applied, as the database administrator. PSQL is the psql command to use.
# Leaves no rows behind.
set -eu
PSQL=${PSQL:-psql -v ON_ERROR_STOP=1 -qtA}

me=$($PSQL -c "select gen_random_uuid()")
host=$($PSQL -c "select gen_random_uuid()")
$PSQL -c "insert into auth.users(id) values ('$me'), ('$host');
          insert into public.users(user_id, username) values ('$me', 'Same account'), ('$host', 'Host');"
code=$($PSQL -c "set role authenticated; select set_config('request.jwt.claim.sub', '$host', false);
                 select join_code from public.create_group();" | tail -1)

# Session 1 creates a group and holds its transaction open for 3 s.
$PSQL -c "begin; set local role authenticated;
          select set_config('request.jwt.claim.sub', '$me', true);
          select public.create_group(); select pg_sleep(3); commit;" > /dev/null &
first=$!
sleep 1
# Session 2, same account, joins the host's group meanwhile: it must wait, then be refused.
second=$($PSQL -c "set role authenticated; select set_config('request.jwt.claim.sub', '$me', false);
                   select public.join_group('$code');" 2>&1 || true)
wait $first

open=$($PSQL -c "select count(*) from public.group_members m join public.groups g on g.id = m.group_id
                 where m.user_id = '$me' and g.closed_at is null")
$PSQL -c "delete from public.group_members where user_id in ('$me', '$host');
          delete from public.groups where host_id in ('$me', '$host');
          delete from public.users where user_id in ('$me', '$host');
          delete from auth.users where id in ('$me', '$host');"

case "$second" in
    *GROUP_ALREADY_JOINED*) ;;
    *) echo "FAIL: the overlapping join was not refused: $second"; exit 1 ;;
esac
[ "$open" = "1" ] || { echo "FAIL: the account is in $open open groups"; exit 1; }
echo "PASS: overlapping create and join of one account end in one group"

# A position send that overlaps the member finishing the trip (PR #124 review): the send must wait
# for the finish, then be refused, so the member doesn't reappear on the others' maps.
host=$($PSQL -c "select gen_random_uuid()")
walker=$($PSQL -c "select gen_random_uuid()")
$PSQL -c "insert into auth.users(id) values ('$host'), ('$walker');
          insert into public.users(user_id, username) values ('$host', 'Host'), ('$walker', 'Walker');"
as() { printf "set role authenticated; select set_config('request.jwt.claim.sub', '%s', false);" "$1"; }
group=$($PSQL -c "$(as $host) select id from public.create_group();" | tail -1)
code=$($PSQL -c "select join_code from public.groups where id = '$group'")
$PSQL -c "$(as $walker) select public.join_group('$code');" > /dev/null
trip=$($PSQL -c "$(as $host) select id from public.share_group_trip('$group', jsonb_build_object(
    'title', 'Race walk', 'description', 'Overlap test', 'origin', '{}'::jsonb, 'destination', '{}'::jsonb,
    'legs', '[{}]'::jsonb, 'planned_minutes', 20, 'transports', '[{}]'::jsonb, 'routes', '[]'::jsonb,
    'attraction_intensity', 50));" | tail -1)
$PSQL -c "$(as $walker) select public.start_group_trip('$trip');
          select public.share_location('$group', 45.50, -73.56, 5, false);" > /dev/null

# Session 1: the walker finishes and holds the transaction open for 3 s.
$PSQL -c "begin; set local role authenticated;
          select set_config('request.jwt.claim.sub', '$walker', true);
          select public.finish_group_trip('$trip'); select pg_sleep(3); commit;" > /dev/null &
first=$!
sleep 1
# Session 2: a send from the walker's app that was already on its way.
late=$($PSQL -c "$(as $walker) select public.share_location('$group', 45.51, -73.57, 5, false);" 2>&1 || true)
wait $first
left=$($PSQL -c "select count(*) from public.group_member_locations where user_id = '$walker'")
$PSQL -c "update public.groups set current_group_trip_id = null where host_id = '$host';
          delete from public.group_trips where created_by = '$host';
          delete from public.groups where host_id = '$host';
          delete from public.users where user_id in ('$host', '$walker');
          delete from auth.users where id in ('$host', '$walker');"
case "$late" in
    *GROUP_NOT_SHARING*) ;;
    *) echo "FAIL: a send overlapping finish was accepted: $late"; exit 1 ;;
esac
[ "$left" = "0" ] || { echo "FAIL: the finished member's position came back"; exit 1; }
echo "PASS: a send overlapping finish waits and is refused"
