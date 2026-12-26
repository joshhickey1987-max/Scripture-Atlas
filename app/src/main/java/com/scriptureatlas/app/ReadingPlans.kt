package com.scriptureatlas.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private enum class Plan(val title: String, val books: IntRange, val year: Boolean = false, val chronological: Boolean = false) {
    CHRONOLOGICAL("Chronological", 1..66, chronological = true),
    CANON("Genesis to Revelation", 1..66),
    YEAR("Bible in One Year", 1..66, year = true),
    TESTAMENT("New Testament", 40..66),
    GOSPELS("Four Gospels", 40..43)
}

internal fun chronologicalBookOrder(): List<Pair<Int, IntRange?>> = listOf(
    1 to 1..11, 18 to null, 1 to 12..50, // Creation, Job, Patriarchs
    2 to null, 3 to null, 4 to null, 5 to null, 6 to null, // Exodus–Joshua
    7 to null, 8 to null, 9 to null, // Judges, Ruth, 1 Samuel
    10 to 1..12, 19 to 1..72, 10 to 13..24, 13 to null, // David + Psalms Books I–II + 1 Chronicles
    11 to 1..11, 20 to null, 21 to null, 22 to null, // Solomon + Wisdom
    11 to 12..22, 14 to 1..20, 31 to null, 29 to null, // Early Divided Kingdom
    12 to 1..14, 32 to null, 30 to null, 28 to null, // Jonah, Amos, Hosea
    12 to 15..20, 14 to 21..32, 23 to null, 33 to null, // Isaiah, Micah, Hezekiah
    34 to null, 36 to null, 35 to null, 12 to 21..25, 14 to 33..36, 24 to null, // Nahum, Zephaniah, Habakkuk, Josiah, Fall of Jerusalem, Jeremiah
    25 to null, 26 to null, 27 to null, // Lamentations, Ezekiel, Daniel
    15 to 1..6, 37 to null, 38 to null, 17 to null, 15 to 7..10, 16 to null, 39 to null, 19 to 73..150, // Return, Haggai, Zechariah, Esther, Nehemiah, Malachi, Later Psalms
    40 to null, 41 to null, 42 to null, 43 to null, // Four Gospels
    44 to 1..14, 59 to null, 48 to null, // Early Acts, James, Galatians
    44 to 15..18, 52 to null, 53 to null, // Macedonia/Corinth + 1–2 Thessalonians
    44 to 19..20, 46 to null, 47 to null, 45 to null, // Ephesus/Macedonia + 1–2 Corinthians, Romans
    44 to 21..28, 49 to null, 50 to null, 51 to null, 57 to null, // Voyage to Rome + Prison Letters
    54 to null, 56 to null, 55 to null, 60 to null, 61 to null, 58 to null, 65 to null, // Pastoral & General Epistles
    62 to null, 63 to null, 64 to null, 66 to null // John's Letters & Revelation
)

internal fun chronologicalChapters(books: List<Book>): List<Address> {
    val byId = books.associateBy { it.id }
    val seen = linkedSetOf<Address>()
    for ((bookId, range) in chronologicalBookOrder()) {
        val book = byId[bookId] ?: continue
        val chapters = range ?: (1..book.chapters)
        for (ch in chapters) {
            if (ch in 1..book.chapters) seen.add(Address(bookId, ch))
        }
    }
    return seen.toList()
}

