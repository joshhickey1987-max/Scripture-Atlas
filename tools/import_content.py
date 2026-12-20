"""Build the offline SQLite content package from the pinned publisher files."""
import csv
import hashlib
import io
import json
import re
import sqlite3
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
UPSTREAM = ROOT / "data/upstream"
ASSETS = ROOT / "app/src/main/assets"
BSB = "2ac3af1de52d4e68261cba91d85c320b7eadc6560e830d99e591767b8ff5ca96"
XREF = "dcde7625a62618aed3f0f068beabeb884b624ba2588eaba5c9076079a70f4f9c"
ABBREVIATIONS = ("Gen|Exod|Lev|Num|Deut|Josh|Judg|Ruth|1 Sam|2 Sam|1 Kgs|2 Kgs|1 Chr|2 Chr|"
                 "Ezra|Neh|Esth|Job|Ps|Prov|Eccl|Song|Isa|Jer|Lam|Ezek|Dan|Hos|Joel|Amos|Obad|"
                 "Jonah|Mic|Nah|Hab|Zeph|Hag|Zech|Mal|Matt|Mark|Luke|John|Acts|Rom|1 Cor|2 Cor|"
                 "Gal|Eph|Phil|Col|1 Thess|2 Thess|1 Tim|2 Tim|Titus|Phlm|Heb|Jas|1 Pet|2 Pet|"
                 "1 John|2 John|3 John|Jude|Rev").split("|")
REFERENCE = re.compile(r"(.+?) (\d+):(\d+)")
TARGET = re.compile(r"(.+?) (\d+):([\d:,\-]+)")


def verify(path, expected):
    actual = hashlib.file_digest(path.open("rb"), "sha256").hexdigest()
    if actual != expected:
        raise ValueError(f"{path.name}: SHA-256 mismatch ({actual})")


def load_verses(db, path):
    names = {}
    chapters = set()
    verses = {}
    with path.open(encoding="utf-8-sig", newline="") as handle:
        for _ in range(3):
            next(handle)
        for reference, text in csv.reader(handle, delimiter="\t", quoting=csv.QUOTE_NONE):
            name, chapter, verse = REFERENCE.fullmatch(reference).groups()
            book = names.setdefault(name, len(names) + 1)
            chapter, verse = int(chapter), int(verse)
            chapters.add((book, chapter))
            verses[book, chapter, verse] = (len(verses) + 1, text)
    if (len(names), len(chapters), len(verses)) != (66, 1189, 31102):
        raise ValueError("Unexpected canonical content counts")
    db.executemany("INSERT INTO book VALUES (?, ?, ?)",
                   ((book, name, ABBREVIATIONS[book - 1]) for name, book in names.items()))
    db.executemany("INSERT INTO chapter VALUES (?, ?)", sorted(chapters))
    db.executemany("INSERT INTO verse VALUES (?, ?, ?, ?, ?)",
                   ((key, *address, text) for address, (key, text) in verses.items()))
    db.execute("INSERT INTO verse_search(rowid,text) SELECT id,text FROM verse")
    return {address: value[0] for address, value in verses.items()}


def target_spans(book, chapter, expression, verses):
    for part in expression.split(","):
        left, _, right = part.partition("-")
        if ":" in left:
            chapter, left = map(int, left.split(":"))
        start = verses[book, chapter, int(left)]
        last_chapter, last_verse = map(int, right.split(":")) if ":" in right else (
            chapter, int(right or left))
        end = verses[book, last_chapter, last_verse]
        if end < start:
            raise ValueError("Descending passage range")
        yield start, end


def load_references(db, path, verses):
    books = {name: index for index, name in enumerate(ABBREVIATIONS, start=1)}
    skipped = []
    rows = []
    with zipfile.ZipFile(path) as archive:
        with archive.open("bible-cross-references-2.3/tsv/crossreferences_bsb.tsv") as stream:
            reader = csv.DictReader(io.TextIOWrapper(stream, encoding="utf-8-sig"), delimiter="\t")
            for item in reader:
                origin = (item["book"], item["chapter"], item["verse"])
                source = verses.get((books[origin[0]], int(origin[1]), int(origin[2])))
                for raw in re.split(r"[|;]", item["references"]):
                    if not raw.strip():
                        continue
                    try:
                        match = TARGET.fullmatch(raw.strip())
                        if not match or source is None:
                            raise ValueError("Unresolved passage")
                        book, chapter, expression = match.groups()
                        spans = list(target_spans(books[book], int(chapter), expression, verses))
                        rows.extend((source, start, end, item["anchor"]) for start, end in spans)
                    except (ValueError, KeyError):
                        skipped.append({"source": " ".join(origin), "target": raw})
    db.executemany("INSERT OR IGNORE INTO cross_reference VALUES (?, ?, ?, ?)", rows)
    db.execute("""INSERT INTO book_connection
        SELECT a.book, b.book, count(*) FROM cross_reference r
        JOIN verse a ON a.id=r.source JOIN verse b ON b.id=r.start
        GROUP BY a.book, b.book""")
    return skipped


def main():
    bsb, references = UPSTREAM / "bsb.txt", UPSTREAM / "crossrefs-v2.3.zip"
    verify(bsb, BSB)
    verify(references, XREF)
    ASSETS.mkdir(parents=True, exist_ok=True)
    db_path = ASSETS / "scripture.db"
    temp = db_path.with_suffix(".tmp")
    temp.unlink(missing_ok=True)
    with sqlite3.connect(temp) as db:
        db.executescript((ROOT / "data/content.sql").read_text(encoding="utf-8"))
        verses = load_verses(db, bsb)
        skipped = load_references(db, references, verses)
        if db.execute("PRAGMA integrity_check").fetchone() != ("ok",):
            raise ValueError("SQLite integrity check failed")
        if db.execute("PRAGMA foreign_key_check").fetchone():
            raise ValueError("Invalid content relationships")
        counts = {table: db.execute(f"SELECT count(*) FROM {table}").fetchone()[0]
                  for table in ("book", "chapter", "verse", "cross_reference", "book_connection")}
    db.close()
    temp.replace(db_path)
    report = {"counts": counts, "unresolved": skipped, "sha256": {"bsb": BSB, "crossrefs": XREF}}
    (ROOT / "data/import-report.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(counts, "unresolved targets:", len(skipped))


if __name__ == "__main__":
    main()
