package com.scriptureatlas.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.compose.ui.graphics.Color

enum class HighlightColor(
    val id: Int,
    val label: String,
    val lightTint: Color,
    val darkTint: Color,
    val swatch: Color
) {
    GOLD(1, "Gold", Color(0xFFF3DFA8), Color(0xFF564424), Color(0xFFD4A24C)),
    FOREST(2, "Forest", Color(0xFFCDE0D3), Color(0xFF234235), Color(0xFF2E6B52)),
    TERRACOTTA(3, "Terracotta", Color(0xFFF0CEC0), Color(0xFF5A3327), Color(0xFFB86344)),
    SLATE(4, "Slate", Color(0xFFCDE0EE), Color(0xFF233B4D), Color(0xFF4C7A9B)),
    OLIVE(5, "Olive", Color(0xFFDDE2C4), Color(0xFF3E4428), Color(0xFF7B854B));

    companion object {
        fun fromId(id: Int): HighlightColor = entries.firstOrNull { it.id == id } ?: GOLD
    }
}

data class SavedVerse(
    val address: Address,
    val bookmarked: Boolean,
    val highlighted: Boolean,
    val note: String,
    val highlightColor: Int = 1
)

data class StudyNote(
    val id: Long,
    val title: String,
    val body: String,
    val updatedAt: Long
)

