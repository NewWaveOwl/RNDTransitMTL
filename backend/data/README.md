# Fare-zone source

The first backend start downloads the unmodified ARTM **Zones tarifaires 2026** GeoJSON,
published September 17, 2026, into `fare-zones-2026.geojson`. The cache is ignored by Git.
To prepare an offline server, download the file beforehand or set `FARE_ZONES_FILE`.
Startup validates the data and fails if it cannot load all four zones; it never guesses
zones from the absent STM or legacy numeric exo `zone_id` values.

Source: https://donnees.artm.quebec/catalogue/dataset/zones-tarifaires-du-transport-en-commun-pour-la-region-metropolitaine-de-montreal

Publisher: Autorité régionale de transport métropolitain. Licence: CC BY 4.0.
https://creativecommons.org/licenses/by/4.0/

Refresh the cached file when ARTM publishes new boundaries. Zone validation covers
transit geometry (vertices and points at most 100 metres apart), including intermediate
zones. This is a geographical planner restriction, not a ticket-price calculator.

## Wild Mode coverage

The backend bundles outdoor polygons derived from the same Montréal OpenStreetMap extract
used to build the routing graph. The generator subtracts mapped water, restricted areas,
buildings and selected barriers before it checks possible directions. Mapped boundaries
and access can change. Wild Mode gives a bearing and straight-line distance only.
The bundled polygons were derived from the Montréal PBF identified by SHA-256
`F1541B75E5422FFAEBCEF4BB5FF263ED2F4EE0ADE2EFCCE650BF7FDAAEFD36E0`.

To rebuild after refreshing the routing extract:

```powershell
python -m pip install osmium shapely
python backend/scripts/build-wild-areas.py tool/otp/Montreal.osm.pbf backend/src/main/resources/montreal-wild-areas.geojson.gz
```

Outdoor polygon data © OpenStreetMap contributors, licensed under the
[Open Database License](https://www.openstreetmap.org/copyright).

## Main-road preference

The bundled Montréal main-road index uses the same OpenStreetMap extract as Wild Mode.
It includes tagged motorway, trunk, primary, secondary and tertiary centerlines and their links.
At 100% Puzzled, the backend lowers the rank of valid routes that run along those streets.
Walking or cycling across them remains available.

```powershell
python -m pip install osmium
python backend/scripts/build-main-roads.py tool/otp/Montreal.osm.pbf backend/src/main/resources/montreal-main-roads.bin.gz
```

Road data © OpenStreetMap contributors, licensed under the
[Open Database License](https://www.openstreetmap.org/copyright).
