# Plan: Display labeled group members on the map (Issue #90, ML4-02.S3)

> Workflow: R-PIV pipeline from the McGill Portal project (`McGillPortal_Project/.claude/skills/`), adapted to
> GitHub, Gradle and Supabase, run inline (no subagents), as for #88 and #89. **Stacked on
> `feature/89-group-trip-details`**, which assumes #88 as it landed on 2026-11-29 (`LocalTogetherViewModel`,
> `GroupSync.TripDone`, `finish_group_trip`, `LocalGroupRepository`).

## User Story
As a group member, I want to see labeled map markers for other members, so that we can find each other even when
separated.

## Problem Statement
Group members on the same trip can't see each other. Each app knows only its own position (Android GPS, or the
simulated position along the route), and nothing carries it to the rest of the group.

## Solution Statement
While a member is on the group trip, their app sends its position to Supabase. The server keeps **only each
member's latest position** in `group_member_locations`, readable only by current members, and Realtime tells the
other members' apps when it changes. Each app shows one labeled marker per other member on the active trip map,
greyed with "last seen …" once a position is older than 60 s. A member's position is deleted when they finish,
stop sharing, leave, or the group ends. With trip simulation on, the app shares its simulated position (labeled
"simulated"), so one person can test the feature with the desktop app as a second member.

## Metadata
**Type:** Feature | **Complexity:** High | **Systems affected:** Supabase (migration, SQL test), data, model,
ViewModels, App, active trip UI, Android map, sample map | **New dependencies:** none (realtime-kt is in since #88)
| **Schema change:** yes, one migration

## Decisions (Gate 1, 2026-11-29)
| # | Decision |
|---|----------|
| 90.Q1 | A `group_member_locations` table with one row per member (their latest position), members-only row security, Realtime changes. Rows are deleted on finish, stop, leave and group end. |
| 90.Q2 | Sharing starts automatically with the group trip. The active trip shows "Sharing your location with the group" with **Stop sharing** (and **Share again**). |
| 90.Q3 | Shared only while the user is on the group trip (their copy is active). |
| 90.Q4 | Send when ≥ 5 s passed or the user moved ≥ 10 m since the last send (at most once per second). A marker is stale after 60 s without an update: grey, "last seen N min ago". |
| 90.Q5 | Markers on the active trip map, labeled with the member's name: the Android live map and the sample map (desktop, web). |
| SIM.Q1 | Trip simulation still exists (triple-tap the header logo → "Trip simulation"); no restore item. |
| SIM.Q2 | With simulation on, the app shares its simulated position along the route, flagged `simulated`, so one member moves (desktop or emulator, simulated) while the other stays put (a phone). The final check outdoors stays manual. |

---

## Context References (read before implementing)
- #88 code: `supabase/migrations/20261127200000_create_groups.sql` (helpers `private.is_group_member`,
  `private.is_group_trip_participant`, the function + revoke/grant pattern, the Realtime publication block),
  `20261129180000_end_group_when_trip_done.sql` (`finish_group_trip`, `leave_group`,
  `private.close_group_if_trip_done`), `supabase/tests/groups.sql`.
- `data/group/GroupRepository.kt`, `SupabaseGroupRepository.kt` (`guarded`, `failureFor`, `observeGroup`),
  `GroupChangeSource.kt` (`RealtimeGroupChangeSource`).
- `ViewModels/together/TogetherViewModel.kt` + `LocalTogetherViewModel.kt`; `App.kt` (the per-account
  `groupStateOwner` ViewModel store and the `snapshotFlow` over trips).
- `data/location/PlannerLocation.kt` (`fix`, `trackingUpdates`), `LocationSource.kt` (`LocationUpdate.Fix`).
- `simulation/ActiveTripSimulation.kt`, `state/trip/TripsStore.kt` (`progressFor`), `state/debug/DebugModeState.kt`.
- `View/current_trip/CurrentTripScreen.kt`, `ActiveMapContent.kt` (`ActiveMapLocationWarning` ~l.275),
  `ActiveMapSurface.kt` (builds `TransitMapData`).
- `ui/global_ui_ellements/map/TransitMap.kt` (`TransitMapData`), `MockTripMap.kt`, `OrangePersonMarker.kt`;
  Android: `androidMain/.../map/AndroidTransitMap.kt`, `AndroidTransitMapMarkers.kt` (`MapOverlayScope`,
  `placedAt`, `positionAlongRoute` at l.205).
