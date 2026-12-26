package com.scriptureatlas.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.content.ContentValues

data class SavedVerse(val address: Address, val bookmarked: Boolean, val highlighted: Boolean, val note: String)

class StudyLibrary internal constructor(context: Context, databaseName: String) :
    SQLiteOpenHelper(context, databaseName, null, 2) {
    constructor(context: Context) : this(context, "personal.db")
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE saved(book INTEGER NOT NULL, chapter INTEGER NOT NULL,
            verse INTEGER NOT NULL, bookmark INTEGER NOT NULL, highlight INTEGER NOT NULL,
            note TEXT NOT NULL, PRIMARY KEY(book,chapter,verse))""")
        createCollections(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        check(oldVersion == 1 && newVersion == 2) { "Missing migration from $oldVersion to $newVersion" }
        createCollections(db)
    }

    private fun createCollections(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE research_collection(id INTEGER PRIMARY KEY, title TEXT NOT NULL UNIQUE COLLATE NOCASE)")
        db.execSQL("""CREATE TABLE collection_passage(collection INTEGER NOT NULL REFERENCES research_collection(id) ON DELETE CASCADE,
            book INTEGER NOT NULL, chapter INTEGER NOT NULL, verse INTEGER NOT NULL,
            PRIMARY KEY(collection,book,chapter,verse))""")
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
        readableDatabase.rawQuery("SELECT book,chapter,verse FROM collection_passage WHERE collection=? ORDER BY book,chapter,verse",
            arrayOf(collection.toString())).use {
            buildList { while (it.moveToNext()) add(Address(it.getInt(0), it.getInt(1), it.getInt(2))) }
        }

    fun setCollectionPassage(collection: Long, address: Address, include: Boolean) {
        val args = arrayOf<Any>(collection, address.book, address.chapter, requireNotNull(address.verse))
        val sql = if (include) "INSERT OR IGNORE INTO collection_passage VALUES (?,?,?,?)"
            else "DELETE FROM collection_passage WHERE collection=? AND book=? AND chapter=? AND verse=?"
        writableDatabase.execSQL(sql, args)
    }

    fun all(): List<SavedVerse> = readableDatabase.query("saved",
        arrayOf("book","chapter","verse","bookmark","highlight","note"),
        null,null,null,null,"book,chapter,verse").use {
        buildList {
            while (it.moveToNext()) add(SavedVerse(Address(it.getInt(0), it.getInt(1), it.getInt(2)),
                it.getInt(3) != 0, it.getInt(4) != 0, it.getString(5)))
        }
    }

    fun save(item: SavedVerse) {
        val (book, chapter, verse) = item.address
        requireNotNull(verse)
        val database = writableDatabase
        if (!item.bookmarked && !item.highlighted && item.note.isBlank()) {
            database.delete("saved", "book=? AND chapter=? AND verse=?",
                arrayOf(book.toString(), chapter.toString(), verse.toString()))
            return
        }
        val values = ContentValues().apply {
            put("book", book)
            put("chapter", chapter)
            put("verse", verse)
            put("bookmark", item.bookmarked)
            put("highlight", item.highlighted)
            put("note", item.note)
        }
        database.insertWithOnConflict("saved", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }
}
