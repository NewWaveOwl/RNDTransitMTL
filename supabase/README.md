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
