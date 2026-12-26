package com.scriptureatlas.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import java.io.File

enum class Translation(val title: String, val edition: String) {
    BSB("Berean Standard Bible", "Third printing"),
    KJV("King James Version", "Authorized Version · eBible.org"),
    WEB("World English Bible", "Protestant edition · eBible.org"),
    ASV("American Standard Version", "1901 · eBible.org"),
    YLT("Young’s Literal Translation", "1898 · eBible.org")
}

internal class Translations private constructor(private val database: SQLiteDatabase) {
    fun chapter(address: Address, version: Translation): List<Verse> = database.rawQuery(
        "SELECT verse,text FROM reading WHERE version=? AND book=? AND chapter=? ORDER BY verse",
        arrayOf(version.name, address.book.toString(), address.chapter.toString())
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                val verse = cursor.getInt(0)
                add(Verse(verse, address.copy(verse = verse), cursor.getString(1)))
            }
        }
    }

    fun verse(address: Address, version: Translation): Verse? {
        val number = address.verse ?: 1
        return database.rawQuery(
            "SELECT verse,text FROM reading WHERE version=? AND book=? AND chapter=? AND verse=? LIMIT 1",
            arrayOf(version.name, address.book.toString(), address.chapter.toString(), number.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) Verse(cursor.getInt(0), address.copy(verse = cursor.getInt(0)), cursor.getString(1))
            else null
        }
    }

    fun search(terms: String, version: Translation): List<Verse> = database.rawQuery(
        "SELECT docid,book,chapter,verse,text FROM reading_search WHERE reading_search MATCH ? ORDER BY docid LIMIT 150",
        arrayOf("version:" + version.name + " " + terms)
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add(Verse(cursor.getInt(0), Address(cursor.getInt(1), cursor.getInt(2), cursor.getInt(3)), cursor.getString(4)))
            }
        }
    }

    companion object {
        fun open(context: Context): Translations {
            val file = File(context.filesDir, "translations-v2.db")
            File(context.filesDir, "translations-v1.db").takeIf { it.exists() }?.delete()
            if (!file.exists()) {
                val temporary = File(context.filesDir, "translations-install.tmp")
                try {
                    context.assets.open("translations.db").use { source ->
                        temporary.outputStream().use { source.copyTo(it) }
                    }
                    check(temporary.renameTo(file)) { "Could not install offline translations" }
                } catch (failure: Exception) {
                    temporary.delete()
                    throw failure
                }
            }
            return Translations(SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY))
        }
    }
}

@Composable
internal fun TranslationPicker(current: Translation, select: (Translation) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) { Text(current.name + " ▾") }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            Translation.entries.forEach { version ->
                DropdownMenuItem(text = { Text(version.name + " · " + version.title) }, onClick = {
                    expanded = false
                    select(version)
                })
            }
        }
    }
}

internal fun canonicalComparisonAddress(address: Address, source: Translation): Address {
    val verse = address.verse ?: return address
    return if (source == Translation.WEB && address.book == 45 && address.chapter == 14 && verse in 24..26)
        address.copy(chapter = 16, verse = verse + 1) else address
}

internal fun comparisonAddress(address: Address, target: Translation): Address {
    val verse = address.verse ?: return address
    return if (target == Translation.WEB && address.book == 45 && address.chapter == 16 && verse in 25..27)
        address.copy(chapter = 14, verse = verse - 1) else address
}
