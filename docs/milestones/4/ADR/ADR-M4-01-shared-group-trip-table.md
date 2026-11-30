# ADR-M4-01: One shared group trip, with each member's History pointing to it

- **Date:** 2026-11-27
- **Status:** Accepted
- **AI tool:** Claude Code (Claude Opus 5.5)
- **Session(s):** the #88/#89 planning session on another PC ([Not documented] session ID); see AI log entry M4-A5

## Context
#88 (ML4-02.S1) needs members of a group to share one trip ID, and #49 asks to "keep individual trips
independent and save each member history". The question was where a group trip's route lives.
See [ML4-AI-Decision-Log.md, M4-A5](../AI/ML4-AI-Decision-Log.md#m4-a5---live-groups-through-the-mcgill-portal-r-piv-pipeline-88-89).

## Decision
The route is stored once in `group_trips`. Each member who takes the trip gets their own `trips` row
(their status, times, edits and review) that stores no route and points to the shared trip through
`trips.group_trip_id`. A `group_trip_participants` table records who started it, so History can still
read the route and the team after someone leaves the group (option A).

## AI involvement
| Time | Prompt (verbatim) | What the AI did |
|---|---|---|
| 2026-11-27 | "q1. Since the mpa markers will need it lets do the alternative. q2. Isnt it a better design to have a group trip table and the history can read trips for that table. Each user that partcipated will have an etry in their history that points to the shared group trip. Lets discuss this. The rest default." | Agreed with the shared table; explained that per-member state still needs each member's own row; offered A (route only in `group_trips`) and B (keep a copy); recommended A. |
| 2026-11-27 | "A" | Wrote the #88/#89 plans with option A, and added `group_trip_participants` after correcting its own earlier claim. |

## Alternatives considered
- **B: copy the route into every member's `trips` row.** Simpler reads, but duplicated data and no single shared trip identity.
- **No shared table (the AI's first plan).** The student proposed the shared table instead.

## Consequences
- **Files affected:** `supabase/migrations/20261127200000_create_groups.sql`, `SupabaseTripRepository.kt`, `TripDto.kt`, `Trip.kt`.
- **Positive:** one route per group trip; History, #89's "Travelled with" and #90 all key on `group_trip_id`.
- **Negative / risks:** History reads embed `group_trips`, so the migration had to be applied before the app could read History (it was, on 2026-11-29).

## Student verification
> TO BE COMPLETED BY THE STUDENT. The AI must not fill this section.
- What I checked or tested myself:
- What I changed in the AI's output:
- What I understand and could explain without AI:
