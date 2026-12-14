# AI Decision Log - ML4

## Overview and coverage

This log records AI use for ML4 in RNDTransitMTL. The requester explicitly
assigned the work in M4-A1 to ML4. That entry covers issue #93, its
completion-status clarification, and its documentation request. M4-A2 covers
the GO/settings-sheet handle and confirmed map origin in #94. M4-A3 covers the
Figma arrival, return, and round-trip flow in #92/#107 and the subsequent chat
clarification. Placement of M4-A2/M4-A3 in ML4 is inferred from the existing
milestone records and related trip features; the latest logging request did
not name a milestone again. M4-A4 covers issue #97 (`ML4-09`), including the
codebase maintainability review, composable splitting, long-function extraction,
documentation refresh, PR #113 creation/header update, and this AI log update.
M4-A5 covers the ML4-02 live group feature: triage, priming and planning of
#88 and #89, and the implementation of #88, run through the R-PIV pipeline of
the requester's McGill Portal project (referenced, not copied into this repo).

The source for M4-A1–M4-A3 is the visible Codex conversation logged on
2026-11-22 (America/Toronto), together with locally verified Git evidence. The
source for M4-A4 is the local Antigravity conversation
`0e723272-e84d-42bb-b32d-e91731ad011e` logged on 2026-11-25 (America/Toronto),
together with locally verified Git, Gradle, and GitHub CLI evidence. Public
conversation URLs have not been supplied: [Conversation link needed]. No
conversation was published to obtain a link. Full available human task prompts
are preserved below. Tool and build results from the implementation are
historical evidence for documentation updates; application tests were not rerun
while writing the logs. For M4-A2/M4-A3, earlier implementation details also
come from the conversation's retained continuation record; exact available user
prompts are copied below. That record is distinguished from freshly inspected
Git and saved build logs. M4-A1's original evidence and attribution remain
unchanged.

## Contributor and milestone coverage

| Contributor | Requirement / milestone | AI use | Entry IDs |
| --- | --- | --- | --- |
| Requester; individual prompt authorship not independently confirmed | ML4-04.S2, issue #93, parent #45 | Issue review, explicitly authorized implementation, regression tests, commit, status clarification, and logging | M4-A1 |
| Requester; individual prompt authorship not independently confirmed | Issue #94; ML4 placement inferred above | Implement confirmed map origin, refine GO into the settings-sheet drag handle, preserve unrelated changes, test, and commit | M4-A2 |
| Requester; individual prompt authorship not independently confirmed | Issues #92/#107; ML4 placement inferred above | Implement supplied Figma flow, commit each feature, inspect the resulting UI flow, and document this chat | M4-A3 |
| Requester; Git user **Nunes, Caio Pinheiro** (`@CaioNunes56`, issue owner) | ML4-02 parent #49: issues #88 (implemented) and #89 (planned) | Pipeline discovery, triage, priming questions, plan writing, schema design discussion, implementation of #88 with tests, and logging | M4-A5 |
| Requester; individual prompt authorship not independently confirmed | ML4-09, issue #97, PR #113 | Full-codebase maintainability review, composable splitting, function extraction, guideline enforcement, doc cleanup, PR creation/update, and AI logging | M4-A4 |

The implementation commits identify **Artem Sova** as their Git author. The
supplied issue text identifies **@NewWaveOwl** as its owner. These are source
attributions, not independent confirmation of the author of every prompt.

## Linked AI sessions

| Entry | Date | Tool / conversation link | Purpose | Requirement / milestone |
| --- | --- | --- | --- | --- |
| M4-A1 | 2026-11-22 | Codex; [Conversation link needed] | Review issue #93, preserve failed trip/review input across restarts, test retries, commit, and clarify remaining sign-off | ML4-04.S2 / #93 |
| M4-A2 | 2026-11-22 | Codex; [Conversation link needed] | GO/settings-sheet drag behavior and map-tap origin confirmation, including the user's correction | #94 |
| M4-A3 | 2026-11-22 | Codex; [Conversation link needed] | Figma arrival statistics/celebration, optional return, round-trip planning, UI-flow clarification, and this log update | #92 / #107 |
| M4-A5 | 2026-11-27 | Claude Code (Claude Opus 5.5); [Conversation link needed] | Find and follow the McGill Portal R-PIV pipeline; triage/prime #89 and #88; plan both; implement #88 (Supabase groups, Realtime, Together tab) | ML4-02.S1 / #88, ML4-02.S2 / #89 |
| M4-A4 | 2026-11-25 | Google Antigravity (`0e723272-e84d-42bb-b32d-e91731ad011e`, local app-only ID); [Conversation link needed] | Codebase maintainability review, composable splitting, function extraction, doc refresh, PR #113 `[AI-Cleanup]` / `Closes #97`, and this log update | ML4-09 / #97 |
| M4-A6 | 2026-11-29 | Claude Code (Claude Opus 5.5); [Conversation link needed] | Fix #88 on the live Supabase project (CLI, migrations), host-only starts, group ends when all finish; implement #89; plan and implement #90 (live markers, background tracking); two-emulator desk check | ML4-02.S1–S3 / #88, #89, #90 |

## M4-A1 - Completed and cancelled trip persistence with review recovery

**Contributor:** Requester; Git commit author Artem Sova, as qualified above.

**Date:** 2026-11-22 (America/Toronto). The implementation commit records
2026-11-22T18:39:23-05:00; this is a commit timestamp, not an AI interaction-time
estimate.

**AI tool / model:** Codex; exact model version [Not documented]. The agent
inspected files, edited code, ran tests/builds, and created the explicitly
requested commit. No subagents were used.

**Source:** Visible current conversation; [Conversation link needed].

