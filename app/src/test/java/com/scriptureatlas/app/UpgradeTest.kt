package com.scriptureatlas.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import org.junit.Assert.*
import org.junit.Test

class UpgradeTest {
    @Test fun highlightsChangedWordsAndKeepsOriginalSpans() {
        val wording = "The heavens and the earth."
        assertEquals(listOf("heavens"), changedWords("the heaven and the earth", wording).map(wording::substring))
        assertTrue(changedWords("LORD", "Lord!").isEmpty())
        assertEquals(listOf("b"), changedWords("a a", "a b a").map("a b a"::substring))
    }

    @Test fun overlapIncludesBoundariesAndExcludesUnknownDates() {
        assertTrue(historicalOverlap(14, 37, 37, 50))
        assertFalse(historicalOverlap(null, null, 0, 80))
        assertFalse(historicalOverlap(14, 37, 38, 60))
        assertFalse(historicalOverlap(14, 37, 35, 30))
    }

    @Test fun yearEntrySeparatesBceFromCe() {
        assertEquals(0, timelineYear("1", true))
        assertEquals(-585, timelineYear("586", true))
        assertEquals(50, timelineYear("50", false))
        assertNull(timelineYear("0", false))
        assertNull(timelineYear("401", false))
    }

    @Test fun timelinePacksSeparatedRecordsAndProtectsNearbyTapTargets() {
        val period = HistoryEvent("Period", 10, 20, "", emptyList())
        val overlap = HistoryEvent("Overlap", 20, 21, "", emptyList())
        val nearby = HistoryEvent("Nearby", 23, 23, "", emptyList())
        val later = HistoryEvent("Later", 32, 32, "", emptyList())
        val undated = HistoryEvent("Undated", null, null, "", emptyList())
        val lanes = packTimelineLanes(listOf(later, overlap, undated, nearby, period), gapYears = 4f)
        assertEquals(listOf(listOf(period, later), listOf(overlap), listOf(nearby)), lanes)
    }

    @Test fun wideAtlasStillFitsLatitudeSpan() {
        val wide = Size(900f, 300f)
        assertEquals(300f / 38f, atlasScale(wide, 1f), .001f)
    }

    @Test fun mapGroupsNearbyMarkersAcrossTheFormerGridBoundary() {
        fun place(name: String, lon: Float) =
            AtlasPlace(name, name, "", Offset(lon, 0f), 0, name, emptyList(), false, false)
        val first = place("First", .5f)
        val selected = place("Selected", 1f)
        val distant = place("Distant", 7f)
        val viewport = Size(590f, 380f)
        val clusters = markerClusters(listOf(first, distant, selected), Offset.Zero, viewport, 1f, 30f, selected.id)
        assertEquals(listOf(listOf(selected, first), listOf(distant)), clusters.map { it.places })
        assertEquals(atlasPoint(selected.coordinate, Offset.Zero, viewport, 1f), clusters.first().point)
    }

    @Test fun mapCentersSelectedLocationAndProjectsNorthUp() {
        val jerusalem = Offset(35.234167f, 31.776667f)
        val viewport = Size(600f, 440f)
        assertEquals(Offset(300f, 220f), atlasPoint(jerusalem, jerusalem, viewport, 5f))
        assertTrue(atlasPoint(jerusalem + Offset(1f, 1f), jerusalem, viewport, 5f).let {
            it.x > 300f && it.y < 220f
        })
    }

    @Test fun chronologyCoversAllSixtySixBooksWithValidOverlaps() {
        assertEquals(66, bookChronologies.size)
        assertEquals((1..66).toSet(), bookChronologies.map { it.bookId }.toSet())
        for (entry in bookChronologies) {
            assertTrue("bar range for ${entry.bookId}", entry.barStart in 0f..1f && entry.barEnd in 0f..1f && entry.barEnd > entry.barStart)
            assertTrue("alongside ids for ${entry.bookId}", entry.alongside.all { it in 1..66 && it != entry.bookId })
            assertTrue(entry.settingLabel.isNotBlank() && entry.summary.isNotBlank())
        }
    }