class StudyLibrary internal constructor(context: Context, databaseName: String) :
    SQLiteOpenHelper(context, databaseName, null, 3) {
    constructor(context: Context) : this(context, "personal.db")

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE saved(book INTEGER NOT NULL, chapter INTEGER NOT NULL,
            verse INTEGER NOT NULL, bookmark INTEGER NOT NULL, highlight INTEGER NOT NULL,
            note TEXT NOT NULL, highlight_color INTEGER NOT NULL DEFAULT 1,
            PRIMARY KEY(book,chapter,verse))""")
        createCollections(db)
        createNotebookAndHistory(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        check(oldVersion in 1 until newVersion && newVersion == 3) {
            "Missing migration from $oldVersion to $newVersion"
        }
        if (oldVersion < 2) createCollections(db)
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE saved ADD COLUMN highlight_color INTEGER NOT NULL DEFAULT 1")
            createNotebookAndHistory(db)
        }
    }

    private fun createCollections(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE research_collection(id INTEGER PRIMARY KEY, title TEXT NOT NULL UNIQUE COLLATE NOCASE)")
        db.execSQL("""CREATE TABLE collection_passage(collection INTEGER NOT NULL REFERENCES research_collection(id) ON DELETE CASCADE,
            book INTEGER NOT NULL, chapter INTEGER NOT NULL, verse INTEGER NOT NULL,
            PRIMARY KEY(collection,book,chapter,verse))""")
    }

    private fun createNotebookAndHistory(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS study_note(
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            title TEXT NOT NULL,
            body TEXT NOT NULL,
            updated_at INTEGER NOT NULL)""")
        db.execSQL("""CREATE TABLE IF NOT EXISTS recent_history(
            book INTEGER NOT NULL,
            chapter INTEGER NOT NULL,
            verse INTEGER NOT NULL,
            visited_at INTEGER NOT NULL,
            PRIMARY KEY(book,chapter))""")
    }

    internal fun collections(): List<ResearchCollection> =
        readableDatabase.rawQuery("SELECT id,title FROM research_collection ORDER BY title", null).use {
            buildList { while (it.moveToNext()) add(ResearchCollection(it.getLong(0), it.getString(1))) }
        }

    fun createCollection(title: String) {
        require(title.isNotBlank())
        writableDatabase.execSQL("INSERT OR IGNORE INTO research_collection(title) VALUES (?)", arrayOf(title.trim()))
    }

    fun renameCollection(id: Long, title: String): Boolean {
        val clean = title.trim()
        require(clean.isNotBlank())
        val exists = readableDatabase.rawQuery(
            "SELECT 1 FROM research_collection WHERE title=? COLLATE NOCASE AND id!=? LIMIT 1",
            arrayOf(clean, id.toString())
        ).use { it.moveToFirst() }
        if (exists) return false
        val values = ContentValues().apply { put("title", clean) }
        return writableDatabase.update("research_collection", values, "id=?", arrayOf(id.toString())) > 0
    }

    fun deleteCollection(id: Long) {
        writableDatabase.delete("research_collection", "id=?", arrayOf(id.toString()))
    }

    fun collectionsContaining(address: Address): Set<Long> {
        val verse = address.verse ?: return emptySet()
        return readableDatabase.rawQuery(
            "SELECT collection FROM collection_passage WHERE book=? AND chapter=? AND verse=?",
            arrayOf(address.book.toString(), address.chapter.toString(), verse.toString())
        ).use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getLong(0)) }
        }
    }

    fun collectionPassages(collection: Long): List<Address> =
        readableDatabase.rawQuery(
            "SELECT book,chapter,verse FROM collection_passage WHERE collection=? ORDER BY book,chapter,verse",
            arrayOf(collection.toString())
        ).use {
            buildList { while (it.moveToNext()) add(Address(it.getInt(0), it.getInt(1), it.getInt(2))) }
        }

    fun setCollectionPassage(collection: Long, address: Address, include: Boolean) {
        val args = arrayOf<Any>(collection, address.book, address.chapter, requireNotNull(address.verse))
        val sql = if (include) "INSERT OR IGNORE INTO collection_passage VALUES (?,?,?,?)"
        else "DELETE FROM collection_passage WHERE collection=? AND book=? AND chapter=? AND verse=?"
        writableDatabase.execSQL(sql, args)
    }

    fun all(): List<SavedVerse> = readableDatabase.query(
        "saved",
        arrayOf("book", "chapter", "verse", "bookmark", "highlight", "note", "highlight_color"),
        null, null, null, null, "book,chapter,verse"
    ).use {
        buildList {
            while (it.moveToNext()) add(
                SavedVerse(
                    Address(it.getInt(0), it.getInt(1), it.getInt(2)),
                    it.getInt(3) != 0,
                    it.getInt(4) != 0,
                    it.getString(5),
                    it.getInt(6)
                )
            )
        }
    }

    fun save(item: SavedVerse) {
        val (book, chapter, verse) = item.address
        requireNotNull(verse)
        val database = writableDatabase
        if (!item.bookmarked && !item.highlighted && item.note.isBlank()) {
            database.delete(
                "saved", "book=? AND chapter=? AND verse=?",
                arrayOf(book.toString(), chapter.toString(), verse.toString())
            )
            return
        }
        val values = ContentValues().apply {
            put("book", book)
            put("chapter", chapter)
            put("verse", verse)
            put("bookmark", item.bookmarked)
            put("highlight", item.highlighted)
            put("note", item.note)
            put("highlight_color", item.highlightColor.coerceIn(1, 5))
        }
        database.insertWithOnConflict("saved", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun notes(): List<StudyNote> = readableDatabase.rawQuery(
        "SELECT id,title,body,updated_at FROM study_note ORDER BY updated_at DESC", null
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(StudyNote(cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getLong(3)))
            }
        }
    }

    fun saveNote(id: Long?, title: String, body: String): Long {
        val cleanTitle = title.trim().ifEmpty { "Study Note" }
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("title", cleanTitle)
            put("body", body)
            put("updated_at", now)
        }
        return if (id != null && id > 0L) {
            writableDatabase.update("study_note", values, "id=?", arrayOf(id.toString()))
            id
        } else {
            writableDatabase.insert("study_note", null, values)
        }
    }

    fun deleteNote(id: Long) {
        writableDatabase.delete("study_note", "id=?", arrayOf(id.toString()))
    }

    fun recordHistory(address: Address) {
        val values = ContentValues().apply {
            put("book", address.book)
            put("chapter", address.chapter)
            put("verse", address.verse ?: 1)
            put("visited_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("recent_history", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        writableDatabase.execSQL(
            "DELETE FROM recent_history WHERE rowid NOT IN (SELECT rowid FROM recent_history ORDER BY visited_at DESC, rowid DESC LIMIT 25)"
        )
    }

    fun recentHistory(limit: Int = 20): List<Address> = readableDatabase.rawQuery(
        "SELECT book,chapter,verse FROM recent_history ORDER BY visited_at DESC, rowid DESC LIMIT ?",
        arrayOf(limit.toString())
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(Address(cursor.getInt(0), cursor.getInt(1), cursor.getInt(2)))
            }
        }
    }

    fun clearHistory() {
        writableDatabase.delete("recent_history", null, null)
    }
}