- Test patterns: `commonTest/.../TogetherViewModelTest.kt`, `jvmTest/.../data/group/SupabaseGroupRepositoryTest.kt`
  (`FakeServer`), `jvmTest/.../DebugModeInteractionTest.kt` (captures `TransitMapData` through `LocalTransitMap`).

### Assumptions to verify at the start of execution
- `feature/89-group-trip-details` is the base and its suite is green (405 JVM / 317 Android host).
- Supabase Realtime `postgres_changes` applies the table's row security to each subscriber (INSERT/UPDATE), and
  DELETE events carry only the primary key. The client rereads on every signal, as `observeGroup` does, so it
  never relies on event payloads.
- Desktop has no location provider (`LocalPlannerLocation` is only provided on Android), so desktop shares only
  with simulation on. That's the intended second-member setup.

### New files
- `supabase/migrations/20261129190000_group_member_locations.sql`
- `model/group/MemberLocation.kt` (`MemberLocation`, `GroupMapMarker`, `groupMapMarkers()`, `shouldSendLocation()`)
- `data/group/LocationChangeSource.kt` (or a table parameter on the existing change source, see Task 3)
- `ViewModels/together/GroupLocationsViewModel.kt` + `LocalGroupLocations` composition local
- `ui/global_ui_ellements/map/RoutePosition.kt` (common home for `positionAlongRoute`)
- `ui/global_ui_ellements/map/GroupMemberMarker.kt` (sample-map marker) and an Android marker in
  `AndroidTransitMapMarkers.kt`

### Gotchas
- **Privacy:** never store a history of positions. One row per member, overwritten, deleted as soon as they stop.
  Departed members lose read access (row security) and their row is deleted.
- **Writes only through functions**, like #88: `share_location` checks that the caller is a participant of the
  open group's current trip who hasn't finished. No direct insert/update/delete grants.
- **No sending from composition.** Positions reach the ViewModel through an `App` effect; the ViewModel throttles.
- **Staleness needs a clock tick**: the marker list is recomputed every 5 s even when no event arrives.
- **Clock skew:** staleness compares the server's `updated_at` with the device clock. 60 s tolerates ordinary skew;
  note it in the code.
