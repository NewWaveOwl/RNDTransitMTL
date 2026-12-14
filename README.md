# RNDTransitMTL

RNDTransitMTL is a discovery app for Greater Montréal. Choose how much time you
have, how you want to travel, and where to start. The app finds a route to a
surprise destination so you can explore without planning the destination first.

Built with Kotlin Multiplatform, the current Android prototype combines a map-based
planner, real walking/cycling and transit routes, live GPS trip tracking, optional
round-trip and return journeys, Supabase account sign-in, persistent trips and
reviews, and History. Android is the primary development target; Desktop, Web, and
iOS targets are also included in the project.

The optional [Achievement Tracker](launchers/artiom_achievements/README.txt) Android
companion shows personal statistics, seven profile badges and a global leaderboard.

Caio’s [Travel Journal](launchers/caio_travel_journal/README.md) imports trip
history with your permission and lets you write notes on a calendar.

## What you can do

- Choose your starting point on the map or use your device location.
- Set your available time (5–360 minutes), one-way or round-trip mode, walking pace,
  cycling speed, transport choices, and transit zones.
- Preview route geometry, duration, distance, and transport modes before starting,
  or generate another destination from the same origin.
- See transit line details and departure estimates in the preview, including
  metro line colours when available.
- Follow coloured trip sections with live GPS tracking, jump filtering, location
  accuracy diagnostics, and expandable street/transit guidance (with opt-in trip
  simulation available via triple-tapping the RND Transit logo for Debug mode).
- Compare Fastest vs. Same-transport return routes after arrival on one-way trips.
- Save completed and cancelled trips to your account through Supabase, with local
  outbox recovery across restarts when offline.
- Rate trips across four questions, add comments or an image link, and revisit
  or edit reviews in History.
- Filter History, open trip details, edit saved trip information, or remove trips.

## Plan an adventure

1. Sign in or continue as a guest, confirm a starting point, and choose your trip preferences.
2. Press **GO**. The app searches for a reachable route close to your available
   time without exceeding it. Selected transport modes are allowed alternatives;
   walking connections are available for transit.
3. Review the proposal. **Generate another** keeps your starting point and looks
   for another destination; **Start Trip** keeps the route you accepted.
4. Follow the current section, next action, and live GPS position while travelling
   (or enable **Trip simulation** from the triple-tap logo Debug menu for demo playback).
5. On arrival, view trip statistics, optionally plan a return journey, or choose
   **Trip Review**, **Skip review — view history**, or **Plan another adventure**.
   Saved trips remain accessible in History for details and later reviews.

## Android availability

Developers can build and install the Android app from source (including APK builds)
using the [Android development guide](docs/AndroidDevelopment.md).

The current app requires Android 7.0 / API 24 or newer and internet access for
sign-in, maps, and remote trip generation. Remote trip generation requires a running
configured server. On that server, guests use a persisted Supabase anonymous session and can generate
five successful proposals per Montréal calendar day; signed-in accounts have no daily
allowance cap. Apply the permanent-account RLS migration before enabling anonymous
sign-ins in the server's Supabase project.

## Serve the production web planner

To enable CompassRemote links, set the `compass-remote-origin` meta tag in the served
`index.html` to the companion site's HTTPS origin. Set the companion's
`rnd-transit-origin` tag to the planner's HTTPS origin. With no companion origin,
the deployed planner opens normally and does not initiate a compass exchange.
Local debug builds on loopback still use port 8081 for CompassRemote.

To connect [Travel Journal](launchers/caio_travel_journal/README.md),
build the planner with the launcher's trusted HTTPS origin. Replace the example
host with the site that should receive trip history.

```sh
./gradlew :webApp:jsBrowserDistribution -PtravelJournalOrigin=https://journal.example.org
```

The build sets the `travel-journal-origin` meta tag. History is only
sent back to that origin, never to CompassRemote's. With no Travel Journal origin,
`#/history/confirm` opens the planner normally and shares nothing. Local debug
builds on loopback use port 8081, where Travel Journal's dev server runs. On
Android, only the `com.example.launcherapp_a4` app, signed with the same
certificate as RND Transit, receives the history.

| Action | Android ACTION_VIEW | Web planner fragment |
| --- | --- | --- |
| Open the planner | `rndtransit://launch/history` | `#/history` |
| Request history with consent | `rndtransit://launch/history/confirm` | `#/history/confirm` |

