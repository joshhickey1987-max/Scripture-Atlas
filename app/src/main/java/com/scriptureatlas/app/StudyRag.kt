package com.scriptureatlas.app

import java.util.Locale

internal enum class StudyIntent(val label: String) {
    PASSAGE_EXEGESIS("Passage Study"),
    COMPARISON_CONNECTION("Connections & Comparison"),
    TIMELINE_HISTORY("Chronology & History"),
    PERSON_STUDY("Biblical Biography"),
    PLACE_GEOGRAPHY("Biblical Geography"),
    THEOLOGY_TOPIC("Theology & Life Topic")
}

internal enum class StudyDepth(val label: String, val guidance: String) {
    CONCISE("Clear & Concise", "Give a direct, crystal-clear answer in 1–2 short paragraphs plus 2–3 key bullet takeaways."),
    DEEP("Deep Study", "Provide a thorough, structured study breakdown with: (1) Direct Answer, (2) Biblical Text & Translation/Context Insight, (3) Cross-References & Big Story Arc, and (4) Practical Reflection."),
    HISTORICAL("Historical & Timeline", "Focus heavily on historical setting, chronology, which biblical books overlap in time, geography, and separating biblical text from historical dates/estimates.")
}

internal data class StudyCitation(
    val verses: List<Address>,
    val bookIds: List<Int>,
    val places: List<String>,
    val people: List<String>
)

internal data class StudyContextPacket(
    val intent: StudyIntent,
    val contextBlock: String,
    val citations: StudyCitation,
    val offlineBrief: String,
    val followUps: List<String>
)

internal data class StudyTurn(
    val question: String,
    val answer: String,
    val citations: StudyCitation = StudyCitation(emptyList(), emptyList(), emptyList(), emptyList()),
    val fromOnDeviceAi: Boolean = false,
    val intentLabel: String = "",
    val followUps: List<String> = emptyList()
)

private val ragStopWords = setOf(
    "a", "about", "an", "and", "are", "as", "at", "be", "been", "being", "between", "bible", "biblical",
    "book", "books", "but", "by", "can", "chapter", "could", "did", "do", "does", "during", "explain",
    "for", "from", "give", "had", "happen", "happened", "happening", "has", "have", "he", "her", "him",
    "his", "how", "i", "in", "into", "is", "it", "its", "know", "line", "lines", "list", "me", "mean",
    "meaning", "more", "my", "of", "on", "or", "other", "our", "passage", "please", "read", "reading",
    "relate", "related", "say", "says", "scripture", "she", "should", "show", "some", "story", "study",
    "summarize", "summary", "tell", "that", "the", "their", "them", "then", "there", "these", "they",
    "this", "those", "time", "timeline", "to", "up", "us", "verse", "verses", "was", "we", "were",
    "what", "when", "where", "which", "who", "whom", "why", "will", "with", "would", "write", "written",
    "you", "your"
)

private val studySynonymMap: Map<String, List<String>> = mapOf(
    "anxiety" to listOf("anxious", "peace", "fear", "worry", "rest"),
    "anxious" to listOf("anxious", "peace", "fear", "rest", "trust"),
    "worry" to listOf("anxious", "worry", "peace", "trust", "cares"),
    "stress" to listOf("weary", "rest", "peace", "anxious", "refuge"),
    "fear" to listOf("fear", "afraid", "courage", "peace", "refuge"),
    "depressed" to listOf("downcast", "soul", "comfort", "weeping", "hope"),
    "depression" to listOf("downcast", "brokenhearted", "comfort", "hope", "refuge"),
    "grief" to listOf("mourn", "weep", "comfort", "brokenhearted", "tears"),
    "lonely" to listOf("forsake", "with", "comfort", "presence", "shepherd"),
    "forgiveness" to listOf("forgive", "mercy", "pardon", "grace", "reconcile"),
    "forgive" to listOf("forgive", "mercy", "pardon", "grace"),
    "anger" to listOf("anger", "wrath", "slow", "gentle", "peace"),
    "money" to listOf("wealth", "riches", "treasure", "generous", "content"),
    "finances" to listOf("wealth", "treasure", "generous", "steward", "content"),
    "marriage" to listOf("husband", "wife", "love", "covenant", "flesh"),
    "family" to listOf("children", "father", "mother", "household", "honor"),
    "parenting" to listOf("children", "train", "father", "discipline", "love"),
    "suffering" to listOf("suffering", "trial", "endure", "affliction", "comfort"),
    "trials" to listOf("trial", "perseverance", "endure", "steadfast", "faith"),
    "prayer" to listOf("pray", "prayer", "ask", "intercede", "listen"),
    "healing" to listOf("heal", "healed", "restore", "strength", "mercy"),
    "faith" to listOf("faith", "believe", "trust", "confidence", "hope"),
    "grace" to listOf("grace", "mercy", "gift", "kindness", "salvation"),
    "salvation" to listOf("saved", "salvation", "grace", "redeem", "eternal"),
    "heaven" to listOf("heaven", "new", "eternal", "kingdom", "throne"),
    "spirit" to listOf("spirit", "counselor", "power", "fruit", "filled"),
    "wisdom" to listOf("wisdom", "understanding", "discernment", "knowledge", "proverb"),
    "leadership" to listOf("shepherd", "servant", "elder", "humble", "guide"),
    "humility" to listOf("humble", "meek", "pride", "servant", "exalt"),
    "justice" to listOf("justice", "righteousness", "poor", "oppressed", "mercy"),
    "work" to listOf("work", "labor", "diligent", "serve", "heart"),
    "temptation" to listOf("tempt", "temptation", "endure", "flee", "strength"),
    "purpose" to listOf("purpose", "calling", "good", "created", "plan"),
    "hope" to listOf("hope", "anchor", "promise", "future", "steadfast"),
    "love" to listOf("love", "patient", "kind", "steadfast", "neighbor"),
    "truth" to listOf("truth", "light", "word", "freedom", "testify"),
    "resurrection" to listOf("risen", "resurrection", "alive", "empty", "tomb"),
    "cross" to listOf("cross", "crucified", "blood", "atonement", "sacrifice"),
    "baptism" to listOf("baptize", "baptized", "water", "buried", "raised"),
    "sabbath" to listOf("sabbath", "rest", "seventh", "holy")
)

internal fun extractStudyKeywords(question: String): List<String> =
    Regex("[\\p{L}\\p{N}]+")
        .findAll(question.lowercase(Locale.ROOT))
        .map { it.value }
        .filter { it.length >= 3 && it !in ragStopWords }
        .distinct()
        .take(7)
        .toList()

internal fun expandStudyKeywords(keywords: List<String>): List<String> {
    val expanded = linkedSetOf<String>()
    for (kw in keywords) {
        expanded.add(kw)
        studySynonymMap[kw]?.forEach { expanded.add(it) }
    }
    return expanded.take(10).toList()
}

internal fun findEmbeddedReference(question: String, parser: ReferenceParser): VerseRange? {
    parser.parseRange(question.trim())?.let { return it }
    val pattern = Regex("""(?:\b(?:[1-3]|I{1,3})\s+)?\b[A-Za-z]{2,}(?:\s+of\s+[A-Za-z]+)?\s+\d+(?::\d+(?:\s*[-–]\s*\d+)?)?""")
    for (match in pattern.findAll(question)) {
        parser.parseRange(match.value.trim())?.let { return it }
    }
    return null
}

internal fun classifyStudyIntent(
    question: String,
    embeddedRef: VerseRange?,
    matchedBookIds: List<Int>,
    matchedPeopleCount: Int,
    matchedPlacesCount: Int
): StudyIntent {
    val q = question.lowercase(Locale.ROOT)
    if (embeddedRef != null) {
        if (q.contains("connect") || q.contains("link") || q.contains("compare") || q.contains("echo") || q.contains("fulfill")) {
            return StudyIntent.COMPARISON_CONNECTION
        }
        return StudyIntent.PASSAGE_EXEGESIS
    }
    if (q.contains("this chapter") || q.contains("current chapter") || q.contains("this passage")) {
        return StudyIntent.PASSAGE_EXEGESIS
    }
    if (q.contains("compare") || q.contains(" vs ") || q.contains("versus") || q.contains("difference between") ||
        q.contains("connect") || (matchedBookIds.size >= 2 && (q.contains("and") || q.contains("relate")))
    ) {
        if (q.contains("line up") || q.contains("same time") || q.contains("timeline") || q.contains("chronolog") || q.contains("when")) {
            return StudyIntent.TIMELINE_HISTORY
        }
        return StudyIntent.COMPARISON_CONNECTION
    }
    if (q.contains("when ") || q.contains("line up") || q.contains("same time") || q.contains("timeline") ||
        q.contains("chronolog") || q.contains("era") || q.contains("exile") || q.contains("century") ||
        q.contains("during ") || q.contains("order of")
    ) {
        return StudyIntent.TIMELINE_HISTORY
    }
    if (q.startsWith("who ") || q.contains("who was ") || q.contains("who is ") || (matchedPeopleCount > 0 && matchedBookIds.isEmpty())) {
        return StudyIntent.PERSON_STUDY
    }
    if (q.startsWith("where ") || q.contains("where is ") || q.contains("where was ") || q.contains("geography") ||
        q.contains("map of") || (matchedPlacesCount > 0 && matchedBookIds.isEmpty() && matchedPeopleCount == 0)
    ) {
        return StudyIntent.PLACE_GEOGRAPHY
    }
    return StudyIntent.THEOLOGY_TOPIC
}

internal fun gatherStudyContext(
    question: String,
    bible: Scripture,
    translation: Translation,
    currentAddress: Address?,
    places: List<AtlasPlace>
): StudyContextPacket {
    val rawKeywords = extractStudyKeywords(question)
    val expandedKeywords = expandStudyKeywords(rawKeywords)
    val embeddedRef = findEmbeddedReference(question, bible.parser)

    val citedVerses = linkedSetOf<Address>()
    val citedBooks = linkedSetOf<Int>()
    val citedPlaces = linkedSetOf<String>()
    val citedPeople = linkedSetOf<String>()

    // 1. Match biblical books by full name or abbreviation in question
    val matchedBookEntries = bible.books.filter { book ->
        Regex("\\b${Regex.escape(book.name)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(question) ||
            (book.abbreviation.length >= 2 &&
                Regex("\\b${Regex.escape(book.abbreviation)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(question)) ||
            rawKeywords.any { kw -> kw.length >= 4 && book.name.lowercase(Locale.ROOT).startsWith(kw) }
    }.mapNotNull { bookChronology(it.id) }.take(4).toMutableList()

    // 2. Match people & places early to improve intent classification
    val matchedPeople = profiles.filter { person ->
        question.contains(person.name, true) || rawKeywords.any { kw ->
            kw.length >= 4 && (person.name.contains(kw, true) || person.detail.contains(kw, true))
        }
    }.take(3)

    val matchedPlaces = places.filter { place ->
        Regex("\\b${Regex.escape(place.name)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(question) ||
            rawKeywords.any { kw -> kw.length >= 5 && (place.name.contains(kw, true) || place.modern.contains(kw, true)) }
    }.take(3)

    val intent = classifyStudyIntent(
        question = question,
        embeddedRef = embeddedRef,
        matchedBookIds = matchedBookEntries.map { it.bookId },
        matchedPeopleCount = matchedPeople.size,
        matchedPlacesCount = matchedPlaces.size
    )

    val matchedVerses = mutableListOf<Verse>()
    val translationCompareLines = mutableListOf<String>()
    val crossRefLines = mutableListOf<String>()

    // 3. Focal passage loading + multi-translation comparison + cross-reference graph
    val focalAddress: Address? = when {
        embeddedRef != null -> embeddedRef.start
        currentAddress != null && (question.contains("this chapter", true) || question.contains("current", true) ||
            question.contains("this passage", true) || (question.contains("reading", true) && rawKeywords.isEmpty())) -> currentAddress
        else -> null
    }

    if (focalAddress != null) {
        val targetChapter = bible.chapter(focalAddress, translation)
        val startV = focalAddress.verse
        val endV = embeddedRef?.endVerse
        val slice = when {
            startV != null && endV != null -> targetChapter.filter { (it.address.verse ?: 0) in startV..endV }.take(6)
            startV != null -> targetChapter.filter { (it.address.verse ?: 0) in (startV - 2)..(startV + 2) }.take(5)
            else -> targetChapter.take(5)
        }
        matchedVerses.addAll(slice)
        citedBooks.add(focalAddress.book)
        val anchorVerse = slice.firstOrNull { it.address.verse == startV } ?: slice.firstOrNull()
        if (anchorVerse != null) {
            citedVerses.add(anchorVerse.address)
            // Pull BSB / KJV / YLT comparison on anchor verse to uncover original-language literal nuances!
            val canonical = canonicalComparisonAddress(anchorVerse.address, translation)
            listOf(Translation.BSB, Translation.KJV, Translation.YLT).forEach { edition ->
                val v = bible.verse(comparisonAddress(canonical, edition), edition)
                if (v != null) {
                    translationCompareLines.add("${edition.name}: \"${v.text.take(180)}\"")
                }
            }
            // Pull top indexed cross-references with actual verse text
            val refs = bible.references(anchorVerse.copy(address = canonical)).take(4)
            refs.forEach { ref ->
                citedVerses.add(ref.first.address)
                crossRefLines.add("${referenceLabel(bible, ref)} [via '${ref.anchor}']: \"${ref.first.text.take(130)}\"")
            }
        }
    }

    if (matchedBookEntries.isEmpty() && citedBooks.isNotEmpty()) {
        citedBooks.mapNotNull(::bookChronology).forEach { matchedBookEntries.add(it) }
    }
    matchedBookEntries.forEach { entry ->
        citedBooks.add(entry.bookId)
        entry.place?.let { citedPlaces.add(it) }
    }

    // 4. If 2+ books are being compared/connected, query the 336,848-link Cross-Reference Graph directly!
    if (matchedBookEntries.size >= 2) {
        val b1 = matchedBookEntries[0].bookId
        val b2 = matchedBookEntries[1].bookId
        val path = bible.connectionPath(b1, b2)
        if (path.isNotEmpty()) {
            val hops = (listOf(b1) + path.map { it.target }).joinToString(" -> ") { bible.books[it - 1].name }
            val sampleLinks = bible.examples(b1, b2).ifEmpty { bible.examples(b2, b1) }.take(3)
            if (sampleLinks.isNotEmpty()) {
                crossRefLines.add("Direct book bridge ($hops):")
                sampleLinks.forEach { ref ->
                    citedVerses.add(ref.origin.address)
                    citedVerses.add(ref.first.address)
                    crossRefLines.add("  ${bible.label(ref.origin.address)} ↔ ${referenceLabel(bible, ref)} [${ref.anchor}]: \"${ref.first.text.take(115)}\"")
                }
            }
        }
    }

    // 5. Historical timeline events (sorted chronologically)
    val matchedEvents = historyEvents.filter { ev ->
        expandedKeywords.any { kw ->
            ev.name.contains(kw, true) || ev.description.contains(kw, true) || ev.person?.contains(kw, true) == true
        } || matchedBookEntries.any { entry ->
            ev.passages.any { p -> bible.parser.parse(p)?.book == entry.bookId }
        }
    }.sortedBy { it.start ?: Int.MAX_VALUE }.take(5)
    matchedEvents.forEach { ev ->
        ev.place?.takeIf { !it.startsWith("journey") }?.let { citedPlaces.add(it) }
        ev.person?.let { citedPeople.add(it) }
        ev.passages.firstOrNull()?.let { bible.resolve(it)?.let(citedVerses::add) }
    }

    matchedPeople.forEach { person ->
        citedPeople.add(person.name)
        person.places.firstOrNull()?.let { citedPlaces.add(it) }
        person.passages.take(2).forEach { bible.resolve(it)?.let(citedVerses::add) }
    }

    matchedPlaces.forEach { place ->
        citedPlaces.add(place.name)
        place.refs.firstOrNull { bible.verse(it) != null }?.let(citedVerses::add)
    }

    // 6. Themes, Glossary, Prophecy Echoes, and Big Story
    val matchedThemes = themes.filter { theme ->
        expandedKeywords.any { kw -> theme.title.contains(kw, true) || theme.text.contains(kw, true) }
    }.take(2)
    matchedThemes.forEach { theme ->
        theme.passages.take(2).forEach { ref -> bible.resolve(ref)?.let(citedVerses::add) }
    }

    val matchedGlossary = biblicalGlossary.filter { entry ->
        question.contains(entry.term, true) || expandedKeywords.any { kw ->
            entry.term.contains(kw, true) || entry.definition.contains(kw, true)
        }
    }.take(3)
    matchedGlossary.forEach { g ->
        g.passages.firstOrNull()?.let { bible.resolve(it)?.let(citedVerses::add) }
    }

    val matchedProphecies = prophecyEchoes.filter { p ->
        expandedKeywords.any { kw ->
            p.title.contains(kw, true) || p.connectionNote.contains(kw, true) ||
                p.otRef.contains(kw, true) || p.ntRef.contains(kw, true)
        } || (focalAddress != null && (bible.parser.parse(p.otRef)?.book == focalAddress.book || bible.parser.parse(p.ntRef)?.book == focalAddress.book))
    }.take(3)
    matchedProphecies.forEach { p ->
        bible.resolve(p.otRef)?.let(citedVerses::add)
        bible.resolve(p.ntRef)?.let(citedVerses::add)
    }

    // 7. Balanced OT + NT FTS4 Scripture search using expanded concept synonyms
    if (matchedVerses.size < 5 && expandedKeywords.isNotEmpty()) {
        val candidates = mutableListOf<Verse>()
        val combinedHits = bible.search(rawKeywords.take(3).joinToString(" "), translation)
        candidates.addAll(combinedHits.take(6))
        if (candidates.size < 4) {
            for (term in expandedKeywords.take(4)) {
                val hits = bible.search(term, translation)
                // Balance OT and NT witnesses when searching by topic
                hits.firstOrNull { it.address.book < 40 }?.let { candidates.add(it) }
                hits.firstOrNull { it.address.book >= 40 }?.let { candidates.add(it) }
                if (candidates.size >= 8) break
            }
        }
        val otAdded = candidates.filter { it.address.book < 40 }.distinctBy { it.address }.take(2)
        val ntAdded = candidates.filter { it.address.book >= 40 }.distinctBy { it.address }.take(3)
        (otAdded + ntAdded).forEach { v ->
            if (matchedVerses.size < 6 && matchedVerses.none { it.address == v.address }) {
                matchedVerses.add(v)
                citedVerses.add(v.address)
            }
        }
    }

    // Backfill verses from cited passages if still light
    if (matchedVerses.size < 2) {
        citedVerses.take(3).forEach { addr ->
            bible.verse(addr, translation)?.let { v ->
                if (matchedVerses.none { it.address == v.address }) matchedVerses.add(v)
            }
        }
    }

    // 8. Build concise, high-signal structured dossier for Gemini Nano
    val contextBlock = buildString {
        appendLine("DETECTED STUDY INTENT: ${intent.label}")
        if (matchedVerses.isNotEmpty()) {
            appendLine("SCRIPTURE (${translation.name}):")
            matchedVerses.take(5).forEach { v ->
                appendLine("- ${bible.label(v.address)}: \"${v.text.take(210)}\"")
            }
        }
        if (translationCompareLines.size >= 2) {
            appendLine("TRANSLATION COMPARISON (for wording nuances):")
            translationCompareLines.forEach { appendLine("- $it") }
        }
        if (crossRefLines.isNotEmpty()) {
            appendLine("CROSS-REFERENCE GRAPH BRIDGES:")
            crossRefLines.take(5).forEach { appendLine("- $it") }
        }
        if (matchedBookEntries.isNotEmpty()) {
            appendLine("BOOK CHRONOLOGY, OUTLINES & OVERLAPS:")
            matchedBookEntries.take(3).forEach { entry ->
                val name = bible.books[entry.bookId - 1].name
                val alongside = entry.alongside.joinToString(", ") { bible.books[it - 1].name }
                val outline = bookOutlines[entry.bookId]?.joinToString(" | ").orEmpty()
                appendLine("- $name [${entry.era.title} · ${entry.settingLabel}]: ${entry.summary}")
                if (alongside.isNotEmpty()) appendLine("  Overlaps in time with: $alongside")
                if (outline.isNotEmpty()) appendLine("  Outline: $outline")
            }
        }
        if (matchedEvents.isNotEmpty()) {
            appendLine("HISTORICAL TIMELINE:")
            matchedEvents.take(4).forEach { ev ->
                appendLine("- ${ev.name} (${ev.date()}, ${ev.dating}): ${ev.description}")
            }
        }
        if (matchedGlossary.isNotEmpty()) {
            appendLine("GLOSSARY:")
            matchedGlossary.forEach { g -> appendLine("- ${g.term}: ${g.definition}") }
        }
        if (matchedProphecies.isNotEmpty()) {
            appendLine("PROPHECY & NT ECHOES:")
            matchedProphecies.forEach { p -> appendLine("- ${p.title} (${p.otRef} -> ${p.ntRef}): ${p.connectionNote}") }
        }
        if (matchedPeople.isNotEmpty()) {
            appendLine("PEOPLE:")
            matchedPeople.forEach { p -> appendLine("- ${p.name}: ${p.detail}") }
        }
        if (matchedThemes.isNotEmpty()) {
            appendLine("THEMES:")
            matchedThemes.forEach { t -> appendLine("- ${t.title}: ${t.text}") }
        }
        if (matchedPlaces.isNotEmpty()) {
            appendLine("PLACES:")
            matchedPlaces.forEach { pl -> appendLine("- ${pl.name} (modern: ${pl.modern})") }
        }
    }.trim()

    // 9. Build rich, scholarly-yet-readable Offline Study Synthesis (for devices without AICore or when Nano is busy)
    val offlineBrief = buildString {
        if (matchedGlossary.isNotEmpty()) {
            appendLine("Definition & Background")
            matchedGlossary.forEach { g -> appendLine("• ${g.term} (${g.category}): ${g.definition}") }
            appendLine()
        }
        if (matchedBookEntries.isNotEmpty()) {
            appendLine("Where This Fits in Biblical Time")
            matchedBookEntries.forEach { entry ->
                val name = bible.books[entry.bookId - 1].name
                val alongside = entry.alongside.joinToString(", ") { bible.books[it - 1].name }
                append("• $name (${entry.era.title} · ${entry.settingLabel}): ${entry.summary}")
                if (alongside.isNotEmpty()) append(" Aligns alongside $alongside.")
                appendLine()
                bookOutlines[entry.bookId]?.let { outline ->
                    appendLine("  Structure: ${outline.joinToString(" · ")}")
                }
            }
            appendLine()
        }
        if (matchedVerses.isNotEmpty()) {
            val ot = matchedVerses.filter { it.address.book < 40 }
            val nt = matchedVerses.filter { it.address.book >= 40 }
            appendLine("Key Scripture Witnesses (${translation.name})")
            if (ot.isNotEmpty() && nt.isNotEmpty()) {
                ot.take(2).forEach { v -> appendLine("• [OT] ${bible.label(v.address)}: “${v.text}”") }
                nt.take(3).forEach { v -> appendLine("• [NT] ${bible.label(v.address)}: “${v.text}”") }
            } else {
                matchedVerses.take(4).forEach { v -> appendLine("• ${bible.label(v.address)}: “${v.text}”") }
            }
            appendLine()
        }
        if (translationCompareLines.size >= 2) {
            appendLine("Translation Wording Comparison")
            translationCompareLines.forEach { appendLine("• $it") }
            appendLine()
        }
        if (crossRefLines.isNotEmpty()) {
            appendLine("Cross-Reference Connections")
            crossRefLines.take(4).forEach { appendLine("• $it") }
            appendLine()
        }
        if (matchedProphecies.isNotEmpty()) {
            appendLine("Old Testament to New Testament Echoes")
            matchedProphecies.forEach { p ->
                appendLine("• ${p.title} (${p.otRef} → ${p.ntRef}): ${p.connectionNote}")
            }
            appendLine()
        }
        if (matchedEvents.isNotEmpty()) {
            appendLine("Historical Context")
            matchedEvents.take(3).forEach { ev ->
                appendLine("• ${ev.name} (${ev.date()}): ${ev.description}")
            }
            appendLine()
        }
        if (matchedPeople.isNotEmpty()) {
            appendLine("Key People")
            matchedPeople.forEach { p -> appendLine("• ${p.name}: ${p.detail}") }
            appendLine()
        }
        if (matchedThemes.isNotEmpty()) {
            appendLine("Related Themes")
            matchedThemes.forEach { t -> appendLine("• ${t.title}: ${t.text}") }
            appendLine()
        }
        if (matchedPlaces.isNotEmpty()) {
            appendLine("Geography")
            matchedPlaces.forEach { pl -> appendLine("• ${pl.name} (modern: ${pl.modern})") }
        }
    }.trim().ifEmpty {
        "Try asking about a passage (e.g., “Explain Romans 8:28”), how two books connect (“How does Isaiah connect to Luke?”), a timeline question (“Which prophets lived during 2 Kings?”), or a life topic (“What does the Bible say about anxiety?”)."
    }

    // 10. Generate dynamic context-aware follow-up suggestions
    val followUps = buildList {
        val firstBook = matchedBookEntries.firstOrNull()
        if (firstBook != null) {
            val name = bible.books[firstBook.bookId - 1].name
            val peer = firstBook.alongside.firstOrNull()?.let { bible.books[it - 1].name }
            if (peer != null) add("How do $name and $peer line up in time?")
            else add("What historical events surround $name?")
        }
        val firstVerse = citedVerses.firstOrNull()
        if (firstVerse != null && focalAddress == null) {
            add("Explain ${bible.label(firstVerse)} in context")
        } else if (focalAddress != null) {
            add("How does ${bible.label(focalAddress)} connect to the rest of the Bible?")
        }
        matchedPeople.firstOrNull()?.let { p ->
            if (!question.contains("timeline", true)) add("When did ${p.name} live and what happened then?")
        }
        if (size < 2) {
            add("Show Old Testament roots and New Testament fulfillment")
        }
    }.distinct().take(3)

    return StudyContextPacket(
        intent = intent,
        contextBlock = contextBlock,
        citations = StudyCitation(
            verses = citedVerses.take(5).toList(),
            bookIds = citedBooks.take(4).toList(),
            places = citedPlaces.take(3).toList(),
            people = citedPeople.take(3).toList()
        ),
        offlineBrief = offlineBrief,
        followUps = followUps
    )
}

internal fun buildConversationalStudyPrompt(
    question: String,
    contextBlock: String,
    history: List<StudyTurn>,
    depth: StudyDepth = StudyDepth.CONCISE
): String = buildString {
    appendLine("You are Scripture Atlas's expert offline Bible study companion.")
    appendLine("INSTRUCTIONS:")
    appendLine("- ${depth.guidance}")
    appendLine("- Think carefully and synthesize across ALL sections of the local study dossier below (Scripture, translation wording differences, cross-reference bridges, 66-book chronology, historical events, glossary, and geography).")
    appendLine("- Cite exact Bible references from the dossier; never fabricate verse numbers or fake quotations.")
    appendLine("- Clearly distinguish what the biblical text says from historical dates/context and theological interpretation.")
    appendLine("- Write warmly, clearly, and intelligently—like a knowledgeable seminary professor speaking in plain everyday English.")
    if (history.isNotEmpty()) {
        appendLine()
        appendLine("RECENT CONVERSATION:")
        history.takeLast(2).forEach { turn ->
            appendLine("User: ${turn.question}")
            appendLine("Guide: ${turn.answer.take(260)}")
        }
    }
    if (contextBlock.isNotBlank()) {
        appendLine()
        appendLine("LOCAL STUDY DOSSIER:")
        // Keep prompt cleanly inside Gemini Nano's optimal context window so generation is sharp and complete
        appendLine(contextBlock.take(2900))
    }
    appendLine()
    appendLine("USER QUESTION: $question")
}
