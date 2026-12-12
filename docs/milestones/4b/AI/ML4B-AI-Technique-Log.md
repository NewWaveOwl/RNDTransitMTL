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