- **Own marker:** never draw the user's own row as a group marker (they already have the orange person marker).
- Realtime channel names must be unique per subscription (review finding #5 from #88): `group-locations-<id>`.
- Compose files: `// Layout settings` at the top; colours from `docs/colours.md`; KDoc with `@param`.

---

## Step-by-Step Tasks

### Task 1: CREATE the migration `20261129190000_group_member_locations.sql`
- **Table** `group_member_locations(group_id → groups on delete cascade, user_id → auth.users, latitude double
  precision check −90..90, longitude double precision check −180..180, accuracy_meters real check ≥ 0 (nullable),
  simulated boolean not null default false, updated_at timestamptz not null default now(), primary key (group_id,
  user_id))`.
- **Row security:** select to authenticated using `private.is_group_member(group_id)`; revoke everything else from
  public/anon/authenticated; grant select only.
- **Functions** (security definer, `search_path = ''`, revoke from public/anon, grant to authenticated):
  - `share_location(p_group_id uuid, p_latitude double precision, p_longitude double precision, p_accuracy real,
    p_simulated boolean) returns void`: the group must be open with a current trip; the caller must be a member
    and a participant of that trip with `finished_at is null` → upsert their row with `updated_at = now()`.
    Errors: `GROUP_NOT_MEMBER`, `GROUP_NOT_SHARING` (not on the current trip, or finished).
  - `stop_sharing_location(p_group_id uuid) returns void`: delete the caller's row (no error if none).
- **Cleanup:** `create or replace` `finish_group_trip` (also delete the caller's row), `leave_group` (delete the
  caller's row; when the host leaves, delete every row of the group) and `private.close_group_if_trip_done`
  (delete every row of the group when it closes).
- **Realtime:** add the table to `supabase_realtime` inside the existing "publication exists" guard.
- **Tests (`supabase/tests/groups.sql` §11):** a participant shares and another member reads it; an outsider reads
  nothing; a member who didn't start the trip and a participant who finished both get `GROUP_NOT_SHARING`; direct
  insert/update/delete are denied; stop deletes the row; a member who leaves loses their row and can't read
  others'; `trip_done` and host-leave closes delete every row. **Break-and-restore** (security rules): the select
  policy, and the participant/finished check in `share_location`.
- **Apply** to Supabase only at Gate 3, with the user's OK (dry run first).

### Task 2: CREATE `model/group/MemberLocation.kt`
- `MemberLocation(userId, point: GeoPoint, accuracyMeters: Double?, simulated: Boolean, updatedAtMillis: Long)`.
- `GroupMapMarker(userId, label, point, stale: Boolean, simulated: Boolean, lastSeen: String?)`.
- `groupMapMarkers(locations, group, currentUser, nowMillis)`: drops the current user and anyone not in
  `group.members`, labels with the member's display name (+ " · simulated"), `stale` when older than 60 s with
  `lastSeen` "last seen N min ago" (or "N s ago" under a minute), ordered by name.
- `shouldSendLocation(last: SentLocation?, point, nowMillis)`: no previous send, or ≥ 1 s since it and (≥ 5 s or
  ≥ 10 m).
- **Tests:** commonTest `MemberLocationTest`: self and departed members excluded; fresh vs stale at the 60 s
  boundary; label and "last seen"; throttle at 1 s / 5 s / 10 m boundaries.

### Task 3: ADD location sharing to `GroupRepository` + Supabase
- `shareLocation(groupId, point, accuracyMeters, simulated)`, `stopSharingLocation(groupId)`,
  `observeLocations(groupId): Flow<LocationSync>` (`Live(List<MemberLocation>)`, `Reconnecting`), rereading
  `group_member_locations` on every Realtime signal (like `observeGroup`). Map `GROUP_NOT_SHARING` to a new
  `GroupFailure.NotSharing`.
- Realtime: generalize `RealtimeGroupChangeSource` to take the table(s) and a channel prefix, or add
  `RealtimeLocationChangeSource` for `group_member_locations` filtered by `group_id`, channel
  `group-locations-<id>`.
- **Tests:** `SupabaseGroupRepositoryTest`: share sends the five parameters; stop sends the group; observe reads and
  parses rows (timestamps to millis), reports `Reconnecting` on a failed read; `GROUP_NOT_SHARING` maps.

### Task 4: MOVE `positionAlongRoute` to common code
- Move the pure function (and the segment/distance helpers it needs) from `AndroidTransitMapMarkers.kt` to
  `ui/global_ui_ellements/map/RoutePosition.kt` in commonMain; Android keeps using it. Add
  `Trip.simulatedPosition(progress): GeoPoint?`.
- **Tests:** commonTest `RoutePositionTest`: start, end, midpoint, empty route.

### Task 5: CREATE `GroupLocationsViewModel` (account-scoped, next to `TogetherViewModel`)
- Created in `App.kt` in the same `groupStateOwner` store, provided as `LocalGroupLocations`.
- Inputs (called from `App` effects, never from composition): `onGroupChanged(group)` (from
  `TogetherViewModel.state`), `onTripsChanged()` (reads `TripsStore`), `onPosition(point, accuracy, simulated,
  nowMillis)`.
- Shares only while the active trip's `groupTripId` is the group's current trip (90.Q3) and the user hasn't stopped;
  throttled with `shouldSendLocation`. Stops (and calls `stopSharingLocation`) when the trip ends, the user stops,
  or the group ends. **Stop sharing** / **Share again** for 90.Q2.
- Follows `observeLocations` while the user is on the group trip; state:
  `GroupLocationsUiState(sharing: SharingStatus {Off, Sharing, Stopped, Unavailable}, locations: List<MemberLocation>, reconnecting)`.
- **App feed:** on Android, collect `LocalPlannerLocation.current?.fix` (real, `simulated = false`); with simulation
  on, a 1 s ticker sends `activeTrip.simulatedPosition(tripsStore.progressFor(id))` with `simulated = true` instead.
- **Tests:** commonTest `GroupLocationsViewModelTest` with a fake repository: no sharing before the group trip
  starts or for a solo trip; shares on the group trip with throttling; Stop deletes and stops sending, Share again
  resumes; trip completion / group end stop and delete; simulated flag passed through; follows and exposes others'
  locations; a failed share shows `Unavailable` without crashing.

### Task 6: SHOW markers and the sharing line on the active trip
- `TransitMapData.groupMarkers: List<GroupMapMarker> = emptyList()`.
- Android (`AndroidTransitMapMarkers.kt`): a `GroupMemberMarker` overlay (a dot in a distinct colour from the orange
  user marker, with a name chip); grey and "last seen …" when stale. `AndroidTransitMap` draws every marker.
- Sample map (`MockTripMap`): the same markers at `toSampleMapPoint()` positions, so desktop/web show them.
- `ActiveMapSurface` / `ActiveMapContent` / `CurrentTripContent` / `CurrentTripScreen`: pass the markers (recomputed
  with a 5 s clock tick) and add the sharing line under the location warning: "Sharing your location with the
  group" + **Stop sharing**, "Location sharing is off" + **Share again**, or "Can't share your location right now".
  Solo trips show neither.
- **Tests:** jvmTest `GroupMapMarkersUiTest`: the active trip passes the group's markers into `TransitMapData`
  (captured through `LocalTransitMap`), a solo trip passes none, the sharing line toggles Stop/Share again, a stale
  marker is labeled "last seen …" on the sample map. Screenshots to `shared/build/group-previews/`.

### Task 7: Docs, testing guide, AI log
- `supabase/README.md`: the new table, functions and cleanup rules.
- `docs/milestones/4/testing/90-two-member-test.md`: the two-member procedure below.
- ML4 AI log entry after #90 (the user asked for the log after #89/#90; one entry covering the 2026-11-29 session).

---

## Testing Strategy
| Acceptance criterion | Test | Level |
|---|---|---|
| S1: fresh locations → distinct labeled markers move | `groups.sql` §11 (share/read); `GroupLocationsViewModelTest` (follow); `MemberLocationTest` (labels); `GroupMapMarkersUiTest`; two-member run | SQL, unit, UI, manual |
| S2: disconnect/stop → stale/unavailable, never live | `MemberLocationTest` 60 s boundary; stop/leave/finish cleanup in `groups.sql` and the ViewModel tests; UI "last seen" | SQL, unit, UI, manual |
| Visibility restricted to current members; departed removed | `groups.sql` §11 outsider/leaver + break-and-restore; `groupMapMarkers` drops non-members | SQL, unit |

### Two-member procedure (SIM.Q2, then outdoors)
1. **Desk check:** phone (user A) and desktop app (user B) on the same group. A shares a trip; both start it. On
   B, triple-tap the logo → Trip simulation. Expected: A's map shows a "B · simulated" marker moving along the
   route; B's sample map shows A's marker where A is standing. Stop sharing on B → B's marker disappears on A.
   Kill B's app → after 60 s B's marker turns grey "last seen 1 min ago".
2. **Outdoors (manual, the user):** two phones (or a phone + a friend's), real GPS, walk apart; markers follow.

## Validation Commands
1. SQL: shim + all migrations + `supabase/tests/groups.sql` in a `postgres:17` container (as for #88).
2. `./gradlew :shared:jvmTest :shared:testAndroidHostTest`: all pass (baseline 405 / 317).
3. `./gradlew :androidApp:assembleDebug :desktopApp:classes :webApp:compileKotlinJs :webApp:compileKotlinWasmJs :androidApp:lintDebug`
4. Gate 3: push the migration to Supabase (dry run first), then the desk check above.

## Acceptance Criteria
- [ ] Given members sharing fresh locations, when their positions update, then distinct labeled markers move on the map.
- [ ] Given a member disconnects or stops sharing, when a location becomes stale, then the marker shows stale/unavailable status without pretending it is live.

## Scope change (Gate 3, 2026-11-29)
Review finding 4 ("no sharing in the background") became part of #90 at the user's request: "make it so that it
continues tracking in the background, as people won't always be walking with their phones on." Android runs a
location foreground service (`GroupTripLocationService`, ongoing notification) while a real position is shared on
the group trip, and the location session keeps collecting after the app stops. Started while the app is open, so
no background-location permission is needed. Desktop and web are unchanged.

## Timing change (desk check, 2026-11-29)
On two emulators the Realtime websocket dropped every 15–30 s ("Heartbeat timeout", "Connection reset" in logcat),
so updates arrived only at the fallback rereads. At the user's request ("we should also poll the server more
often"), positions are now sent every 2 s (was 5 s, 90.Q4) and reread every 2 s, and the group every 5 s; Realtime
still makes updates faster when its connection holds. Group trip simulations play over 3 minutes instead of 10 s,
so the simulated member's position can be watched.

## Out of Scope
- Location history, trails or replay; sharing outside an active group trip; markers on the planner or History.
- Restarting sharing after Android kills the app or the user swipes it away (the trip state lives in the app).
- iOS (no live map target in this project).

## Open questions
- None from Gate 1.

## Confidence: 6/10 for one pass
The data path reuses #88's patterns and is well tested. The risks are the Android marker overlay (new map code) and
Realtime row security on a new table, which only the desk check proves; and the sprint ends 2026-11-30.
