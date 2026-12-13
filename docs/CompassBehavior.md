# Compass behavior

Compass uses the active trip's saved destination coordinates and keeps the Mystery destination label. Distance and bearing use the latest accepted GPS fix, so a rejected jump leaves both calculations anchored to the retained position. A change in trip ID immediately uses the new destination. The existing map action remains available through the controls.

| Input | Compass display |
| --- | --- |
| No active trip | **No active trip**. Hide the pointer and distance. |
| Fresh, usable GPS within 20 metres of the destination | Show **Arrived** and straight-line distance. Hide the pointer regardless of heading availability. |
| Fresh, usable GPS beyond 20 metres with fresh, reliable heading | Show straight-line distance and rotate the pointer clockwise by the destination's true-north bearing minus the device's true-north heading, wrapped to 0–360°. A destination due east points right when facing north and up when facing east. |
| Fresh, usable GPS beyond 20 metres without fresh, reliable heading | Show straight-line distance and a north-up pointer with **Device heading unavailable**. iOS and desktop use this mode when a location source supplies a usable fix. |
| Expired GPS fix | Show **Location out of date**. Hide the pointer and distance. |
| Permission denied, provider unavailable, or no fix yet | Show **Location permission required**, **Location unavailable**, or **Waiting for location**, respectively. Hide the pointer and distance. |
| Current fix is too imprecise | Show **Waiting for a more accurate location**. Hide the pointer and distance. |

Compass shares the 15-second location age limit, the 50-metre accuracy threshold, and the 20-metre arrival tolerance with active trip tracking. Age is measured from the provider timestamp. Untimed fixes cannot establish freshness. A heading must have a finite true-north azimuth, be marked reliable by its provider, and be at most two seconds old. Future-dated samples cannot establish freshness. Compass checks expiry at least once per second while open, even without new samples.

Automated checks cover rotation, wraparound, trip switches, rejected GPS updates, arrival, location and heading expiry, and recovery.

## Android heading verification

The Android adapter prefers the standard rotation vector and uses the geomagnetic rotation vector when the standard sensor is missing or goes 500 ms without a usable sample. Samples can omit their heading error estimate or report it as unknown. Reported estimates above 30° are rejected. `trueNorthHeadingDegrees()` remaps the rotation matrix for the display orientation, converts the magnetic azimuth to degrees, and applies magnetic declination using the accepted fix and sample time. It wraps the result to 0–360°, with 360° equivalent to 0°. Compass and the live map marker share these samples. The marker subtracts the map camera bearing and uses GPS movement heading when the device heading is unavailable or stale.

| Display rotation | X axis | Y axis |
| --- | --- | --- |
| `Surface.ROTATION_0` | `AXIS_X` | `AXIS_Y` |
| `Surface.ROTATION_90` | `AXIS_Y` | `AXIS_MINUS_X` |
| `Surface.ROTATION_180` | `AXIS_MINUS_X` | `AXIS_MINUS_Y` |
| `Surface.ROTATION_270` | `AXIS_MINUS_Y` | `AXIS_X` |

On a physical Android device with a usable fix, hold the phone roughly flat and rotate in place through 90° and 360°. Check that the pointer stays aimed at the destination in portrait and landscape, and that losing heading restores the north-up label without hiding the distance.

Repeat on a phone that provides a geomagnetic rotation vector and lacks a standard rotation vector. Check that the pointer follows the device as it rotates.

Repeat the rotation in place on the map. Check that the live marker turns without a position change and that it points in the correct screen direction when the map camera is rotated. Establish a GPS movement heading by walking, then verify that the marker returns to that heading when device heading becomes unavailable.
