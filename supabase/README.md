# Trip persistence schema

Apply **all** files in `migrations/` in timestamp order to the Supabase project
used by this Android app before deploying a new client. The routing server's OTP
graph and Windows launcher are separate from the Supabase trips database.

The generation-metadata migration adds `routed_duration_seconds`,
`waiting_time_seconds`, `walking_preference`, `orientation_buffer_seconds` and
`requested_transport_ids`. These must exist even when their DTO values are null:
the repository serializes default values on every save. Existing trips retain
null metadata and a zero orientation reserve. The migration extends only the
existing editable-column grants; owner/id protection and row policies remain.

The guest import migration adds `import_guest_trips` for the sign-up flow. It
commits guest history and reviews with a receipt so a retry can safely
acknowledge a previously committed import. Apply the migration before releasing
a client that calls it.

With Supabase CLI installed, check `supabase db push --help`, verify the linked
project is **RNDTransitMTL**, then apply pending migrations using the CLI's linked
project mode. Do not apply them to another application's database. Alternatively,
run each pending SQL migration in the target project's SQL editor and coordinate
migration history before subsequent CLI deployment.

## Verification

On a disposable/local Supabase database with all migrations applied, run
`tests/trip_generation_metadata.sql` as the database administrator. It creates
temporary fixtures inside a transaction, exercises authenticated owner writes,
legacy defaults, metadata round-trip, constraints, column privileges and owner
isolation, then rolls everything back. Run with stop-on-error enabled when using
psql. This test is not a substitute for a PostgREST integration check.

Run `tests/import_guest_trips.sql` against the same disposable database to
verify atomic rollback, retry receipts, return-journey links, and account
isolation for guest imports.

On the configured app project, complete and save a trip while signed in, reopen
it from History, and check its timing and requested transport choices. Repeat
with a cancelled trip that the user chooses to keep. Verify another account
cannot see either trip. A successful generation request only verifies routing,
not cloud persistence.

## Live groups (#88)

`20261127200000_create_groups.sql` adds `groups`, `group_members`, `group_trips`
(the shared route) and `group_trip_participants`, plus `trips.group_trip_id`. A
member's History row for a group trip stores no route of its own; it points to
the group trip. App users can only read the group tables, and only for groups
they belong to or group trips they started. Every write goes through
`create_group`, `join_group`, `leave_group`, `share_group_trip` and
`start_group_trip`. They raise fixed messages (`GROUP_CODE_INVALID`,
`GROUP_ALREADY_JOINED`, `GROUP_NOT_HOST`, `GROUP_NOT_MEMBER`, `GROUP_TRIP_INVALID`,
`GROUP_CODE_GENERATION_FAILED`, `GROUP_NOT_SIGNED_IN`), which the app maps to
messages. The migration adds `groups` and `group_members` to the
`supabase_realtime` publication when it exists.

Run `tests/groups.sql` and `tests/group_locations.sql` independently after the migrations.
The first covers create/join,
idempotent rejoin, wrong and expired codes, direct writes being denied, the
host-only share, participants saving History, outsiders seeing nothing, and the
host leaving. Without the Supabase CLI, a plain Postgres container works: run
`tests/support/plain_postgres_auth_shim.sql` first, then every migration in
order, then both tests.

## Live group locations (#90)

`20261129190000_group_member_locations.sql` adds `group_member_locations`: one row
per member holding only their latest position (no history). Current members can
read it; nobody writes it directly. `share_location` overwrites the caller's row and
only works for a member who started the open group's current trip and hasn't
finished it (`GROUP_NOT_MEMBER`, `GROUP_NOT_SHARING`); `stop_sharing_location`
deletes it. A position is also deleted when its member finishes the trip or leaves,
and every position of a group is deleted when the group ends. The table is added
to the `supabase_realtime` publication. `tests/group_locations.sql` §11–12 cover it.
## Profile achievements

The database records the first completed event for each owner and trip ID, including
completed trips that predate the migration. Earned badges persist after history
deletion. Total distance uses the stored route legs. Milestones are the first trip,
10 completed trips, 1 cumulative km on walking legs, 100 cumulative km by any
mode, and a completion between 22:00 inclusive and 06:00 exclusive in Montréal.
With group trips (#88), a completed History row linked to a shared route earns
First group trip only for a recorded participant. The shared route supplies the
distance. Solo installations can apply this migration independently.

The client calls `profile_achievements()` with no arguments. It returns
the signed-in caller’s earned flag and aggregate counts for each badge. Guests
receive aggregate counts and see their device-local awards. The denominator
includes every registered, non-deleted account, including travellers with zero
completed trips. A zero denominator produces a null percentage. Run
`tests/profile_achievements.sql` on an empty disposable database after all migrations.

### Group follow-ups (PR #122 review)

`20261130010000_group_rows_keep_the_route.sql`: a member's History row for a group trip gets a copy of
the shared route when it's saved (a trigger), and older rows are backfilled, so released clients that
need a route on every row keep reading History. New clients still send no route and read the shared
one. `20261130010100_serialize_group_membership.sql`: `create_group` and `join_group` take a lock per
account, so two sessions of one account can't end up in two groups. `tests/groups_concurrency.sh`
checks that with two overlapping sessions (set `PSQL` to the psql command for a disposable database).

### Location follow-ups (PR #124 review)

`20261130020000_lock_and_expire_locations.sql`: `share_location` takes the group row lock
(`FOR SHARE`) before validating, so a send overlapping `finish_group_trip` or `leave_group` waits
for it and is then refused instead of bringing the position back. Positions not updated for 15
minutes are hidden from members and deleted on the next share. `tests/group_locations.sql` §11b covers the
expiry; `tests/groups_concurrency.sh` also overlaps a send with a finish.
