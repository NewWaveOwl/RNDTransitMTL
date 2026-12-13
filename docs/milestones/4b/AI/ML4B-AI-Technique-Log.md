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



## M4B-A3 - Android launcher integration

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Decision record** [M4B-A3](ML4B-AI-Decision-Log.md#m4b-a3---android-launcher-integration) and [prompts 1–4, 8–9, 18, 25](ML4B-AI-Decision-Log.md#achievement-tracker-session-record)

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

## M4B-A4 - Leaderboard data and nicknames

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Decision record** [M4B-A4](ML4B-AI-Decision-Log.md#m4b-a4---leaderboard-data-and-nicknames) and [prompts 5–7, 16–21, 24](ML4B-AI-Decision-Log.md#achievement-tracker-session-record)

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

## M4B-A5 - Icon wheel and visual design

**Contributor** Artem Sova (Git author)

**Date** 2026-12-13

**Conversation** [Codex session](codex://threads/01a27051-7164-7ba0-920a-aca1165238a3) (app only)

**Decision record** [M4B-A5](ML4B-AI-Decision-Log.md#m4b-a5---icon-wheel-and-visual-design) and [prompts 5, 10–16, 20, 22–23](ML4B-AI-Decision-Log.md#achievement-tracker-session-record)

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
