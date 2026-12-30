"""Borders of the seven emirates from OpenStreetMap, thinned to about 300 m. Usage: build_emirates.py MAP.osm.pbf OUT.txt
Each line: code, then lat lon pairs of one ring. A point inside an odd number of an emirate's rings is in it."""
import math, sys
import osmium
CODES = {"AE-AZ": "abudhabi", "AE-DU": "dubai", "AE-SH": "sharjah", "AE-AJ": "ajman", "AE-UQ": "ummalquwain", "AE-RK": "rasalkhaimah", "AE-FU": "fujairah"}
TOLERANCE = 0.003

def thin(p):
    """Douglas-Peucker without recursion."""
    keep, stack = {0, len(p) - 1}, [(0, len(p) - 1)]
    while stack:
        a, b = stack.pop()
        (y1, x1), (y2, x2) = p[a], p[b]
        length = math.hypot(x2 - x1, y2 - y1)
        far, at = 0, None
        for i in range(a + 1, b):
            y, x = p[i]
            d = abs((x2 - x1) * (y1 - y) - (x1 - x) * (y2 - y1)) / length if length else math.hypot(x - x1, y - y1)
            if d > far: far, at = d, i
        if far > TOLERANCE: keep.add(at); stack += [(a, at), (at, b)]
    return [p[i] for i in sorted(keep)]

seen = set()
with open(sys.argv[2], "w") as out:
    for area in osmium.FileProcessor(sys.argv[1]).with_areas(osmium.filter.KeyFilter("ISO3166-2")).with_filter(osmium.filter.KeyFilter("ISO3166-2")):
        if not area.is_area() or area.tags.get("ISO3166-2") not in CODES: continue
        code = CODES[area.tags["ISO3166-2"]]
        rings = [r for o in area.outer_rings() for r in (o, *area.inner_rings(o))]
        for ring in rings:
            p = thin([(n.lat, n.lon) for n in ring])
            if len(p) < 4: continue
            seen.add(code)
            out.write(code + " " + " ".join(f"{a:.3f} {b:.3f}" for a, b in p) + "\n")
assert seen == set(CODES.values()), set(CODES.values()) - seen
