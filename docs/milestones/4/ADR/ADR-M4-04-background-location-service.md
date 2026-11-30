# ADR-M4-04: Keep sharing in the background with an Android location foreground service

- **Date:** 2026-11-29
- **Status:** Accepted
- **AI tool:** Claude Code (Claude Opus 5.5)
- **Session(s):** `04a3f174-6d6a-4fbc-addc-b78f581c47f1` (2026-11-29); see AI log entry M4-A6

## Context
The #90 review listed "no sharing while the app is in the background" as out of scope. The app's
location session stopped collecting when the app went to the background.

## Decision
While a real position is shared on a group trip, Android runs `GroupTripLocationService`, a foreground
service of type `location` with an ongoing "Sharing your location with your group" notification, and the
location session keeps collecting after the app stops. It stops with Stop sharing, when the trip ends,
or under trip simulation. It's started while the app is open, so no "allow all the time" permission is
needed; Android 13+ asks for the notification permission.

## AI involvement
| Time | Prompt (verbatim) | What the AI did |
|---|---|---|
| 13:22 | "fix 1-3. For 4, make it so that it continues trackign in the background, as people wont always be walkign with their phones on. Accept 5" | Found that collection stopped at `ON_STOP`; built the service, the `BackgroundTracking` hook and the manifest entries; recorded a scope change in the plan. |
| 15:42 | "the notification is there but the rest i didnt test, defer it for after. [...]" | Logged the rest of the background test as deferred. |

## Alternatives considered
- **Keep it out of scope** (the review's suggestion), rejected by the student.
- **Background location permission ("allow all the time")**: not needed, because the service starts while the app is open.

## Consequences
- **Files affected:** `GroupTripLocationService.kt`, `BackgroundTracking.kt`, `AndroidPlannerMapSession.kt`, `AndroidTransitMap.kt`, `GroupLocationFeed.kt`, `androidApp/src/main/AndroidManifest.xml`.
- **Positive:** members can walk with the phone in a pocket.
- **Negative / risks:** sharing doesn't restart if Android kills the app or it's swiped away; only the notification has been checked so far (on an emulator).

## Student verification
> TO BE COMPLETED BY THE STUDENT. The AI must not fill this section.
- What I checked or tested myself:
- What I changed in the AI's output:
- What I understand and could explain without AI:
