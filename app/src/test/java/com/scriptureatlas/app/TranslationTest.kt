package com.scriptureatlas.app

import org.junit.Assert.assertEquals
import org.junit.Test

class TranslationTest {
    @Test fun comparesRomansDoxologyAcrossNumberingSystems() {
        val canonical = Address(45, 16, 25)
        val web = Address(45, 14, 24)
        assertEquals(web, comparisonAddress(canonical, Translation.WEB))
        assertEquals(canonical, canonicalComparisonAddress(web, Translation.WEB))
        assertEquals(canonical, comparisonAddress(canonical, Translation.KJV))
    }

    @Test fun leavesOrdinaryReferencesAlone() {
        val john = Address(43, 3, 16)
        for (version in Translation.entries) {
            assertEquals(john, comparisonAddress(john, version))
        }
    }

    @Test fun keepsNarratorManifestAndRecordingOnSameEdition() {
        for (narrator in Narrator.entries) {
            assertEquals("https://biblehub.com/audio/player/timing_" + narrator.folder + "/daniel_7.json",
                recordingManifest("Daniel", 7, narrator))
            assertEquals("https://openbible.com/audio/" + narrator.folder + "/BSB_27_Dan_007" + narrator.fileSuffix + ".mp3",
                recordingUrl("BSB_27_Dan_007" + narrator.fileSuffix + ".mp3", narrator))
        }
    }
}
