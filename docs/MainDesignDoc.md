# RND Transit design document

**Greater Montréal · Milestone 4b · 13 December 2026**

Artiom Sova, Caio Nunes and Jimmy Rashed

RND Transit helps people explore Greater Montréal when they know how much time they have but have no destination in mind. The traveller chooses a starting point, a time budget and ways to travel. The app proposes a route, or lets the traveller follow a compass and discover the destination on the way.

### A 30 minute walk

A student has half an hour before meeting friends. They pin a starting point on the West Island, choose Walk and press GO. In the Android example, the app proposes a 1.4 km waterfront walk. The student can inspect the route, generate another destination from the same pin or start the trip. If they need to be back at the pin within half an hour, they should choose Round trip before generating.

### What the traveller controls

- **Time and mobility.** A pedestrian can set a personal pace. A transit rider can restrict lines and fare zones. A cyclist can set a riding speed.
- **How much to reveal.** The map shows the route before departure. Compass lets the traveller start a mystery trip with fewer clues.
- **Who travels.** Anyone can try a solo trip as a guest. Signed-in friends can plan a shared trip through Together.

### Design baseline

This edition describes [main at c2fe229e](https://github.com/NewWaveOwl/RNDTransitMTL/tree/c2fe229e017517b2b971ddd530789410dd971a36). It follows the Android and web experience from planning through review, then explains how routing, storage and platform services support it. The repository also contains iOS and desktop targets. Platform-specific behavior below applies to the named clients.

## Planning and preview

### From the map to a proposal

The planner opens around a map. Recenter uses a fresh location when permission and coverage allow it. A traveller can also pin a starting point manually. Expanding the phone panel exposes the transport and time controls while keeping the map in view. The large web layout puts time presets and transport choices side by side.

| Choice | How it affects the trip |
| --- | --- |
| Duration | Choose 5 to 360 minutes. A one-way budget covers the outbound journey. A round-trip budget includes the return. |
| Transport | Walking, cycling, bus, metro and train are alternatives. A transit journey can include walking connections. |
| Pace | Amble defaults to 3 km/h, Walk to 4.8 and Dash to 6.8. Settings accepts custom Walk and Dash speeds from 1 to 30 km/h. Cycling accepts whole numbers from 8 to 32 km/h. |
| Transit | Choose permitted fare zones for each transit mode and optionally restrict lines. The search checks intermediate zones too. |
| Route shape | A straighter or more winding preference influences candidate ranking. The time limit still applies. |

### Accepting or changing a route

The proposal shows the trip name, route geometry, distance, duration and transport sections. Transit proposals can include line colours and departure estimates. **Generate another** keeps the origin and excludes recent destinations. **Start Trip** uses the accepted itinerary so the path on the map carries through into guidance.

### Two ways to get back

**Round trip** builds a loop through one to six exploration points. Each selected interest box contributes a point, with one point as the minimum. These points are sampled geographically. A particular attraction is never guaranteed.

**One way** ends at the destination. After arrival, the traveller can compare Fastest and Same transport for a separate journey home. The outbound trip stays saved if a return route is unavailable. [Return journey design](ReturnTrips.md)

## Guidance and discovery

### Following the route

The active map distinguishes travelled and upcoming sections. The lower panel shows the current action and expands for street instructions or transit details. Location tracking filters implausible jumps and reports weak or unavailable fixes. Switching between Map and Compass keeps the same active trip and progress.

### Using Compass

- **Before departure.** GO starts a mystery search from the current planner choices. Cancel search returns control to the traveller. On Android, an enabled shake gesture can start an idle trip with a random supported pace and 20 to 60 minutes in five-minute steps.
- **During travel.** A shake opens the active trip. Show controls and Hide controls expose or dismiss the actions. The dial uses a fresh device heading where available and falls back to north-up guidance. The web mystery view reveals the destination within 250 metres.
- **Feedback.** Facing within 10 degrees of the target triggers a pulse. Turning past 15 degrees allows another alignment cue. The tracker also reacts to 30 metres of approach and arrival. After a retreat of at least 60 metres it measures progress from the farthest point reached. Turning off Compass sounds preserves the pulse.

### When a walking route cannot start

If the routing network cannot connect a walking origin, the app can offer **Wild Mode**. Accepting it gives the traveller a bearing toward a mystery point and a straight-line distance. The traveller chooses a passable path. They can also move the pin and retry ordinary routing.

### Ending a trip

Arrival shows a summary with time, distance and estimated steps where available. The traveller can review the trip, skip to History or plan another adventure. The cancellation dialog identifies the trip by name and explains whether the cancellation will be saved. [Location accuracy](LocationAccuracy.md) · [GPS and simulation](RunTripSimulation.md)

## Accounts and shared trips

### Guest and account access

Guest access uses a persisted anonymous Supabase session for hosted generation. Guests can generate five successful proposals per Montréal calendar day. Signed-in accounts have no equivalent daily cap. Settings stores walking and running speeds on the device separately for each account and the guest. Other controls include display units, language, compass sounds and shake behavior on supported devices.

### Together

A signed-in host creates a group and shares its join code. Friends enter the code and check the group details. The host starts the shared journey when the group is ready. Members join that trip, and the map shows participating members’ positions as updates arrive. While a member is waiting for the host or for others to finish, the planner prevents a competing departure.

### History and reviews

History identifies trips by name and supports filtering. Opening a record shows the saved route and details. Travellers can change the saved title or description, delete a record or revisit a review. The review asks four rating questions and accepts a comment or image link. Skipping a review leaves the saved trip available for later.

A review draft belongs to a specific trip. Saving an initial review leads to History. Editing an existing review returns to the screen that opened it. The app queues pending account updates locally so it can retry after a connection loss or restart.

### Profile and achievements

Profile shows progress toward seven badges. The optional Android [Achievement Tracker](../launchers/artiom_achievements/README.txt) requests a statistics snapshot from the main app. Travellers can compare distances, time, trips and achievements on the leaderboard. Refreshing retrieves a new snapshot. Cancelling keeps the previous one. Deleting a completed trip changes activity totals while earned badges remain unlocked.

## Visual design and navigation

### Android and compact web

The map occupies the space behind the trip panel. Collapsing the panel gives the route more room. Expanding it brings choices or instructions within reach. The phone navigation groups the brand, History, Profile and Settings in a floating control. Compass can cover the navigation area while preserving the map viewport. The compact browser layout serves phones and narrow windows up to 599 pixels wide.

### Large screens

The browser shows more choices at once. The traveller can compare transport and time without repeatedly expanding the panel. In the active view, route details and summary information can share a row. The map remains visible above the trip actions.

| Shared colour | Role in the interface |
| --- | --- |
| Blue #0076B3 | Primary actions and map controls |
| Deep teal #28454C | Compass background and dark text |
| Green #98CA45 | Selected states, compass pointer and pulse |
| Off-white #F8F8F8 | Light surfaces and text on dark backgrounds |

### Figma references

- [Android design kit](https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=9-2) covers buttons, navigation, selection states, transport controls and preference bands.
- [Android core experience](https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=86-9) traces the original planner, travel and review flows. Later frames explore returns, achievements, Wild Mode and route shape.
- [Web design](https://www.figma.com/design/EBOrT92jIVwFv0mB8jeeVY/RndTransit_main?node-id=1-19) covers inline time selection, prototype states, profile badge details and navigation on desktop and mobile.

The Figma pages include alternative designs. For example, the current Compass provides labelled buttons to show and hide controls. Double-tapping the dial leaves their visibility unchanged.

## System design and routing

### From GO to the accepted itinerary

1. **Shared client.** Compose renders planner state from the ViewModel. GO captures the origin, minutes, transport, zones, selected lines, pace, shape and recent destinations. The client sends an authenticated POST to /v1/trips/generate.
2. **Generation service.** The Kotlin Ktor service validates the request and samples possible destinations. Transit searches favour stops on eligible lines. Direct travel uses geographic candidates. A custom walking speed in km/h takes precedence over the named pace and is converted to metres per second for routing.
3. **Routing engine.** OpenTripPlanner calculates connected paths and transit itineraries on a prepared graph. A separate STM and exo service checks real-time feed freshness and supports scheduled fallback.
4. **Selection.** The service rejects journeys that violate the mode, line, zone or time limits. It counts walking, waits, transfers and an orientation allowance of one minute per routed kilometre. The default one-way search favours the closest fit within budget and can finish early at 95 percent. A loop must fit all its legs into the same budget.
5. **Presentation.** The client converts the result into a proposal with geometry and ordered legs. Cancelling the search prevents a late response from opening a trip. The traveller can adjust the request and retry when the search finds no route.

### Service boundaries

The packaged Windows launcher manages Ktor, OpenTripPlanner and the feed bridge. Remote clients reach Ktor over HTTPS. The routing engine and bridge stay private. Android uses MapLibre to draw the map. Supabase handles identities and account data. The app needs connectivity for hosted generation even when it has cached trips.

The health endpoint confirms initial catalogue loading. A successful authenticated generation checks the routing path as well. [Server architecture](../backend/README.md) · [Generation rules](../backend/TripGeneration.md)

## State and verification

### Where state lives

The shared Kotlin Multiplatform client follows Model–View–ViewModel. Screens render state and forward actions. ViewModels coordinate input and location updates. The router selects screens, while the trip store owns the current journey across those screens.

| Record | Responsibility |
| --- | --- |
| Planner draft | Keeps the origin and choices available during preview and regeneration. A randomized shake request uses a copy of the draft. |
| Trip and legs | Store the name, origin, destination, timing and ordered route sections. Stable IDs link records even after a rename. |
| Active trip | Tracks progress along the accepted geometry. Moving between Compass and Map reuses this record. |
| Journey | Links a separate return to its outbound trip. The arrival screen can identify the original adventure by name. |
| History and review | Keep completed or retained cancelled trips, review drafts and pending account writes associated with the correct trip and owner. |

### Acceptance checks

- **Personal pace.** Set Walk to 6.2 km/h and generate a walking route. The response should report 6.2 km/h. Remove the custom value from a test request and verify the 4.8 km/h Walk default.
- **Continuity.** Start the previewed route, open Compass and return to Map. Check that the route and progress persist. Mute Compass sounds and check for a visible pulse on alignment with a fresh heading.
- **Time and return.** Generate a loop and check its endpoint and total duration. On a separate one-way trip, complete the outbound leg and verify the saved record remains accessible if return routing fails.
- **Recovery.** Save a review while disconnected, restart and reconnect. Check that History shows one updated review. Switch accounts and verify the correct owner’s speed settings and history.

### Scope of the final version

The original proposal also explored elevation targets, mandatory attraction lists, per-leg ratings and competitive quests. These remain future ideas. The checks above describe expected behavior for release testing. [Architecture guide](HowToWriteCode_InTheProject.md) · [Return flow](ReturnTrips.md)
