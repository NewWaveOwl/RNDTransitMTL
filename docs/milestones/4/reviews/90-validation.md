# Validation report: Issue #90 (ML4-02.S3 Display labeled group members on the map)

Branch: `feature/90-group-map-markers` @ `88c83a9` | Base: `feature/89-group-trip-details` @ `9a16196`

```
Build:          ✅ :androidApp:assembleDebug :desktopApp:classes :webApp:compileKotlinJs :webApp:compileKotlinWasmJs
Lint:           ✅ :androidApp:lintDebug
Baseline tests: jvmTest 405/405 · testAndroidHostTest 317/317
Final tests:    jvmTest 424/424 · testAndroidHostTest 330/330
SQL test:       ✅ shim + all 9 migrations + supabase/tests/groups.sql in postgres:17 (§11–12 new)
Break/restore:  ✅ read policy → "An outsider can read group locations"; participant check → "A member who never started the trip shared a location"
Live Realtime:  ⚠️ NOT RUN (migration not applied yet; needs the desk check in docs/milestones/4/testing/90-two-member-test.md)
Android map:    ⚠️ the MapLibre overlay pin has no automated test; only the sample map is rendered in tests
```

## Acceptance criteria coverage
| Criterion | Test(s) | Result |
|---|---|---|
| S1: fresh locations → distinct labeled markers move | `groups.sql` §11 (share, overwrite, member read); `GroupLocationsViewModelTest.onTheGroupTripPositionsAreSharedThrottledAndFlagged`, `othersPositionsAreFollowedAndAReconnectIsShown`; `MemberLocationTest.markersLeaveOutYouAndDepartedMembersAndAreLabeledByName`; `GroupMapMarkersUiTest` (live-map data, sample-map labels); `SupabaseGroupRepositoryTest.liveLocationsAreReadOnEverySignalAndReportReconnects` | Unit/SQL/UI ✅ · live ⚠️ desk check |
| S2: disconnect/stop → stale/unavailable, never live | `MemberLocationTest.aPositionTurnsStaleAfterSixtySecondsAndSaysWhenItWasSeen`; `GroupLocationsViewModelTest.stopSharingDeletesAndStopsSendingUntilSharedAgain`, `finishingTheTripOrTheGroupEndingStopsEverything`, `aFailedShareSaysSoAndTheNextReadingRetries`; `groups.sql` §11 stop/finish/leave, §12 host leave; UI "last seen", "live" only in fresh pins' descriptions; feed skips GPS fixes older than 30 s | Unit/SQL/UI ✅ · live ⚠️ |
| Visible only to current members; departed removed | `groups.sql` §11 outsider + leaver; break/restore of the read policy; `groupMapMarkers` drops non-members | ✅ |
| Server location exchange | `share_location` / `stop_sharing_location` + Realtime on `group_member_locations` | ✅ by SQL; Realtime ⚠️ |

## Tests added (19 JVM / 13 Android host, plus SQL §11–12)
- `MemberLocationTest` (4), `RoutePositionTest` (3), `GroupLocationsViewModelTest` (6)
- `SupabaseGroupRepositoryTest` (+3: share/stop body, live read, failed read; + `GROUP_NOT_SHARING` mapping)
- `GroupMapMarkersUiTest` (3, screenshot `shared/build/group-previews/active-trip-group-markers.png`)

## Do the tests test something?
The SQL security rules were broken one at a time and the matching assertion failed. The marker UI was checked by
eye: a debug render put pins exactly on the start and end flags of the sample map (a first screenshot showed no
pins only because the fixture route lay under the bottom sheet; the fixture now sits higher).

## Open concerns
- Realtime and the Android overlay need the desk check before the PR.
- See the code review for two medium findings (a stop/send race, and DELETE events under Realtime filters).

Overall: **PASS for the Gradle and SQL gates; the live gate (desk check) is still open.**

## Re-validation after Gate 3 (fixes 1–3, background tracking)
Commits `50a0ac8`, `ce73dc5`, `5364a97`. Full run: jvmTest 427/427 · testAndroidHostTest 333/333 ·
assembleDebug, desktop, both web targets and lintDebug pass (no lint issue in the new service or manifest entries).
Added: `GroupLocationsViewModelTest` +2 (send landing after Stop, which failed before the fix; when background
tracking runs), `PeriodicRefreshTest` (2). The foreground service itself has no automated test: steps 13–14 of
the testing guide check it on a phone.