    @Test fun aerialTileMathReachesStreetLevelAndProducesValidTileUrls() {
        val jerusalem = Offset(35.234167f, 31.776667f)
        val viewport = Size(800f, 600f)
        val tiles = visibleMapTiles(jerusalem, viewport, 6f, TileSource.ESRI_IMAGERY)
        assertTrue(tiles.isNotEmpty() && tiles.size <= 80)
        val containsJerusalem = tiles.any { key ->
            val b = tileBounds(key)
            jerusalem.x in b.westLon..b.eastLon && jerusalem.y in b.southLat..b.northLat
        }
        assertTrue("Visible tiles should cover Jerusalem", containsJerusalem)
        assertEquals(18, mercatorTileZoom(viewport, ATLAS_MAX_ZOOM))
        assertEquals("Street", atlasZoomLabel(17))
        assertTrue(tileUrl(tiles.first()).startsWith("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/"))
        val streetKey = tiles.first().copy(source = TileSource.CARTO_STREETS)
        assertTrue(tileUrl(streetKey).contains(".basemaps.cartocdn.com/rastertiles/voyager/"))
    }

    @Test fun splitConnectionsWheelSeparatesGenesisAndRevelationCleanly() {
        val center = Offset(200f, 200f)
        val gen = networkPoint(1, center, 120f)
        val rev = networkPoint(66, center, 120f)
        assertTrue("Genesis should sit on OT right arc", gen.x > center.x)
        assertTrue("Revelation should sit on NT left arc", rev.x < center.x)
        assertTrue("Genesis and Revelation must stay well separated", (gen - rev).getDistance() > 45f)
    }

    @Test fun groundedStudyPromptIncludesVerseChronologyAndReferences() {
        val prompt = buildGroundedStudyPrompt(
            reference = "Haggai 1:1",
            translationName = "BSB",
            verseText = "In the second year of King Darius...",
            chronology = bookChronology(37),
            alongsideBookNames = listOf("Ezra", "Zechariah"),
            crossRefs = listOf("Ezra 5:1: \"Now the prophets Haggai and Zechariah...\""),
            question = "What was happening?"
        )
        assertTrue(prompt.contains("Haggai 1:1"))
        assertTrue(prompt.contains("Exile & Return"))
        assertTrue(prompt.contains("Ezra, Zechariah"))
        assertTrue(prompt.contains("Ezra 5:1"))
    }

    @Test fun mercatorProjectionRoundTripsAndCentersJerusalem() {
        val jerusalem = Offset(35.234167f, 31.776667f)
        val viewport = Size(800f, 600f)
        val projected = mercatorPoint(jerusalem, jerusalem, viewport, 5f)
        assertEquals(400f, projected.x, 0.01f)
        assertEquals(300f, projected.y, 0.01f)
        assertEquals(jerusalem.x.toDouble(), mercatorXToLon(lonToMercatorX(jerusalem.x.toDouble())), 1e-4)
        assertEquals(jerusalem.y.toDouble(), mercatorYToLat(latToMercatorY(jerusalem.y.toDouble())), 1e-4)
    }

    @Test fun studyRagExtractsKeywordsIntentSynonymsAndReferences() {
        val keywords = extractStudyKeywords("How do Haggai and Ezra line up during the exile?")
        assertTrue("haggai" in keywords && "ezra" in keywords && "exile" in keywords)
        assertFalse("how" in keywords || "the" in keywords)
        val expanded = expandStudyKeywords(extractStudyKeywords("What does the Bible say about anxiety?"))
        assertTrue("peace" in expanded && "fear" in expanded)
        val parser = ReferenceParser(listOf(Book(27, "Daniel", "Dan", 12), Book(43, "John", "John", 21)))
        val ref = findEmbeddedReference("What does Daniel 7:13 mean?", parser)
        assertEquals(VerseRange(Address(27, 7, 13), null), ref)
        assertEquals(StudyIntent.PASSAGE_EXEGESIS, classifyStudyIntent("What does Daniel 7:13 mean?", ref, listOf(27), 0, 0))
        assertEquals(StudyIntent.TIMELINE_HISTORY, classifyStudyIntent("How do Haggai and Ezra line up in time?", null, listOf(37, 15), 0, 0))
        assertEquals(StudyIntent.THEOLOGY_TOPIC, classifyStudyIntent("What does the Bible say about anxiety?", null, emptyList(), 0, 0))
    }

