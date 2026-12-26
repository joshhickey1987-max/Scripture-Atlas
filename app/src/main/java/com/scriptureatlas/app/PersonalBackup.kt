package com.scriptureatlas.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal data class BackupCollection(val title: String, val passages: List<Address>)
internal data class BackupNote(val title: String, val body: String)

internal data class PersonalBackupData(
    val savedVerses: List<SavedVerse>,
    val collections: List<BackupCollection>,
    val savedPlaces: Set<String>,
    val readingPlans: Map<String, Set<String>>,
    val studyNotes: List<BackupNote> = emptyList()
)

internal object PersonalBackup {
    private const val FORMAT_VERSION = 2

    fun serialize(data: PersonalBackupData): String {
        val root = JSONObject()
        root.put("format", "scripture-atlas-backup")
        root.put("version", FORMAT_VERSION)

        val versesJson = JSONArray()
        for (item in data.savedVerses) {
            val verse = item.address.verse ?: continue
            versesJson.put(JSONObject().apply {
                put("book", item.address.book)
                put("chapter", item.address.chapter)
                put("verse", verse)
                put("bookmarked", item.bookmarked)
                put("highlighted", item.highlighted)
                put("highlightColor", item.highlightColor)
                put("note", item.note)
            })
        }
        root.put("savedVerses", versesJson)

        val collectionsJson = JSONArray()
        for (collection in data.collections) {
            val passagesJson = JSONArray()
            for (address in collection.passages) {
                val verse = address.verse ?: continue
                passagesJson.put(JSONArray().put(address.book).put(address.chapter).put(verse))
            }
            collectionsJson.put(JSONObject().apply {
                put("title", collection.title)
                put("passages", passagesJson)
            })
        }
        root.put("collections", collectionsJson)

        val notesJson = JSONArray()
        for (note in data.studyNotes) {
            notesJson.put(JSONObject().apply {
                put("title", note.title)
                put("body", note.body)
            })
        }
        root.put("studyNotes", notesJson)

        val placesJson = JSONArray()
        for (placeId in data.savedPlaces.sorted()) placesJson.put(placeId)
        root.put("savedPlaces", placesJson)

        val plansJson = JSONObject()
        for ((planName, done) in data.readingPlans) {
            val arr = JSONArray()
            for (day in done.sorted()) arr.put(day)
            plansJson.put(planName, arr)
        }
        root.put("readingPlans", plansJson)
        return root.toString(2)
    }

    fun parse(jsonText: String): PersonalBackupData {
        val root = JSONObject(jsonText)
        require(root.optString("format") == "scripture-atlas-backup") { "Unrecognized backup format." }

        val savedVerses = buildList {
            val arr = root.optJSONArray("savedVerses") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val book = obj.optInt("book", 0)
                val chapter = obj.optInt("chapter", 0)
                val verse = obj.optInt("verse", 0)
                if (book in 1..66 && chapter > 0 && verse > 0) {
                    add(
                        SavedVerse(
                            Address(book, chapter, verse),
                            obj.optBoolean("bookmarked", false),
                            obj.optBoolean("highlighted", false),
                            obj.optString("note", ""),
                            obj.optInt("highlightColor", 1).coerceIn(1, 5)
                        )
                    )
                }
            }
        }

        val collections = buildList {
            val arr = root.optJSONArray("collections") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val title = obj.optString("title", "").trim()
                if (title.isEmpty()) continue
                val passages = buildList {
                    val pArr = obj.optJSONArray("passages") ?: JSONArray()
                    for (j in 0 until pArr.length()) {
                        val tuple = pArr.getJSONArray(j)
                        if (tuple.length() >= 3) {
                            val b = tuple.optInt(0, 0)
                            val c = tuple.optInt(1, 0)
                            val v = tuple.optInt(2, 0)
                            if (b in 1..66 && c > 0 && v > 0) add(Address(b, c, v))
                        }
                    }
                }
                add(BackupCollection(title, passages))
            }
        }

        val studyNotes = buildList {
            val arr = root.optJSONArray("studyNotes") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val title = obj.optString("title", "").trim()
                val body = obj.optString("body", "")
                if (title.isNotEmpty() || body.isNotBlank()) add(BackupNote(title.ifEmpty { "Study Note" }, body))
            }
        }

        val savedPlaces = buildSet {
            val arr = root.optJSONArray("savedPlaces") ?: JSONArray()
            for (i in 0 until arr.length()) {
                arr.optString(i, "").takeIf { it.isNotBlank() }?.let(::add)
            }
        }

        val readingPlans = buildMap {
            val obj = root.optJSONObject("readingPlans") ?: JSONObject()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val planName = keys.next()
                val arr = obj.optJSONArray(planName) ?: continue
                put(planName, buildSet {
                    for (i in 0 until arr.length()) {
                        arr.optString(i, "").takeIf { it.isNotBlank() }?.let(::add)
                    }
                })
            }
        }
        return PersonalBackupData(savedVerses, collections, savedPlaces, readingPlans, studyNotes)
    }

    fun exportFromDevice(context: Context, library: StudyLibrary): String {
        val saved = library.all()
        val collections = library.collections().map { col ->
            BackupCollection(col.title, library.collectionPassages(col.id))
        }
        val notes = library.notes().map { BackupNote(it.title, it.body) }
        val atlasPrefs = context.getSharedPreferences("atlas_places", 0)
        val savedPlaces = atlasPrefs.getStringSet("saved", emptySet()).orEmpty().toSet()
        val planPrefs = context.getSharedPreferences("reading_plans", 0)
        val plans = buildMap {
            for ((key, value) in planPrefs.all) {
                if (value is Set<*>) {
                    put(key, value.mapNotNull { it as? String }.toSet())
                }
            }
        }
        return serialize(PersonalBackupData(saved, collections, savedPlaces, plans, notes))
    }

    fun restoreToDevice(context: Context, library: StudyLibrary, jsonText: String): Int {
        val data = parse(jsonText)
        for (item in data.savedVerses) library.save(item)
        for (col in data.collections) {
            library.createCollection(col.title)
            val id = library.collections().firstOrNull { it.title.equals(col.title, true) }?.id ?: continue
            for (address in col.passages) library.setCollectionPassage(id, address, true)
        }
        val existingNotes = library.notes().map { it.title to it.body }.toSet()
        for (note in data.studyNotes) {
            if ((note.title to note.body) !in existingNotes) {
                library.saveNote(null, note.title, note.body)
            }
        }
        if (data.savedPlaces.isNotEmpty()) {
            val atlasPrefs = context.getSharedPreferences("atlas_places", 0)
            val merged = atlasPrefs.getStringSet("saved", emptySet()).orEmpty() + data.savedPlaces
            atlasPrefs.edit().putStringSet("saved", merged).apply()
        }
        if (data.readingPlans.isNotEmpty()) {
            val planPrefs = context.getSharedPreferences("reading_plans", 0)
            val editor = planPrefs.edit()
            for ((planName, days) in data.readingPlans) {
                val merged = planPrefs.getStringSet(planName, emptySet()).orEmpty() + days
                editor.putStringSet(planName, merged)
            }
            editor.apply()
        }
        return data.savedVerses.size + data.collections.size + data.studyNotes.size + data.savedPlaces.size
    }
}
