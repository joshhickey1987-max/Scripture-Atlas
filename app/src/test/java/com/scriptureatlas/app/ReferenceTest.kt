package com.scriptureatlas.app

import org.junit.Assert.*
import org.junit.Test

class ReferenceTest {
    private val parser = ReferenceParser(listOf(
        Book(1, "Genesis", "Gen", 50), Book(19, "Psalms", "Ps", 150),
        Book(43, "John", "John", 21), Book(46, "1 Corinthians", "1 Cor", 16)
    ))

    @Test fun resolvesCanonicalReferencesAndAliases() {
        assertEquals(Address(1, 1, 1), parser.parse("Genesis 1:1"))
        assertEquals(Address(19, 23), parser.parse("Psalm 23"))
        assertEquals(Address(43, 3, 16), parser.parse("Jn3:16"))
        assertEquals(Address(46, 13), parser.parse("I Cor. 13"))
    }

    @Test fun rejectsInvalidAddresses() {
        for (input in listOf("Genesis 0", "Gen 51", "John 3:0", "Psalm 23:99999999999999", "Unknown 1")) {
            assertNull(input, parser.parse(input))
        }
    }

    @Test fun parsesSingleAndMultiVerseRanges() {
        assertEquals(VerseRange(Address(43, 3, 16), 18), parser.parseRange("John 3:16-18"))
        assertEquals(VerseRange(Address(43, 3, 16), 18), parser.parseRange("Jn 3:16–18"))
        assertEquals(VerseRange(Address(1, 1, 1), null), parser.parseRange("Genesis 1:1"))
        assertEquals(VerseRange(Address(19, 23, null), null), parser.parseRange("Psalm 23"))
        assertNull(parser.parseRange("John 3:18-16"))
    }

    @Test fun formatsEraBoundaryWithoutYearZero() {
        assertEquals("1 BCE", yearLabel(0))
        assertEquals("1 CE", yearLabel(1))
        assertEquals("701 BCE", yearLabel(-700))
    }

    @Test fun filtersOverlapsAndUnknownDates() {
        val matching = historyEvents.filter { it.includes(-700) }.map { it.name }
        assertTrue("Sennacherib’s Reign" in matching)
        assertTrue("Assyrian Campaign in Judah" in matching)
        assertFalse("Creation" in matching)
    }
}
