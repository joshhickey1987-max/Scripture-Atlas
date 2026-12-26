package com.scriptureatlas.app

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle

class AtlasSmoke : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val report = Bundle()
        try {
            val bible = Scripture.open(targetContext)
            val genesis = Address(1, 1, 1)
            check(bible.verse(genesis, Translation.ASV)?.text?.contains("heavens and the earth") == true)
            check(bible.verse(genesis, Translation.YLT)?.text?.contains("preparing") == true)
            for (edition in Translation.entries) {
                check(bible.search("earth", edition).any { it.address == genesis })
            }
            val atlas = AtlasContent.load(targetContext)
            check(atlas.land.isNotEmpty() && atlas.places.size == 628)
            val profileNames = profiles.map { it.name }.toSet()
            check(profiles.size == profileNames.size)
            for (profile in profiles) {
                check(profile.passages.all { bible.resolve(it) != null }) { profile.name }
                check(profile.relationships.all { it.person in profileNames && bible.resolve(it.passage) != null }) { profile.name }
            }
            for (theme in themes) check(theme.passages.all { bible.resolve(it) != null }) { theme.title }
            for (record in historyEvents) {
                check(record.passages.all { bible.resolve(it) != null }) { record.name }
                check(record.person == null || record.person in profileNames) { record.name }
            }
            for (journey in atlasJourneys) {
                check(journey.stops.all { stop ->
                    atlas.places.any { it.name == stop.name } && bible.resolve(stop.passage) != null
                }) { journey.title }
            }
            for (entry in bookChronologies) {
                check(entry.place == null || atlas.places.any { it.name == entry.place }) { "Missing place ${entry.place}" }
            }
            for ((title, refs) in harmony) {
                check(refs.all { bible.resolve(it) != null }) { title }
            }
            for (stage in bigStoryStages) {
                check(bible.resolve(stage.keyPassage) != null) { stage.title }
                check(stage.place == null || atlas.places.any { it.name == stage.place }) { stage.title }
            }
            for (echo in prophecyEchoes) {
                check(bible.resolve(echo.otRef) != null && bible.resolve(echo.ntRef) != null) { echo.title }
            }
            for (term in biblicalGlossary) {
                check(term.passages.all { bible.resolve(it) != null }) { term.term }
            }
            check(chronologicalChapters(bible.books).size == 1189)
            check(atlas.places.any { it.name == "Jerusalem" && it.refs.any { ref -> bible.verse(ref) != null } })
            check(bible.verse(genesis, Translation.KJV)?.text?.contains("the heaven and the earth") == true)
            check(bible.verse(genesis, Translation.WEB)?.text?.contains("the heavens and the earth") == true)
            check(bible.verse(Address(44, 8, 37), Translation.WEB) == null)
            val doxology = comparisonAddress(Address(45, 16, 25), Translation.WEB)
            check(bible.verse(doxology, Translation.WEB)?.text?.contains("my Good News") == true)
            check(bible.books.size == 66 && bible.books.sumOf { it.chapters } == 1189)
            check(bible.books.first().name == "Genesis" && bible.books.last().name == "Revelation")
            check(bible.resolve("1 Cor 13") == Address(46, 13))
            check(bible.resolve("John 3:999") == null)
            check(bible.adjacent(Address(39, 4), 1) == Address(40, 1))
            check(bible.adjacent(Address(40, 1), -1) == Address(39, 4))
            check(bible.adjacent(Address(1, 1), -1) == null)
            check(bible.adjacent(Address(66, 22), 1) == null)
            val address = checkNotNull(bible.resolve("Dan 7:13"))
            val verse = checkNotNull(bible.verse(address))
            check(bible.search("son of man").isNotEmpty())
            check(bible.references(verse).any { it.first.address.book == 66 })
            check(bible.connections.sumOf { it.count } == 336848)
            val direct = bible.connectionPath(1, 66)
            val alternate = bible.connectionPath(1, 66, omitDirect = true)
            check(direct.size == 1 && alternate.size > 1)
            check(direct.all { bible.examples(it.source, it.target).isNotEmpty() })

            val databaseFile = java.io.File.createTempFile("atlas-smoke-", ".db", targetContext.cacheDir)
            val sample = SavedVerse(address, bookmarked = true, highlighted = true, note = "Instrumentation", highlightColor = 1)
            android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(databaseFile, null).use { legacy ->
                legacy.execSQL("""CREATE TABLE saved(book INTEGER NOT NULL, chapter INTEGER NOT NULL,
                    verse INTEGER NOT NULL, bookmark INTEGER NOT NULL, highlight INTEGER NOT NULL,
                    note TEXT NOT NULL, PRIMARY KEY(book,chapter,verse))""")
                legacy.execSQL("INSERT INTO saved VALUES (27,7,13,1,1,'Instrumentation')")
                legacy.version = 1
            }
            StudyLibrary(targetContext, databaseFile.absolutePath).use {
                check(it.all() == listOf(sample))
                val colored = sample.copy(highlightColor = 3)
                it.save(colored)
                check(it.all().single().highlightColor == 3)
                val noteId = it.saveNote(null, "Sermon Study", "Read Daniel 7:13 and Mark 14:62")
                check(it.notes().any { n -> n.id == noteId && n.title == "Sermon Study" })
                it.recordHistory(address)
                check(it.recentHistory().firstOrNull()?.book == address.book)
                it.createCollection("Daniel and Revelation")
                val id = it.collections().single().id
                check(it.renameCollection(id, "Prophecy Study"))
                check(it.collections().single().title == "Prophecy Study")
                it.setCollectionPassage(id, address, true)
                check(id in it.collectionsContaining(address))
                check(it.collectionPassages(id) == listOf(address))
                val serialized = PersonalBackup.serialize(
                    PersonalBackupData(
                        listOf(colored),
                        listOf(BackupCollection("Prophecy Study", listOf(address))),
                        setOf("Jerusalem"),
                        mapOf("CHRONOLOGICAL" to setOf("0")),
                        listOf(BackupNote("Sermon Study", "Read Daniel 7:13"))
                    )
                )
                val parsed = PersonalBackup.parse(serialized)
                check(parsed.savedVerses == listOf(colored) && parsed.collections.single().title == "Prophecy Study" && parsed.studyNotes.size == 1)
                it.deleteNote(noteId)
                check(it.notes().isEmpty())
                it.setCollectionPassage(id, address, false)
                check(it.collectionPassages(id).isEmpty())
                it.deleteCollection(id)
                check(it.collections().isEmpty())
                it.save(sample.copy(bookmarked = false, highlighted = false, note = ""))
                check(it.all().isEmpty())
            }

            report.putString("stream", "\nPASS: translations, canon, chronology, harmony, companions, reference resolution, navigation, search, cross-references, paths, v1->v3 migration, notebook, history, backup v2 and collection round trip\n")
            finish(Activity.RESULT_OK, report)
        } catch (failure: Throwable) {
            report.putString("stream", "\nFAIL: " + failure.stackTraceToString())
            finish(Activity.RESULT_CANCELED, report)
        }
    }
}