On Android, launch the confirmation URI for a result and read `resultData`
only on `RESULT_OK`. On web, read the URL-encoded result at
`#/callback?result=…` on the journal origin. Cancelling returns to the journal
without a payload. The reply starts with `RNDHISTORY` and appends one
`;endedAtMillis|C or X|title|from|to|transports|rating` record per saved trip,
newest first. C means completed and X means a retained cancellation.

From the repository root, build the web distribution and serve it with Caddy 2:

```sh
./gradlew :webApp:jsBrowserDistribution
caddy run --config webApp/Caddyfile
```

Open `https://localhost`. Caddy serves the distribution and forwards
`POST /v1/trips/generate`, including the user's bearer token, to the Kotlin
generation API at `127.0.0.1:18088`. For a public deployment, set `WEB_ADDRESS`
to the site's domain and enable `PUBLIC_API=true` with Supabase authentication
on the [generation server](backend/README.md). If that server is hosted elsewhere,
set `TRIP_API_UPSTREAM` to its HTTPS origin (e.g. `https://routing.example.org`).
Set `WEB_ROOT` if serving the built files from another directory. Webpack's
development proxy accepts `-PgenerationEndpoint` for local runs.

## Current prototype limits

Live GPS tracking is the default on Android, while Desktop and Web hosts without
a location adapter pause live progress unless **Trip simulation** is enabled in
Debug mode. Route timing and realtime estimates can change after a trip is
generated, and available transit routes depend on the server's imported schedules
and configured feeds.

Attraction checkboxes control the number of random exploration waypoints on round
trips, but verified POI ranking is not yet implemented. The Compass screen is a
demonstration UI; live compass navigation and the Together feature are not
implemented. Desktop and Web previews use sample trips unless connected to a
generation service.

Account trip and review storage requires a configured Supabase project with the
repository migrations applied. Cloud synchronization can fail when the network
or service is unavailable; check the app’s save status and retry feedback.

## Project documentation

- [Android development, APK builds and client tests](docs/AndroidDevelopment.md)
- [Backend setup, server updates and hosting](backend/README.md)
- [Routing rules and generation verification](backend/TripGeneration.md)
- [Live GPS tracking and debug trip simulation](docs/RunTripSimulation.md)
- [One-way, round-trip and return journeys](docs/ReturnTrips.md)
- [Location accuracy diagnostics and help](docs/LocationAccuracy.md)
- [Inactivity refresh behavior](docs/InactivityRefresh.md)
- [Design document and planned features](docs/MainDesignDoc.md)
- [Coding guidelines](docs/HowToWriteCode_InTheProject.md)
- [Team practices](docs/TeamPractices.md)
- [AI usage log index](docs/AI/README.md)

