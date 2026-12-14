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
| Always show the trip name instead of an ID-like tag | #134 (ML4B-09) | 0% | Yes | [M4B-A1](../Caio/ML4B-AI-Decision-Log.md#m4b-a1---always-show-the-trip-name-instead-of-an-id-like-tag-134) |
| Achievement unlock prototype | [PR #142](https://github.com/NewWaveOwl/RNDTransitMTL/pull/142) | [Student estimate needed] | [Not documented] | [M4B-A2](#m4b-a2---achievement-unlock-animation) |
| Finish the Preferences screen: walk and dash speeds, km/mi units app-wide, preferences saved to the account | #127 (ML4B-02) | 65% AI / 35% human (student statement, made before the merge with `main`; see the note in M4B-A3) | Yes | [M4B-A3](../Caio/ML4B-AI-Decision-Log.md#m4b-a3---finish-the-preferences-screen-speeds-kmmi-units-and-saved-preferences-127) |
| Bike speed shown in the pace badge, unit in the heading | #129 (ML4B-04) | 0% AI / 100% human (student statement) | Yes | [M4B-A4](../Caio/ML4B-AI-Decision-Log.md#m4b-a4---bike-speed-shown-in-the-pace-badge-with-the-unit-in-the-heading-129) |
| Android launcher integration | Assignment 4 launcher | 50% Artiom / 50% AI for the launcher overall | Once under #149 | [M4B-A5](#m4b-a5---android-launcher-integration) |
| Leaderboard data and nicknames | Assignment 4 launcher | 50% Artiom / 50% AI for the launcher overall | Once under #149 | [M4B-A6](#m4b-a6---leaderboard-data-and-nicknames) |
| Icon wheel and visual design | Assignment 4 launcher | 50% Artiom / 50% AI for the launcher overall | Once under #149 | [M4B-A7](#m4b-a7---icon-wheel-and-visual-design) |
| Source organization and comments | Project maintenance | [Student estimate needed] | [Not documented] | [M4B-A10](#m4b-a10) |

## Contributor and milestone coverage

[Caio’s session index and decision records](../Caio/ML4B-AI-Decision-Log.md) cover #134, #127 and #129.

| Contributor | Requirement / milestone | AI use | Entry IDs |
| --- | --- | --- | --- |
| [Not documented] | Achievement unlock animation | Design comparison, prototype and implementation brief | M4B-A2 |
| Artem Sova (Git author) | Assignment 4 companion during the 4b sprint | Android integration, rankings, design and device tests | M4B-A5–A7 |
| Artem Sova (Git author) | Milestone 4b maintenance (inferred from sprint dates) | Source review, refactoring and verification | M4B-A10 |

## Linked AI sessions

| Entry | Date | Tool / conversation link | Purpose | Requirement / milestone |
| --- | --- | --- | --- | --- |
| M4B-A2 | 2026-12-11 to 2026-12-12 | [Codex session](codex://threads/01a2688c-029f-7b63-a442-ae783c34ca9a) (app only) | Compare five global notifications and refine Center Bounce | Milestone 4b (inferred) |
| [M4B-A5](#m4b-a5---android-launcher-integration) | 2026-12-13 | [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only) | Android launcher integration | Assignment 4 launcher |
| [M4B-A6](#m4b-a6---leaderboard-data-and-nicknames) | 2026-12-13 | [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only) | Leaderboard data and nicknames | Assignment 4 launcher |
| [M4B-A7](#m4b-a7---icon-wheel-and-visual-design) | 2026-12-13 | [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only) | Icon wheel and visual design | Assignment 4 launcher |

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

## M4B-A5 - Android launcher integration

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Prompts** 1–4, 8–9, 18, 25 in the [session record](#achievement-tracker-session-record)

**Technique record** [M4B-A5](ML4B-AI-Technique-Log.md#m4b-a5---android-launcher-integration)

**Task** Move the individual As4 project into the team repository and return personal progress from the Android app.

**AI output summary** Codex found the existing launcher, kept it as a standalone Gradle build and added a caller check and a confirmation dialog for the Android activity result.

**Student decision** The student asked for two tabs, paused and resumed the move, requested phone installs and reported white text on a white dialog. They specified a blue panel with white text.

**Implemented result** [Launcher setup](../../../../launchers/artiom_achievements/README.txt) and the main Android activity in ba13e59c. The dialog contrast changed in bb3982b2.

**Verification** The first build reused conflicting Windows drive paths. Codex rebuilt with incremental compilation disabled. An emulator guest round trip returned zero trips and seven locked badges. Both apps installed on the connected phone, where Codex checked the dialog colors.

**Limitations** The Android handoff was exercised. The JS launcher compiled, but this session did not implement a web responder.

## M4B-A6 - Leaderboard data and nicknames

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Prompts** 5–7, 16–21, 24 in the [session record](#achievement-tracker-session-record)

**Technique record** [M4B-A6](ML4B-AI-Technique-Log.md#m4b-a6---leaderboard-data-and-nicknames)

**Task** Rank registered accounts across nine categories while keeping guest progress personal.

**AI output summary** Codex proposed a top 20 with shared ranks, plus the caller outside the top 20. It used saved completed trips, route duration and badge awards, then added profile nicknames.

**Student decision** The student requested transport filters, time and trip totals, required an account to rank, questioned numbered labels and explicitly requested nicknames. They ran the SQL and returned results.

**Implemented result** [Initial query](../../../../supabase/migrations/20261213120000_achievement_tracker.sql) and [nickname migration](../../../../supabase/migrations/20261213190000_leaderboard_nicknames.sql) in ba13e59c and 87bc51ed. The guest notice was added in ff041d47.

**Verification** The student supplied two SQL results. Codex tested ties, mode totals, missing names and exclusion of anonymous participants in a disposable PostgreSQL fixture. Launcher tests cover old and new responses.

**Limitations** Guests can view nicknames but cannot rank. Time measures route duration. The returned SQL output does not establish how every account renders on a phone.

## M4B-A7 - Icon wheel and visual design

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Prompts** 5, 10–16, 20, 22–23 in the [session record](#achievement-tracker-session-record)

**Technique record** [M4B-A7](ML4B-AI-Technique-Log.md#m4b-a7---icon-wheel-and-visual-design)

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

## Artiom Sova and recovered Codex sessions

The session links open in the local Codex app. Selected prompts appear in their original order. The linked pull requests show the resulting changes. A session can cover several files and contributors, so its presence alone cannot establish line ownership.

| Entry | Dates in 2026 | Codex session | Work |
| --- | --- | --- | --- |
| [M4B-A8](#m4b-a8) | 11–13 Dec | [Codex 01a2671b](codex://threads/01a2671b-91d6-7c72-bc7d-a76e521e9d0b) | Phone navigation and achievement integration |
| [M4B-A9](#m4b-a9) | 13 Dec | [Codex 01a26755](codex://threads/01a26755-cee7-7bd2-b492-ad1727a56718) | Final design and contribution accounting |
| [M4B-A10](#m4b-a10) | 13 Dec | [Codex session](codex://threads/01a271be-5d82-7420-9625-0e976bbd8ffd) | Split oversized source files and document responsibilities |

Artiom subsequently specified separate component estimates for both phases in [M4B-A9](#m4b-a9). The earlier launcher records M4B-A5 through M4B-A7 refer to the same launcher contribution counted once in the [README](../../../README.md#milestone-4---code-contribution).

### M4B-A8

**Phone navigation and achievement integration** · Artiom Sova · 11–13 Dec 2026 · [Codex 01a2671b](codex://threads/01a2671b-91d6-7c72-bc7d-a76e521e9d0b)

Artiom selected Center Bounce from the M4B-A2 prototype, requested phone layout changes and specified the Compass GO label.

**AI output summary**

Codex worked on phone navigation, panel gestures and the achievement overlay. The session also references compact layout tests.

**Implementation evidence**

[#141](https://github.com/NewWaveOwl/RNDTransitMTL/pull/141), [#142](https://github.com/NewWaveOwl/RNDTransitMTL/pull/142), [#143](https://github.com/NewWaveOwl/RNDTransitMTL/pull/143) · PhoneNavigation.kt, AchievementUnlockOverlay.kt and CompactPhoneLayoutTest.kt. [Technique record](ML4B-AI-Technique-Log.md#m4b-a8)

<details>
<summary>Selected user prompts in order</summary>

~~~~~text
commit preveius chges , and bring UI thius UI changes to androind and WEB part for phones | commit | Also as a rule Expand navigation / Profile should be on the topest layrr so oit will alway over any other UI ellemt
~~~~~

~~~~~text
the whole scren of Setings history, prifle can be scrolabe. Ex righn ow when u scrool up o n this screens scroll up to white box on top I wint  so the connt can go to the top the scrren and dinmic wilsl will staty on top layer | 2) allow wile the app  Finding ur current postion to move the map and intrect with app ( or it will breake current lcoation finder?)
~~~~~

~~~~~text
aslo wehn the user on the profile page when u tap ones the profeil circle it  exapnds
~~~~~

~~~~~text
Implement a global achievement unlock animation in RND Transit.

REFERENCE
Open the following interactive prototype and select “Center Bounce”:
K:\CLASSES 26 FALL\APP_DEV\PRJ\Achievement previews.html

Use this animation as the visual and motion reference.

Figma:
https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=86-9
https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=9-2

1. GLOBAL BEHAVIOR

- Trigger automatically whenever a user earns a new achievement.
- Display as an overlay above the current screen, regardless of which screen is open.
- Preserve the current screen, navigation state and user interaction.
- Respect status bar and safe-area insets.
- Support all existing achievements.
- Queue multiple simultaneous unlocks and play them sequentially.
- Prevent duplicate notifications for previously earned achievements.

2. ANIMATION SEQUENCE

Phase 1 — Drop and bounce (0–544 ms)
- Only the circular achievement icon drops from above the screen.
- Position it at the exact horizontal center of the screen.
- Initially display the achievement in grayscale.
- Apply a smooth, playful bounce with a small overshoot.
- Start confetti on landing, using the existing trip completion celebration animation.

Phase 2 — Color reveal (544–984 ms)
- Gradually fill the grayscale achievement with its original colors from bottom to top.
- Use a smooth vertical clipping-mask animation.
- Keep the achievement centered during the entire color reveal.
- Hold the fully colored badge briefly for 80 ms.

Phase 3 — Slide left (1064–1320 ms)
- Smoothly move the colored achievement horizontally to the left.
- Keep its vertical position fixed.
- Leave enough room for the achievement name and percentage.

Phase 4 — Expand notification (1320–1725 ms)
- Expand a white, fully rounded oval from behind the achievement toward the right.
- Keep the achievement anchored on the left.
- Smoothly reveal the text as the oval expands.
- Use a subtle elevation shadow.
- No borders, outlines or decorative rings.

Phase 5 — Display
- Keep the completed notification visible for approximately 3 seconds.

Phase 6 — Dismiss
- Slide the entire notification upward and off-screen while fading out over 300 ms.
- Automatically display the next queued achievement, if applicable.

3. VISUAL DESIGN

Follow the existing RND Transit design system.

- White notification background.
- Dark teal achievement name (#25454C).
- Blue uppercase label (#0076B3).
- Existing LINE Seed JP typography.
- Existing achievement artwork and original colors.
- Existing green earned checkmark.
- Fully rounded corners.
- Subtle shadow without borders.
- Approximately 88 dp notification height.
- Approximately 16 dp horizontal screen margins.
- Responsive sizing for different screen widths.

Notification content example:

   [Icon]  ACHIEVEMENT UNLOCKED
           First trip
           78% of users earned this

Use the actual achievement name and percentage from the existing achievement data. Handle unavailable statistics gracefully.

4. CONFETTI

Reuse the existing trip completion celebration implementation:
ArrivalCelebration.kt

Match its particle colors, shapes, movement, rotation and fading. Adapt its positioning to the achievement overlay.

5. DEBUG MODE — DOUBLE-TAP PREVIEW

IMPORTANT: Implement this feature for debug builds only.

- Open Profile → Achievements.
- Double-tap any achievement icon to replay its complete unlock animation.
- Support both earned and locked achievements.
- Display the selected achievement’s actual artwork, name and percentage.
- Always start the preview in grayscale and play the complete animation sequence.
- Allow unlimited replays.
- Preserve existing single-tap achievement behavior.
- Use proper double-tap gesture detection.
- Debug previews must never unlock an achievement, modify progress, write to the database, affect statistics or mark a real notification as consumed.
- Disable this double-tap functionality entirely in release builds.

6. IMPLEMENTATION

- Inspect the existing project architecture before making changes.
- Implement a reusable global achievement notification component.
- Reuse existing achievement models, repository, artwork, theme, typography and animation utilities.
- Use the existing Compose Multiplatform architecture and support the project's target platforms.
- Connect real achievement unlock events and debug previews to the same animation component.
- Avoid triggering animations during initial achievement loading, login, synchronization or recomposition for achievements already earned.
- Ensure proper lifecycle handling and cancellation.
- Respect reduced-motion accessibility settings.
- Avoid unrelated UI and architectural changes.

7. VERIFICATION

Verify the following:
- Animation works over Map, Compass, Profile, Settings and trip screens.
- Badge drops at the exact horizontal center.
- Grayscale-to-color fill completes before moving left.
- White oval expands toward the right.
- Long achievement names fit correctly.
- Confetti matches the trip completion celebration.
- Multiple achievements are queued correctly.
- Debug double-tap works for every achievement.
- Debug previews do not modify persistent data.
- Release builds exclude the debug gesture.
- Existing achievement functionality continues to work.

Implement the feature completely, run the relevant builds and tests, and report the changed files and verification results.
~~~~~

~~~~~text
add some moontum for  draging the mains scren stepp settings | Then Create several PRs one for UIcahnges taht will close these issuues : https://github.com/NewWaveOwl/RNDTransitMTL/pull/140 and https://github.com/NewWaveOwl/RNDTransitMTL/issues/130  and https://github.com/NewWaveOwl/RNDTransitMTL/issues/126 ( SPLIT THIS PR on two Achviments UI update and global UI changes | then PR taht will clsoe this https://github.com/NewWaveOwl/RNDTransitMTL/issues/126 | in the end PRs sohuld trasner all achnges to main
~~~~~

~~~~~text
Bring back go button to the Compass-> so whnuopen insted of Genrate compas trip it JUST GO button | aslo reveiw takes jimmes cahnges from comaps he proeposes and add them to current bracnh so there will be no conflcit | 2) added same momentum u added to the mains scrren settings to Preview info box and the Actual trip box and fiding trip box  | updaed the peorepre PR to incldue this cahnges
~~~~~

</details>

### M4B-A9

Artiom revised his launcher estimate after accounting for his original design. He assigns 50% of launcher effort to himself and 50% to AI. For web and app UI, he estimates 52% human and 48% AI based on his design work. He attributes backend and Supabase, main app tests, and other client logic and integration entirely to AI. The README includes backend and Supabase in its weighted subtotal and excludes the other two categories.

**Final design and contribution accounting** · Artiom Sova · 13 Dec 2026 · [Codex 01a26755](codex://threads/01a26755-cee7-7bd2-b492-ad1727a56718)

Artiom requested a final design document and supplied the 52% human and 48% AI effort estimate. His initial estimate assigned both launcher and cleanup work entirely to AI. He later revised the launcher estimate to include design work.

**AI output summary**

Codex compared the app and Figma references, produced the illustrated PDF, counted Git additions and recovered prior Codex sessions. Earlier estimates assigned unlogged work to the student. The recovered records show AI involvement in several of those tasks, so the README uses the overall student estimate.

**Implementation evidence**

[#151](https://github.com/NewWaveOwl/RNDTransitMTL/pull/151) · README.md and docs/MainDesignDoc.md. [Technique record](ML4B-AI-Technique-Log.md#m4b-a9)

<details>
<summary>Selected user prompts in order</summary>

~~~~~text
can you do Final updated version of design document to repsertn curretn projerxct  | i can give also figam links  https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=9-2 and https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=9-2 htt ps://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=1-19 https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=86-9
~~~~~

~~~~~text
wher i can see the pdf file?
~~~~~

~~~~~text
create A Pr ot main with this pdf disdin odc and md one
~~~~~

~~~~~text
Milestone 3 - Code Contribution add tabel for milstone 4 and for me Put Artiom -> all lines i aded and acrroding to Ai ligh many i aded with AI Befereo adding tabel propose it in the caht
~~~~~

~~~~~text
| Contribution | Lines added | Artiom | AI |
|---|---:|---:|---:|
| Live GPS tracking, return journeys and planner controls | 8,359 | TBD | TBD |
| Code cleanup and architecture refactoring | 9,945 | TBD | TBD |
| Responsive web UI and profile achievements | 4,004 | TBD | TBD |
| Trip generation improvements and guest limits | 717 | TBD | TBD |
| Release fixes and quality-of-life improvements | 5,378 | TBD | TBD |
| Phone navigation and trip actions | 1,933 | TBD | TBD |
| Achievement unlock animations | 1,169 | TBD | TBD |
| Compact mobile layouts | 717 | TBD | TBD |
| Achievement Tracker launcher and leaderboard | 2,738 | TBD | TBD |
| Milestone 4a subtotal | 28,403 |  |  |
| Milestone 4b subtotal | 6,557 |  |  |
| Total code contributions | 34,960 |  |  |
| Documentation, resources and other files | 3,149 |  |  |
| Total lines added | 38,109 |  |  |  LAucnher can be 100% AI | Code cleanup and architecture refactoring Ai 100 % | Release fixes and quality-of-life improvements Human evrith that is not lgged | Live GPS tracking, return journeys and planner controls bakebdnd 100% ai the feont ed part 100 % human if not Ai logged | Release fixes and quality-of-life improvements 100% HUman if not ai logged -> apl;ly this ligic fo r the rest
~~~~~

~~~~~text
make it 48 AI 52 Human ( and for mising find and IA loog chats in cideex or chat GPT)
~~~~~

~~~~~text
https://github.com/NewWaveOwl/RNDTransitMTL/pull/151 ok push this to PR with AI logs and readme update /e/t/c
~~~~~

</details>

**Follow-up on component estimates**

~~~~~text
make so we Have UI code | Backend lines of code | TLAuchcer App 50% as it was wrritn  by based on my design it 50% AI | WEb Desing Based on my mocups so 50/50%% ai |
~~~~~

Codex grouped the same Git additions by component and updated the README to distinguish the standalone launcher from the full integration PR.

**Follow-up on tests and backend attribution**

~~~~~text
Main app tests 100 % AI exluded from funa count | Other client logic and integration 100 % ai exluded | Shared and native UI web and app  52 % human |  rpovided upadted table
~~~~~

~~~~~text
doe it refelct the AI logs?
~~~~~

~~~~~text
tests could 100% can be  AI writeen
~~~~~

~~~~~text
Backend and Supabase can be 100% too
~~~~~

Artiom assigned 100% AI to all 4,024 backend and Supabase additions. The
23,516-line subtotal includes those additions. The separate 19,492-line
scenario shows the effect of excluding them. Neither calculation establishes
course eligibility for an exclusion.

### M4B-A10

**Source organization and comments** · Artem Sova (Git author) · 13 Dec 2026 · [Codex session](codex://threads/01a271be-5d82-7420-9625-0e976bbd8ffd) (app only)

The student asked for advice before authorizing edits. The session falls within
the 1–14 December Milestone 4b sprint. No issue number or attachments were supplied.

**Full prompts in order**

~~~text
do review of main  and lets do this lets insure  that our code propeole seprated  it doesn not have big blocks of code and big fucntion jsut create  aseepprate files for fro big and part s og gig funtions | is good ide reply before doing?
~~~

~~~text
the  file bigger then 500 lines of cdoe should be pslitted it sggod ide? alos add eexplicit comemts
~~~

~~~text
do it
~~~

~~~text
ai logg and cr3aea ap PR to main
~~~

**AI output summary and suggestion**

Codex recommended splitting files by responsibility, reviewing functions above
60 lines and commenting on state ownership, side effects and cancellation.
It proposed working on a separate branch and recording the guidance in `AGENTS.md`.

**Student decision**

The student specified the 500-line threshold and explicit comments, authorized
implementation, then requested the AI logs and a pull request to `main`.

**Implemented result**

Codex performed the edits and ran checks in a separate worktree.
[Commit acdf6f84](https://github.com/NewWaveOwl/RNDTransitMTL/commit/acdf6f84)
split all 14 oversized files. The planner entry file went from 1,193 lines
to 286. Separate files now handle proposal actions, location effects, UI
state and screen selection. The branch also separates trip history, account
setup, route validation, camera controls and test fixtures.

**Verification and limits**

Codex counted 570 passing shared JVM tests and 94 passing backend tests.
Three live routing tests skipped because `RND_LIVE_OTP_URL` was unset.
The shared Android, JavaScript and WebAssembly targets compiled. Both group
SQL tests passed in PGlite after all migrations. Offline STM and Exo fixtures
passed with separately downloaded Java dependencies. The final source scan
found no file above 500 lines. Some functions remain above 60 lines.
Student testing and personal assessment are [Not documented].

[Technique record and reflection](ML4B-AI-Technique-Log.md#m4b-a10)
