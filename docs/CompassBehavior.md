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

## Android heading exercise

Complete only `trueNorthHeadingDegrees()` in `AndroidCompassHeading.kt`. The adapter already registers the rotation sensor, reads the shared location fix, and passes samples to Compass. The placeholder returns null, so usable GPS currently gives the north-up fallback.

1. Use `SensorManager.remapCoordinateSystem()` with a separate nine-element output matrix. Choose the axis pair from the table. Return null for unknown rotations or a failed remap.
2. Read element 0 of `SensorManager.getOrientation()` from the remapped matrix and convert the azimuth from radians to degrees.
3. Construct `GeomagneticField` with the fix latitude and longitude, altitude `0f` (the shared fix has no altitude), and `measuredAtMillis`. Add its declination in degrees to the magnetic azimuth. Return null for a non-finite result and use the shared `normalizeBearing()` for valid results. Remove the unused-parameter suppression once the function uses its inputs.

| Display rotation | X axis | Y axis |
| --- | --- | --- |
| `Surface.ROTATION_0` | `AXIS_X` | `AXIS_Y` |
| `Surface.ROTATION_90` | `AXIS_Y` | `AXIS_MINUS_X` |
| `Surface.ROTATION_180` | `AXIS_MINUS_X` | `AXIS_MINUS_Y` |
| `Surface.ROTATION_270` | `AXIS_MINUS_Y` | `AXIS_X` |

On a physical Android device with a usable fix, hold the phone roughly flat and rotate in place through 90° and 360°. Check that the pointer stays aimed at the destination in portrait and landscape, and that losing heading restores the north-up label without hiding the distance.
