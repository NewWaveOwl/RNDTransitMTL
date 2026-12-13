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

