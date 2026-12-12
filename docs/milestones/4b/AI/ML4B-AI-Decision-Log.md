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

## Contributor and milestone coverage

| Contributor | Requirement / milestone | AI use | Entry IDs |
| --- | --- | --- | --- |
| Caio | ML4B-09, issue #134 | Code search and mechanical edits under the student's direction; 0% AI usage per the student | M4B-A1 |
| [Not documented] | Achievement unlock animation | Design comparison, prototype and implementation brief | M4B-A2 |

## Linked AI sessions

| Entry | Date | Tool / conversation link | Purpose | Requirement / milestone |
| --- | --- | --- | --- | --- |
| M4B-A1 | 2026-12-11 | Claude Code (Claude Opus 5.5); [Conversation link needed] | Locate the trip-ID tags, create the issue branch, replace the tags with the trip name | ML4B-09 / #134 |
| M4B-A2 | 2026-12-11 to 2026-12-12 | [Codex session](codex://threads/01a2688c-029f-7b63-a442-ae783c34ca9a) (app only) | Compare five global notifications and refine Center Bounce | Milestone 4b (inferred) |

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