@Composable
internal fun ReadingPlans(bible: Scripture, open: (Address) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("reading_plans", 0) }
    var plan by rememberSaveable { mutableStateOf(Plan.CHRONOLOGICAL) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()
    val chapters = remember(plan, bible) {
        if (plan.chronological) chronologicalChapters(bible.books)
        else bible.books.filter { it.id in plan.books }.flatMap { book ->
            (1..book.chapters).map { chapter -> Address(book.id, chapter) }
        }
    }
    val readings = remember(plan, chapters) {
        if (plan.year || plan.chronological) List(365) { day ->
            chapters.subList(day * chapters.size / 365, (day + 1) * chapters.size / 365)
        } else chapters.map(::listOf)
    }
    var completed by remember(plan) { mutableStateOf(prefs.getStringSet(plan.name, emptySet()).orEmpty().toSet()) }
    val nextUnread = remember(readings.size, completed) {
        (0 until readings.size).firstOrNull { it.toString() !in completed }
    }
    LazyColumn(state = listState, contentPadding = PaddingValues(20.dp)) {
        item {
            Heading("Reading Plans")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Plan.entries.forEach { FilterChip(plan == it, { plan = it }, label = { Text(it.title) }) }
            }
            if (plan.chronological) {
                Text(
                    "Walk through all 66 books in historical order over 365 days—reading Psalms with David, Prophets with Kings, and Paul’s letters alongside Acts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(completed.size.toString() + " of " + readings.size + " readings complete")
                if (nextUnread != null && nextUnread > 0) {
                    TextButton(onClick = {
                        scope.launch { listState.animateScrollToItem(nextUnread + 1) }
                    }) { Text("Jump to Next Unread") }
                }
            }
            LinearProgressIndicator(progress = { completed.size.toFloat() / readings.size.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
        }
        items(readings.size) { index ->
            val reading = readings[index]
            val key = index.toString()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(key in completed, { checked ->
                    completed = if (checked) completed + key else completed - key
                    prefs.edit().putStringSet(plan.name, completed).apply()
                })
                Column(Modifier.weight(1f)) {
                    if (plan.year || plan.chronological) Text("Day " + (index + 1), style = MaterialTheme.typography.labelMedium)
                    reading.forEach { chapter ->
                        TextButton(onClick = { open(chapter) }) { Text(bible.label(chapter)) }
                    }
                }
            }
            HorizontalDivider()
        }
    }
}

internal data class Theme(val title: String, val text: String, val passages: List<String>)

internal val themes = listOf(
    Theme("Creation and New Creation", "The selected passages move from the creation of the heavens and earth to language of renewed creation.",
        listOf("Genesis 1:1", "Isaiah 65:17", "2 Corinthians 5:17", "Revelation 21:1")),
    Theme("Covenant", "These passages identify covenants involving Noah, Abraham and Israel, and use the phrase new covenant.",
        listOf("Genesis 9:9", "Genesis 17:7", "Exodus 24:8", "Jeremiah 31:31", "Luke 22:20", "Hebrews 8:8")),
    Theme("Resurrection", "The passages include hope beyond death, Gospel accounts and Paul’s discussion of resurrection.",
        listOf("Daniel 12:2", "John 11:25", "Matthew 28:6", "1 Corinthians 15:20", "Revelation 20:6")),
    Theme("Temple", "Follow passages about the Temple, its rebuilding and later uses of temple imagery.",
        listOf("1 Kings 8:10", "Ezra 6:15", "John 2:21", "1 Corinthians 3:16", "Revelation 21:22")),
    Theme("Faith and Trust", "These passages connect trust in God with how people live and respond.",
        listOf("Genesis 15:6", "Habakkuk 2:4", "Romans 4:3", "Hebrews 11:1")),
    Theme("Prayer", "Follow prayers of petition, praise and surrender, including the prayer Jesus teaches.",
        listOf("1 Samuel 1:10", "Psalm 51:10", "Matthew 6:9", "Philippians 4:6")),
    Theme("Mercy and Forgiveness", "The passages describe God’s compassion and call people to forgive others.",
        listOf("Exodus 34:6", "Psalm 103:12", "Matthew 18:33", "Ephesians 4:32")),
    Theme("Justice and Compassion", "Prophets and apostles connect worship with care for people in need.",
        listOf("Isaiah 1:17", "Micah 6:8", "Amos 5:24", "James 1:27")),
    Theme("Love of God and Neighbor", "These passages place love of God and neighbor at the center of faithful life.",
        listOf("Deuteronomy 6:5", "Leviticus 19:18", "Mark 12:30", "1 John 4:19")),
    Theme("Wisdom", "Wisdom literature and the New Testament connect wisdom with reverence, conduct and prayer.",
        listOf("Proverbs 1:7", "Proverbs 3:5", "Ecclesiastes 12:13", "James 1:5")),
    Theme("Kingdom of God", "Read Daniel’s vision of lasting dominion and Jesus’ teaching about God’s kingdom.",
        listOf("Daniel 7:14", "Mark 1:15", "Matthew 13:31", "Romans 14:17")),
    Theme("Messiah and Kingship", "These passages trace the promise to David and its reception in the New Testament.",
        listOf("2 Samuel 7:12", "Psalm 2:7", "Luke 1:32", "Acts 13:23")),
    Theme("Sacrifice and Atonement", "Compare Israel’s sacrificial language with its use in the New Testament.",
        listOf("Leviticus 16:30", "Isaiah 53:5", "John 1:29", "Hebrews 9:12")),
    Theme("Redemption and Freedom", "Explore deliverance from slavery and the New Testament’s use of redemption language.",
        listOf("Exodus 6:6", "Psalm 130:7", "Mark 10:45", "Ephesians 1:7")),
    Theme("Exile and Return", "These passages trace Jerusalem’s fall, hope during exile and the return described in Ezra.",
        listOf("2 Kings 25:9", "Jeremiah 29:10", "Ezekiel 36:24", "Ezra 1:3")),
    Theme("Holy Spirit", "Follow references to God’s Spirit in prophecy, the Gospels and the early church.",
        listOf("Isaiah 61:1", "Joel 2:28", "Luke 4:18", "Acts 2:4")),
    Theme("Hope and Perseverance", "These readings connect hope with patience, suffering and trust.",
        listOf("Psalm 42:11", "Isaiah 40:31", "Romans 5:3", "James 1:12")),
    Theme("Rest and Sabbath", "Follow the pattern of rest from creation through the Law and later teaching.",
        listOf("Genesis 2:3", "Exodus 20:8", "Mark 2:27", "Hebrews 4:9")),
    Theme("Discipleship and Service", "Jesus’ teaching and the letters describe following him through service.",
        listOf("Matthew 16:24", "Mark 10:43", "John 13:14", "Galatians 5:13")),
    Theme("Worship and Praise", "Read invitations to praise and examples of worship across the canon.",
        listOf("Psalm 95:6", "Psalm 150:6", "John 4:23", "Revelation 5:13"))
)

@Composable
internal fun ThemeTracker(bible: Scripture, open: (Address) -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val theme = themes.firstOrNull { it.title == selected }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (theme == null) {
            item {
                CenteredHeading("Biblical Themes")
                OutlinedTextField(query, { query = it }, label = { Text("Search Themes") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
            val matches = themes.filter { it.title.contains(query.trim(), true) || it.text.contains(query.trim(), true) }
            if (matches.isEmpty()) item { Text("No themes match your search.") }
            items(matches.sortedBy { it.title }, key = { it.title }) { entry ->
                Entry(entry.title, entry.passages.size.toString() + " Passages") { selected = entry.title }
            }
        } else {
            item {
                TextButton(onClick = { selected = null }) { Text("‹ All Themes") }
                CenteredHeading(theme.title)
                Text(theme.text, Modifier.padding(vertical = 12.dp))
            }
            items(theme.passages) { reference ->
                val verse = remember(reference) { bible.resolve(reference)?.let(bible::verse) }
                if (verse != null) Entry(bible.label(verse.address), verse.text) { open(verse.address) }
            }
        }
    }
}
