# AI Decision Log - Milestone 4b

## Overview and coverage

This log records AI use for Milestone 4b (GitHub milestone "Milestone 4b —
1–14 December 2026", the final polish sprint). The work in this milestone is
fixing the issues raised in the Milestone 4b feedback. Each task gets an AI
usage figure for the milestone's AI usage count.

## AI usage count

The usage figure is the student's own statement about how much of the
thinking and problem-solving came from AI. It is not a measure of how many
lines of code the AI typed.

| Task | Issue | AI usage (student statement) | Counted? | Entry |
| --- | --- | --- | --- | --- |
| Live group trips (create/join groups, group details, live map markers) | #88, #89, #90 | AI level-up feature | No: AI level-up features are excluded from the AI usage count | Logged in ML4: [M4-A5](../../4/AI/ML4-AI-Decision-Log.md#m4-a5---live-groups-through-the-mcgill-portal-r-piv-pipeline-88-89), [M4-A6](../../4/AI/ML4-AI-Decision-Log.md#m4-a6---finishing-88-89-and-90-live-groups-group-details-live-map-markers) |
| Always show the trip name instead of an ID-like tag | #134 (ML4B-09) | 0% | Yes | [M4B-A1](#m4b-a1---always-show-the-trip-name-instead-of-an-id-like-tag-134) |
| Achievement unlock prototype | [PR #142](https://github.com/NewWaveOwl/RNDTransitMTL/pull/142) | [Student estimate needed] | [Not documented] | [M4B-A2](#m4b-a2---achievement-unlock-animation) |
| Finish the Preferences screen: walk and dash speeds, km/mi units app-wide, preferences saved to the account | #127 (ML4B-02) | 65% AI / 35% human (student statement, made before the merge with `main`; see the note in M4B-A3) | Yes | [M4B-A3](#m4b-a3---finish-the-preferences-screen-speeds-kmmi-units-and-saved-preferences-127) |
| Bike speed shown in the pace badge, unit in the heading | #129 (ML4B-04) | 0% AI / 100% human (student statement) | Yes | [M4B-A4](#m4b-a4---bike-speed-shown-in-the-pace-badge-with-the-unit-in-the-heading-129) |

## Contributor and milestone coverage

| Contributor | Requirement / milestone | AI use | Entry IDs |
| --- | --- | --- | --- |
| Caio | ML4B-09, issue #134 | Code search and mechanical edits under the student's direction; 0% AI usage per the student | M4B-A1 |
| [Not documented] | Achievement unlock animation | Design comparison, prototype and implementation brief | M4B-A2 |
| Caio | ML4B-02, issue #127 | Design discussion, implementation of the speed and unit settings, unit conversion across the app, saving preferences, tests, then resolving the merge with `main`; 65% AI usage per the student | M4B-A3 |
| Caio | ML4B-04, issue #129 | Locating the slider, explaining where the km/mi setting applies, then branch, merge, unit-aware strings, test and PR at the student's request; 0% AI usage per the student | M4B-A4 |

## Linked AI sessions

| Entry | Date | Tool / conversation link | Purpose | Requirement / milestone |
| --- | --- | --- | --- | --- |
| M4B-A1 | 2026-12-11 | Claude Code (Claude Opus 5.5); [Conversation link needed] | Locate the trip-ID tags, create the issue branch, replace the tags with the trip name | ML4B-09 / #134 |
| M4B-A2 | 2026-12-11 to 2026-12-12 | [Codex session](codex://threads/01a2688c-029f-7b63-a442-ae783c34ca9a) (app only) | Compare five global notifications and refine Center Bounce | Milestone 4b (inferred) |
| M4B-A3 | 2026-12-13 | Claude Code (Claude Opus 5.5), session `027b8114-7b15-4989-854a-56b9dcc4971b`; [Conversation link needed] | Design the preferences object, add walk/dash speeds and the km/mi setting, save preferences, merge `main` | ML4B-02 / #127 |
| M4B-A4 | 2026-12-13 | Claude Code (Claude Opus 5.5), sessions `b9234303-dc67-4ecf-9daa-44aca11791e5` and `027b8114-7b15-4989-854a-56b9dcc4971b`; [Conversation link needed] | Locate the bike slider, create the branch, explain the km/mi setting, commit and open the PR | ML4B-04 / #129 |

## M4B-A1 - Always show the trip name instead of an ID-like tag (#134)

**Contributor:** Caio
**Date:** 2026-12-11
**AI tool / model:** Claude Code (CLI agent), Claude Opus 5.5. No subagents.
**Source:** [Conversation link needed]
**Requirement / milestone:** [#134](https://github.com/NewWaveOwl/RNDTransitMTL/issues/134) ML4B-09, Milestone 4b.
**Task/context:** Some screens showed a 3-character tag such as `#abc` (the
last three characters of the trip ID) where the trip's name should be.
**Purpose of AI use:** The student identified the problem and decided the
fix (use `trip.title`). They used the AI to find every file that showed the
tag and make the repetitive edits faster than going through each file by hand.
**AI usage (student statement):** 0%. In the student's words: "I did all the
thinking and identified the problem i just used you to do it more quickly
instead of manually going through every file."
**Attachments:** None.

### Full prompt 1

```text
when a trip is active, what composable and which view holds the little trip name/id of the current trip that i displayed on the screen
```

### Full prompt 2

```text
make a new branch for issue #134 on github
```

### Full prompt 3

```text
so i changed it but there is still the trip id when the trip is generated but not run yet wher eis that
```

### Full prompt 4

```text
ok change all of these to use trip.title instead
```

**AI output summary:** Pointed to the active-trip badge in `ActiveMapContent`
and the bottom-sheet line in `ActiveMapBottomSheet`. Created the branch
`fix/134-show-trip-name` from `origin/main`. Found the remaining tag on the
generated-trip screen (`TripProposalContent.kt`) and listed every other place
that showed it. Then replaced each tag with the trip's name.

**Student decision / how output was used:** The student made the first
change themselves (`ActiveMapContent.kt`, `ActiveMapBottomSheet.kt`), then
asked the AI to apply the same change to the rest of the list.

**Implemented result / evidence:** Uncommitted changes on
`fix/134-show-trip-name`:
- Generated-trip pill, cancel dialog (mobile and web), completion sheet,
  return flow, trip details, review and feedback headers now show the trip
  name.
- History rows already showed the name, so the extra `· #abc` was removed.
- The "You're back" screen shows the original trip's name, looked up in
  `CurrentTripScreen`. Return trips are all named "Return to your starting
  point", so their own title would not identify the trip.
- `ReviewV3` lost its unused `reference` parameter and `FeedbackV3`'s
  `tripReference` became `tripTitle`. The one test that calls them was
  updated.

**Verification:** Run by the agent: `./gradlew :shared:jvmTest` for
`PostTripReviewAndHistoryInteractionTest`, `TripCompletionInteractionTest`,
`ReturnFlowIntegrationTest` and `DebugModeInteractionTest`, exit code 0. The
full test suite and an in-app check have not been run yet.

**Scenario 2 (readable fallback for an unnamed trip):** No fallback is
needed, as the student pointed out: a trip cannot exist without a name.
`Trip.title` is a non-null `String`, and `Trip`'s `init` block rejects a blank
title (`validatePlannerValues` in `Trip.kt`). The database also rejects blank
titles (`check (title ~ '[^[:space:]]')` on the trips and group-trip tables).

**Technique record:** [M4B-A1](ML4B-AI-Technique-Log.md#m4b-a1---always-show-the-trip-name-instead-of-an-id-like-tag-134)

## Reflection

- What AI helped with: finding every place the ID tag was shown, and applying the same edit to each one.
- Decisions influenced by AI: keeping the original trip's name on the "You're back" screen instead of the return trip's generic title.
- Problems and limitations: [Student reflection needed]
- What I learned / would change: [Student reflection needed]

## M4B-A2 - Achievement unlock animation

**Contributor:** [Not documented]
**Date:** 2026-12-11 to 2026-12-12
**AI tool:** Codex
**Source:** [Codex session](codex://threads/01a2688c-029f-7b63-a442-ae783c34ca9a) (opens in Codex)
**Requirement / milestone:** Global achievement notification. Milestone 4b. Related implementation: [PR #142](https://github.com/NewWaveOwl/RNDTransitMTL/pull/142).
**Task and purpose:** Compare ways to show a newly earned badge on any screen and prepare the selected design for implementation.
**References:** The student supplied two Figma links in prompt 1. Codex also inspected the app's badge assets, achievement data and arrival confetti.

### Full prompt 1

```text
https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=86-9 https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=9-2 | look at the design porpose 5 variaotions for apearing animation of getting an achivments
```

### Full prompt 2

```text
did u understood what I wonatted? I wantted an an animation of the grrin an achvemen. example: user get and acvements (no matter waht scrren) -> from top slides doan a cciele with the achment aciin with cofitiie ( simletr to trip fisnh aniamtion ) and thec circle exapnds to the left with text and presetnge of suer that gothis ahimebnr | So provede 5 verison of suc aniamtio or prcees of getting of theachmaent
```

### Full prompt 3

```text
wher i can find them?
```

### Full prompt 4

```text
I liek Center Bounce but lets tweak it amke it move to the left slghilt so the achvments tedxt will fit | then only the ioncon doeps down them from it the oval slides to the rght with text provide updated version
```

### Full prompt 5

```text
remove the border us ee the app deisgn in figmm no where uses borders | ucan add slight shadow
```

### Full prompt 6

```text
si the achmvent drpos doen in the mdidle of the scrren? it should
```

### Full prompt 7

```text
make it dropw doen as gray the it fills with ckour sldies to the left next stateps as ther ayre
```

### Full prompt 8

```text
make the sliding box white
```

### Full prompt 9

```text
provide her poerpemt so other agent can implemts it | alsi includei nporpmr if u in debug mode u can click on hte achnments two times the achmvemnt aniamtion will play
```

### Full prompt 10

```text
AI log this chat
```

**AI output summary:** Codex first suggested effects tied to individual screens. After the student clarified the trigger, Codex created five playable overlays called Drop & Expand, Center Bounce, Next Stop, Ticket Flip and Double Reveal. It recommended Drop & Expand.

**Student decision:** The student chose Center Bounce and specified the order of the reveal. The gray badge drops at the horizontal center, bounces with confetti, fills with color and slides left. A borderless white oval expands right to show the title and percentage of users who earned it. The student also requested a debug-only double-tap replay.

**Implemented result:** Codex updated the standalone prototype at K:/CLASSES 26 FALL/APP_DEV/PRJ/Achievement previews.html. It uses sample percentages and supports playback over Map, Compass and Profile backgrounds. The file is local to the workspace, outside the repository.

**Verification:** Codex used Playwright in Chrome to exercise all five previews and check replay, placement, color fill and the expanded banner. It measured the badge center at two viewport widths, sampled gray, half-filled and colored states, and checked the final white background and dark text.

**Limitations:** The final implementation prompt proposed replaying both locked and earned badges without writing progress. This chat documents the handoff text only. PR #142 describes the app integration and debug gesture. The checks in this session covered the browser prototype.

**Technique record:** [M4B-A2](ML4B-AI-Technique-Log.md#m4b-a2---achievement-unlock-animation)

### M4B-A2 reflection

- AI helped compare motion options and translate the selected sequence into a runnable preview.
- The student corrected the initial screen-specific interpretation and directed the layout, timing order and colors.
- Learning and productivity assessment [Student reflection needed]

## M4B-A3 - Finish the Preferences screen: speeds, km/mi units and saved preferences (#127)

**Contributor:** Caio
**Date:** 2026-12-13, 11:25 to about 12:15
**AI tool / model:** Claude Code (CLI agent), Claude Opus 5.5. No subagents.
**Source:** Claude Code session `027b8114-7b15-4989-854a-56b9dcc4971b`; [Conversation link needed]
**Requirement / milestone:** [#127](https://github.com/NewWaveOwl/RNDTransitMTL/issues/127) ML4B-02 Finish the Preferences screen, Milestone 4b.
**Task/context:** The Preferences screen needed the user's walking and
dash/running speeds (km/h, for the trip algorithm), a km/mi switch that
changes every distance and speed in the app, and the settings (speeds, unit,
language) saved to the account.
**Purpose of AI use:** Discuss how to store the preferences, then build the
settings, the unit conversion across the app and the saving.
**AI usage (student statement):** 65% AI / 35% human. In the student's
words: "so record ai usage for this as like 35% human 65% AI since I separetd
the compasables, reflected with you on the design and backend doesnt coutn as
AI usage for this milestone."
**Note on the figure:** The student gave the 65% figure before the merge with
`main`. The merge conflicts (34 files) were then resolved by the AI, as
described under "Merge with main" below. [Student to confirm whether the
figure still stands.]
**Attachments:** None.

Two earlier prompts in the same session (10:52, 10:56) were about a frozen
Android emulator and are not part of this task.

### Full prompt 1

```text
so now im adding a walk pace setting, should i make a preference object with all the other settings that are not username or passowrd and then have the onSave handler save all the changes. And add it as the preferences object in the database? (if we still have that column in)
```

### Full prompt 2

```text
no walk pace will be different now, its walk pace as in km/h so that the algorithm can calculate a distance relative to the users walk speed or dash speed. So it will be the number used when either walk or dash is selected. Since we also have the language preference it shoudl also be saved now
```

### Full prompt 3

```text
no add another text field in the WalkPaceSettings for the dash speed, call it dash/running. Since they will be short numbers dont make the the text box fill th eentire width make it big enough for the number only. Also the english and french boxes are a bit smaller than the system default (i hard coded a number so make sure they are all as big as the system settings one.
```

### Full prompt 4

```text
I manually moved composables to a different file for each but you just added some to the same file so make sure all the composables are split
```

### Full prompt 5

```text
So now i want you to complete the AppUnitSetting composable which will just be a toggle between either km or mi and this will be reflected in the entire app. IT will be saved in the preferences. Make sure all compsables are within their own file.
```

The agent asked whether to save to the database now or later; the student
chose "Build DB saving now (Recommended)".

### Full prompt 6

```text
so record ai usage for this as like 35% human 65% AI since I separetd the compasables, reflected with you on the design and backend doesnt coutn as AI usage for this milestone. Record that and then commit, push and open a pr to main
```

Merging `main` produced 34 conflicting files. The agent asked how to handle
them; the student chose "I resolve them now (Recommended)": keep main's new
layouts, keep the translations, and translate main's new text into French.

**AI output summary:**
- Prompt 1: confirmed the `users.preferences` jsonb column still exists and
  proposed one `UserPreferences` object saved by the same Save button.
- Prompt 2: the student corrected the meaning of walk pace (a km/h number for
  the algorithm, used for Walk or Dash). The object became `distance_unit`,
  `language`, `walk_speed_kmh` and `dash_speed_kmh`.
- Prompt 3: added the dash/running field next to the walking one, as small
  number boxes, and made the language chips the same height as "System
  default".
- Prompt 4: moved the composables the agent had put in shared files into one
  file each.
- Prompt 5: built the km/mi switch (`AppUnitSetting`), a `DistanceFormat`
  used by every screen that shows a distance or a speed (km, m, mi, ft, km/h,
  mph, translated), stored the unit on the device and in the account, and
  applied the saved unit and language when the account loads. Added tests.
- Merge with main: resolved the 34 conflicting files, kept main's new layouts
  (#141 to #144), changed the reference strings to show the trip name as main
  now does, moved main's compass sound setting into the split settings files,
  translated the English text main added, and updated main's new tests.

**Student decision / how output was used:**
- Decided that walk pace is a km/h value used by the algorithm, not a pace
  preset, and that the language is saved with it.
- Asked for the dash/running field, the small number boxes and equal-height
  language chips.
- Split the existing settings composables into their own files by hand, and
  required every new composable to have its own file.
- Chose to build the database saving in this task.
- Per the student, the backend (database saving) does not count toward the AI
  usage figure for this milestone.

**Implemented result / evidence:**
- Commit `f8790df` "feat: finish the Preferences screen with speeds and km/mi
  units (#127)": 51 files, +1289/-427. This includes the student's manual
  split of the settings composables.
- Merge commit `2361b96` (merge of `origin/main`).

**Verification:** Run by the agent:
- Before the merge: Android `assembleDebug`, web (wasmJs and js) and desktop
  builds; `./gradlew :shared:jvmTest` passed; Settings rendered in miles in
  English and French and checked visually from snapshots.
- After the merge: the same builds and `:shared:jvmTest` (545 tests) passed.
- New tests: `DistanceFormatTest` (formatting, preferences JSON) and
  `DistanceUnitSettingTest` (the switch changes 4.8/6.8 km/h to 3/4.2 mph and
  the choice persists).
- Not yet done: an in-app check on a device and a check that the saved
  preferences come back after signing in again. [Student to confirm]

**Technique record:** [M4B-A3](ML4B-AI-Technique-Log.md#m4b-a3---finish-the-preferences-screen-speeds-kmmi-units-and-saved-preferences-127)

### M4B-A3 reflection

- What AI helped with: the storage design discussion, converting every
  distance and speed shown in the app, saving the preferences, the tests, and
  the merge with `main`.
- Decisions the student made: the meaning of walk pace, the dash/running
  field, the field sizes, one composable per file, saving to the database now.
- Observation: prompts 2 and 4 corrected the AI's first output (the meaning of
  walk pace, and composables placed in shared files).
- Problems and limitations: [Student reflection needed]
- What I learned / would change: [Student reflection needed]

## M4B-A4 - Bike speed shown in the pace badge, with the unit in the heading (#129)

**Contributor:** Caio
**Date:** 2026-12-13, 11:51 and 12:33 to about 13:00
**AI tool / model:** Claude Code (CLI agent), Claude Opus 5.5. No subagents.
**Source:** Claude Code sessions `b9234303-dc67-4ecf-9daa-44aca11791e5` (prompt 1) and `027b8114-7b15-4989-854a-56b9dcc4971b` (prompts 2 to 4); [Conversation link needed]
**Requirement / milestone:** [#129](https://github.com/NewWaveOwl/RNDTransitMTL/issues/129) ML4B-04 Move the walk speed value into the box when the slider reaches the end, Milestone 4b.
**Task/context:** The speed number inside the bike speed slider did not fit
when the slider reached the end.
**Purpose of AI use:** Find the composable, create the branch, explain where
the km/mi setting reaches the panel, then commit, merge and open the PR.
**AI usage (student statement):** 0% AI / 100% human. The student changed the
design themselves: the speed is no longer drawn inside the slider; it is shown
in the pace badge under it ("26 - speedy"), and the unit is in the heading
("Biking speed - km/h").
**Note on the figure:** After the student's change, the AI (at the student's
request) merged the km/mi branch (#127) into this one, turned the student's
hard-coded "km/h" and number into translated strings that follow the km/mi
setting, removed the now unused `bike_speed` string, updated one existing
test and added `BikeSpeedPanelUnitTest`. [Student to confirm the figure still
stands with this included.]
**Attachments:** None.

### Full prompt 1

```text
in which compasable is the slider for the biking speed configuration
```

### Full prompt 2

```text
https://github.com/NewWaveOwl/RNDTransitMTL/issues/129 create a branch for this issue
```

### Full prompt 3

```text
so right now in bike speed panel there is hard coded text such

Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Slow · 8 km/h", color = TransitWhite, fontSize = 13.sp * scale)
            Text("Fast · 32 km/h", color = TransitWhite, fontSize = 13.sp * scale)
        }

, so where exactly is being changed by the miles or km setting
```

### Full prompt 4

```text
commit my changes and open pr for this isse. I changed the design so reflect that on the pr, now the speed is only displayed on the bar and there is the unit on the top text. Since the othe rbranch adds miles unit i think its better if this branch has the units changes so that the unit displayed here uses the miles if thats the selcted setting. Make the AI log for this stating 100% me 0% AI and commit everything
```

**AI output summary:**
- Prompt 1: pointed to `BikeSpeedPanel` and its `IntensitySlider`.
- Prompt 2: created `fix/129-walk-speed-value-in-box` from `main`.
- Prompt 3: explained that `main` has no unit handling in the panel and that
  on the #127 branch the panel reads `LocalDistanceFormat` for the Slow/Fast
  labels, the slider's value text and its accessibility label.
- Prompt 4: committed the student's change, merged the #127 branch, made the
  heading and the badge number follow the km/mi setting, added the test, wrote
  this entry and opened the PR.

**Student decision / how output was used:** The student designed and made the
UI change in `BikeSpeedPanel.kt` (empty slider value text, number in the pace
badge, unit in the heading) and decided this branch should include the km/mi
work so the unit shown follows the setting.

**Implemented result / evidence:**
- Commit `330a685` "fix: show the bike speed in the pace badge and the unit in
  the heading (#129)": the student's change (3 lines in `BikeSpeedPanel.kt`).
- Merge commit `0ad1aaf`: the #127 branch plus the unit-aware strings
  `bike_speed_with_unit` and `bike_speed_pace` (English and French) and the
  tests.

**Verification:** Run by the agent: `./gradlew :shared:jvmTest` passed;
Android, web (wasmJs and js) and desktop build. `BikeSpeedPanelUnitTest`
checks "Biking speed - km/h" and "26 - speedy" in km, and "Biking speed -
mph", "16 - speedy", "Slow · 5 mph" and "Fast · 20 mph" in miles. Not checked
on a device yet.

**Technique record:** [M4B-A4](ML4B-AI-Technique-Log.md#m4b-a4---bike-speed-shown-in-the-pace-badge-with-the-unit-in-the-heading-129)

### M4B-A4 reflection

- What AI helped with: finding the slider, explaining where the unit setting
  applies, and the merge, strings, test and PR.
- Decisions the student made: the new layout of the speed and unit, and
  bringing the km/mi work into this branch.
- Problems and limitations: [Student reflection needed]
- What I learned / would change: [Student reflection needed]
