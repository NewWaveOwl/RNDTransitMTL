# AI Technique Log - Milestone 4b

See the [decision log](ML4B-AI-Decision-Log.md) for the AI usage count, the
session index, full prompts, and evidence. Personal judgments stay with the
student.

## M4B-A1 - Always show the trip name instead of an ID-like tag (#134)

**Contributor:** Caio
**Date:** 2026-12-11
**Conversation(s):** Claude Code session; [Conversation link needed]
**Decision record / full prompts:** [M4B-A1](ML4B-AI-Decision-Log.md#m4b-a1---always-show-the-trip-name-instead-of-an-id-like-tag-134)

| Field | Student record |
| --- | --- |
| Challenge addressed / context | Screens showed a `#abc` tag made from the trip ID instead of the trip name (Milestone 4b feedback, #134). |
| AI(s) used | Claude Code (Claude Opus 5.5), one session, no subagents. |
| Techniques deliberately used | None as a technique: the student decided the problem and the fix and used the AI as a faster search-and-replace across files. |
| Iterations | Four prompts: locate the badge, create the branch, find the remaining tag, apply the fix everywhere. |
| Debugging / refinement | The student made the first edit by hand, found one tag still showing, and asked where it came from. |
| Failed / rejected approaches | None. |
| Strategy changes | None. |
| Verification | Agent-run JVM tests for the affected screens passed. Full suite and in-app check pending. |
| Code impact | **0% AI usage (student statement).** Factual: 15 small edits across 14 files. |
| Time | [Student estimate needed] |
| Outcome | Trip name shown everywhere the ID tag was; changes uncommitted on `fix/134-show-trip-name`. |
| Productivity / learning reflection | Per the student: used the AI "to do it more quickly instead of manually going through every file." |

## M4B-A2 - Achievement unlock animation

**Contributor:** [Not documented]
**Date:** 2026-12-11 to 2026-12-12
**Conversation:** [Codex session](codex://threads/01a2688c-029f-7b63-a442-ae783c34ca9a) (app only)
**Decision record / full prompts:** [M4B-A2](ML4B-AI-Decision-Log.md#m4b-a2---achievement-unlock-animation)

| Field | Student record |
| --- | --- |
| Challenge addressed / context | Show an achievement and its rarity over any screen while leaving room for the title. |
| AI(s) used | Codex reviewed Figma and project assets, built a browser prototype and drafted a handoff for another agent. |
| Techniques deliberately used | [Student reflection needed] Observable actions included supplying examples, comparing previews and refining one design through follow-ups. |
| Iterations | Prompts 1–3 established the scope and preview location. Prompts 4–8 refined Center Bounce. Prompt 9 requested an implementation brief and debug replay. Prompt 10 requested documentation. |
| Debugging / refinement | The student questioned the initial left offset. Codex corrected the drop position and adjusted preview scaling after measuring a 0.2 px discrepancy on a narrow viewport. |
| Failed / rejected approaches | The initial screen-specific suggestions missed the global trigger. The student chose Center Bounce over the recommended Drop & Expand and removed the border. |
| Strategy changes | The student described the full sequence, then reversed the expansion direction so the badge could sit to the left of the text. |
| Verification | The student gave visual feedback. Codex inspected animation frames and measured alignment at 390 and 1100 px viewport widths in Chrome. |
| Code impact | Standalone HTML prototype. Assignment code percentage [Not documented]. |
| Time | [Student estimate needed] |
| Outcome | Five browser previews and a written implementation prompt. Debug double-tap replay is a requested app feature. |
| Productivity / learning reflection | [Student reflection needed] |

## M4B-A3 - Finish the Preferences screen: speeds, km/mi units and saved preferences (#127)

**Contributor:** Caio
**Date:** 2026-12-13
**Conversation(s):** Claude Code session `027b8114-7b15-4989-854a-56b9dcc4971b`; [Conversation link needed]
**Decision record / full prompts:** [M4B-A3](ML4B-AI-Decision-Log.md#m4b-a3---finish-the-preferences-screen-speeds-kmmi-units-and-saved-preferences-127)

| Field | Student record |
| --- | --- |
| Challenge addressed / context | Finish the Preferences screen (#127): walking and dash/running speeds in km/h, a km/mi switch applied across the app, and preferences saved to the account. |
| AI(s) used | Claude Code (Claude Opus 5.5), one session, no subagents. |
| Techniques deliberately used | [Student reflection needed] Visible in the prompts: asking for a design opinion before building (prompt 1), stating constraints (field size, one composable per file), and correcting the output in follow-ups (prompts 2 and 4). |
| Iterations | Prompt 1 design question; prompt 2 corrected what walk pace means; prompt 3 added the dash field and sizing; prompt 4 split composables; prompt 5 km/mi switch and saving; prompt 6 log, commit and PR, followed by the merge with `main`. |
| Debugging / refinement | The guest settings test broke once two switches existed and was fixed to find the switch by its label. After the merge, duplicate imports, two of main's tests and five wording mismatches were fixed. |
| Failed / rejected approaches | Walk pace as a pace preset (rejected in prompt 2). Several composables in one file (rejected in prompt 4). |
| Strategy changes | The preferences object grew from walk pace only to unit, language, walk and dash speeds. |
| Verification | Agent-run: all platform builds and `:shared:jvmTest` (545 tests) passed after the merge. In-app check pending. |
| Code impact | **65% AI / 35% human (student statement, given before the merge; backend excluded per the student).** Factual: commit `f8790df`, 51 files, +1289/-427, including the student's manual composable split. The merge conflict resolution (34 files) was done by the AI. |
| Time | 11:25 to 11:58 prompting (about 33 min), then about 15 min of agent-only merge work. |
| Outcome | Preferences screen finished; distances and speeds follow the km/mi choice; preferences saved to the account. PR to `main`. |
| Productivity / learning reflection | [Student reflection needed] |

## M4B-A4 - Bike speed shown in the pace badge, with the unit in the heading (#129)

**Contributor:** Caio
**Date:** 2026-12-13
**Conversation(s):** Claude Code sessions `b9234303-dc67-4ecf-9daa-44aca11791e5` and `027b8114-7b15-4989-854a-56b9dcc4971b`; [Conversation link needed]
**Decision record / full prompts:** [M4B-A4](ML4B-AI-Decision-Log.md#m4b-a4---bike-speed-shown-in-the-pace-badge-with-the-unit-in-the-heading-129)

| Field | Student record |
| --- | --- |
| Challenge addressed / context | The bike speed number inside the slider did not fit at the end of the track (#129). |
| AI(s) used | Claude Code (Claude Opus 5.5), no subagents. |
| Techniques deliberately used | None as a technique: questions to locate code and understand the unit setting, then a request to commit and open the PR. |
| Iterations | Four prompts: find the slider, create the branch, ask where km/mi applies, commit and open the PR. |
| Debugging / refinement | None by the AI on the design. One existing test was updated for the new heading and badge text. |
| Failed / rejected approaches | None. |
| Strategy changes | The student chose to include the km/mi branch so the unit shown follows the setting. |
| Verification | Agent-run: full JVM tests pass; all platform builds pass; new `BikeSpeedPanelUnitTest`. Device check pending. |
| Code impact | **0% AI / 100% human (student statement).** Factual: the student's change is 3 lines in `BikeSpeedPanel.kt`. The AI made the merge with #127, the two unit-aware strings, one test update and one new test. |
| Time | [Student estimate needed] |
| Outcome | Speed shown in the pace badge and unit in the heading, both following km/mi. PR to `main`. |
| Productivity / learning reflection | [Student reflection needed] |




## M4B-A5 - Android launcher integration

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Decision record** [M4B-A5](ML4B-AI-Decision-Log.md#m4b-a5---android-launcher-integration) and [prompts 1–4, 8–9, 18, 25](ML4B-AI-Decision-Log.md#achievement-tracker-session-record)

| Field | Student record |
| --- | --- |
| Challenge addressed | Move the individual As4 project into the team repository and return personal progress from the Android app. |
| AI tools | Codex. No delegated subagents in this session. |
| Techniques deliberately used | [Student reflection needed]. Observable pattern — providing project context and reporting a device-specific problem. |
| Iterations | The student asked for two tabs, paused and resumed the move, requested phone installs and reported white text on a white dialog. They specified a blue panel with white text. |
| Debugging and refinement | The original README described a result handler that was missing on main. The first dialog was unreadable on the phone. |
| Strategy changes | The student narrowed the visual problem to the confirmation panel. Codex set explicit foreground and background colors. |
| Verification | The first build reused conflicting Windows drive paths. Codex rebuilt with incremental compilation disabled. An emulator guest round trip returned zero trips and seven locked badges. Both apps installed on the connected phone, where Codex checked the dialog colors. |
| Code impact | [Student estimate needed] |
| Active time | [Student estimate needed] |
| Outcome | [Launcher setup](../../../../launchers/artiom_achievements/README.txt) and the main Android activity in ba13e59c. The dialog contrast changed in bb3982b2. |
| Productivity and learning | [Student reflection needed] |

## M4B-A6 - Leaderboard data and nicknames

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Decision record** [M4B-A6](ML4B-AI-Decision-Log.md#m4b-a6---leaderboard-data-and-nicknames) and [prompts 5–7, 16–21, 24](ML4B-AI-Decision-Log.md#achievement-tracker-session-record)

| Field | Student record |
| --- | --- |
| Challenge addressed | Rank registered accounts across nine categories while keeping guest progress personal. |
| AI tools | Codex. No delegated subagents in this session. |
| Techniques deliberately used | [Student reflection needed]. Observable pattern — returning SQL results to check assumptions. |
| Iterations | The student requested transport filters, time and trip totals, required an account to rank, questioned numbered labels and explicitly requested nicknames. They ran the SQL and returned results. |
| Debugging and refinement | The initial response omitted all names. The app could only display rider positions. One profile still lacked a usable name after migration. |
| Strategy changes | The student ran the SQL in the correct project when the connected account exposed another database. Codex added a filtered username field and a position fallback. |
| Verification | The student supplied two SQL results. Codex tested ties, mode totals, missing names and exclusion of anonymous participants in a disposable PostgreSQL fixture. Launcher tests cover old and new responses. |
| Code impact | [Student estimate needed] |
| Active time | [Student estimate needed] |
| Outcome | [Initial query](../../../../supabase/migrations/20261213120000_achievement_tracker.sql) and [nickname migration](../../../../supabase/migrations/20261213190000_leaderboard_nicknames.sql) in ba13e59c and 87bc51ed. The guest notice was added in ff041d47. |
| Productivity and learning | [Student reflection needed] |

## M4B-A7 - Icon wheel and visual design

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Decision record** [M4B-A7](ML4B-AI-Decision-Log.md#m4b-a7---icon-wheel-and-visual-design) and [prompts 5, 10–16, 20, 22–23](ML4B-AI-Decision-Log.md#achievement-tracker-session-record)

| Field | Student record |
| --- | --- |
| Challenge addressed | Compare launcher layouts and logos and make a moving carousel respond to the icon that the user touched. |
| AI tools | Codex and Figma AI for vector logo proposals. No delegated subagents in this session. |
| Techniques deliberately used | [Student reflection needed]. Observable pattern — comparing alternatives and refining animation through repeated feedback. |
| Iterations | The student compared blue and white versions, selected the original teal B, chose Compass Medal, requested slower motion and reported missed taps after the first fix. |
| Debugging and refinement | The first centered layout passed stationary checks, but the student still reported missed selections. The student preferred teal after comparing alternatives. |
| Strategy changes | Capture the initial touch relative to the moving icons, separate a drag from a tap and open the selected category after settling. The final tap duration is 820 ms and swipe settling is 700 ms. |
| Verification | Codex inspected Figma renders and connections. Timing tests sampled 30, 60, 90 and 120 Hz. On the phone an initial check was inconclusive. A repeat from a stable screen confirmed all five positions, including the star. |
| Code impact | [Student estimate needed] |
| Active time | [Student estimate needed] |
| Outcome | [Figma concepts](https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=605-5543), [logo board](https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=610-1576) and [wheel implementation](../../../../launchers/artiom_achievements/shared/src/commonMain/kotlin/com/example/achievementtracker/WheelMotion.kt). See bb3982b2, e00045fe, d6d8f2ab, ff041d47, 87bc51ed and 753b1a55. |
| Productivity and learning | [Student reflection needed] |

## Artiom Sova and recovered techniques

These entries describe the approach visible in the sessions. Personal learning and time per technique were not recorded here.

### M4B-A8

**Phone navigation and achievement integration** · Artiom Sova · 11–13 Dec 2026 · [Codex 01a2671b](codex://threads/01a2671b-91d6-7c72-bc7d-a76e521e9d0b)

Compare the selected prototype with the integrated overlay and check whether panel gestures interfere with navigation.

Codex worked on phone navigation, panel gestures and the achievement overlay. The session also references compact layout tests.

[Decision and prompts](ML4B-AI-Decision-Log.md#m4b-a8) · [#141](https://github.com/NewWaveOwl/RNDTransitMTL/pull/141), [#142](https://github.com/NewWaveOwl/RNDTransitMTL/pull/142), [#143](https://github.com/NewWaveOwl/RNDTransitMTL/pull/143)

### M4B-A9

Artiom revised his launcher estimate after accounting for his original design. He assigns 50% of launcher effort to himself and 50% to AI. For web and app UI, he estimates 52% human and 48% AI based on his design work. He attributes backend and Supabase, main app tests, and other client logic and integration entirely to AI. The README includes backend and Supabase in its weighted subtotal and excludes the other two categories.

**Final design and contribution accounting** · Artiom Sova · 13 Dec 2026 · [Codex 01a26755](codex://threads/01a26755-cee7-7bd2-b492-ad1727a56718)

Count additions independently of effort. Match sessions to commits, flag overlaps and retain the original prompt wording. The launcher work is documented in M4B-A5 through M4B-A7.

Codex compared the app and Figma references, produced the illustrated PDF, counted Git additions and recovered prior Codex sessions. Earlier estimates assigned unlogged work to the student. The recovered records show AI involvement in several of those tasks, so the README uses the overall student estimate.

[Decision and prompts](ML4B-AI-Decision-Log.md#m4b-a9) · [#151](https://github.com/NewWaveOwl/RNDTransitMTL/pull/151)

### M4B-A10

**Source organization and comments** · Artem Sova (Git author) · 13 Dec 2026 · [Codex session](codex://threads/01a271be-5d82-7420-9625-0e976bbd8ffd) (app only)

[Decision and full prompts](ML4B-AI-Decision-Log.md#m4b-a10)

| Field | Student record |
| --- | --- |
| Challenge | Separate planner, session, routing and testing responsibilities while preserving existing behavior. |
| AI used | Codex performed the audit, edits and checks. No subagents participated. |
| Techniques | The first prompt asked for advice before editing. The second supplied a measurable file limit and requested comments. Deliberate technique selection is [Student reflection needed]. |
| Iterations | Four prompts covered review, refinement, implementation and the log and PR request. |
| Debugging and rejected approaches | Protected fixture members exposed internal Kotlin types. Codex narrowed access and kept nested helpers private. A stack trace test depended on the old test class name. Codex changed the assertion to use the current class name and kept the redaction checks. |
| Strategy changes | Local edits on main led Codex to use an isolated worktree. Docker was unavailable, so Codex ran the SQL suites in PGlite. |
| Verification | Codex verified the 500-line limit, 664 passing tests, three skipped live checks, shared platform compilation, SQL suites and Java fixtures. Student verification is [Not documented]. |
| Code impact | The refactoring commit changed 49 files, including moved code and tests. Assignment percentage is [Student estimate needed]. |
| Time | [Student estimate needed] |
| Outcome | [acdf6f84](https://github.com/NewWaveOwl/RNDTransitMTL/commit/acdf6f84) split the 14 oversized files and added maintenance guidance. |
| Productivity and learning | [Student reflection needed] |
