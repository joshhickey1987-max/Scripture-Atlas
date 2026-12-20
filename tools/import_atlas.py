"""Build the offline atlas from pinned OpenBible.info and Natural Earth records."""
import hashlib
import json
import re
from pathlib import Path

from import_translations import IDS

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "data/upstream"
OUTPUT = ROOT / "app/src/main/assets/atlas.json"
FILES = {
    "geo-ancient.jsonl": "b8187aa4737e8517ccc090f765d2be11da4c548cd2a59d3cdcb62e952cb8c0f2",
    "geo-modern.jsonl": "da731f6e110bac4ea66a9f037a0a31cfb11c4f1efc1206aa9e109092b2c60087",
    "ne_50m_land.geojson": "e874b27a51d146452be360cafb3cc50c86001074a67d534113e6534682f9826b",
}
REGION = (-12, 57, 15, 52)
USX = re.compile(r"([A-Z0-9]{3}) (\d+):(\d+)")


def read(name):
    data = (SOURCE / name).read_bytes()
    if hashlib.sha256(data).hexdigest() != FILES[name]:
        raise ValueError(f"{name}: SHA-256 mismatch")
    return data.decode("utf-8-sig")


def clip(points, axis, boundary, sign):
    result = []
    for a, b in zip(points[-1:] + points[:-1], points):
        inside_a = sign * (a[axis] - boundary) >= 0
        inside_b = sign * (b[axis] - boundary) >= 0
        if inside_a != inside_b:
            ratio = (boundary - a[axis]) / (b[axis] - a[axis])
            result.append([a[i] + ratio * (b[i] - a[i]) for i in range(2)])
        if inside_b:
            result.append(b)
    return result


def boundaries(geojson):
    left, right, bottom, top = REGION
    for feature in geojson["features"]:
        geometry = feature["geometry"]
        polygons = geometry["coordinates"]
        if geometry["type"] == "Polygon":
            polygons = [polygons]
        for polygon in polygons:
            rings = []
            for points in polygon:
                for axis, limit, sign in [(0, left, 1), (0, right, -1), (1, bottom, 1), (1, top, -1)]:
                    points = clip(points, axis, limit, sign)
                if len(points) >= 3:
                    rings.append([[round(x, 5), round(y, 5)] for x, y in points])
            if rings:
                yield rings


def places(ancient, modern):
    allowed = {"wikidata", "wikipedia_article"}
    left, right, bottom, top = REGION
    for place in ancient:
        associations = place.get("modern_associations", {})
        if not associations:
            continue
        refs = []
        for record in place.get("verses", []):
            match = USX.fullmatch(record.get("usx", ""))
            if match and match[1] in IDS:
                refs.append([IDS[match[1]], int(match[2]), int(match[3])])
        if not refs:
            continue
        for modern_id, association in associations.items():
            candidate = modern[modern_id]
            if association["score"] < 400 or candidate.get("coordinates_source", {}).get("type") not in allowed:
                continue
            if candidate.get("geometry") not in {"point", "polygon", "path"} or not candidate.get("lonlat"):
                continue
            lon, lat = map(float, candidate["lonlat"].split(","))
            if left <= lon <= right and bottom <= lat <= top:
                yield {"id": place["id"] + "/" + modern_id, "name": place["friendly_id"],
                       "modern": association["name"], "lon": lon, "lat": lat,
                       "alternatives": len(associations), "slug": place["url_slug"], "refs": refs,
                       "approximate": candidate["geometry"] != "point",
                       "possible": association["score"] < 650}


def main():
    ancient = [json.loads(line) for line in read("geo-ancient.jsonl").splitlines()]
    modern = {row["id"]: row for row in map(json.loads, read("geo-modern.jsonl").splitlines())}
    land = list(boundaries(json.loads(read("ne_50m_land.geojson"))))
    locations = sorted(places(ancient, modern), key=lambda item: (item["name"], item["possible"], item["approximate"], item["modern"]))
    if not land or not any(p["name"] == "Jerusalem" for p in locations):
        raise ValueError("Expected geographic coverage is missing")
    if len({p["id"] for p in locations}) != len(locations):
        raise ValueError("Duplicate location identifiers")
    OUTPUT.write_text(json.dumps({"places": locations, "land": land}, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"{len(locations)} place identifications, {len(land)} land polygons")


if __name__ == "__main__":
    main()

