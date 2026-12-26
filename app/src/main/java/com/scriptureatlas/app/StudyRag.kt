package com.scriptureatlas.app

import java.util.Locale

internal data class StudyCitation(
    val verses: List<Address>,
    val bookIds: List<Int>,
    val places: List<String>,
    val people: List<String>
)

internal data class StudyContextPacket(
    val contextBlock: String,
    val citations: StudyCitation,
    val offlineBrief: String
)

internal data class StudyTurn(
    val question: String,
    val answer: String,
    val citations: StudyCitation = StudyCitation(emptyList(), emptyList(), emptyList(), emptyList()),
    val fromOnDeviceAi: Boolean = false
)

private val ragStopWords = setOf(
    "a", "an", "and", "are", "as", "at", "be", "been", "being", "between", "bible", "book", "books",
    "but", "by", "can", "chapter", "could", "did", "do", "does", "during", "explain", "for", "from",
    "give", "had", "happen", "happened", "happening", "has", "have", "he", "her", "him", "his", "how",
    "i", "in", "into", "is", "it", "its", "know", "line", "lines", "list", "me", "mean", "meaning",
    "more", "my", "of", "on", "or", "other", "our", "passage", "please", "read", "reading", "relate",
    "related", "say", "says", "scripture", "she", "should", "show", "some", "story", "summarize",
    "summary", "tell", "that", "the", "their", "them", "then", "there", "these", "they", "this",
    "those", "time", "timeline", "to", "up", "us", "verse", "verses", "was", "we", "were", "what",
    "when", "where", "which", "who", "whom", "why", "will", "with", "would", "write", "written", "you", "your"
)

internal fun extractStudyKeywords(question: String): List<String> =
    Regex("[\\p{L}\\p{N}]+")
        .findAll(question.lowercase(Locale.ROOT))
        .map { it.value }
        .filter { it.length >= 3 && it !in ragStopWords }
        .distinct()
        .take(6)
        .toList()

internal fun findEmbeddedReference(question: String, parser: ReferenceParser): VerseRange? {
    parser.parseRange(question.trim())?.let { return it }
    val pattern = Regex("""(?:\b(?:[1-3]|I{1,3})\s+)?\b[A-Za-z]{2,}(?:\s+of\s+[A-Za-z]+)?\s+\d+(?::\d+(?:\s*[-–]\s*\d+)?)?""")
    for (match in pattern.findAll(question)) {
        parser.parseRange(match.value.trim())?.let { return it }
    }
    return null
}

