"""Build the offline Wild Mode land polygons from the OpenStreetMap routing extract."""

import argparse
import gzip
import json

import osmium
from shapely import from_wkb, make_valid, set_precision, to_geojson, union_all
from shapely.geometry import box
from shapely.strtree import STRtree


MIN_AREA = 1e-7  # About 850 square metres in Montréal.
BOUNDS = box(-74.55, 44.75, -72.55, 46.25)
DENIED = {"no", "private", "permit", "customers", "restricted", "military"}


def polygons(geometry):
    if geometry.geom_type == "Polygon":
        if geometry.area >= MIN_AREA:
            yield geometry
    elif hasattr(geometry, "geoms"):
        for child in geometry.geoms:
            yield from polygons(child)


class OutdoorAreas(osmium.SimpleHandler):
    def __init__(self):
        super().__init__()
        self.factory = osmium.geom.WKBFactory()
        self.outdoors = []
        self.blocked = []

    def area(self, area):
        tags = area.tags
        denied = (
            tags.get("foot", tags.get("access")) in DENIED
            or tags.get("landuse") in {"military", "quarry", "construction", "reservoir"}
            or tags.get("natural") in {"water", "wetland", "bare_rock", "cliff"}
            or tags.get("waterway") == "riverbank"
            or tags.get("leisure") in {"pitch", "golf_course"}
            or tags.get("building") not in {None, "no"}
        )
        outdoor = (
            tags.get("natural") == "wood"
            or tags.get("landuse") == "forest"
            or tags.get("leisure") in {"park", "nature_reserve"}
        )
        if not (denied or outdoor):
            return
        try:
            geometry = make_valid(from_wkb(bytes.fromhex(self.factory.create_multipolygon(area))))
        except (RuntimeError, ValueError):
            return
        if not geometry.intersects(BOUNDS):
            return
        if denied:
            if not geometry.is_empty:
                self.blocked.append(geometry)
        else:
            self.outdoors.extend(polygons(geometry))

    def way(self, way):
        tags = way.tags
        width = (
            0.00010 if tags.get("highway") in {"motorway", "trunk", "primary", "motorway_link", "trunk_link", "primary_link"}
            else 0.000045 if tags.get("waterway") in {"river", "stream", "canal"}
            or tags.get("railway") == "rail" and tags.get("tunnel") not in {"yes", "building_passage"}
            else 0.000025 if tags.get("barrier") in {"fence", "wall", "retaining_wall"}
            or tags.get("natural") == "cliff"
            else 0
        )
        if not width:
            return
        try:
            line = from_wkb(bytes.fromhex(self.factory.create_linestring(way)))
        except (RuntimeError, ValueError):
            return
        if line.intersects(BOUNDS):
            self.blocked.append(line.buffer(width, quad_segs=2))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("extract", help="OpenStreetMap PBF used by the Montréal routing graph")
    parser.add_argument("output", help="Destination .geojson.gz file")
    args = parser.parse_args()

    handler = OutdoorAreas()
    handler.apply_file(args.extract, locations=True)
    blockers = STRtree(handler.blocked)
    features = []
    for area in handler.outdoors:
        nearby = blockers.query(area, predicate="intersects")
        clipped = area.difference(union_all(blockers.geometries[nearby])) if len(nearby) else area
        for region in polygons(clipped.intersection(BOUNDS)):
            # Reduce the serialized coordinate width while keeping sub-metre precision.
            for rounded in polygons(set_precision(region, 0.000001)):
                features.append({"type": "Feature", "properties": {}, "geometry": json.loads(to_geojson(rounded))})
    if not features:
        raise SystemExit("The extract contains no eligible outdoor areas.")
    data = {
        "type": "FeatureCollection",
        "attribution": "© OpenStreetMap contributors · https://www.openstreetmap.org/copyright",
        "features": features,
    }
    with open(args.output, "wb") as output:
        output.write(gzip.compress(json.dumps(data, separators=(",", ":")).encode(), mtime=0))
    print(f"Wrote {len(features)} outdoor polygons.")


if __name__ == "__main__":
    main()
