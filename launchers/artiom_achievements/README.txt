RND Transit Achievement Tracker

This standalone Gradle project builds a companion app. Install both debug APKs
on the same Android device. From the RNDTransitMTL repository root run

    .\gradlew.bat :androidApp:assembleDebug
    .\launchers\artiom_achievements\gradlew.bat -p launchers/artiom_achievements :androidApp:assembleDebug

Each project writes androidApp/build/outputs/apk/debug/androidApp-debug.apk.
Tap the RND Transit logo on either tab to open the main app directly.
To request statistics, tap Load statistics or the refresh icon, sign in or
continue as a guest, then tap Return achievements. Refresh after another trip
or an account change.
Cancelling leaves the previous snapshot on screen.

Personal statistics shows completed trips, walking and total distances, and the
seven profile badges. Swipe the leaderboard header or tap its arrows to cycle
through walking, biking, combined travel, train, metro, bus, route time, trip
count and achievements. Distance is in kilometres. Route time uses saved route
duration, falling back to the sum of leg durations on older records. Activity
rankings count completed trips still in History. Earned badges survive deletion.

Trip rankings are self-reported. Riders can edit the saved trips used to
calculate distances, durations and trip counts. The achievements ranking
counts earned badges separately.

Each category shows the top 20 non-anonymous accounts with a positive score,
plus the current rider if ranked outside the top 20. Guests can view nicknames
but cannot rank. Missing names and names containing an email address, control
characters or a UUID fall back to the rider's position. Ties share a rank.

The database requires supabase/migrations/20261213120000_achievement_tracker.sql
followed by supabase/migrations/20261213190000_leaderboard_nicknames.sql.
Run supabase/tests/achievement_tracker.sql
on a disposable freshly migrated database. Older servers can return profile
totals and badges but lack rankings and the account walking breakdown.

Android uses StartActivityForResult with the package com.example.rnd_transit_mtl
and rndtransit://achievements/history?sendResult=true. Sign both APKs with
the same key. RND Transit checks the caller package and matching Android
signatures before asking for consent and again before returning resultData
as JSON. A mismatched caller receives no statistics. The launcher also
accepts the earlier trips|walkedMetres|totalMetres format. The original JS
target remains available for compatible web hosts. The main app's new result
handler is Android only.

The badge artwork, palette, logo and LINE Seed JP fonts follow the team app.
