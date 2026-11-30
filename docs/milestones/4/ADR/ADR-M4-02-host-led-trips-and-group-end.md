# ADR-M4-02: Only the host starts trips; the group ends when everyone has finished

- **Date:** 2026-11-29
- **Status:** Accepted
- **AI tool:** Claude Code (Claude Opus 5.5)
- **Session(s):** `04a3f174-6d6a-4fbc-addc-b78f581c47f1` (2026-11-29); see AI log entry M4-A6

## Context
After groups worked end to end (#88), the student found that members could still start their own trips,
and that nothing happened when the group trip was over.
See [ML4-AI-Decision-Log.md, M4-A6](../AI/ML4-AI-Decision-Log.md#m4-a6---finishing-88-89-and-90-live-groups-group-details-live-map-markers).

## Decision
- In a group, only the host can start a trip. Members see "Waiting" on GO with a notice, and "Join trip" once the host shares one. Members can't start a return trip, and group trips offer no return.
- Each participant's app reports when their copy ends (completed or cancelled, including cancelled without saving) with `finish_group_trip`. The server closes the group with `closed_reason = 'trip_done'` once **every member still in the group** has finished. Someone who leaves stops counting; the host leaving ends the group at once (`host_left`).
- Each member's own copy stays in their History.

## AI involvement
| Time | Prompt (verbatim) | What the AI did |
|---|---|---|
| 11:28 | "[...] Also we should make so that when a user is in a group and they are not the party leader, they cannot start a trip and there should be an indication that they are j a group and waiting for the party leader to start the trip. But first lets fix the current issue" | Implemented the host-only rule in the planner (`plannerGroupGate`), moving the group state to the account level so the planner could read it. |
| 11:53 | "[...] For small gaps today: members cannot start a return trip, make it so that when the group trip is done it is saved to the history, the group is terminated and the app goes back to normal for everyone with the added entry in the history. [...]" | Proposed and built "the group ends when the host finishes", with members' copies saved to History. |
| 12:09 | "make it so that the trigger is when everyone finishes the trip actually. The host already has the option to force stop it whenever so make the trip only finish once everyone finishes it" | Rewrote the rule; the SQL test then caught that a member who hadn't started didn't count, so every member now counts. |
| 15:29 | "ok everything is working perfeclty. But now a member can finish the trip before the host. SO when the host cancels, it shows the trip as done for the member that finished it. [...]" | Explained this is by design (each trip is the member's own record); no change. |

## Alternatives considered
- **The group ends when the host finishes** (built first, then replaced by the student's rule).
- **Only participants who started count** (the first version of the student's rule; replaced after the SQL test showed a group could close before a member started).

## Consequences
- **Files affected:** `20261129180000_end_group_when_trip_done.sql`, `TogetherViewModel.kt`, `TransitOpeningScreen.kt`, `CurrentTripScreen.kt`, `TogetherContent.kt`, `supabase/tests/groups.sql`.
- **Positive:** nobody starts a new trip mid-group; the group ends cleanly for everyone.
- **Negative / risks:** a member who never starts holds the group open until they leave or the host leaves.

## Student verification
> TO BE COMPLETED BY THE STUDENT. The AI must not fill this section.
- What I checked or tested myself:
- What I changed in the AI's output:
- What I understand and could explain without AI:
