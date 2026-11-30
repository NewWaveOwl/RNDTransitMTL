# ADR-M4-03: Share only each member's latest position, readable only by current members

- **Date:** 2026-11-29
- **Status:** Accepted
- **AI tool:** Claude Code (Claude Opus 5.5)
- **Session(s):** `04a3f174-6d6a-4fbc-addc-b78f581c47f1` (2026-11-29); see AI log entry M4-A6

## Context
#90 (ML4-02.S3) asks for labeled, moving markers for other members, a stale state for old positions, and
"Restrict visibility to current group members and remove departed members", using the server.

## Decision
A `group_member_locations` table holds **one row per member: their latest position** (no history), with
an accuracy and a `simulated` flag. Row security lets only current members read it; writes go through
`share_location` (only for a member on the open group's current trip who hasn't finished) and
`stop_sharing_location`. The row is deleted when the member finishes, stops sharing or leaves, and all
rows go when the group ends. Positions are sent automatically on the group trip, with Stop sharing / Share
again; a marker turns stale after 60 s without an update.

## AI involvement
| Time | Prompt (verbatim) | What the AI did |
|---|---|---|
| 12:53 | "gate 1 trip sim: q1 yes i meant that menu q2. yes i like that idea so that one user moves and the other stays behind. [...] Gate 1 #90: all defaults." | Took the defaults it had proposed at Gate 1 (90.Q1–Q5), including this table design, and wrote the plan. |
| 13:00 | "i approve. Make sure to do commits. [...]" | Implemented the migration, SQL test §11–12 (with break-and-restore checks), repository, ViewModel and markers. |
| 13:22 | "fix 1-3. For 4, [...] Accept 5" | Fixed a race where a send landing after Stop wrote the position back (finding 1). |

## Alternatives considered
- **A private Realtime broadcast channel** (nothing stored): offered at Gate 1, not chosen because it's harder to restrict to members and to test.

## Consequences
- **Files affected:** `20261129190000_group_member_locations.sql`, `groups.sql`, `GroupRepository.kt`, `SupabaseGroupRepository.kt`, `MemberLocation.kt`, `GroupLocationsViewModel.kt`.
- **Positive:** no location history is kept; visibility is enforced by the database and tested.
- **Negative / risks:** staleness compares server time with the device clock (accepted at Gate 3).

## Student verification
> TO BE COMPLETED BY THE STUDENT. The AI must not fill this section.
- What I checked or tested myself:
- What I changed in the AI's output:
- What I understand and could explain without AI:
