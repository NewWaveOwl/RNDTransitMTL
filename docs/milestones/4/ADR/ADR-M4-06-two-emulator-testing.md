# ADR-M4-06: Test group features on two emulators with a slower group simulation

- **Date:** 2026-11-29
- **Status:** Accepted
- **AI tool:** Claude Code (Claude Opus 5.5)
- **Session(s):** `04a3f174-6d6a-4fbc-addc-b78f581c47f1` (2026-11-29); see AI log entry M4-A6

## Context
The student refused to open PRs on untested features, but testing #90 with two people outdoors needs two
phones. Trip simulation existed (the logo's debug menu) but plays a whole trip in 10 s.

## Decision
One member moves with trip simulation while the other stays put. With simulation on, the app shares the
simulated position along the route (labeled "simulated"). The test uses two Android emulators (a second
virtual device, `Medium_Phone_B`, was created), and group trips play over 3 minutes instead of 10 s. The
outdoor test with real phones stays manual and is still to do.

## AI involvement
| Time | Prompt (verbatim) | What the AI did |
|---|---|---|
| 12:47 | "[...] I dont want to open a pr on untested features. [...] Maybe you can suggest a simulation so that i dont have to all of that, but i think at the end of the day a manual test will still be required" | Proposed sharing the simulated position and the desktop app as the second member. |
| 12:53 | "[...] q2. yes i like that idea so that one user moves and the other stays behind. This will prove most of the feature works. [...]" | Added the task to the #90 plan and wrote `docs/milestones/4/testing/90-two-member-test.md`. |
| 14:27 | "so currenlt ythe desktop version seems a bit broken, since the map isnt even a real one its the picture one.So i think we just run two emulators" | Tried a second read-only instance (refused by the emulator), then created a second virtual device. |
| 14:53 | "the simulation is too fast so B was always at the start and then disappeared [...]" | Added a playback duration to `ActiveTripSimulation`: 3 minutes for group trips. |

## Alternatives considered
- **The desktop app as the second member**: rejected by the student (bundled picture map, no live map).
- **A phone plus an emulator**: the phone's USB debugging authorization failed during the session.

## Consequences
- **Files affected:** `ActiveTripSimulation.kt`, `CurrentTripScreen.kt`, `GroupLocationFeed.kt`, `RoutePosition.kt`, the testing guide.
- **Positive:** one person can check most of the feature at a desk.
- **Negative / risks:** two emulators are heavy for this PC (they were later stopped for low memory) and their networking was unreliable; real GPS and the outdoor test remain unverified.

## Student verification
> TO BE COMPLETED BY THE STUDENT. The AI must not fill this section.
- What I checked or tested myself:
- What I changed in the AI's output:
- What I understand and could explain without AI:
