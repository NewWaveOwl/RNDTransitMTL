"""Extract major road centerlines from the OpenStreetMap file used for routing."""

import argparse
import gzip
import io
import struct

import osmium


MAIN_ROADS = {"motorway", "trunk", "primary", "secondary", "tertiary"}


class MainRoads(osmium.SimpleHandler):
    def __init__(self):
        super().__init__()
        self.segments = io.BytesIO()
        self.count = 0

    def way(self, way):
        highway = way.tags.get("highway", "").removesuffix("_link")
        if highway not in MAIN_ROADS:
            return
        previous = None
        for node in way.nodes:
            point = (round(node.lat * 1_000_000), round(node.lon * 1_000_000)) if node.location.valid() else None
            if previous is not None and point is not None and point != previous:
                self.segments.write(struct.pack(">iiii", *previous, *point))
                self.count += 1
            previous = point


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("osm_file")
    parser.add_argument("output")
    args = parser.parse_args()
    roads = MainRoads()
    roads.apply_file(args.osm_file, locations=True)
    if not roads.count:
        raise ValueError("No major roads found in OSM input")
    with open(args.output, "wb") as file, gzip.GzipFile(filename="", fileobj=file, mode="wb", mtime=0) as output:
        output.write(struct.pack(">i", roads.count))
        output.write(roads.segments.getbuffer())
    print(f"Extracted {roads.count:,} major road segments")


if __name__ == "__main__":
    main()
