"""Build the bundled KJV, WEB, ASV and YLT comparison database from pinned eBible.org VPL exports."""
import hashlib
import re
import sqlite3
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DATASETS = {
    "ASV": ("eng-asv", "6c41b8020cba9cf7041689f2356c55859e28023405537388be08bad93df2b050", 31102),
    "YLT": ("engylt", "653e9f1d8487de46e11574165a6355d3135ae378fb2198ee4128dedc06c8ca56", 31102),
    "KJV": ("eng-kjv2006", "ee4cae32cddded36d9dfcb524c70c03dcf930cf04924ca34c9b805bac39210d4", 31102),
    "WEB": ("engwebp", "a1359348de092f0e7c7d6e228d83d78f95c73923c1dc9880623df5097aba16fc", 31103),
}
BOOKS = """GEN EXO LEV NUM DEU JOS JDG RUT 1SA 2SA 1KI 2KI 1CH 2CH EZR NEH EST JOB PSA PRO ECC SOL
ISA JER LAM EZE DAN HOS JOE AMO OBA JON MIC NAH HAB ZEP HAG ZEC MAL MAT MAR LUK JOH ACT ROM 1CO
2CO GAL EPH PHI COL 1TH 2TH 1TI 2TI TIT PHM HEB JAM 1PE 2PE 1JO 2JO 3JO JUD REV""".split()
IDS = {code: index for index, code in enumerate(BOOKS, 1)}
LINE = re.compile(r"([A-Z0-9]{3}) (\d+):(\d+) (.*)")


def load(code, edition, checksum, count):
    archive = ROOT / f"data/upstream/{edition}_vpl.zip"
    with archive.open("rb") as file:
        if hashlib.file_digest(file, "sha256").hexdigest() != checksum:
            raise ValueError(f"{archive.name} has an unexpected checksum")
    with zipfile.ZipFile(archive) as file:
        lines = file.read(f"{edition}_vpl.txt").decode("utf-8-sig").splitlines()
    if len(lines) != count:
        raise ValueError(f"{edition} contains {len(lines)} lines, expected {count}")
    for line in lines:
        book, chapter, verse, text = LINE.fullmatch(line).groups()
        if text:
            yield code, IDS[book], int(chapter), int(verse), text


def main():
    assets = ROOT / "app/src/main/assets"
    out = assets / "translations.db"
    temp = out.with_suffix(".tmp")
    temp.unlink(missing_ok=True)
    db = sqlite3.connect(temp)
    try:
        with db:
            db.execute("""CREATE TABLE reading(version TEXT NOT NULL, book INTEGER NOT NULL,
                chapter INTEGER NOT NULL, verse INTEGER NOT NULL, text TEXT NOT NULL,
                PRIMARY KEY(version,book,chapter,verse)) WITHOUT ROWID""")
            for version, dataset in DATASETS.items():
                db.executemany("INSERT INTO reading VALUES (?,?,?,?,?)", load(version, *dataset))
            db.execute("CREATE VIRTUAL TABLE reading_search USING fts4(version,book,chapter,verse,text,notindexed=book,notindexed=chapter,notindexed=verse,tokenize=unicode61)")
            db.execute("INSERT INTO reading_search SELECT version,book,chapter,verse,text FROM reading")
            coverage = db.execute("""SELECT version,count(*),count(DISTINCT book) FROM reading
                GROUP BY version ORDER BY version""").fetchall()
            chapters = db.execute("""SELECT version,count(*) FROM
                (SELECT DISTINCT version,book,chapter FROM reading) GROUP BY version""").fetchall()
            if coverage != [("ASV", 31086, 66), ("KJV", 31102, 66), ("WEB", 31098, 66), ("YLT", 31102, 66)] or chapters != [(code, 1189) for code in sorted(DATASETS)]:
                raise ValueError(f"Unexpected coverage: {coverage}, {chapters}")
            if db.execute("PRAGMA integrity_check").fetchone() != ("ok",):
                raise ValueError("Translation database failed integrity check")
        print(coverage, chapters)
    finally:
        db.close()
    temp.replace(out)


if __name__ == "__main__":
    main()

