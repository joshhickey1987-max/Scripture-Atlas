package com.scriptureatlas.app

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordedChapterTest {
    @Test fun mapsBookNamesToProviderKeys() {
        val base = "https://biblehub.com/audio/player/timing_souer/"
        assertEquals(base + "psalms_119.json", recordingManifest("Psalm", 119))
        assertEquals(base + "songofsolomon_1.json", recordingManifest("Song of Solomon", 1))
        assertEquals(base + "1john_1.json", recordingManifest("1 John", 1))
    }

    @Test fun mapsPublishedFilenameToAudioHost() {
        assertEquals("https://openbible.com/audio/souer/BSB_27_Dan_007.mp3",
            recordingUrl("BSB_27_Dan_007.mp3"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonRecordingPaths() {
        recordingUrl("../different-file.mp3")
    }
}
