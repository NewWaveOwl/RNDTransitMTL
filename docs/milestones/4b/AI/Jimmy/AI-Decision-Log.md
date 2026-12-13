# AI Decision Records (ADR) — I — Milestone 4B

**Contributor:** Jimmy (JimRashed)<br>
**Scope:** Decisions documented in the archived App-Dev-2-Jim conversations.

Implementation and test results below are drawn from the transcripts. Where the evidence is a student report, an assistant report, or a review observation, the record identifies that source. The archive includes an empty transcript, which supplies no decision evidence.

## Linked conversation index

| ADR | Archived conversation |
| --- | --- |
| JIM-M4B-01 | [Compass dial tick marks][dial] |
| JIM-M4B-02 | [Remove Compass double-tap][tap] |
| JIM-M4B-03 | [Review PRs #140–#143][review1] |
| JIM-M4B-04 | [Compass feedback triggers][feedback] |
| JIM-M4B-05 | [Web alignment and detour feedback][detour], [Phone-browser heading permission][permission] |
| JIM-M4B-06 | [Fix failing checks for Compass settings][checks] |
| JIM-M4B-07 | [Create the RNDTranzit testing form][form] |
| JIM-M4B-08 | [CompassRemote heading exchange and redesign][exchange] |
| JIM-M4B-09 | [Fix Android Compass during active trips][android] |
| JIM-M4B-10 | [Keep trips active during CompassRemote handoff][handoff] |
| JIM-M4B-11 | [Review open RNDTranzit PRs][review2] |

## JIM-M4B-01 — Draw heading-following graduations on the Compass dial

**Conversation:** [Compass dial tick marks][dial]

- **Context:** The acceptance criteria called for visible dial guides that rotate with heading and remain readable on compact screens.
- **Decision and options:** Draw ticks every 10°, with longer ticks every 30°. Keep them at the rim and reuse the animated heading angle so the ticks and arrow move together. The transcript documents the chosen layout without a comparison of other tick intervals.
- **AI contribution:** Added the drawing code, showed the patch, and reported opening PR #138 at commit `709976d`.
- **Student decision / result:** I requested the dial change and asked to see the exact patch before requesting the commit and PR.
- **Tradeoffs and verification:** Rim placement preserves space for the arrow. The transcript reports 21 focused JVM tests passing, including a 393-pixel layout case. Physical-phone appearance remained unverified.

## JIM-M4B-02 — Remove double-tap while preserving explicit Compass controls

**Conversation:** [Remove Compass double-tap][tap]

- **Context:** The removal commit was on local `main`, and the Show/Hide controls button needed repair.
- **Decision and options:** Keep the button as the explicit control and make a dial double-tap inert. Move the change to a feature branch for review.
- **AI contribution:** Moved commit `61a5f08` to `fix/remove-compass-double-tap`, opened PR #139, then fixed the button and added regression coverage in `26d3635`.
- **Student decision / result:** I requested the branch move and follow-up correction. The transcript reports both changes on the PR.
- **Tradeoffs and verification:** The button must remain usable because the dial no longer acts as a shortcut. Targeted local tests passed. Full CI was queued at the last recorded update.

## JIM-M4B-03 — Use regression evidence to decide PR approvals

**Conversation:** [Review PRs #140–#143][review1]

- **Context:** The review found gaps involving return-trip naming, phone Back navigation, badge notifications after a timeout, and phone layout changes affecting desktop History.
- **Decision and options:** Post focused findings, then re-review the affected diff and tests before approving. Treat an outstanding regression or missing coverage as a reason to hold approval.
- **AI contribution:** Posted inline findings, checked follow-up diffs, and reported approvals on #141–#143. It held #140 after finding the active-trip name still missing on mobile and web and the return-title regression test outstanding.
- **Student decision / result:** I directed the review and follow-up. The transcript records the review actions and GitHub confirmations.
- **Tradeoffs and verification:** The review used diffs and available GitHub checks for evidence. No local test run or runtime check was reported. The transcript records a desktop History follow-up before the final #143 approval without separately describing the resolution in the final approval message.

## JIM-M4B-04 — Isolate Compass feedback triggers in a shared tracker

**Conversation:** [Compass feedback triggers][feedback]

- **Context:** An active trip needs distinct feedback for alignment, progress, and arrival. I asked for only part of the feature implementation from AI.
- **Decision and options:** Implement and test the trigger logic as a shared tracker first. Use a 10° alignment threshold, rearm above 15°, emit approach cues per 30 m of progress, and fire arrival once using the existing arrival state. Keep screen integration, visual pulse, sound, and preferences as separate work.
- **AI contribution:** Added the tracker and four tests for heading wraparound, repeat suppression, approach milestones, and arrival. It reported committing them as `669c5a1`.
- **Student decision / result:** I set the partial-implementation scope and requested the branch and commit. The tracker commit is the recorded output of this conversation.
- **Tradeoffs and verification:** Separate entry and rearm thresholds reduce repeated cues near the boundary. The shared JVM suite reportedly passed. The transcript does not establish staging behavior, a merge, or the measured AI percentage.

## JIM-M4B-05 — Use fresh browser headings and rearm progress cues after detours

**Conversations:** [Web alignment and detour feedback][detour], [Phone-browser heading permission][permission]

- **Context:** Web alignment feedback was unreliable, a rider returning from a detour could miss approach cues, and the phone-browser active Compass needed a reachable permission control.
- **Decision and options:** Use fresh device-relative browser headings. Reset the approach baseline after a retreat of at least 60 m and resume 30 m cues on the return leg. Show **Enable device heading** on the active phone-browser Compass even when controls are closed, and request permission directly on tap.
- **AI contribution:** Implemented and tested the detour and heading changes, then added a router regression for the phone permission flow. Reported pushes for `dc09702` and `a0a4b6a`.
- **Student decision / result:** I requested the behavior corrections and explicitly approved the later push.
- **Tradeoffs and verification:** A retreat threshold avoids rearming after small changes in distance. The transcript reports 18 focused JVM tests, JS/Wasm compilation, and 12 web flow tests passing. Simulated headings triggered the expected sound. Native Safari permission and live phone behavior remained unverified.

## JIM-M4B-06 — Share Compass preference controls with Guest Settings

**Conversation:** [Fix failing checks for Compass settings][checks]

- **Context:** PR #144 had failing checks and Guest Settings needed the Compass preferences.
- **Decision and options:** Use the shared shake toggle in Guest Settings and expose the Compass sounds setting there.
- **AI contribution:** Implemented and pushed `fac0087` on the Compass feedback branch.
- **Student decision / result:** I requested the check fixes. The transcript records the resulting settings change.
- **Tradeoffs and verification:** Shared controls keep the guest and existing settings paths aligned. The transcript reports passing GitHub regression checks, Android lint, and Android, desktop, and web builds.

## JIM-M4B-07 — Collect feature-specific usability evidence in the testing form

**Conversation:** [Create the RNDTranzit testing form][form]

- **Context:** The team needed actionable feedback across platforms and features, including from testers blocked before reaching the planner.
- **Decision and options:** Use rating grids, guided exercises, a setup-blocker path, and a required comment immediately after each of the 18 feature grids. Replace five section-wide prompts with the targeted comments and allow testers to enter “None.”
- **AI contribution:** Generated and revised the Apps Script that creates the Google Forms draft, and reported validating all rating/comment placements and the setup branches locally.
- **Student decision / result:** I requested the feedback form and then specified the per-feature comment placement.
- **Tradeoffs and verification:** Per-feature comments improve attribution but add form fields. The draft disables email collection. Publication and live signed-out responder access remained unverified.

## JIM-M4B-08 — Reuse the existing Compass screen for the launcher exchange

**Conversation:** [CompassRemote heading exchange and redesign][exchange]

- **Context:** CompassRemote needed to open RNDTransitMTL on Android and web and receive the current heading. The initial implementation introduced a separate screen after encountering a missing route on the active branch.
- **Decision and options:** Remove the separate screen and route the launcher into the existing `CompassScreen`. Return the heading when available and report its unavailability explicitly otherwise.
- **AI contribution:** Implemented the exchange and launcher redesign, then corrected the routing after I clarified the screen requirement.
- **Student decision / result:** I directed reuse of the app’s existing screen. The transcript reports the correction committed on `feat/compass-heading-exchange`.
- **Tradeoffs and verification:** Both entry points use the same heading behavior and availability rules. Builds and the browser unavailable-heading round trip reportedly passed. A live sensor result was unverified in this conversation.

## JIM-M4B-09 — Fall back to Android’s geomagnetic rotation sensor

**Conversation:** [Fix Android Compass during active trips][android]

- **Context:** During an active Android trip, the app displayed “Device heading unavailable.”
- **Decision and options:** Try the geomagnetic rotation sensor if the primary sensor cannot provide a usable heading. Preserve the distance and north-up arrow when neither source is usable.
- **AI contribution:** Implemented the fallback and reported a successful debug APK build and initial commit `59ba530`. Retargeted PR #146 to `feat/compass-heading-exchange` and checked its commit scope.
- **Student decision / result:** I requested the active-trip fix, tested the two PR commits on a Pixel 7, and requested the PR retarget.
- **Tradeoffs and verification:** The fallback improves coverage on devices where the primary source is unavailable. The transcript reports the build and student device testing, without a detailed device test matrix.

## JIM-M4B-10 — Preserve active trips across the CompassRemote handoff

**Conversation:** [Keep trips active during CompassRemote handoff][handoff]

- **Context:** Moving between the apps needed to preserve trip progress. The launcher also needed to start a randomized trip and receive a heading automatically.
- **Decision and options:** Persist the active-trip snapshot on-device on Android and in the current tab on web. Clear it on end or cancel. Reuse an existing active trip, or start one through the existing randomized planner, then return exactly one fresh heading after activation.
- **AI contribution:** Implemented recovery and the randomized launch flow on `feat/compass-heading-exchange`.
- **Student decision / result:** I requested both trip continuity and the random-trip launcher behavior.
- **Tradeoffs and verification:** Android persistence supports recreation, while browser recovery is scoped to the tab. The transcript reports passing compilation and focused recovery, cancellation, and single-heading tests. The complete phone handoff remained unverified.

## JIM-M4B-11 — Review deploy interruptions, accessibility units, and pace round-tripping

**Conversation:** [Review open RNDTranzit PRs][review2]

- **Context:** Repeated PR reviews needed findings tied to the current code and its deployment or user-facing effects.
- **Decision and options:** Report new actionable issues at the affected lines. Check intermediate migration states, values exposed to assistive technology, and whether saved settings can be entered again at their displayed precision.
- **AI contribution:** Reported three new inline findings: unmasked leaderboard nicknames if deployment stops between migrations (#149), a bike slider announcing km/h under an mph label (#147), and a minimum saved pace displayed as 0.6 mph that the input rejects on re-entry (#145).
- **Student decision / result:** I requested the review and inline posting. The transcript records verified comments, with remediation outcomes left open.
- **Tradeoffs and verification:** Inline findings tie the recommendation to a specific change. The record supports the review observations and posting confirmations. It does not establish that the issues were fixed.

[dial]: conversations/01a2666c-8fec-72e3-9ada-84ef32c1c6f4.md
[tap]: conversations/01a26791-3ab1-7fd2-b68f-d3a7e4ee0598.md
[review1]: conversations/01a26b0e-67d5-7521-af34-da4f922348f1.md
[feedback]: conversations/01a26b14-abda-7e80-a87e-e6fcb4d24397.md
[detour]: conversations/01a26b81-0151-7e80-baba-879c4abe8aed.md
[permission]: conversations/01a26b89-6248-7ad1-9dbf-6c6746a4cb09.md
[form]: conversations/01a27022-a883-7c12-b51d-b829fa43c1c7.md
[checks]: conversations/01a27024-821f-7691-b007-259a45599650.md
[exchange]: conversations/01a2704c-e5f7-7233-9530-c00cd728b317.md
[android]: conversations/01a27069-878d-7c70-8bd1-a5ed988ff6f8.md
[review2]: conversations/01a27070-18e7-7c62-8108-deee122a3c3e.md
[handoff]: conversations/01a27079-6ad0-7342-8fae-6e2a20ad8ba5.md
