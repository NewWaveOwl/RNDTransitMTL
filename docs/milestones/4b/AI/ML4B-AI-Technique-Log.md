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