internal fun gatherStudyContext(
    question: String,
    bible: Scripture,
    translation: Translation,
    currentAddress: Address?,
    places: List<AtlasPlace>
): StudyContextPacket {
    val keywords = extractStudyKeywords(question)
    val embeddedRef = findEmbeddedReference(question, bible.parser)

    val citedVerses = linkedSetOf<Address>()
    val citedBooks = linkedSetOf<Int>()
    val citedPlaces = linkedSetOf<String>()
    val citedPeople = linkedSetOf<String>()

    val matchedVerses = mutableListOf<Verse>()

    // 1. If the user asked about a specific verse/chapter, load it and its neighbors
    if (embeddedRef != null) {
        val targetChapter = bible.chapter(embeddedRef.start, translation)
        val startV = embeddedRef.start.verse
        val endV = embeddedRef.endVerse
        val slice = when {
            startV != null && endV != null -> targetChapter.filter { (it.address.verse ?: 0) in startV..endV }.take(6)
            startV != null -> targetChapter.filter { (it.address.verse ?: 0) in (startV - 1)..(startV + 2) }.take(4)
            else -> targetChapter.take(4)
        }
        matchedVerses.addAll(slice)
        citedBooks.add(embeddedRef.start.book)
        slice.firstOrNull()?.let { citedVerses.add(it.address) }
    } else if (currentAddress != null && question.contains("this chapter", true) ||
        (currentAddress != null && question.contains("current", true)) ||
        (currentAddress != null && question.contains("reading", true) && keywords.isEmpty())
    ) {
        val ch = bible.chapter(currentAddress, translation)
        val anchor = currentAddress.verse ?: 1
        val slice = ch.filter { (it.address.verse ?: 0) in (anchor - 1)..(anchor + 3) }.ifEmpty { ch.take(4) }
        matchedVerses.addAll(slice)
        citedBooks.add(currentAddress.book)
        citedVerses.add(currentAddress)
    }

    // 2. Match biblical books by name & pull their 66-book chronological alignment
    val matchedBookEntries = bible.books.filter { book ->
        question.contains(book.name, true) || keywords.any { kw ->
            kw.length >= 4 && book.name.lowercase(Locale.ROOT).contains(kw)
        }
    }.mapNotNull { bookChronology(it.id) }.take(4).toMutableList()

    if (matchedBookEntries.isEmpty() && citedBooks.isNotEmpty()) {
        citedBooks.mapNotNull(::bookChronology).forEach { matchedBookEntries.add(it) }
    }
    matchedBookEntries.forEach { entry ->
        citedBooks.add(entry.bookId)
        entry.place?.let { citedPlaces.add(it) }
    }

    // 3. Match historical timeline events
    val matchedEvents = historyEvents.filter { ev ->
        keywords.any { kw ->
            ev.name.contains(kw, true) || ev.description.contains(kw, true) || ev.person?.contains(kw, true) == true
        } || matchedBookEntries.any { entry ->
            ev.passages.any { p -> bible.parser.parse(p)?.book == entry.bookId }
        }
    }.take(4)
    matchedEvents.forEach { ev ->
        ev.place?.takeIf { !it.startsWith("journey") }?.let { citedPlaces.add(it) }
        ev.person?.let { citedPeople.add(it) }
        ev.passages.firstOrNull()?.let { bible.resolve(it)?.let(citedVerses::add) }
    }

    // 4. Match people profiles
    val matchedPeople = profiles.filter { person ->
        question.contains(person.name, true) || keywords.any { kw ->
            person.name.contains(kw, true) || person.detail.contains(kw, true)
        }
    }.take(3)
    matchedPeople.forEach { person ->
        citedPeople.add(person.name)
        person.places.firstOrNull()?.let { citedPlaces.add(it) }
        person.passages.firstOrNull()?.let { bible.resolve(it)?.let(citedVerses::add) }
    }

    // 5. Match biblical themes
    val matchedThemes = themes.filter { theme ->
        keywords.any { kw -> theme.title.contains(kw, true) || theme.text.contains(kw, true) }
    }.take(2)
    matchedThemes.forEach { theme ->
        theme.passages.take(2).forEach { ref -> bible.resolve(ref)?.let(citedVerses::add) }
    }

    // 6. Match Atlas places & Biblical Glossary
    val matchedPlaces = places.filter { place ->
        keywords.any { kw -> kw.length >= 4 && (place.name.contains(kw, true) || place.modern.contains(kw, true)) }
    }.take(3)
    matchedPlaces.forEach { place ->
        citedPlaces.add(place.name)
        place.refs.firstOrNull { bible.verse(it) != null }?.let(citedVerses::add)
    }
    val matchedGlossary = biblicalGlossary.filter { entry ->
        question.contains(entry.term, true) || keywords.any { kw ->
            entry.term.contains(kw, true) || entry.definition.contains(kw, true)
        }
    }.take(3)
    matchedGlossary.forEach { g ->
        g.passages.firstOrNull()?.let { bible.resolve(it)?.let(citedVerses::add) }
    }
    val matchedProphecies = prophecyEchoes.filter { p ->
        keywords.any { kw -> p.title.contains(kw, true) || p.connectionNote.contains(kw, true) }
    }.take(2)
    matchedProphecies.forEach { p ->
        bible.resolve(p.otRef)?.let(citedVerses::add)
        bible.resolve(p.ntRef)?.let(citedVerses::add)
    }

    // 7. FTS4 search in Scripture if we need more verses
    if (matchedVerses.size < 4 && keywords.isNotEmpty()) {
        val searchQuery = keywords.take(3).joinToString(" ")
        val hits = bible.search(searchQuery, translation).ifEmpty {
            bible.search(keywords.first(), translation)
        }
        hits.take(4 - matchedVerses.size).forEach { v ->
            if (matchedVerses.none { it.address == v.address }) {
                matchedVerses.add(v)
                citedVerses.add(v.address)
            }
        }
    }

    // Also pull verses for cited references if we still have few matched verses
    if (matchedVerses.isEmpty()) {
        citedVerses.take(3).forEach { addr ->
            bible.verse(addr, translation)?.let { matchedVerses.add(it) }
        }
    }

    val contextBlock = buildString {
        if (matchedGlossary.isNotEmpty()) {
            appendLine("GLOSSARY DEFINITIONS:")
            matchedGlossary.forEach { g -> appendLine("- ${g.term}: ${g.definition}") }
        }
        if (matchedProphecies.isNotEmpty()) {
            appendLine("PROPHECY & NT ECHOES:")
            matchedProphecies.forEach { p ->
                appendLine("- ${p.title} (${p.otRef} -> ${p.ntRef}): ${p.connectionNote}")
            }
        }
        if (matchedBookEntries.isNotEmpty()) {
            appendLine("BOOK CHRONOLOGY & OVERLAPS:")
            matchedBookEntries.forEach { entry ->
                val name = bible.books[entry.bookId - 1].name
                val alongside = entry.alongside.joinToString(", ") { bible.books[it - 1].name }
                appendLine("- $name [${entry.era.title} · ${entry.settingLabel}]: ${entry.summary}")
                if (alongside.isNotEmpty()) appendLine("  Overlaps/aligns with: $alongside")
            }
        }
        if (matchedEvents.isNotEmpty()) {
            appendLine("HISTORICAL TIMELINE:")
            matchedEvents.forEach { ev ->
                appendLine("- ${ev.name} (${ev.date()}, ${ev.dating}): ${ev.description}")
            }
        }
        if (matchedPeople.isNotEmpty()) {
            appendLine("PEOPLE:")
            matchedPeople.forEach { p ->
                appendLine("- ${p.name}: ${p.detail}")
            }
        }
        if (matchedThemes.isNotEmpty()) {
            appendLine("THEMES:")
            matchedThemes.forEach { t ->
                appendLine("- ${t.title}: ${t.text} (${t.passages.joinToString(", ")})")
            }
        }
        if (matchedPlaces.isNotEmpty()) {
            appendLine("PLACES:")
            matchedPlaces.forEach { pl ->
                appendLine("- ${pl.name} (modern: ${pl.modern})")
            }
        }
        if (matchedVerses.isNotEmpty()) {
            appendLine("SCRIPTURE (${translation.name}):")
            matchedVerses.take(5).forEach { v ->
                appendLine("- ${bible.label(v.address)}: \"${v.text.take(220)}\"")
            }
        }
    }.trim()

    val offlineBrief = buildString {
        if (matchedGlossary.isNotEmpty()) {
            matchedGlossary.forEach { g ->
                appendLine("${g.term} (${g.category}): ${g.definition}")
            }
            appendLine()
        }
        if (matchedProphecies.isNotEmpty()) {
            appendLine("Prophecy & NT Echoes:")
            matchedProphecies.forEach { p -> appendLine("• ${p.title} (${p.otRef} → ${p.ntRef}): ${p.connectionNote}") }
            appendLine()
        }
        if (matchedBookEntries.isNotEmpty()) {
            matchedBookEntries.forEach { entry ->
                val name = bible.books[entry.bookId - 1].name
                val alongside = entry.alongside.joinToString(", ") { bible.books[it - 1].name }
                appendLine("$name (${entry.era.title} · ${entry.settingLabel})")
                appendLine(entry.summary)
                if (alongside.isNotEmpty()) appendLine("Aligned alongside: $alongside.")
                appendLine()
            }
        }
        if (matchedEvents.isNotEmpty()) {
            appendLine("Historical Context:")
            matchedEvents.forEach { ev -> appendLine("• ${ev.name} (${ev.date()}): ${ev.description}") }
            appendLine()
        }
        if (matchedPeople.isNotEmpty()) {
            appendLine("People:")
            matchedPeople.forEach { p -> appendLine("• ${p.name}: ${p.detail}") }
            appendLine()
        }
        if (matchedVerses.isNotEmpty()) {
            appendLine("Relevant Scripture (${translation.name}):")
            matchedVerses.take(4).forEach { v -> appendLine("• ${bible.label(v.address)} — \"${v.text}\"") }
        }
        if (isBlank()) {
            append("No direct local records matched that phrasing. Try naming a Bible book, person, place, event, or verse reference (for example: \"How do Haggai and Ezra line up?\" or \"Daniel 7:13\").")
        }
    }.trim()

    return StudyContextPacket(
        contextBlock = contextBlock,
        citations = StudyCitation(
            verses = citedVerses.take(4).toList(),
            bookIds = citedBooks.take(3).toList(),
            places = citedPlaces.take(3).toList(),
            people = citedPeople.take(3).toList()
        ),
        offlineBrief = offlineBrief
    )
}

internal fun buildConversationalStudyPrompt(
    question: String,
    contextBlock: String,
    recentHistory: List<StudyTurn>
): String = buildString {
    appendLine("You are Scripture Atlas's knowledgeable, warm, and accurate offline Bible study guide.")
    appendLine("Give a clear, thorough, well-structured answer (1-2 short paragraphs or concise bullet points) in plain everyday language.")
    appendLine("Use the retrieved Scripture, 66-book timeline, people, and historical records below as your primary ground truth.")
    appendLine("Always cite specific Bible references from the context when relevant, and clearly distinguish biblical text from historical dates or interpretation.")
    appendLine()
    if (contextBlock.isNotBlank()) {
        appendLine("=== RETRIEVED SCRIPTURE ATLAS DATA ===")
        appendLine(contextBlock.take(2600))
        appendLine("=== END DATA ===")
        appendLine()
    }
    if (recentHistory.isNotEmpty()) {
        appendLine("Recent conversation:")
        recentHistory.takeLast(2).forEach { turn ->
            appendLine("User: ${turn.question.take(180)}")
            appendLine("Guide: ${turn.answer.take(320)}")
        }
        appendLine()
    }
    appendLine("User question: $question")
}
