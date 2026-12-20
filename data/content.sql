PRAGMA foreign_keys = ON;
PRAGMA user_version = 2;
CREATE TABLE book(id INTEGER PRIMARY KEY, name TEXT NOT NULL UNIQUE, abbreviation TEXT NOT NULL UNIQUE);
CREATE TABLE chapter(book INTEGER NOT NULL REFERENCES book(id), number INTEGER NOT NULL,
    PRIMARY KEY(book,number)) WITHOUT ROWID;
CREATE TABLE verse(id INTEGER PRIMARY KEY, book INTEGER NOT NULL, chapter INTEGER NOT NULL,
    number INTEGER NOT NULL, text TEXT NOT NULL, UNIQUE(book,chapter,number),
    FOREIGN KEY(book,chapter) REFERENCES chapter(book,number));
CREATE VIRTUAL TABLE verse_search USING fts4(text, tokenize=unicode61);
CREATE TABLE cross_reference(source INTEGER NOT NULL REFERENCES verse(id),
    start INTEGER NOT NULL REFERENCES verse(id), end INTEGER NOT NULL REFERENCES verse(id),
    anchor TEXT NOT NULL, PRIMARY KEY(source,start,end,anchor), CHECK(end>=start)) WITHOUT ROWID;
CREATE TABLE book_connection(source INTEGER NOT NULL REFERENCES book(id),
    target INTEGER NOT NULL REFERENCES book(id), count INTEGER NOT NULL,
    PRIMARY KEY(source,target)) WITHOUT ROWID;
