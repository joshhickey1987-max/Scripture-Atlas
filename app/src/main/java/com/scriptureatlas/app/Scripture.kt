package com.scriptureatlas.app

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.util.Locale

data class Book(val id: Int, val name: String, val abbreviation: String, val chapters: Int)
data class Address(val book: Int, val chapter: Int, val verse: Int? = null)
data class VerseRange(val start: Address, val endVerse: Int? = null)
data class Verse(val id: Int, val address: Address, val text: String)
data class Reference(val first: Verse, val last: Verse, val anchor: String, val origin: Verse)
data class Connection(val source: Int, val target: Int, val count: Int)

class ReferenceParser(books: List<Book>) {
    private fun normalize(text: String) = text.lowercase(Locale.ROOT)
        .replace(Regex("[.\\s]+"), "")
        .replace(Regex("^iii(?=[a-z])"), "3")
        .replace(Regex("^ii(?=[a-z])"), "2")
        .replace(Regex("^i(?=(sam|king|chron|cor|thess|tim|pet|john))"), "1")

    private val aliases = buildMap {
        books.forEach { book ->
            put(normalize(book.name), book)
            put(normalize(book.abbreviation), book)
        }
        mapOf("psalm" to 19, "songofsongs" to 22, "songofsolomon" to 22,
            "jn" to 43, "mt" to 40, "mk" to 41, "lk" to 42, "1ki" to 11,
            "2ki" to 12, "1co" to 46, "2co" to 47).forEach { (alias, id) ->
            books.firstOrNull { it.id == id }?.let { put(alias, it) }
        }
    }

    fun parse(text: String): Address? {
        val match = Regex("^(.+?[a-z.])\\s*(\\d+)(?:\\s*:\\s*(\\d+))?$", RegexOption.IGNORE_CASE)
            .matchEntire(text.trim()) ?: return null
        val (name, chapterText, verseText) = match.destructured
        val book = aliases[normalize(name)] ?: return null
        val chapter = chapterText.toIntOrNull()?.takeIf { it in 1..book.chapters } ?: return null
        val verse = if (verseText.isEmpty()) null else verseText.toIntOrNull()?.takeIf { it > 0 } ?: return null
        return Address(book.id, chapter, verse)
    }

    fun parseRange(text: String): VerseRange? {
        val match = Regex("^(.+?[a-z.])\\s*(\\d+)(?:\\s*:\\s*(\\d+)(?:\\s*[-–]\\s*(\\d+))?)?$", RegexOption.IGNORE_CASE)
            .matchEntire(text.trim()) ?: return null
        val (name, chapterText, startText, endText) = match.destructured
        val book = aliases[normalize(name)] ?: return null
        val chapter = chapterText.toIntOrNull()?.takeIf { it in 1..book.chapters } ?: return null
        val startVerse = if (startText.isEmpty()) null else startText.toIntOrNull()?.takeIf { it > 0 } ?: return null
        val endVerse = if (endText.isEmpty()) null else endText.toIntOrNull()?.takeIf { startVerse != null && it >= startVerse } ?: return null
        return VerseRange(Address(book.id, chapter, startVerse), endVerse)
    }
}

class Scripture private constructor(private val database: SQLiteDatabase, private val translations: Translations) {
    val books = query("SELECT b.id,b.name,b.abbreviation,count(*) FROM book b JOIN chapter c ON c.book=b.id GROUP BY b.id ORDER BY b.id") {
        Book(getInt(0), getString(1), getString(2), getInt(3))
    }
    val parser = ReferenceParser(books)
    val connections by lazy {
        query("SELECT source,target,count FROM book_connection ORDER BY count DESC") {
            Connection(getInt(0), getInt(1), getInt(2))
        }
    }

    fun label(address: Address): String = books[address.book - 1].name + " " + address.chapter +
        (address.verse?.let { ":$it" } ?: "")

    fun rangeLabel(range: VerseRange): String = label(range.start) +
        (range.endVerse?.takeIf { it != range.start.verse }?.let { "–$it" } ?: "")

    fun chapter(address: Address, version: Translation = Translation.BSB): List<Verse> = if (version != Translation.BSB) translations.chapter(address, version) else query(
        "SELECT id,book,chapter,number,text FROM verse WHERE book=? AND chapter=? ORDER BY number",
        address.book.toString(), address.chapter.toString(), mapper = { readVerse() }
    )

