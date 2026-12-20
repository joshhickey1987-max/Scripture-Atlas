"""Validate the packaged translation and geographic content without network access."""
import json
import sqlite3
import unittest
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[1] / "app/src/main/assets"


class UpgradeContentTests(unittest.TestCase):
    def test_translation_coverage_and_index(self):
        with sqlite3.connect(ASSETS / "translations.db") as db:
            coverage = db.execute(
                "SELECT version, count(*), count(DISTINCT book) FROM reading GROUP BY version"
            ).fetchall()
            self.assertEqual(coverage, [
                ("ASV", 31086, 66), ("KJV", 31102, 66), ("WEB", 31098, 66), ("YLT", 31102, 66)
            ])
            for edition, _, _ in coverage:
                address = db.execute(
                    "SELECT book,chapter,verse FROM reading_search WHERE reading_search MATCH ? ORDER BY docid LIMIT 1",
                    (f'version:{edition} "earth"',),
                ).fetchone()
                self.assertEqual(address, (1, 1, 1), edition)

    def test_atlas_references_and_journey_stops(self):
        atlas = json.loads((ASSETS / "atlas.json").read_text(encoding="utf-8"))
        with sqlite3.connect(ASSETS / "scripture.db") as db:
            verses = set(db.execute("SELECT book,chapter,number FROM verse"))
        self.assertEqual(len(atlas["places"]), 628)
        self.assertEqual(len(atlas["land"]), 95)
        names = {place["name"] for place in atlas["places"]}
        self.assertTrue({
            "Jerusalem", "Troas", "Neapolis", "Philippi", "Thessalonica", "Berea", "Athens", "Corinth",
            "Antioch 1", "Seleucia", "Salamis", "Paphos", "Perga", "Malta", "Puteoli",
            "Rome", "Joppa", "Caesarea", "Nazareth", "Bethlehem 1"
        } <= names)
        for place in atlas["places"]:
            self.assertTrue(place["refs"], place["name"])
            self.assertTrue(all(tuple(ref) in verses for ref in place["refs"]), place["name"])


if __name__ == "__main__":
    unittest.main(verbosity=2)
