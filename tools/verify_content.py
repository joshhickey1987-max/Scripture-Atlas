"""Verify the exact package installed by the debug APK."""
import json
import sqlite3
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


class ContentTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.db = sqlite3.connect(ROOT / "app/src/main/assets/scripture.db")

    @classmethod
    def tearDownClass(cls):
        cls.db.close()

    def test_canon(self):
        self.assertEqual(self.db.execute("SELECT count(*) FROM book").fetchone(), (66,))
        self.assertEqual(self.db.execute("SELECT count(*) FROM chapter").fetchone(), (1189,))
        self.assertEqual(self.db.execute("SELECT count(*) FROM verse").fetchone(), (31102,))
        self.assertEqual(self.db.execute("SELECT name FROM book WHERE id IN (1,39,40,66) ORDER BY id").fetchall(),
                         [("Genesis",), ("Malachi",), ("Matthew",), ("Revelation",)])
        self.assertEqual(self.db.execute("PRAGMA foreign_key_check").fetchall(), [])

    def test_search(self):
        verses = self.db.execute("""SELECT v.book,v.chapter,v.number FROM verse_search
            JOIN verse v ON v.id=verse_search.docid WHERE verse_search MATCH ?""",
            ('"only" "son"',)).fetchall()
        self.assertIn((43, 3, 16), verses)

    def test_aggregate(self):
        total = self.db.execute("SELECT count(*) FROM cross_reference").fetchone()[0]
        self.assertEqual(total, self.db.execute("SELECT sum(count) FROM book_connection").fetchone()[0])
        self.assertEqual(total, 336848)
        related = self.db.execute("""SELECT count(*) FROM cross_reference r
            JOIN verse a ON a.id=r.source JOIN verse b ON b.id=r.start
            WHERE a.book=27 AND a.chapter=7 AND b.book=66""").fetchone()[0]
        self.assertGreater(related, 0)

    def test_import_report(self):
        report = json.loads((ROOT / "data/import-report.json").read_text(encoding="utf-8"))
        manifest = json.loads((ROOT / "data/source-manifest.json").read_text(encoding="utf-8"))
        self.assertEqual(self.db.execute("PRAGMA user_version").fetchone(), (manifest["schemaVersion"],))
        self.assertEqual(set(report["sha256"].values()), {source["sha256"] for source in manifest["datasets"]})
        self.assertEqual(len(report["unresolved"]), 0)
        self.assertEqual(report["counts"]["book_connection"], 3969)


if __name__ == "__main__":
    unittest.main(verbosity=2)