The trip/review flow originated in
[Artiom's Assignment 3 repository](https://github.com/NewWaveOwl/As3_APPDEV2_RND_Tranzit_Sova/tree/8b1b538)
and has since been integrated with the real-route backend.

## Milestone 3 - Code Contribution

| Contribution | Artiom | AI |
| --- | ---: | ---: |
| UI - original mock-ups and design | 7,312.41 (63%) | 4,294.59 (37%) |
| Other app logic, maps and integration | 3,039.24 (62%) | 1,862.76 (38%) |
| App tests | 606.34 (14%) | 3,724.66 (86%) |
| **Total code contributed excluding AI Level-Up** | **10,957.99 (52.6%)** | **9,882.01 (47.4%)** |
| **AI Level-Up - excluded from total** | **428.08 (8%)** | **4,922.92 (92%)** |

| Contribution (rough estimates) | Jimmy | AI |
| --- | ---: | ---: |
| UI - original mock-ups and design (history screen, compass screen, based on PREMADE MOCKUPS) | 50% | 50% |
| Supabase connection and setup | 60% | 40% |
| App tests (for supabase) | 0% | 100% |
| **Total Code contribution average** | **55%** | **45%** |

| Final split | Caio | Claude |
| --- | ---: | ---: |
| All code | 233 (44%) | 292 (56%) |
| Without the Settings UI code | 214 (60%) | 145 (40%) |
| Without the Settings UI code and the migration | 214 (65%) | 115 (35%) |

## Milestone 4 - Code Contribution

### Artiom Sova

| Contribution | Lines added |
| --- | ---: |
| Live GPS tracking, return journeys and planner controls (#111) | 8,359 |
| Code cleanup and architecture refactoring (#113) | 9,945 |
| Responsive web UI and profile achievements (#117) | 4,004 |
| Trip generation improvements and guest limits (#114) | 717 |
| Release fixes and quality-of-life improvements (#120, #121) | 5,378 |
| **Milestone 4a subtotal** | **28,403** |
| Phone navigation and trip actions (#141) | 1,933 |
| Achievement unlock animations (#142) | 1,169 |
| Compact mobile layouts (#143) | 717 |
| Achievement Tracker, leaderboard and main app integration (#149) | 2,738 |
| **Milestone 4b subtotal** | **6,557** |
| **Total code contributions** | **34,960** |
| Documentation, resources and other files | 3,149 |
| **Total lines added** | **38,109** |

Git counts additions across Artiom’s ten merged PRs, including tests, scripts and refactoring.
A line can count again if a later commit rewrites it. The totals exclude binary files.

#### Code additions by component

| Component | Lines added | Artiom effort | AI effort | Included in subtotal |
| --- | ---: | ---: | ---: | --- |
| Shared and native UI, layout and navigation | 16,976 | 52% | 48% | Yes |
| Web-specific UI and design | 1,700 | 52% | 48% | Yes |
| Backend and Supabase | 4,024 | 0% | 100% | Yes |
| Achievement Tracker launcher app | 816 | 50% | 50% | Yes |
| **Line-weighted subtotal** | **23,516** | **43.0%** | **57.0%** | |
| Main app tests | 8,128 | 0% | 100% | No |
| Other client logic, integration and build scripts | 3,316 | 0% | 100% | No |
| **Total code additions** | **34,960** | | | |

The two tables group the same additions by PR and by component. The launcher
count covers its own project, including tests. PR #149 also changed the main
app and database. Backend and Supabase include their own tests. Web-specific
UI covers web and browser presentation files, HTML and CSS. Components reused
across platforms appear under shared UI.

Artiom supplied the web mockups and the launcher design. The percentages
are his estimates of design and implementation effort. He attributes the
cleanup in #113 entirely to AI. Those changes already appear in the
component totals.

The subtotal weights each included estimate by its Git additions. Artiom
excluded main app tests and other client logic from this calculation.
If backend and Supabase also qualify for exclusion, the remaining 19,492
additions give a weighted estimate of 51.9% human and 48.1% AI. These
figures describe Artiom's accounting choices. Git records additions only.

[Milestone 4a decisions](docs/milestones/4/AI/ML4-AI-Decision-Log.md#artiom-sova-and-recovered-codex-sessions) · [Milestone 4a techniques](docs/milestones/4/AI/ML4-AI-Technique-Log.md#artiom-sova-and-recovered-techniques) · [Milestone 4b decisions](docs/milestones/4b/AI/ML4B-AI-Decision-Log.md#artiom-sova-and-recovered-codex-sessions) · [Milestone 4b techniques](docs/milestones/4b/AI/ML4B-AI-Technique-Log.md#artiom-sova-and-recovered-techniques)

## Milestone 3 screenshots

These Android captures show the implemented planner and trip flow. Trip playback
is simulated; some captures display a sample-trip label. Transit estimates show
the values at capture time.

| Planner and preferences | Route preview | Active trip |
| --- | --- | --- |
| <img src="screenshots/ml3/photo_2026-11-15_23-49-01.jpg" alt="Planner with current location, time budget, transport choices and walking pace" width="260"> | <img src="screenshots/ml3/photo_2026-11-15_23-48-52.jpg" alt="Route preview with coloured legs, duration, distance, metro lines and departure estimates" width="260"> | <img src="screenshots/ml3/photo_2026-11-15_23-48-56.jpg" alt="Active trip with current metro section, next action and remaining time and distance" width="260"> |

| Trip completion | Trip review | History |
| --- | --- | --- |
| <img src="screenshots/ml3/photo_2026-11-15_23-48-59.jpg" alt="Completed trip summary with review, history and plan another adventure actions" width="260"> | <img src="screenshots/ml3/photo_2026-11-15_23-48-37.jpg" alt="First of four review questions with a star rating and optional comment" width="260"> | <img src="screenshots/ml3/photo_2026-11-15_23-49-05.jpg" alt="Saved trip history with filters, details, review and remove actions" width="260"> |

<details>
<summary>Earlier milestone screenshots</summary>

These captures document the earlier UI and are kept for comparison.

### Main map and trip controls

![Earlier main map with GOBox, transport selection, and attraction intensity](screenshots/MileStone_1_MainScreen.png)

### User profile

![Earlier user profile with account placeholders and the About app button](screenshots/MileStone_1_user.png)

### About

![About page introducing Caio, Artiom, and Jimmy](screenshots/MileStone_1_about.png)

</details>

## Team members

- Artiom Sova
- Caio Nunes
- Jimmy Rashed