**Requirement / milestone:** [Issue #93](https://github.com/NewWaveOwl/RNDTransitMTL/issues/93),
ML4-04.S2, parent #45: save Completed or Cancelled history with stable ownership
and trip IDs, preserve failed-save input for retry, avoid duplicates, and retain
routes and timestamps.

**Task/context:** Existing storage already supported account-scoped final-trip
retry and idempotent cloud writes. The review identified that the durable outbox
retained trips but not unsaved review drafts. Compose saved state alone did not
cover a cold relaunch.

**Purpose of AI use:** Check whether the issue was implemented, then finish the
identified gap after the requester authorized implementation and a commit on
the existing branch.

**Attachments:** No uploaded files reported. Prompt 1 supplied an issue URL and
pasted issue text; the local repository was available to the agent.

### Full prompt 1 - Review and current-branch constraint

```text
revei this issues https://github.com/NewWaveOwl/RNDTransitMTL/issues/93 is it impmeted ? ML4-04.S2 Save completed or cancelled trips and optional reviews without duplicates
 #93
Open
Parent:
ML4-04 Track real trips and save completion or cancellation
Description
@NewWaveOwl
NewWaveOwl
opened 1d ago
Owner
User Story
As a traveller
I want to save completed or cancelled trips with optional reviews
So that I can revisit my real adventures.
Context / Background
Owner: @NewWaveOwl. Parent: #45. Source: Feedback list.md.

Schedule: 21 November 2026 → 23 November 2026. Sprint ends 30 November 2026.

Acceptance Criteria (Given / When / Then)
Scenario 1: Given an active trip, when I finish or confirm cancellation, then one Completed/Cancelled history record saves with stable owner and trip ID.
Scenario 2: Given the server is unavailable, when saving fails, then trip and review input remain available for retry without duplicate records.
Technical Notes / Subtasks
Reuse existing trip/review storage and test restart behavior.
Preserve route and timestamps; never discard Cancelled history.
Definition of Done

Code reviewed and merged

Relevant unit and integration tests pass

Verified in staging / test build; evidence attached work in the asame bracnh as activarighn ow in the folder
```

### Full prompt 2 - Implementation and commit authorization

```text
let impmet this this isses so it will b e copletted, commit after
```

### Full prompt 3 - Completion-status check

```text
so #93 is done?
```

### Full prompt 4 - ML4 logging request

```text
log this ti iai log to Ml4 folder
```

### Full prompt 5 - Documentation commit authorization

```text
commit
```

**AI output summary:** The initial review reported that the signed-in Completed
and Cancelled save paths and duplicate prevention were present, but flagged
review-draft loss across cold restarts. It ran 48 targeted tests successfully
after disabling the build cache. Following prompt 2, the agent extended the
existing account-scoped outbox to persist drafts and their completed parent
snapshots, including parents already acknowledged by the server. It added
cleanup on successful review save, skip, or removal, kept earlier outbox formats
readable, and added disk-recovery and Compose interaction tests. Final review
also identified and fixed an older Active platform snapshot taking precedence
over a newer completed record and its retained draft. The status answer
distinguished implemented/committed code from remaining release sign-off.

**AI suggestion:** Keep the issue open until the remaining staging/test-build
verification and external review/merge requirements are satisfied. Extend the
existing storage rather than introduce a separate persistence service.

**Student decision / how output was used:** Prompt 1 required work on the
currently active branch. Prompt 2 explicitly authorized finishing the issue
and committing the result. Prompt 3 requested clarification of completion
status. Prompt 4 authorized this ML4 record, and prompt 5 explicitly authorized
committing the documentation. The student's independent code
review, physical-device testing, personal learning assessment, and final merge
decision are [Not documented]. Agent-run tests are not presented as manual
student verification.

**Implemented result / evidence:** Git confirms commit
`8a68c0db87d06351301245aa7cff68ad63e38ad5` (`8a68c0d`),
`Preserve trip review drafts across restarts (#93)`, on the branch used for the
work, `fixes_fro_monday_23_nov_sova`. The commit contains five files:

- [FinalTripOutbox.kt](../../../../shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/data/trips/FinalTripOutbox.kt): persist account-scoped pending trips, review drafts, and draft parent snapshots; restore and merge recovery data.
- [TripsStore.kt](../../../../shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/state/trip/TripsStore.kt): notify storage when drafts change and let durable final records supersede stale Active snapshots.
- [App.kt](../../../../shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/App.kt): connect the account's store to durable recovery.
- [FinalTripOutboxTest.kt](../../../../shared/src/jvmTest/kotlin/com/example/rnd_transit_mtl/data/trips/FinalTripOutboxTest.kt): nine regression tests for recovery, retries, cleanup, account isolation, migration, saved-state precedence, and screen interaction.
- [Issue93Verification.md](../../../Issue93Verification.md): implementation and local validation evidence.

Only the five issue files were included in that commit; unrelated local work
was left outside it. These links open the current working files, which may
have subsequent edits. Use `git show 8a68c0d -- <path>` to inspect the recorded
implementation. No push is established by this session's evidence.

**Verification evidence:** The implementation session's final Gradle command
completed successfully:

```powershell
.\gradlew.bat :shared:jvmTest :shared:testAndroidHostTest :androidApp:assembleDebug :shared:compileKotlinJs :shared:compileKotlinWasmJs :desktopApp:classes --no-build-cache --console=plain
```

The XML test reports showed **262 JVM tests and 210 Android host tests passed**,
with zero failures, errors, or skipped tests: **472 tests total**. The Android
debug APK built, and desktop, JavaScript, and Wasm compilation passed. New
recovery tests loaded fresh Settings/outbox/store objects from an isolated disk
file without a Compose snapshot. The screen test showed failed-save feedback,
recreated the review scene from recovered input, and verified one save after
two retry taps. This is not a physical-device force-stop test or a live staging
server test. Full details and local artifact paths are in the
[verification record](../../../Issue93Verification.md).

**Limitations:** GitHub CLI returned HTTP 401 and the web reader returned a
cache miss, so live issue/PR state was not verified. An initial Gradle cache
packing failure was worked around with `--no-build-cache`; sandbox lock-file
and Git-index permission failures were followed by approved elevated commands.
Live staging, physical-device force-stop testing, external code review, and
merge were not performed. The implementation is committed, but the full issue
Definition of Done was not claimed complete. The conversation link, exact
model version, student time/code-percentage estimates, and personal reflection
remain missing.

**Technique record:** [M4-A1](ML4-AI-Technique-Log.md#m4-a1---completed-and-cancelled-trip-persistence-with-review-recovery).

## M4-A2 - GO settings-sheet handle and confirmed map origin

**Contributor:** Requester; individual prompt authorship not independently
confirmed. Git records Artem Sova as author of the implementation commits.

**Date:** Logged 2026-11-22 (America/Toronto); both commits below also record
that local date. Commit timestamps are not interaction-time estimates.

**AI tool / model:** Codex; exact model version [Not documented]. Agent-led
source edits, tests, diff review, and commits are recorded. No subagents were
used in this conversation.

**Source:** Current conversation and its retained implementation record;
[Conversation link needed]. Git and saved build logs were read for this update.

**Requirement / milestone:** [Issue #94](https://github.com/NewWaveOwl/RNDTransitMTL/issues/94).
Make GO reachable and draggable with accessible controls, match the existing
design, confirm map-tap origins, and keep the work separate from route-leg
presentation. ML4 placement is inferred as described in the overview.

**Task/context and purpose of AI use:** Implement the issue on the existing
branch while preserving all uncommitted/debug changes. The user then clarified
that GO should enlarge the teal preferences sheet's drag hitbox.

**Attachments:** No uploaded files reported; local repository supplied.

### Full prompt 1 - Implementation scope and preservation constraints

```text
Implement issue #94 on the current fixes_fro_monday_23_nov_sova branch in K:\CLASSES 26 FALL\APP_DEV\PRJ\RNDTransitMTL.

Make the GO box draggable, keeping it reachable when the window resizes or space is limited. Add a map-tap start-point picker with “Start here” confirmation. Update the origin only after confirmation; cancelling must preserve the previous origin. Preserve accessible controls and match the existing design. Keep these changes separate from route-leg presentation.

Inspect and preserve all existing uncommitted work, including the debug-mode changes. Run relevant tests, review the diff, and commit only the changes for #94. Do not push.
```

### Full prompt 2 - Correct the drag interaction

```text
deagable nent is just part ofthe hitbox of theteal drugbale thing so user have bigger thing to hold pull settings out , rever back and make as it makes sence
```

### Full prompt 3 - Commit authorization

```text
commit
```

**AI output summary:** The first implementation treated GO as independently
movable and added the map-tap confirmation flow. After prompt 2, the agent
removed the separate movement helper and attached GO to the existing anchored
preferences-sheet drag state. GO's button controls remained independent of
dragging. The map picker kept its candidate separate from the saved origin
until confirmation; cancelling retained the previous origin.

**AI suggestion:** The initial independent floating placement was implemented
but superseded after the user's clarification. The final approach uses GO as
the larger grab area for the existing teal sheet.

**Student decision / how output was used:** Prompt 1 specified branch, design,
accessibility, origin confirmation, preservation, tests, commit scope, and no
push. Prompt 2 rejected the independent movement interpretation and clarified
the shared sheet hitbox. Prompt 3 authorized the correction's commit.
Independent student testing and personal learning are [Not documented].

**Implemented result / evidence:** Locally inspected Git confirms:

| Commit | Recorded change |
| --- | --- |
| `0400f6e` | `Make GO box draggable and confirm map-tap origins (#94)`; seven files, including origin confirmation and interaction tests. |
| `cabce97` | `Use GO box as a larger preferences sheet drag handle (#94)`; three files; removed `PlannerGoMovement.kt`, changed the shared drag behavior, and updated its tests. |

Both commits are on the history of `fixes_fro_monday_23_nov_sova`. Current source
references include [MainPlannerContent.kt](../../../../shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/View/main/MainPlannerContent.kt)
and [PlannerOriginUi.kt at `cabce97`](https://github.com/NewWaveOwl/RNDTransitMTL/blob/cabce97f5447c6c1390cd77e99c6593fc3c06fe6/shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/View/main/PlannerOriginUi.kt).
The planner content link tracks later edits. The origin UI link points to the recorded #94 commit. Unrelated debug work was kept outside these commits. No push was made.

**Verification evidence:** The saved `build/issue94-work/focused-tests.log`
records an early failure in
`movingGoKeepsItsControlsIndependentAndReachableAfterResize` (36 tests, one
failure). Later `movement-tests.log`, `final-checks.log`, `staged-checks.log`,
and `compile.log` end in `BUILD SUCCESSFUL`. The final check log includes JVM
and Android host tests, Android debug assembly, JavaScript and Wasm compilation.
The continuation record reports interaction checks for the corrected shared
sheet handle and map confirmation/cancellation. Those checks were not rerun
for this documentation update; the initial failure is not represented as a
successful run.

**Limitations:** The full earlier tool transcript is not retained in this
context. A physical-device demonstration, live release, and independent student
verification are [Not documented]. Conversation link, exact model, time,
assignment-code percentage, and personal reflection remain missing.

**Technique record:** [M4-A2](ML4-AI-Technique-Log.md#m4-a2---go-settings-sheet-handle-and-confirmed-map-origin).

## M4-A3 - Figma arrival, return, and round-trip flow

**Contributor:** Requester; individual prompt authorship not independently
confirmed. Git records Artem Sova as author of the four feature commits below.

**Date:** Logged 2026-11-22 (America/Toronto); feature commits also record that
local date. This establishes neither active interaction time nor time saved.

**AI tool / model:** Codex; exact model version [Not documented]. The agent
used repository/Git/Gradle tools, GitHub CLI, Figma design and motion tools,
local image rendering/inspection, and a local PostgreSQL-compatible PGlite
runtime. No subagents were used. This was agent-led implementation, not a
record of the student manually writing the generated code.

**Source:** Current conversation and retained implementation record;
[Conversation link needed]. Supplied sources are the Figma and GitHub URLs in
prompt 1. Git commits, source, and saved logs provide local evidence.

**Requirement / milestone:** [Issue #92](https://github.com/NewWaveOwl/RNDTransitMTL/issues/92)
and [issue #107](https://github.com/NewWaveOwl/RNDTransitMTL/issues/107), using
the supplied [Figma design](https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=86-9).
The inspected “round trip” frame was `391:4353` within the supplied page.
ML4 placement is inferred as described above.

**Task/context and purpose of AI use:** Implement the Figma completion and
return journey, route back to the stored origin using fresh routing, offer
one-way/round-trip planning, and commit after each feature. Preserve unrelated
uncommitted work and the earlier no-push constraint.

**Attachments:** No uploaded files reported. The user supplied design/issue
links and the existing repository. Original Figma icons were exported into
Compose resources during implementation.

### Full prompt 1 - Figma implementation and feature commits

```text
imppemt this issue using this figma designs : https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=86-9 frame : round trip (isiues https://github.com/NewWaveOwl/RNDTransitMTL/issues/92 and https://github.com/users/NewWaveOwl/projects/4/views/1?sliceBy%5BcolumnId%5D=Assignees&sliceBy%5Bvalue%5D=NewWaveOwl&pane=issue&itemId=313571690&issue=NewWaveOwl%7CRNDTransitMTL%7C107 | commit after adding each feature
```

### Full prompt 2 - Verify the intended visible flow in chat

```text
DO THE APP HAS THIS FLOW NOW The work like this you reach the final point, the congrats you with particles and opnes dragable teal box with treip stat and option to return back with a split button fastaets way back tha will chaek all posble scenarious  and same ( it will use same trsport as user seclted for theactual trip  and under is the buttin to review and it fuinshes the the trip after you walked aback propmt user with ammll teal box at bootum to reveiw/skeip revei and if skips forwasrds user t pmain screen (enshure that ui relcets this)? REPLY IN THE CAHT
```

### Full prompt 3 - Document this chat

```text
ai log this chat
```

### Full prompt 4 - Commit the log

```text
coomit
```

### Full prompt 5 - Push authorization

```text
and push
```

**AI output summary:** The agent inspected the Figma arrival, searching,
ready, unavailable, returning, and back-at-start screens and their motion.
It implemented a once-per-arrival particle celebration and a draggable,
resize-safe teal statistics sheet with accessible controls. The split button
offers **Fastest way back** and **Same transport**, with **Trip Review** below.
Return search, retry, cancellation, and preview preserve the completed outbound
trip; **Start return trip** accepts a separately identified linked journey.
Back at the original start, a smaller teal sheet offers review of the original
adventure or **Skip**, which returns to the main planner.

Fastest compares supported Walk, Bike, Bus, Metro, and combined transit
alternatives using fresh routed arrival times. It does not claim to compare
every conceivable scenario; Train and REM remain unavailable. Same transport
uses the outbound selected modes and zone restrictions, not reversed geometry
or a promise to reuse the same bus line. Routing failure keeps the original
record and provides retry. The planner also gained **One way** / **Round trip**;
a planned round trip routes each direction independently within the selected
total time budget and finishes at the back-at-start review/skip sheet.

For prompt 2, the agent read the current UI/ViewModel/navigation code and
answered in chat with the implemented sequence, including the explicit return
preview/start step. It qualified that the source implementation requires the
updated app/backend and database migration to appear in a running deployment.
The log update itself changes documentation only.

**AI suggestion:** Use fresh fixed-target routing to the exact stored start,
retain the completed adventure while a return is being considered, and reuse
existing design tokens and Figma assets/motion. Keep the two return policies
explicit and require acceptance before starting the return.

**Student decision / how output was used:** The user selected the Figma design,
named the two issues, and required one commit per feature. The follow-up
described the expected UI sequence and requested a chat response; it is
requirements clarification, not evidence of a successful student-run device
test. Prompt 3 authorized this log update; prompts 4 and 5 then authorized
committing it and pushing the current branch. Independent student code
review, deployment approval, manual testing, and learning assessment are
[Not documented].

**Implemented result / evidence:** Git confirms four separate feature commits
on `fixes_fro_monday_23_nov_sova`:

| Commit | Recorded feature |
| --- | --- |
| `3d5fb18` | `Route return requests to the stored origin with fresh mode comparison (#92, #107)` |
| `6bbe570` | `Match Figma arrival sheet with completion statistics and celebration (#107)` |
| `bee21b9` | `Add confirmed return journey flow and preserve completed trips (#92, #107)` |
| `2bc0ed2` | `Add one-way and freshly routed round-trip planning (#92)` |

Key current files are [TripCompletionContent.kt](../../../../shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/View/current_trip/TripCompletionContent.kt),
[TripJourneySheet.kt](../../../../shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/View/current_trip/TripJourneySheet.kt),
[TripReturnFlowContent.kt](../../../../shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/View/current_trip/TripReturnFlowContent.kt),
[ReturnTripViewModel.kt](../../../../shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/ViewModels/current_trip/ReturnTripViewModel.kt),
[ReturnRouting.kt](../../../../backend/src/main/kotlin/transit/ReturnRouting.kt),
and [RoundTripRouting.kt](../../../../backend/src/main/kotlin/transit/RoundTripRouting.kt).
The nullable journey metadata, DTO/storage changes, migration, tests, and
[deployment notes](../../../ReturnTrips.md) are included in the recorded commits.
Unrelated #93, location, and debug work was preserved and is not attributed to
these features. Nothing had been pushed at the implementation/logging
handoff. The later prompt 5 authorizes pushing the current branch, including
its already committed history; the Git operation's outcome is reported in chat.

**Verification evidence:** The implementation handoff reported 50 backend,
298 JVM, and 239 Android host test executions: **587 total**, with zero
failures/errors/skips. Shared tests execute on more than one platform; this is
an execution count, not 587 unique tests. The saved
`build/round-trip-work/final-checks.log`, inspected again while logging, ends in
`BUILD SUCCESSFUL` for:

```powershell
.\gradlew.bat :backend:test :shared:jvmTest :shared:testAndroidHostTest :androidApp:assembleDebug :shared:compileKotlinJs :shared:compileKotlinWasmJs :desktopApp:classes --console=plain
```

The retained implementation record also reports passing local PGlite checks
of the real migrations and SQL fixtures, ownership isolation, protected grants,
anonymous access denial, and rollback. The local runner remains at
`build/round-trip-work/test-migration.cjs`. Compose interaction tests covered
failure/retry/cancel, route acceptance, arrival, and original-trip review.
Saved arrival, distance-popup, return-ready/unavailable, and planner screenshots
were inspected against the design. These are agent-run checks, not evidence of
independent student testing. No application/database tests were rerun for the
documentation update, and the historical test counts were not recounted.

**Refinement and failed approaches:** The retained record describes replacing
background-bearing icon exports with transparent renders of the original
Figma SVGs, correcting map cropping around the sheet, and moving the trip-type
selector into its own band after the added row shifted an existing coordinate
interaction test. Later checks passed. GitHub GraphQL authentication failed;
the implementation used GitHub CLI REST retrieval. Mixed-file return changes
were staged selectively so concurrent location/debug changes stayed separate.

**Limitations and release status:** The complete earlier tool transcript is
not retained in this context. Exact model, conversation URL, student time/code
percentage estimates, and personal reflection remain missing. iOS was not
tested on this Windows host. No hosted migration, backend deployment, live
staging verification, physical-device acceptance, external review, merge, or
push had been performed at the implementation handoff. The later publication
authorization is recorded in prompt 5. Apply
[the journey migration](../../../../supabase/migrations/20261122234044_add_trip_journey_metadata.sql)
and deploy the updated backend/app before treating the feature as live.
Itinerary statistics include estimates; fastest GPS speed is not recorded.

**Technique record:** [M4-A3](ML4-AI-Technique-Log.md#m4-a3---figma-arrival-return-and-round-trip-flow).

## M4-A4 - Codebase maintainability cleanup, composable splitting, and documentation refresh (#97)

**Contributor:** Requester; individual prompt authorship not independently
confirmed. Git commits `2aac1bb` and `67b3a36` record **Artem Sova** as Git
author, and GitHub CLI is authenticated as `@NewWaveOwl`.

**Date:** 2026-11-25 (America/Toronto). Local transcript timestamps span
`2026-11-25T10:17:32-05:00` through `2026-11-25T11:41:02-05:00`, and PR branch
commits record `2026-11-25T11:02:39-05:00` (`2aac1bb`, cherry-picked from
`5b8ed89`) and `2026-11-25T11:29:08-05:00` (`67b3a36`, cherry-picked from
`3440511`). These are log and commit timestamps, not an estimate of active
student work time.

**AI tool / model:** Google Antigravity (`Antigravity` agentic assistant);
exact model version [Not documented]. The agent inspected workspace files, ran
a local scratch audit script, refactored Kotlin/Compose source files, updated
project documentation, ran local Gradle builds/tests, executed Git commits and
worktree cherry-picks/push, and created/updated PR #113 via `gh`. No subagents
were used (`0` `invoke_subagent` calls in the conversation transcript).

**Source:** Local Antigravity conversation ID
`0e723272-e84d-42bb-b32d-e91731ad011e` (app-only local transcript, not a
publicly shared URL); [Conversation link needed].

**Requirement / milestone:** [Issue #97](https://github.com/NewWaveOwl/RNDTransitMTL/issues/97)
(`ML4-09 Split composables into separate files, extract long functions and review maintainability with AI`),
tracked in [PR #113](https://github.com/NewWaveOwl/RNDTransitMTL/pull/113).

**Task/context:** Fulfill issue #97 across the KMP shared UI and backend
codebase while enforcing `docs/HowToWriteCode_InTheProject.md` (file-per-composable
structure, extracted helpers, KDoc with `@param`, top-of-file layout/animation
tuning sections, and zero `!!` assertions), flag and refresh outdated repository
documentation, preserve pre-existing uncommitted work in the local workspace,
and publish a clean pull request targeting `main`.

**Purpose of AI use:** Confirm repository/doc readability first, audit the full
codebase for maintainability and guideline compliance, perform the authorized
refactors and documentation updates in separate commits, open/update PR #113
with `[AI-Cleanup]` and `Closes #97`, and log this conversation in ML4 AI logs.

**Attachments:** No binary or image uploads reported. Prompt 1 supplied the
local workspace path, repository URL, and issue #97 URL; Prompt 3 referenced
`docs/HowToWriteCode_InTheProject.md` via `@[...]` file mention; Prompt 5
supplied the issue #97 URL.

### Full prompt 1 - Readiness check and issue #97 scope

```text
Reveiw all code base K:\CLASSES 26 FALL\APP_DEV\PRJ\RNDTransitMTL | https://github.com/NewWaveOwl/RNDTransitMTL to fullfill :https://github.com/NewWaveOwl/RNDTransitMTL/issues/97 Split composables into separate files, extract long functions and review maintainability with AI also ishure tha code base follow HowTowrite code md instuctions | before you start reply in  caht that found docs and can read all the files
```

### Full prompt 2 - Authorize issue #97 review, refactor, and doc audit

```text
YOu can start to revei the code and complet issue 97. aslo flag outdated docs and propose in the caht after possbile fixes
```

### Full prompt 3 - Commit code cleanup first, apply selected doc/housekeeping fixes, and explain KDoc gaps

```text
1) Stray root artifacts (main.zip, pr-74.diff, pr72-clean/) are untracked in the workspace and should be cleaned up or added to .gitignore. add them to git ignore. 2) Lets remove Unused legacy Android template folder app/ (com.example.emptyactivity, not included in settings.gradle.kts) can be removed in a housekeeping PR. 3) Fix Readme.md Jimmy Rashed is poper name.  4) fix MainDesignDoc.md 5)@[k:\CLASSES 26 FALL\APP_DEV\PRJ\RNDTransitMTL\docs\HowToWriteCode_InTheProject.md] fix it 6) Fix how log Ai 7)update Teram Practices 7) explain Pre-existing missing KDoc remains on several data/location/store classes (AccountRepository, LocationJumpFilter, CloudTrips, TripNavigation, TripsStore) — good candidate for a focused documentation-only follow-up. in the chat | !but before commit cahgnes to code base as code_cleanup_separation_of_composabel e.t.c
```

*(Interface note: a `/compact` context-compaction command was triggered at
`2026-11-25T11:14:48-05:00` between Prompt 3 and Prompt 4.)*

### Full prompt 4 - Commit housekeeping/docs and create PR

```text
commit and create a PR 
```

### Full prompt 5 - Close issue #97 and add `[AI-Cleanup]` to PR header

```text
https://github.com/NewWaveOwl/RNDTransitMTL/issues/97 close this iisue in the PR IN HEader mentoin [AI-Cleanup]
```

### Full prompt 6 - Add AI log for this chat, commit, and update PR

```text
also add AI logof this chat  (0e723272-e84d-42bb-b32d-e91731ad011e) commit and update the pr
```

**AI output summary:**
- After Prompt 1, the agent confirmed it located `docs/HowToWriteCode_InTheProject.md`, read issue #97, and could access the repository files before making edits.
- After Prompt 2, the agent audited the codebase, split multi-composable files (`TripScreensV3.kt`, `PlannerOriginUi.kt`, `LocationAccuracyControls.kt`, `DebugModeControls.kt`, `ActiveMapContent.kt`, `TripReturnFlowContent.kt`, `TripCompletionContent.kt`, `TripProposalContent.kt`, `SettingsScreen.kt`, `CompassScreen.kt`, `IntensityPanel.kt`, `GOBox.kt`, `ReviewImage.kt`, `TripReferenceImage.kt`, `AndroidTransitMap.kt`, `Router.kt`), extracted long functions (`TransitOpeningGeneration.kt`, `CurrentTripEffects.kt`, `CurrentTripUnavailableContent.kt`, `TripReviewStatusViews.kt`, plus focused helpers in planner/review/history/details/mock/backend files), removed two non-null assertions in `backend/src/main/kotlin/transit/Generation.kt`, verified builds/tests, and reported outdated documentation and workspace housekeeping candidates in chat. Removed six non-null assertions from `commonMain`, reducing the total from seven to one.
- After Prompt 3, the agent committed the code cleanup first as `5b8ed89` (`code_cleanup_separation_of_composables (#97)`), while leaving `App.kt`, `HistoryScreen.kt`, and other pre-existing uncommitted files untouched to avoid mixing unrelated WIP; then updated `.gitignore` for `/main.zip`, `/pr-74.diff`, `/pr72-clean/`, and local Android release identity files in `.release-private/`, removed the unused legacy `app/` template (28 files), updated `README.md`, `docs/MainDesignDoc.md`, `docs/HowToWriteCode_InTheProject.md`, `docs/HowToLog_AI.md`, and `docs/TeamPractices.md`, and explained the exact missing KDoc gaps across `AccountRepository`, `LocationJumpFilter`, `CloudTrips`, `TripNavigation`, and `TripsStore` in chat.
- After Prompt 4, the agent removed the link to uncommitted `docs/AndroidDistribution.md` from `README.md` so no broken links would land on `main`, committed the housekeeping/doc updates as `3440511`, discovered `fixes_fro_monday_23_nov_sova` had already been squash-merged into `origin/main` in PR #111, created clean branch `refactor/97-code-cleanup-and-docs` off `origin/main` (`610ea1f`) in a temporary worktree, cherry-picked both commits (`2aac1bb`, `67b3a36`) while resolving two small overlaps with `origin/main` (`Generation.kt` and `TransitOpeningGeneration.kt`), ran the full multi-platform Gradle test/build suite, pushed the branch, opened PR #113, and removed the temporary worktree.
- After Prompt 5, the agent discovered that wrapping `` `Closes #97` `` in inline backticks left GitHub's `closingIssuesReferences` empty, updated PR #113's title to `[AI-Cleanup] Refactor composables, extract long functions, and refresh docs (#97)` and placed unescaped `Closes #97` at the top of the body, and verified via `gh pr view 113 --json closingIssuesReferences` that issue #97 is linked.
- After Prompt 6, the agent recorded entry `M4-A4` in this decision log and the separate technique log, committed it on `refactor/97-code-cleanup-and-docs`, pushed to origin, and updated PR #113's summary.

**Student decision / how output was used:**
- The requester explicitly gated implementation behind a readiness check (Prompt 1), authorized the issue #97 refactor and doc audit (Prompt 2), chose which proposed housekeeping/doc fixes to apply and specified keeping the code cleanup in its own prior commit plus a chat-only explanation of the 5-class KDoc follow-up (Prompt 3), authorized committing and opening a PR (Prompt 4), directed adding `[AI-Cleanup]` to the PR header and closing issue #97 in the PR (Prompt 5), and requested logging this chat and updating the PR (Prompt 6).
- Individual prompt authorship, personal review reasoning for each refactored file, and any manual edits outside this chat are [Not documented].

**Implemented result / evidence:**
- Branch `refactor/97-code-cleanup-and-docs` (based on `origin/main` `610ea1f`) with PR [#113](https://github.com/NewWaveOwl/RNDTransitMTL/pull/113):
  - `2aac1bb` — `code_cleanup_separation_of_composables (#97)` (66 files changed, +9381 / -6760; cherry-picked from local `5b8ed89` with `origin/main` conflict resolution in `backend/src/main/kotlin/transit/Generation.kt` and `shared/src/commonMain/kotlin/com/example/rnd_transit_mtl/View/main/TransitOpeningGeneration.kt`).
  - `67b3a36` — `chore(docs): remove unused app template, ignore local artifacts, and refresh project docs` (34 files changed, +253 / -662; cherry-picked from local `3440511`).
  - Subsequent AI log commit on `refactor/97-code-cleanup-and-docs` adding `M4-A4` to `docs/milestones/4/AI/ML4-AI-Decision-Log.md` and `docs/milestones/4/AI/ML4-AI-Technique-Log.md`.
- Pre-existing uncommitted workspace files (release workflow, `AndroidDistribution.md`, `AchievementLauncher`, etc.) remained untouched in the local main working directory.

**Verification:**
- Pre-commit verification on `fixes_fro_monday_23_nov_sova` (`5b8ed89`): `.\gradlew.bat :shared:jvmTest :shared:testAndroidHostTest :backend:test :androidApp:assembleDebug :desktopApp:classes :shared:compileKotlinJs :shared:compileKotlinWasmJs --console=plain` → `BUILD SUCCESSFUL` (`338` JVM tests, `274` Android host tests, `61` backend tests; `0` failures/errors/skips).
- Post-`app/` removal compile check: `.\gradlew.bat :shared:compileKotlinJvm :androidApp:compileDebugKotlin --console=plain` → `BUILD SUCCESSFUL in 14s`.
- PR branch verification on `refactor/97-code-cleanup-and-docs` (`67b3a36`, rebased onto `origin/main` `610ea1f`): `.\gradlew.bat :shared:jvmTest :shared:testAndroidHostTest :backend:test :androidApp:assembleDebug :desktopApp:classes :shared:compileKotlinJs :shared:compileKotlinWasmJs --console=plain` → `BUILD SUCCESSFUL in 3m 5s` (`340` JVM tests, `276` Android host tests, `65` backend tests with `0` failures/errors and `1` skipped opt-in live smoke test; Android debug APK, Desktop, JS, and WasmJS targets built cleanly).
- GitHub PR verification: `gh pr view 113 --json title,closingIssuesReferences` confirmed title `[AI-Cleanup] Refactor composables, extract long functions, and refresh docs (#97)` and linked closing issue `#97`.
- Application tests were not rerun for the documentation-only AI log commit. Independent student-run testing or manual device inspection is [Not documented].

**Limitations:**
- Local conversation ID `0e723272-e84d-42bb-b32d-e91731ad011e` is app-only and not publicly accessible via URL; exact model version, active interaction time, code-impact percentage, and student reflection are [Not documented] / [Student reflection needed].
- `App.kt` and `HistoryScreen.kt` were excluded from `2aac1bb` to avoid mixing pre-existing uncommitted `AchievementLauncher` edits into PR #113.
- PR #113 is open and awaiting team review/merge; issue #97 remains open until PR #113 merges.

**Technique record:** [M4-A4](ML4-AI-Technique-Log.md#m4-a4---codebase-maintainability-cleanup-composable-splitting-and-documentation-refresh-97).

## M4-A5 - Live groups through the McGill Portal R-PIV pipeline (#88, #89)

**Contributor:** Git user **Nunes, Caio Pinheiro**; issues #49, #88 and #89
name `@CaioNunes56` as owner. Commits on `feature/88-create-join-groups` were
created by the agent with a `Co-Authored-By: Claude Opus 5.5` trailer.

**Date:** 2026-11-27.

**AI tool / model:** Claude Code (CLI agent), model Claude Opus 5.5. The agent
read files in this repository and in the requester's McGill Portal project,
ran Git, GitHub CLI (read-only) and Gradle, wrote code, tests and docs, and
made local commits. No subagents were used. Nothing was pushed, and no
migration was applied to the Supabase project.

**Source:** [Conversation link needed].

**Requirement / milestone:** [#49](https://github.com/NewWaveOwl/RNDTransitMTL/issues/49)
ML4-02 live group trips; [#88](https://github.com/NewWaveOwl/RNDTransitMTL/issues/88)
ML4-02.S1 create and join groups (implemented);
[#89](https://github.com/NewWaveOwl/RNDTransitMTL/issues/89) ML4-02.S2 group
details in the trip tab and history (planned).

**Task/context:** The AI-level group feature. The requester asked the agent to
reuse the AI workflow from their McGill Portal project
(`McGillPortal_Project/.claude/skills/`: create-issue → triage → prime →
plan-feature → execute → validate → code-review → code-review-fix → open-pr →
reflect, orchestrated by `/dispatch`). The agent adapted it from .NET/Azure
DevOps to Gradle, GitHub and Supabase and kept its human gates.

**Purpose of AI use:** Find the workflow, triage and prime the issues, write
reviewable plans, and implement #88 with tests.

**Attachments:** One UI mockup supplied as a Discord image link (prompt 5),
saved as `docs/mockups/together.png`.

### Full prompt 1

```text
I am now going to do my AI level featurw which is the group features. Starting with issue 89, implement the feature. Use the pipeline from the McGill portla project I have in my C:\Users\6324313\OneDrive - John Abbott College\S5\Web\McGillPortal_Project\McGillPortal_ProjWeb3.slnx there should be an enbtire AI worflow there with planning and priming etc. can you find it
```

**AI output summary:** Found the pipeline under `.claude/skills` and
`.claude/agents`. Triage of #89: blocked by #88 (no group code or tables
existed on `main`). Restated the problem and asked Q1–Q5 with defaults.

### Full prompt 2

```text
yea lets do 88, q2. no dont copy it sicne it will only be used for this feature. Make sure to reference it, but since our onversations are logged (or should be loffed according to the rules in this project) it will be logged alr. the rest defaults
```

**AI output summary:** Branched `feature/88-create-join-groups` from `main`,
recorded a green baseline (341 JVM / 279 Android host tests), primed #88, and
asked 88.Q1–Q5 (sync method, shared-trip model, code format, member names, UI scope).

### Full prompt 3

```text
q1. Since the mpa markers will need it lets do the alternative. q2. Isnt it a better design to have a group trip table and the history can read trips for that table. Each user that partcipated will have an etry in their history that points to the shared group trip. Lets discuss this. The rest default.
```

**AI output summary:** Agreed that a shared `group_trips` table is the better
design and explained that per-member state (status, timestamps, edits, review)
still needs each member's own `trips` row pointing to it. Offered A (route only
in `group_trips`; `trips` route columns optional for group rows) and B (keep a
copy) and recommended A.

### Full prompt 4

```text
A
```

**AI output summary:** Wrote the plans `docs/milestones/4/plans/88-create-and-join-groups.md`
and `89-group-details-in-trip-and-history.md`. Corrected its own earlier claim:
the History row can't double as the participation record, because `trips` is
owner-only, so a `group_trip_participants` table was added.

### Full prompt 5

```text
so for the group signup, you can use the https://cdn.discordapp.com/attachments/1544337363302490195/1575990173001584771/image.png?ex=6b0b4ab9&is=6b09f939&hm=47a550e8d8da4b754d34b7f458edd7e9b401df2f7408f38728add4b5b4ddad69 for the main screen in the togetehr tab which is alreayd avaibable in the nav bar. (Make sure the local is up to date with main). For the actve trip and the history for it, just add an extra section for the group info such as who is/was participating and such. So yes 0q2 for 89 is default
```

**AI output summary:** Confirmed the branch matched `origin/main`, added the
mockup to the #88 plan, treated the reply as plan approval, and implemented
#88 task by task (one commit per task).

**Student decision / how output was used:**
- Do #88 before #89, because #89 depends on it (prompt 2).
- Don't copy the pipeline into this repo; reference it and rely on the logs (prompt 2).
- Use Supabase Realtime instead of polling, because #90's map markers need it (prompt 3).
- Proposed the shared group-trip table themselves, then chose option A (prompts 3–4).
- Supplied the Together tab design, and scoped #89 to "an extra section" (prompt 5).
- Everything else took the agent's stated defaults.

**Implemented result / evidence:** Commits `68c67fa` (plans and mockup),
`c5d649a` (migration `20261127200000_create_groups.sql`, SQL test, README),
`98938dd` (realtime-kt), `cca25b3` (models), `ee0ed9b` (`Trip.groupTripId`),
`b114e7f` (trip repository saves group rows as links), `d7a1517`
(`SupabaseGroupRepository`, Realtime change source), `c33223c`
(`TripsStore.attachGroupTrip`), `6df1d1f` (`TogetherViewModel`), `f7da32a`
(Together screen, tab enabled).

**Verification:** Agent-run on `f7da32a`:
`./gradlew :backend:test :backend:launcher:test :shared:jvmTest :shared:testAndroidHostTest :androidApp:lintDebug`
→ `BUILD SUCCESSFUL` (379 JVM, 300 Android host, 67 backend with 1 skipped,
45 launcher; 0 failures). `:androidApp:assembleDebug :desktopApp:classes
:webApp:compileKotlinJs :webApp:compileKotlinWasmJs` built. **Not run:**
`supabase/tests/groups.sql` (Docker wasn't running and there is no Supabase CLI),
the live Realtime subscription, and a two-device manual check.

**Limitations:** The SQL migration and RLS policies are verified only by
review until `groups.sql` runs. The Realtime adapter has no automated test.
The migration must be applied to Supabase by the requester before the new app
version can read History (its read embeds `group_trips`).

**Technique record:** [M4-A5](ML4-AI-Technique-Log.md#m4-a5---live-groups-through-the-mcgill-portal-r-piv-pipeline-88-89).

## M4-A6 - Finishing #88, #89 and #90 (live groups, group details, live map markers)

**Contributor:** Git user **Caio**; issues #88, #89 and #90 name `@CaioNunes56` as owner.

**Date:** 2026-11-29 (prompts from 11:02 to 15:42; about 174 active minutes per the prompt-hook
timeline, with gaps over 10 minutes excluded).

**AI tool / model:** Claude Code (CLI agent), model Claude Opus 5.5, in one session with no
subagents. The agent read and edited code, ran Gradle, Docker (`postgres:17`), the Supabase CLI
(`npx supabase`), `adb` and the Android emulators, applied Supabase migrations with the requester's
approval, and made local commits. Nothing was pushed.

**Source:** [Conversation link needed]. Prompts are copied from `docs/ai-log/raw/prompts.jsonl`
(session `04a3f174-6d6a-4fbc-addc-b78f581c47f1`); automatic background-task notifications are left out.

**Requirement / milestone:** [#49](https://github.com/NewWaveOwl/RNDTransitMTL/issues/49) ML4-02;
[#88](https://github.com/NewWaveOwl/RNDTransitMTL/issues/88) ML4-02.S1 (fixed and finished);
[#89](https://github.com/NewWaveOwl/RNDTransitMTL/issues/89) ML4-02.S2 (implemented);
[#90](https://github.com/NewWaveOwl/RNDTransitMTL/issues/90) ML4-02.S3 (planned and implemented).

**Task/context:** Continue the group feature started on another PC (M4-A5): make it work against the
live Supabase project, finish #88, implement #89, then plan and implement #90 through the McGill
Portal R-PIV pipeline with its human gates, and test it with two emulators.

**Purpose of AI use:** Diagnose failures, configure the Supabase CLI, plan, implement and test the
three issues, and help run the manual checks.

**Attachments:** None reported.

### Full prompt 1

````text
so i had run the dispatch workflow on another pc with pallnign and such for the workitems, i finished one of them and i wa sat testing but it was done on another device, do you have any memory of that
````

### Full prompt 2

````text
so no wi need to test if group sessions work. right now creating the group session is giving the error that something qwent wrong
````

### Full prompt 3

````text
lets configure the supabase CLI instead
````

### Full prompt 4

````text
ok i did both
````

### Full prompt 5

````text
yes you can run it, also its fine if any data is deleted we have no real data on the database yet
````

### Full prompt 6

````text
do we have generationEndpoint=https://3lpq3blc-18088.use.devtunnels.ms/v1/trips/generate and if not add it to the properties
````

### Full prompt 7

````text
so the groups are working but when i click share trip im getting an error. Also we should make so that when a user is in a group and they are not the party leader, they cannot start a trip and there should be an indication that they are j a group and waiting for the party leader to start the trip. But first lets fix the current issue
````

### Full prompt 8

````text
go ahead run it and then start the second part
````

### Full prompt 9

````text
yes you can commit. Whats next to do
````

### Full prompt 10

````text
i alr did 1. You can start docker and do 2. For the findings, fix number 1 and the rest we can do after. For small gaps today: members cannot start a return trip, make it so that when the group trip is done it is saved to the history, the group is terminated and the app goes back to normal for everyone with the added entry in the history. We ca draft the AI log after we are done with #89
````

### Full prompt 11

````text
make it so that the trigger is when everyone finishes the trip actually. The host already has the option to force stop it whenever so make the trip only finish once everyone finishes it
````

### Full prompt 12

````text
i cant test that as the simulation of the trip was removed. I think its safe to test it after. Lets move on to 89 now
````

### Full prompt 13

````text
what about the live trackers on the map for eac person in the group, wasnt that part of 89
````

### Full prompt 14

````text
the whole workflow pipeline that i used in my mcgill protal project in: C:\Users\Caio\OneDrive - John Abbott College\S5\Web\McGillPortal_Project for the planning and such. I think we should also do 90 and then add the trip simulation back so that I can test everything. I dont want to open a pr on untested features. SO when we are done 90 and we added the live markers, i will dowload the app on my phone and go test it manually outside to see if the tracking works. I might need 2 phones to check 2 different users at once. Maybe you can suggest a simulation so that i dont have to all of that, but i think at the end of the day a manual test will still be required
````

### Full prompt 15

````text
gate 1 trip sim: q1 yes i meant that menu q2. yes i like that idea so that one user moves and the other stays behind. This will prove most of the feature works. When thats done I will do the manual tests. Gate 1 #90: all defaults.
````

### Full prompt 16

````text
i approve. Make sure to do commits. At the end we can draft the AI logs for 88,89,90 and then open all the PRS once they are drafted and everything has been tested
````

### Full prompt 17

````text
fix 1-3. For 4, make it so that it continues trackign in the background, as people wont always be walkign with their phones on. Accept 5
````

### Full prompt 18

````text
yes you can apply the migration
````

### Full prompt 19

````text
.\gradlew.bat :androidApp:installDebug
````

### Full prompt 20

````text
is my phone connected now?
````

### Full prompt 21

````text
is it connected now? if not we can just run the desktop and the emulator its fine ill get it on thre hpone after
````

### Full prompt 22

````text
i closed it start it back i just wanted to make sure we were running the updated version of the app
````

### Full prompt 23

````text
so currenlt ythe desktop version seems a bit broken, since the map isnt even a real one its the picture one.So i think we just run two emulators
````

### Full prompt 24

````text
i tried but its not working, cant we run two emulators her eon android studio
````

### Full prompt 25

````text
the simulation is too fast so B was always at the start and then disappeared, so it didnt uopdate in time maybe. Also my location says im in th eUS right now on B so im not sure how the location sharing works
````

### Full prompt 26

````text
so right now the server seems to have a big delay (when i start the trip or join group it takes a bit before it appears on the other device). Also when i join the trip it doesnt show everyone at the starting point.Then once B starts moving it appears on the screen A. I think we shoudl also poll the server more often because its taking a bit too long to update the position
````

### Full prompt 27

````text
yea it says cant reach server error a lot and is taking even longer now. Did something happen on the server
````

### Full prompt 28

````text
cold boot all devices first then ill run the test again, if its still slow ill assume its the emulators
````

### Full prompt 29

````text
do i allow location or will that not change anything
````

### Full prompt 30

````text
ok everything is working perfeclty. But now a member can finish the trip before the host. SO when the host cancels, it shows the trip as done for the member that finished it. Maybe this is only a bug in simulation mode since it forces the user to end. If it is that then no need to fix it.
````

### Full prompt 31

````text
no what ar ethe tests for those
````

### Full prompt 32

````text
i tested 1 and 2 and they work. But when i reopen the app on B they arent on the trip anymore. They have to press join and then it starts from 0.
````

### Full prompt 33

````text
the notification is there but the rest i didnt test, defer it for after. I also cant test it on a real phone right now but if it work son the emulator its fine for now. Draft the AI logs
````

**AI output summary:**
- The agent had no memory of the other PC's session and reconstructed the state from git and the
  #88 validation and review reports.
- "Something went wrong" on group creation: the group migration had never been applied to
  Supabase. The agent set up the Supabase CLI through `npx`, found one earlier migration applied by
  hand but missing from the migration history, marked it applied, and pushed the pending migration.
- The share-trip error: Supabase's Postgres logs showed `group_trips_planned_minutes_check`; the
  database still required multiples of 5 minutes after PR #111 changed the planner to 1-minute
  steps (also breaking History saves). A migration relaxed the rule on both tables.
- Implemented host-only trip starts with a waiting state for members, review finding 1 (a member
  stuck outside their group after a failed load), no return trips for members or group trips, and
  the group ending once every member has finished. `supabase/tests/groups.sql` was run in Docker
  for the first time, with break-and-restore checks of the security rules.
- #89: built to the Gate 2 plan (group section in the trip information, "Party of N" on History
  cards, "Travelled with" in saved details), with deviations reported because #88 had changed.
- #90: Gate 1 questions with defaults, a plan
  (`docs/milestones/4/plans/90-group-members-on-the-map.md`), 7 tasks with a commit each, a review
  with 5 findings, fixes 1–3, and background tracking (an Android location foreground service) as a
  scope change at Gate 3.
- During the two-emulator check: group simulations were slowed to 3 minutes, and after logcat showed
  the Realtime websocket dropping every 15–30 s, positions were sent and reread every 2 s and the
  group every 5 s. The agent checked the server (about 40 ms responses) and found emulator B's
  connections stuck in `SYN_SENT`, then cold-booted the emulators at the requester's request.

**Student decision / how output was used:**
- Chose to configure the Supabase CLI instead of pasting SQL (prompt 3), allowed applying migrations
  and said losing data was acceptable (prompts 5 and 18).
- Asked for host-only starts with a waiting indicator (prompt 7); asked that members can't start
  return trips and that the group end with the trip (prompt 10); then changed the trigger to "when
  everyone finishes" because the host can already force-stop by leaving (prompt 11).
- Asked for the McGill Portal pipeline for #90, refused to open PRs on untested features, and chose
  the simulation idea "so that one user moves and the other stays behind" (prompts 14–15); approved
  the plan and asked for commits (prompt 16).
- Gate 3: fix findings 1–3, turn finding 4 into background tracking "as people wont always be
  walkign with their phones on", accept 5 (prompt 17).
- Rejected the desktop app as the second member because its map is the bundled picture, and chose
  two emulators (prompts 23–24); asked to poll the server more often (prompt 26); accepted that a
  member who finished before the host keeps a completed trip (prompt 30); deferred the rest of the
  background test and the real-phone test (prompt 33).

**Implemented result / evidence:** Local commits on `feature/88-create-join-groups` (`36be3c0` to
`186a0df`), `feature/89-group-trip-details` (`353a4cb`, `4cdeb51`, `9a16196`) and
`feature/90-group-map-markers` (`3de2f58` to `85969d1`). Supabase migrations
`20261129170000_allow_any_planned_minute`, `20261129180000_end_group_when_trip_done` and
`20261129190000_group_member_locations` applied to the linked project.

**Verification:**
- Agent-run on `feature/90-group-map-markers` before the last two timing commits:
  `./gradlew :shared:jvmTest :shared:testAndroidHostTest` → 428/428 JVM and 334/334 Android host;
  `:androidApp:assembleDebug :desktopApp:classes :webApp:compileKotlinJs :webApp:compileKotlinWasmJs
  :androidApp:lintDebug` passed. After the last two commits, only the affected test classes were rerun
  (all passed).
- `supabase/tests/groups.sql` passed against all migrations in `postgres:17`; breaking the host-only
  share, the participant-only History insert, the everyone-finished rule, the location read policy
  and the location participant check each made it fail.
- Student-run on two emulators (prompts 30–33): groups, sharing, markers, Stop sharing and the stale
  pin "work"; the background notification appears.
- **Not run:** the rest of the background test (steps 13–14 of
  `docs/milestones/4/testing/90-two-member-test.md`), a real phone, and the outdoor test.

**Limitations:** No conversation link. An active trip is lost when the app is swiped away (older than
#90; a follow-up is not yet written). The Realtime drops seen on the emulators were not root-caused;
the app now rereads on a schedule instead.

**Technique record:** [M4-A6](ML4-AI-Technique-Log.md#m4-a6---finishing-88-89-and-90-live-groups-group-details-live-map-markers).

## Reflection

- What AI helped with: tracing persistence and retry behavior, identifying the
  missing durable draft, implementing recovery, adding regression coverage,
  running local checks, and creating the authorized commit.
- Decisions influenced by AI: the requester authorized implementation after
  the gap review; the specific storage design was implemented by the agent.
  The student's reasoning for choosing that design is [Student reflection needed].
- Problems and limitations: authentication and sandbox/build-cache failures
  limited tooling; local test success did not establish staging, device, or
  merge completion.
- What I learned / would change: [Student reflection needed].
- Active AI interaction time, productivity gains, and assignment code percentage:
  [Not documented].

For M4-A2/M4-A3:

- Observable student decisions: correct GO into the shared settings-sheet
  hitbox; use the supplied Figma round-trip design; commit each feature; and
  check the arrival/return/review sequence explicitly in chat.
- What AI helped with: implementing the interaction and routing/storage flow,
  preserving unrelated changes, running local checks, comparing rendered UI,
  and explaining the difference between source implementation and live rollout.
- Personal usefulness, learning, time saved or wasted, assignment-code
  percentage, and what the student would change: [Student reflection needed].

For M4-A4:

- Observable student decisions: require a read-only confirmation before starting
  changes, request an outdated-doc audit alongside issue #97, keep the code
  refactor in its own commit before housekeeping/doc fixes, defer the 5-class
  KDoc pass to a chat explanation rather than mixing it into the cleanup PR,
  and enforce the `[AI-Cleanup]` PR header and `Closes #97` link.
- What AI helped with: auditing multi-composable files and long functions
  against `docs/HowToWriteCode_InTheProject.md`, splitting UI files and
  removing `!!` assertions, refreshing outdated project docs, rebasing cleanly
  onto `origin/main` in an isolated worktree without disturbing local WIP,
  running multi-platform Gradle verification, and preparing PR #113.
- Problems and limitations: three compile/warning issues occurred during the
  initial refactor (`ReviewV3.kt`, `TripReturnFlowContent.kt`,
  `AndroidTransitMap.kt`) and were fixed before committing; the temporary
  worktree initially missed gitignored `local.properties`; and backticked
  `Closes #97` did not link the issue until unescaped.
- Personal usefulness, learning, time saved or wasted, assignment-code
  percentage, and what the student would change: [Student reflection needed].

## Artiom Sova and recovered Codex sessions

The session links open in the local Codex app. Selected prompts appear in their original order. The linked pull requests show the resulting changes. A session can cover several files and contributors, so its presence alone cannot establish line ownership.

| Entry | Dates in 2026 | Codex session | Work |
| --- | --- | --- | --- |
| [M4-A7](#m4-a7) | 22–25 Nov | [Codex 01a204ab](codex://threads/01a204ab-7b3a-7030-acac-ca68ce7fda6a) | GPS continuity and jump filtering |
| [M4-A8](#m4-a8) | 27 Nov | [Codex 01a21efe](codex://threads/01a21efe-ae76-7c52-b060-63c2d66259d2) | Guest limits and generation requests |
| [M4-A9](#m4-a9) | 28 Nov | [Codex 01a222f3](codex://threads/01a222f3-e832-7410-ad58-e76873356660) | Responsive web planning |
| [M4-A10](#m4-a10) | 28 Nov | [Codex 01a2256f](codex://threads/01a2256f-bdec-7333-965e-37099abb8dc3) | Achievement receipts during signup |
| [M4-A11](#m4-a11) | 29–30 Nov | [Codex 01a22865](codex://threads/01a22865-8192-7cd2-bb54-9c26d6d02c4e) | Release fixes and web behavior |

### M4-A7

**GPS continuity and jump filtering** · Artiom Sova · 22–25 Nov 2026 · [Codex 01a204ab](codex://threads/01a204ab-7b3a-7030-acac-ca68ce7fda6a)

Artiom asked to reuse the location between screens and reported jumps and lost fixes.

**AI output summary**

Codex worked on location recovery, jump filtering, guidance and tests.

**Implementation evidence**

[#111](https://github.com/NewWaveOwl/RNDTransitMTL/pull/111) · LocationJumpFilter.kt and CurrentTripLocationViewModelTest.kt. [Technique record](ML4-AI-Technique-Log.md#m4-a7)

<details>
<summary>Selected user prompts in order</summary>

~~~~~text
1) make animtio of recentering smotth as on  the main screen. 2) the tealbox with trip progrss  when draged should not move the map camerea) make the top part of theeal trip nfo box smaller/  thienet as takes alot of space
~~~~~

~~~~~text
the app frequtky shows an erro of loosing user's location (Loaction not updating errro) it fine tolose cloction if hppens for more then 30 seconds we show Location is not udpating errore; whne location is lost for 30 seconds we can preserve vector moiving adjusted on actul route tha user walikng on
~~~~~

~~~~~text
why we findg location for actual tri ps cren canwe jsut pass t between scrrens?
~~~~~

~~~~~text
whn accuracy is love aproxiamte posttion to clsoer the user way on the line/leg) is good thing to do?
~~~~~

~~~~~text
ok lets do ma mathcing and never derender user laotor keep him atleats we redner user maker and bigger radius
~~~~~

~~~~~text
bring back old yellowish radius taht was used befor n theapp  | aslo bug found it tps user at rand posts when you use the, how this could be fixed propsoe in tha caht first
~~~~~

~~~~~text
let fix jumps
~~~~~

~~~~~text
should we add the psotion calliparation to setting to imcreaser perssion of the app? (and popr user to calibrate when perssionis downgradess?)
~~~~~

~~~~~text
lets do this
~~~~~

~~~~~text
commit
~~~~~

~~~~~text
ai log the chat
~~~~~

</details>

### M4-A8

**Guest limits and generation requests** · Artiom Sova · 27 Nov 2026 · [Codex 01a21efe](codex://threads/01a21efe-ae76-7c52-b060-63c2d66259d2)

Artiom supplied issue #99 and asked for implementation and tests before committing.

**AI output summary**

Codex edited the generation ledger, client and guest session tests.

**Implementation evidence**

[#114](https://github.com/NewWaveOwl/RNDTransitMTL/pull/114) · GenerationLedger.kt and GuestGenerationSessionTest.kt. [Technique record](ML4-AI-Technique-Log.md#m4-a8)

<details>
<summary>Selected user prompts in order</summary>

~~~~~text
Implement GitHub issue #99 using the issue details below. Read the repo instructions and preserve existing local changes. Run the relevant tests and report what changed and what passed. Leave the changes uncommitted.

{"body":"## User Story\n- **As a** traveller or guest\n- **I want to** receive accurate trip data and use an appropriate generation allowance\n- **So that** I can trust trip planning before starting.\n\n## Context / Background\nOwner: @NewWaveOwl. Source: Feedback list.md. Due 30 November.\n\n**Schedule:** 21 November 2026 ??? 30 November 2026. Sprint ends 30 November 2026.\n\n## Acceptance Criteria (Given / When / Then)\n- **Scenario 1:** Given a signed-in user or eligible guest, when I generate a trip, then the correct per-user track and refreshed estimates are returned.\n- **Scenario 2:** Given a guest reaches five trips in a day or fetching fails, when another request is made, then the limit/error is clear and the last valid trip remains available.\n\n## Technical Notes / Subtasks\n- Split fetch/estimate corrections, per-user backend tracks and five-per-day guest allowance.\n- Define daily reset/timezone and guest identity policy explicitly; enforce limits on the server.\n- Preserve existing timeout, cooldown and routing constraints.\n\n## Definition of Done\n- [ ] Code reviewed and merged\n- [ ] Relevant unit and integration tests pass\n- [ ] Verified in staging / test build; evidence attached\n","comments":[],"title":"ML4-11 Fix trip fetches and estimates, generate per-user routes and limit guests to 5 trips per day"}
~~~~~

</details>

### M4-A9

Artiom supplied the web mockups that guided the responsive layouts. His revised estimate for web and app UI is 52% human and 48% AI. See M4B-A9 for the component breakdown.

**Responsive web planning** · Artiom Sova · 28 Nov 2026 · [Codex 01a222f3](codex://threads/01a222f3-e832-7410-ad58-e76873356660)

Artiom requested web login screens, SVG controls and a working map in the preview.

**AI output summary**

Codex worked on the landing page, planner, proposal view and shared controls.

**Implementation evidence**

[#117](https://github.com/NewWaveOwl/RNDTransitMTL/pull/117) · WebLandingPage.kt and WebPlannerContent.kt. [Technique record](ML4-AI-Technique-Log.md#m4-a9)

<details>
<summary>Selected user prompts in order</summary>

~~~~~text
we need UI for web  landing page + login  crete them
~~~~~

~~~~~text
for web we can export svgs from figma it fillk fix it?
~~~~~

~~~~~text
ok implemt SVG update for web design. make trsunport buttons functional in webwehn clik you acctule drp down mune where you can selct zomne simailr to androud. Current trip shpoudl be show nin  the left barrwhen dont have the trip aggoing the button is uleess in the scenarion. Fo r compass let open compass and the n leaf a button go to genrate a trip orr open prefeces to set-up (web)
~~~~~

~~~~~text
Review Actuall android design and insur that web app accts in the same way , for expa l I noced taht wwn go to genrate trip instead of actqaaul map you place holder
~~~~~

</details>

### M4-A10

**Achievement receipts during signup** · Artiom Sova · 28 Nov 2026 · [Codex 01a2256f](codex://threads/01a2256f-bdec-7333-965e-37099abb8dc3)

Artiom supplied review feedback about a guest with both deleted trips and transferable history.

**AI output summary**

Codex edited guest transfers, achievement progress and the repository tests.

**Implementation evidence**

[#117](https://github.com/NewWaveOwl/RNDTransitMTL/pull/117) · GuestTripTransfers.kt and GuestAchievementProgress.kt. [Technique record](ML4-AI-Technique-Log.md#m4-a10)

<details>
<summary>Selected user prompts in order</summary>

~~~~~text
[P2] Keep deleted-trip achievement receipts when signup also transfers history

The empty-transfer branch preserves receipts for trips already removed from History. If the same guest has any transferable history, this branch instead rebuilds progress from remaining, which contains no deleted trips. For example, finish a night trip, delete it, finish a daytime trip, and sign up. The daytime trip transfers, the deleted night trip never reaches the account, and its receipt disappears from the guest profile. Preserve progress for unclaimed receipts when removing the claimed trips, and cover a signup with both kinds of history.

Write a reply
‎supabase/tests/profile_achievements.sql‎
Line 18
Diff line number	Diff line change
insert into public.trips (id, status, title, description, origin, destination, legs, planned_minutes,
JimRashed commented 2 minutes ago
@JimRashed
JimRashed
2m ago
Collaborator
[P2] Set permanent-account JWT claims in the achievement SQL fixtures

This fixture sets the subject but omits is_anonymous. Once #114's restrictive trip policy is applied, the insert as authenticated is denied because the missing claim does not satisfy IS FALSE. Set request.jwt.claims with is_anonymous: false in the signed-in fixture sections and true in the guest section so this regression script runs against the combined migration set.

 https://github.com/NewWaveOwl/RNDTransitMTL/pull/117fix this iisues
~~~~~

~~~~~text
lets push and update the pe
~~~~~

~~~~~text
do we need to run migration/
~~~~~

</details>

### M4-A11

**Release fixes and web behavior** · Artiom Sova · 29–30 Nov 2026 · [Codex 01a22865](codex://threads/01a22865-8192-7cd2-bb54-9c26d6d02c4e)

Artiom asked for a fallback when a walking origin is far from roads and reported guest and phone layout problems.

**AI output summary**

Codex worked on routing, Wild Mode, trip sheets and the browser proposal.

**Implementation evidence**

[#120](https://github.com/NewWaveOwl/RNDTransitMTL/pull/120), [#121](https://github.com/NewWaveOwl/RNDTransitMTL/pull/121) · WildModeAchievement.kt and WebTripProposalContent.kt. [Technique record](ML4-AI-Technique-Log.md#m4-a11)

<details>
<summary>Selected user prompts in order</summary>

~~~~~text
So if the point is to far from roads add a fall back option to generate a random point in a potential walking distance from the start and lets add one more thing lets not make user wait for a tranport like bus, train for morre then 30 mins. So apshould insurethat hte raou is not including such waits | update PR and serve ifneed
~~~~~

~~~~~text
why do we nned ? Generate a walking trip
~~~~~

~~~~~text
it wirks but not for guests
~~~~~

~~~~~text
and trip name box is not fitting to the screenuou only half of "P" | the yeelow radios in web verion is to biig andlows exist so just aprxime and writelo acurracy ano nned FOR WEB verion conssiitan yllow cercle |then create a PR web release update | but brore PR inshure tha web compas works the same way ( generates trip in compas with simalir to and roud animation) also inshue tha if browser detetedt the phone is used for mobile weeb the app should run the Android UI e.t.c
~~~~~

~~~~~text
and the WEB app for iphone user only shows therror that loction persmiison needed, but does not open settings toolow permmison~
~~~~~

</details>
