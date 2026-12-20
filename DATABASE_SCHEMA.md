# Database schema

The full content schema is defined in data/content.sql. The book table has stable 1-based canonical IDs. Chapter addresses use the book ID and chapter number. The verse table has canonical numeric IDs and a unique book, chapter, and verse key. The verse_search index shares row IDs with the verse table.

Cross-reference records link a source verse to the first and last verse of a contiguous destination span. The import splits discontiguous lists, validates all endpoints, and deduplicates identical rows. The book_connection table counts normalized records by directed book pair.

The separate personal database has one row per book, chapter, and verse with a bookmark flag, highlight flag, and note. Reading position and display preferences live in a reader preferences file. Plan completion lives in a distinct preferences file. Historical date ranges use astronomical years internally and BCE/CE display labels.

Personal schema version 2 adds research_collection and collection_passage. The migration from version 1 preserves saved verses and adds the collection tables in the SQLiteOpenHelper upgrade transaction.

## Upgrade storage

translations-v2.db is an immutable replacement content package. It adds ASV, YLT and reading_search, an FTS4 index for edition-scoped queries. The BSB reference store and personal database remain separate. Existing WEB doxology alignment is reused for comparison and canonical saved-verse lookup, with the original lookup retained for prior WEB records.

atlas.json contains regional land polygons and place candidates. Each stable place key combines the upstream ancient and modern identifiers. References store canonical book, chapter and verse. Saved places use separate Android preferences. Timeline, archaeology and people currently share curated in-app records and route links. A comprehensive normalized knowledge database remains pending.
