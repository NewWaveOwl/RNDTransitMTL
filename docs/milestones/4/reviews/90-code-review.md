# Code review: #90 Display labeled group members on the map
Base: feature/89-group-trip-details @ 9a16196 | Head: feature/90-group-map-markers @ 88c83a9

**Stats:** 8 commits (plan, 7 tasks); Kotlin, SQL and docs; 31 files, +1998 / −55. New: migration
`20261129190000_group_member_locations.sql`, `MemberLocation.kt`, `GroupLocationsViewModel.kt`,
`GroupLocationFeed.kt`, `RoutePosition.kt`, `GroupMemberPin.kt`, `GroupSharingNotice.kt`, 4 test classes, testing guide.
Modified: group repository + change source, DTOs, `App.kt`, `TransitMapData`, Android map + markers, `MockTripMap`,
`ActiveMapSurface/Content`, `CurrentTripContent/Screen`, `groups.sql`, `supabase/README.md`.

Checked against the plan (all 7 tasks done; Task 7's AI log deferred to after #90, as the user asked) and
`docs/HowToWriteCode_InTheProject.md` (MVVM, KDoc with `@param`, layout settings at the top, ID classes).
Deviations from the plan: `GroupLocationFeed` takes the debug state as a parameter (App provides
`LocalDebugModeState` only further down); GPS fixes older than 30 s aren't sent (so an outage shows as stale, per S2).

## Findings

### 1. Stop sharing can be undone by a send already in flight
- severity: medium
- file: `shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/ViewModels/together/GroupLocationsViewModel.kt:97` (`onPosition`) and `:121` (`stopSharing`)
- detail: if a `share_location` request is still on its way when the user taps Stop sharing, and it reaches the
  server after `stop_sharing_location`, the position row is written again. Nothing more is sent, so the others see a
  pin that turns stale after 60 s instead of disappearing at once.
- suggestion: when a send finishes and the user stopped meanwhile, call `stopSharingLocation` again. Add a
  ViewModel test with a share that completes after Stop.
- outcome: **fixed** in `50a0ac8` (the new test failed before the fix)

### 2. A filtered Realtime subscription may not receive DELETE events
- severity: medium (unverified)
- file: `shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/data/group/GroupChangeSource.kt:65`
- detail: Supabase documents that postgres_changes DELETE events can't be filtered. The locations channel filters
  on `group_id`, so a member who stops, finishes or leaves may not trigger a reread. While the user is sharing,
  their own updates every 5 s trigger rereads, so the pin goes within ~5 s; in a quiet group it stays until it turns
  stale. The desk check's step 9 would show it.
- suggestion: also reread the locations every 15 s on that channel (a fallback, not a replacement for Realtime).
- outcome: **fixed** in `ce73dc5` (`withPeriodicRefresh`, 15 s; `PeriodicRefreshTest`)

### 3. The same DELETE limitation applies to #88's member list (pre-existing)
- severity: low (pre-existing)
- file: `GroupChangeSource.kt` (group_members subscription, from #88)
- detail: a member leaving deletes their `group_members` row; others may not see it until the next group change.
- suggestion: the same periodic reread for the group channel, or defer to a follow-up.
- outcome: **fixed** in `ce73dc5` (30 s for the member list)

### 4. No sharing while the app is in the background
- severity: low (documented out of scope)
- detail: positions are read and sent only while the app runs; a phone in a pocket with the screen off may stop
  sending, and its pin goes stale. Background sharing needs an Android foreground service.
- suggestion: keep it out of scope; note it in the PR and the testing guide (done).
- outcome: **scope change** at Gate 3, implemented in `5364a97` (location foreground service). The user: "make it
  so that it continues tracking in the background, as people won't always be walking with their phones on." 

### 5. Staleness compares server time with the device clock
- severity: low
- file: `shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/model/group/MemberLocation.kt` (`groupMapMarkers`)
- detail: a device clock more than ~60 s off would show live pins as stale (or the reverse). Ordinary skew is a few
  seconds; documented in the KDoc.
- suggestion: accept.
- outcome: **accepted** by the user

## Summary
**Needs revision:** 0 critical, 0 high, 2 medium (one race, one unverified Realtime limitation), 3 low.

**After Gate 3:** findings 1–3 fixed, 4 implemented as a scope change, 5 accepted. Nothing open.