    fun verse(address: Address, version: Translation = Translation.BSB): Verse? {
        val number = address.verse ?: 1
        if (version != Translation.BSB) return translations.verse(address.copy(verse = number), version)
        return query(
            "SELECT id,book,chapter,number,text FROM verse WHERE book=? AND chapter=? AND number=? LIMIT 1",
            address.book.toString(), address.chapter.toString(), number.toString(), mapper = { readVerse() }
        ).firstOrNull()
    }

    fun resolve(text: String): Address? = parser.parse(text)?.takeIf { verse(it) != null }

    fun adjacent(address: Address, direction: Int): Address? {
        val chapter = address.chapter + direction
        val book = books[address.book - 1]
        if (chapter in 1..book.chapters) return Address(book.id, chapter)
        val nextBook = books.getOrNull(book.id - 1 + direction) ?: return null
        return Address(nextBook.id, if (direction < 0) nextBook.chapters else 1)
    }

    fun search(text: String, version: Translation = Translation.BSB): List<Verse> {
        val words = Regex("[\\p{L}\\p{N}]+").findAll(text).take(12).map { it.value }.toList()
        if (words.isEmpty()) return emptyList()
        if (version != Translation.BSB) return translations.search(words.joinToString(" ") { "\"$it\"" }, version)
        return query("""SELECT v.id,v.book,v.chapter,v.number,v.text FROM verse_search
            JOIN verse v ON v.id=verse_search.docid WHERE verse_search MATCH ?
            ORDER BY v.id LIMIT 150""", words.joinToString(" ") { "\"$it\"" }, mapper = { readVerse() })
    }

    fun references(verse: Verse): List<Reference> {
        val canonical = this.verse(verse.address) ?: return emptyList()
        return readReferences("r.source=?", canonical.id.toString())
    }

    fun examples(source: Int, target: Int) = readReferences(
        "r.source IN (SELECT id FROM verse WHERE book=?) AND a.book=?",
        source.toString(), target.toString()
    )

    private fun readReferences(filter: String, vararg args: String) = query(
        """SELECT a.id,a.book,a.chapter,a.number,a.text,b.id,b.book,b.chapter,b.number,b.text,r.anchor,o.id,o.book,o.chapter,o.number,o.text
            FROM cross_reference r JOIN verse a ON a.id=r.start JOIN verse b ON b.id=r.end JOIN verse o ON o.id=r.source
            WHERE $filter ORDER BY r.source,r.start,r.end LIMIT 250""", *args
    ) { Reference(readVerse(), readVerse(5), getString(10), readVerse(11)) }

    fun connectionPath(source: Int, target: Int, omitDirect: Boolean = false): List<Connection> {
        val edges = connections.groupBy { it.source }
        val visited = mutableSetOf(source)
        val queue = ArrayDeque<List<Connection>>()
        queue.add(emptyList())
        while (queue.isNotEmpty()) {
            val path = queue.removeFirst()
            val current = path.lastOrNull()?.target ?: source
            if (current == target) return path
            for (edge in edges[current].orEmpty()) {
                if (omitDirect && current == source && edge.target == target) continue
                if (visited.add(edge.target)) queue.add(path + edge)
            }
        }
        return emptyList()
    }

    private fun <T> query(sql: String, vararg args: String, mapper: Cursor.() -> T): List<T> =
        database.rawQuery(sql, arrayOf(*args)).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.mapper()) }
        }

    companion object {
        @Volatile private var instance: Scripture? = null

        fun open(context: Context): Scripture = instance ?: synchronized(this) {
            instance ?: load(context).also { instance = it }
        }

        private fun load(context: Context): Scripture {
            val file = File(context.filesDir, "scripture-v2.db")
            File(context.filesDir, "scripture-v1.db").takeIf { it.exists() }?.delete()
            if (!file.exists()) {
                val temp = File(context.filesDir, "scripture-install.tmp")
                try {
                    context.assets.open("scripture.db").use { source ->
                        temp.outputStream().use { output -> source.copyTo(output) }
                    }
                    check(temp.renameTo(file)) { "Could not install the offline Bible" }
                } catch (failure: Exception) {
                    temp.delete()
                    throw failure
                }
            }
            return Scripture(SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY), Translations.open(context))
        }
    }
}

private fun Cursor.readVerse(offset: Int = 0) = Verse(getInt(offset),
    Address(getInt(offset + 1), getInt(offset + 2), getInt(offset + 3)), getString(offset + 4))

