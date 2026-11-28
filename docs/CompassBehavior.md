# Compass behavior

Compass uses the active trip's saved destination coordinates and keeps the Mystery destination label. Straight-line distance is measured from the current position to those coordinates. A change in trip ID immediately uses the new destination. The existing map action remains available through the controls.

| Input | Compass display |
| --- | --- |
| No active trip | **No active trip**. Hide the pointer and distance. |
| Fresh, usable GPS and reliable device heading | Show straight-line distance and rotate the pointer clockwise by the destination's true-north bearing minus the device's true-north heading, wrapped to 0–360°. A destination due east points right when facing north and up when facing east. |
| Fresh, usable GPS without fresh, reliable heading | Show straight-line distance and a north-up pointer with **Device heading unavailable**. Desktop uses this mode when a location source supplies a usable fix. |
| Expired GPS fix | Show **Location out of date**. Hide the pointer and distance. |
| Permission denied, provider unavailable, or no fix yet | Show **Location permission required**, **Location unavailable**, or **Waiting for location**, respectively. Hide the pointer and distance. |
| Current fix is too imprecise | Show **Waiting for a more accurate location**. Hide the pointer and distance. |

Follow the shared 15-second location age limit and the active-trip 50-metre accuracy threshold. Age is measured from the provider timestamp. Untimed fixes cannot establish freshness. A heading must have a finite true-north azimuth, be marked reliable by its provider, and be at most two seconds old. Future-dated samples cannot establish freshness. Compass checks expiry at least once per second while open, even without new samples. A fix at the destination shows zero distance and hides the pointer.

Test rotation, wraparound, trip switches, location and heading expiry, and recovery with fake samples and a controlled clock before connecting Android heading. The map's GPS movement heading and the Compass destination bearing share the geographic calculation.
