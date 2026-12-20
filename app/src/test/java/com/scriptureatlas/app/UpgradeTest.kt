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
}