    @Test fun speechNormalizationAndChunkingSmoothScriptureForNarration() {
        assertEquals(
            "The Lord is my shepherd, I shall not want.",
            normalizeVerseForNaturalSpeech("The LORD is my shepherd; I shall not want.[1]")
        )
        val verses = listOf(
            Verse(101, Address(19, 23, 1), "The LORD is my shepherd; I shall not want."),
            Verse(102, Address(19, 23, 2), "He makes me lie down in green pastures; He leads me beside quiet waters."),
            Verse(103, Address(19, 23, 3), "He restores my soul; He guides me in the paths of righteousness for the sake of His name.")
        )
        val chunks = buildSpeechChunks(verses, targetLength = 100)
        assertEquals(2, chunks.size)
        assertTrue(chunks.first().text.contains("The Lord is my shepherd,"))
        assertEquals(101, chunks.first().verseIdAt(0))
        val secondSpan = chunks.first().spans[1]
        assertEquals(102, chunks.first().verseIdAt(secondSpan.startOffset + 2))
        assertEquals(103, chunks.last().spans.last().verseId)
    }

    @Test fun chronologicalReadingPlanCoversAllSixtySixBooksWithoutDuplicates() {
        val canonicalCounts = intArrayOf(
            50, 40, 27, 36, 34, 24, 21, 4, 31, 24, 22, 25, 29, 36, 10, 13, 10, 42, 150, 31, 12, 8,
            66, 52, 5, 48, 12, 14, 3, 9, 1, 4, 7, 3, 3, 3, 2, 14, 4,
            28, 16, 24, 21, 28, 16, 16, 13, 6, 6, 4, 4, 5, 3, 6, 4, 3, 1, 13, 5, 5, 3, 5, 1, 1, 1, 22
        )
        val books = canonicalCounts.mapIndexed { idx, count -> Book(idx + 1, "Book${idx + 1}", "B${idx + 1}", count) }
        val chapters = chronologicalChapters(books)
        assertEquals(1189, chapters.size)
        assertEquals(1189, chapters.toSet().size)
        assertEquals((1..66).toSet(), chronologicalBookOrder().map { it.first }.toSet())
        assertEquals(1, chapters.first().book)
        assertEquals(66, chapters.last().book)
    }

    @Test fun bookOutlinesGlossaryAndProphecyEchoesAreComplete() {
        assertEquals((1..66).toSet(), bookOutlines.keys)
        assertTrue(bookOutlines.values.all { it.isNotEmpty() })
        assertEquals(10, bigStoryStages.size)
        assertTrue(biblicalGlossary.size >= 30)
        assertTrue(prophecyEchoes.size >= 12)
        assertEquals(HighlightColor.TERRACOTTA, HighlightColor.fromId(3))
        assertEquals(HighlightColor.GOLD, HighlightColor.fromId(99))
    }

    @Test fun noteReferenceExtractorFindsMultipleEmbeddedReferences() {
        val parser = ReferenceParser(
            listOf(
                Book(19, "Psalms", "Ps", 150),
                Book(45, "Romans", "Rom", 16),
                Book(46, "1 Corinthians", "1 Cor", 16),
                Book(49, "Ephesians", "Eph", 6)
            )
        )
        val text = "Today's study looked at Romans 8:28, 1 Corinthians 13:4-7, Psalm 23:1, and Ephesians 2:8-10 (plus Romans 8:28 again)."
        val found = extractNoteReferences(text, parser)
        assertEquals(
            listOf(
                VerseRange(Address(45, 8, 28), null),
                VerseRange(Address(46, 13, 4), 7),
                VerseRange(Address(19, 23, 1), null),
                VerseRange(Address(49, 2, 8), 10)
            ),
            found
        )
    }
}
