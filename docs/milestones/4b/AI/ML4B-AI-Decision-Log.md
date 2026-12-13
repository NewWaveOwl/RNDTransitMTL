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
| Android launcher integration | Assignment 4 launcher | [Student estimate needed] | [Not documented] | [M4B-A3](#m4b-a3---android-launcher-integration) |
| Leaderboard data and nicknames | Assignment 4 launcher | [Student estimate needed] | [Not documented] | [M4B-A4](#m4b-a4---leaderboard-data-and-nicknames) |
| Icon wheel and visual design | Assignment 4 launcher | [Student estimate needed] | [Not documented] | [M4B-A5](#m4b-a5---icon-wheel-and-visual-design) |

## Contributor and milestone coverage

| Contributor | Requirement / milestone | AI use | Entry IDs |
| --- | --- | --- | --- |
| Caio | ML4B-09, issue #134 | Code search and mechanical edits under the student's direction; 0% AI usage per the student | M4B-A1 |
| [Not documented] | Achievement unlock animation | Design comparison, prototype and implementation brief | M4B-A2 |
| Artem Sova (Git author) | Assignment 4 companion during the 4b sprint | Android integration, rankings, design and device tests | M4B-A3–A5 |

## Linked AI sessions

| Entry | Date | Tool / conversation link | Purpose | Requirement / milestone |
| --- | --- | --- | --- | --- |
| M4B-A1 | 2026-12-11 | Claude Code (Claude Opus 5.5); [Conversation link needed] | Locate the trip-ID tags, create the issue branch, replace the tags with the trip name | ML4B-09 / #134 |
| M4B-A2 | 2026-12-11 to 2026-12-12 | [Codex session](codex://threads/01a2688c-029f-7b63-a442-ae783c34ca9a) (app only) | Compare five global notifications and refine Center Bounce | Milestone 4b (inferred) |
| [M4B-A3](#m4b-a3---android-launcher-integration) | 2026-12-13 | [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only) | Android launcher integration | Assignment 4 launcher |
| [M4B-A4](#m4b-a4---leaderboard-data-and-nicknames) | 2026-12-13 | [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only) | Leaderboard data and nicknames | Assignment 4 launcher |
| [M4B-A5](#m4b-a5---icon-wheel-and-visual-design) | 2026-12-13 | [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only) | Icon wheel and visual design | Assignment 4 launcher |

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



## M4B-A3 - Android launcher integration

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Prompts** 1–4, 8–9, 18, 25 in the [session record](#achievement-tracker-session-record)

**Technique record** [M4B-A3](ML4B-AI-Technique-Log.md#m4b-a3---android-launcher-integration)

**Task** Move the individual As4 project into the team repository and return personal progress from the Android app.

**AI output summary** Codex found the existing launcher, kept it as a standalone Gradle build and added a caller check and a confirmation dialog for the Android activity result.

**Student decision** The student asked for two tabs, paused and resumed the move, requested phone installs and reported white text on a white dialog. They specified a blue panel with white text.

**Implemented result** [Launcher setup](../../../../launchers/artiom_achievements/README.txt) and the main Android activity in ba13e59c. The dialog contrast changed in bb3982b2.

**Verification** The first build reused conflicting Windows drive paths. Codex rebuilt with incremental compilation disabled. An emulator guest round trip returned zero trips and seven locked badges. Both apps installed on the connected phone, where Codex checked the dialog colors.

**Limitations** The Android handoff was exercised. The JS launcher compiled, but this session did not implement a web responder.

## M4B-A4 - Leaderboard data and nicknames

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Prompts** 5–7, 16–21, 24 in the [session record](#achievement-tracker-session-record)

**Technique record** [M4B-A4](ML4B-AI-Technique-Log.md#m4b-a4---leaderboard-data-and-nicknames)

**Task** Rank registered accounts across nine categories while keeping guest progress personal.

**AI output summary** Codex proposed a top 20 with shared ranks, plus the caller outside the top 20. It used saved completed trips, route duration and badge awards, then added profile nicknames.

**Student decision** The student requested transport filters, time and trip totals, required an account to rank, questioned numbered labels and explicitly requested nicknames. They ran the SQL and returned results.

**Implemented result** [Initial query](../../../../supabase/migrations/20261213120000_achievement_tracker.sql) and [nickname migration](../../../../supabase/migrations/20261213190000_leaderboard_nicknames.sql) in ba13e59c and 87bc51ed. The guest notice was added in ff041d47.

**Verification** The student supplied two SQL results. Codex tested ties, mode totals, missing names and exclusion of anonymous participants in a disposable PostgreSQL fixture. Launcher tests cover old and new responses.

**Limitations** Guests can view nicknames but cannot rank. Time measures route duration. The returned SQL output does not establish how every account renders on a phone.

## M4B-A5 - Icon wheel and visual design

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Prompts** 5, 10–16, 20, 22–23 in the [session record](#achievement-tracker-session-record)

**Technique record** [M4B-A5](ML4B-AI-Technique-Log.md#m4b-a5---icon-wheel-and-visual-design)

**Task** Compare launcher layouts and logos and make a moving carousel respond to the icon that the user touched.

**AI output summary** Codex created three layouts, two color variants and five editable logos. It used elapsed-time easing and suggested a featured badge because the result lacks unlock dates.

**Student decision** The student compared blue and white versions, selected the original teal B, chose Compass Medal, requested slower motion and reported missed taps after the first fix.

**Implemented result** [Figma concepts](https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=605-5543), [logo board](https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=610-1576) and [wheel implementation](../../../../launchers/artiom_achievements/shared/src/commonMain/kotlin/com/example/achievementtracker/WheelMotion.kt). See bb3982b2, e00045fe, d6d8f2ab, ff041d47, 87bc51ed and 753b1a55.

**Verification** Codex inspected Figma renders and connections. Timing tests sampled 30, 60, 90 and 120 Hz. On the phone an initial check was inconclusive. A repeat from a stable screen confirmed all five positions, including the star.

**Limitations** Timing samples verify elapsed-time calculations. They do not establish identical frame rates on different hardware.

## Achievement Tracker session record

[Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only). These entries describe the separate Assignment 4 companion. Placement in the 4b log is inferred from the December 13 session date and the integration into the team repository. No milestone issue or AI usage percentage was supplied.

The 25 messages below follow the original order. The 23 written requests are verbatim. Messages 7 and 21 were database output and are summarized to keep individual riders and scores out of this public repository.

### Prompt 1

```text
look somhere I amde a louche app about achvments? can u find it if so find it and in ssurface folder launcher create folder artiom (laucners/artiom_achivments)( then ther move the project and hook it to the main bracnh adroid project  |  ishuere that the refelcts new design chengs of prohexjectrs  ( alsl addd secondd scrren  ( on bbommt bar we will acve botton personal satitiscs and global statistics  ( in personal personal statand achvmemt and in global u can see the elader board
```

### Prompt 2

```text
stop
```

### Prompt 3

```text
continue
```

### Prompt 4

```text
can u install laucnher on my phone?
```

### Prompt 5

```text
make personal statistics and leadeboard on smala acase altter fully. 2) Leader borad sohl incled ef ilets byu Most waliked ? nmost biked/most trravedl (combined) | msot Train and msot metro and most buus km | and time  and ammoun aof trips |  thiwsss hpuld be a rouelte menu wher you can slid to righ or to the elft the top bar of the table to opne specific statitiscs | commmit|
```

### Prompt 6

```text
srite here SQL qurry for migration i need to type in suapbase
```

### Database result 7

The student pasted the SQL Editor response with personal totals, achievement ranks and eight activity boards. Train and metro had no entries. The first query returned positions without nicknames.

### Prompt 8

```text
updated phone installation of launcher and the app
```

### Prompt 9

```text
Sharre statics screen is un readble it white tesxt on white fone. Sp meke the same as all flaoting boxes with made in the app  Bule box with whutee text
```

### Prompt 10

```text
make top b ar a roloute | to simplif lest ptrootope this UI for loiuvher in figam  https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=86-9 https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=9-2 pages with current desihns crate a new page with Achments deshgn propsoe 3 distict vereiosn
```

### Prompt 11

```text
i like the option B  /  Icon wheel | but can u gae option of this but in blue not teal
```

### Prompt 12

```text
make a white blue version
```

### Prompt 13

```text
B  /  Icon wheel lest teal one ariginal taht u poeposed
```

### Prompt 14

```text
cokmmit | make animation of the roulete smoother and slower use dt so it will have same framrea on all devices
```

### Prompt 15

```text
make it even slower commmit | and peroose 5 version of logo in figma  https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=605-5543
```

### Prompt 16

```text
make smooth slide aniamtion betwee nwscrreens | also  why dione we see nick anmes of other users?
```

### Prompt 17

```text
lets not allowed guest user to be ontthe leade boradr u need ur account to be on leader boadr
```

### Prompt 18

```text
commit | update the app on my phone
```

### Prompt 19

```text
riders should not be animus show thery nick names
```

### Prompt 20

```text
lets use Compass medal as icon for the ACviments | write full sql in the caht
```

### Database result 21

The student pasted the verification table. Twelve of thirteen rows returned nicknames and one returned null. The raw account labels and scores are omitted from this public record.

### Prompt 22

```text
when clik in rullet not only the middlle icon roule should  cscroll to on ethat was cliked | commit update the apps
```

### Prompt 23

```text
Add most achnmvents   | and still the roulete of the leadevbrord only workdwhen i clik orr slide but I wnat when  I tap the diddfren icons on roulete the y will scroll them to middle and opne the icon i cliked
```

### Prompt 24

```text
should I run anmy misgrations? |
```

### Prompt 25

```text
AI log this conversation |commit | Create A pr  to main NAme it Achvments laucher APP
```

### Session reflection

The student selected the design and logo, identified contrast and tap issues, and checked the SQL results. Codex implemented the changes and performed the automated and device checks. The student's assessment of learning, time and productivity remains [Student reflection needed].
