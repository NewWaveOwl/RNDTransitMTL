# ADR-M4-05: Reread the group and positions on a schedule, not only on Realtime

- **Date:** 2026-11-29
- **Status:** Accepted
- **AI tool:** Claude Code (Claude Opus 5.5)
- **Session(s):** `04a3f174-6d6a-4fbc-addc-b78f581c47f1` (2026-11-29); see AI log entry M4-A6

## Context
#88 chose Supabase Realtime for live updates. In the two-emulator desk check, joins, the shared trip and
positions appeared late, and logcat showed the Realtime websocket dropping every 15–30 s ("Heartbeat
timeout", "Connection reset"). Realtime also can't filter DELETE events, so a member leaving or stopping
may produce no signal.

## Decision
Keep Realtime, but also reread on a schedule (`withPeriodicRefresh`): positions every 2 s and the group every
5 s. Positions are sent every 2 s (was 5 s at Gate 1) or after 10 m of movement.

## AI involvement
| Time | Prompt (verbatim) | What the AI did |
|---|---|---|
| 13:22 | "fix 1-3. [...]" | Added 15 s / 30 s fallback rereads for review findings 2–3 (DELETE events). |
| 15:04 | "[...] I think we shoudl also poll the server more often because its taking a bit too long to update the position" | Found the websocket drops in logcat; shortened the intervals to 2 s / 5 s and the send interval to 2 s. |
| 15:14 | "yea it says cant reach server error a lot and is taking even longer now. Did something happen on the server" | Checked the server (about 40 ms responses, no errors) and found emulator B's connections stuck in `SYN_SENT`. |

## Alternatives considered
- **Realtime only** (the #88 design): not reliable enough on its own here.
- **Polling only, without Realtime**: not proposed; Realtime still speeds things up when it holds.

## Consequences
- **Files affected:** `GroupChangeSource.kt`, `SupabaseGroupRepository.kt`, `MemberLocation.kt`, `PeriodicRefreshTest.kt`.
- **Positive:** updates arrive within about 2–5 s even when Realtime drops.
- **Negative / risks:** about one small request per second per member; the cause of the Realtime drops was not found (possibly the emulators).

## Student verification
> TO BE COMPLETED BY THE STUDENT. The AI must not fill this section.
- What I checked or tested myself:
- What I changed in the AI's output:
- What I understand and could explain without AI:
