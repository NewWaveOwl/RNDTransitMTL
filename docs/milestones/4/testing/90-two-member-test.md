# #90 Two-member test: live group markers

How to check #90 (and the #88/#89 group flow it depends on) with one person: a phone as
member **A** and the desktop app as member **B**. One member moves (B, with trip simulation);
the other stays put (A, real GPS). The outdoor run with two phones comes after.

## Before you start
- Supabase has every migration up to `20261129190000_group_member_locations.sql`
  (`npx supabase migration list --remote`).
- Two accounts: A on the phone, B on the desktop app (`./gradlew :desktopApp:run`).
- The phone build has a working `generationEndpoint` (only the host needs to generate a trip).
- On the phone, allow notifications when asked: the "Sharing your location with your group"
  notification shows that sharing continues with the screen off.

## 1. Group and shared trip (#88)
1. A: Together tab → **Create a group**. Note the code.
2. B: Together tab → join with the code. Both screens list both members.
3. A: plan a trip on the planner and press GO → Start. Together tab → **Share my current trip**.
4. B: the planner's GO shows **Join trip** → Together tab → **Start the group trip**.

## 2. Group details (#89)
5. On either device, open the trip, then **Trip information**: the "Group" section shows
   "Party of 2", "You" first, the host marked "(host)", and "No active game".

## 3. Live markers (#90)
6. B: tap the header logo three times → **Trip simulation**. B's position now moves along the route.
7. A (phone, simulation off): the active trip shows "Sharing your location with the group".
   A's map shows a **B · simulated** pin moving along the route.
8. B (desktop sample map): A's pin appears where A is standing, if A is inside the area the
   bundled sample map covers (downtown Montréal). Elsewhere it's off the picture; the phone's
   live map is the real check for A's side.
9. B: **Stop sharing** → B's pin disappears on A within a few seconds. **Share again** → it comes back.
10. Close the desktop app without finishing → within about a minute B's pin on A turns faded,
    "last seen 1 min ago". It must never look live.
11. Reopen B, let the simulation finish the trip. A: B's pin disappears (positions end with the trip).
12. A finishes the trip → everyone sees "Everyone finished the group trip, so the group has ended",
    both planners show GO again, and both Histories show the trip with "Party of 2".

## 4. Background (phone)
13. During step 7, lock phone A or switch to another app. The notification "Sharing your location
    with your group" stays. On B, A's pin stays live (not faded) as long as A keeps a GPS fix.
14. Tap the notification: the app opens on A. **Stop sharing** removes the notification.

## 5. Outdoors (two phones)
Repeat steps 1–4 and 7 with two phones and simulation off on both. Put one phone in your pocket with
the screen off and walk apart: the other phone shows its labeled pin following. Turn off one phone's
location: its pin goes faded after about a minute on the other.

## What to record
Screenshots of steps 5, 7, 10 and 12 for the PRs, and anything that differs from the expected result.
