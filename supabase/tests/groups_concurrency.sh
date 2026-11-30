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
