package com.scriptureatlas.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun Explore(page: String, bible: Scripture, select: (String) -> Unit, open: (Address) -> Unit, back: () -> Unit) {
    when {
        page == "Connections" -> ImmersiveExplore(back) { Connections(bible, open) }
        page.startsWith("Timeline") -> ImmersiveExplore(back) { TimelineStudio(bible, open, select, page.substringAfter('/', "")) }
        page.startsWith("Biblical Atlas") -> BiblicalAtlas(bible, page.substringAfter('/', "").ifBlank { null }, open, back)
        page == "Big Story" -> BigStoryExplorer(bible, open, select)
        page == "Prophecy" -> ProphecyExplorer(bible, open)
        page == "Glossary" -> GlossaryExplorer(bible, open)
        page.startsWith("Archaeology") -> Archaeology(page.substringAfter('/', ""), bible, select, open)
        page.startsWith("People") -> PeopleExplorer(page.substringAfter('/', ""), bible, select, open)
        page == "Themes" -> ThemeTracker(bible, open)
        page == "Gospel harmony" -> Harmony(bible, open)
        else -> Column(
            Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CenteredHeading("Explore")
            ExploreShelf("The Big Picture & History") {
                Entry("The Big Story", "Ten movements tracing Genesis to Revelation") { select("Big Story") }
                Entry("Timeline", "66 books aligned in time & historical overlap chart") { select("Timeline") }
                Entry("Gospel Harmony", "Full parallel passages across Matthew, Mark, Luke & John") { select("Gospel harmony") }
                Entry("Archaeology", "Museum records, inscriptions & related passages") { select("Archaeology") }
            }
            ExploreShelf("Maps & Connections") {
                Entry("Biblical Atlas", "Street-level satellite, streets & offline maps with 628 places") { select("Biblical Atlas") }
                Entry("Scripture Connections", "Interactive 66-book cross-reference wheel & verse bridges") { select("Connections") }
                Entry("Prophecy & NT Echoes", "Old Testament promises paired with New Testament echoes") { select("Prophecy") }
            }
            ExploreShelf("People, Themes & Reference") {
                Entry("People of Scripture", "43 profiles, family trees & ministry networks") { select("People") }
                Entry("Biblical Glossary", "Plain-English definitions of 35 key biblical & historical terms") { select("Glossary") }
                Entry("Themes", "Trace 20 central theological themes across Scripture") { select("Themes") }
            }
        }
    }
}

@Composable
private fun ExploreShelf(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), content = content)
        }
    }
}

internal data class HistoryEvent(val name: String, val start: Int?, val end: Int?, val description: String,
    val passages: List<String>, val source: String? = null, val track: HistoryTrack = HistoryTrack.EVENTS,
    val dating: String = "Approximate or Narrative", val place: String? = null, val person: String? = null) {
    fun includes(year: Int) = start != null && end != null && year in start..end
    fun date() = when {
        start == null || end == null -> "Undated"
        start == end -> yearLabel(start)
        else -> yearLabel(start) + "–" + yearLabel(end)
    }
}

internal fun yearLabel(year: Int) = if (year <= 0) (1 - year).toString() + " BCE" else year.toString() + " CE"

private const val levant = "https://www.metmuseum.org/pt/toah/ht/04/wae"
private const val assyria = "https://www.metmuseum.org/exhibitions/listings/2014/assyria-to-iberia/blog/posts/sennacherib-and-jerusalem"
internal val historyEvents = listOf(
    HistoryEvent("Creation", null, null, "Genesis opens with the account of creation.", listOf("Genesis 1:1")),
    HistoryEvent("Exodus Traditions", null, null, "The historical chronology of Israel’s departure from Egypt is disputed.",
        listOf("Exodus 12:31", "Exodus 14:21")),
    HistoryEvent("Job’s Setting", null, null, "The book places Job in the land of Uz and supplies no calendar date.", listOf("Job 1:1")),
    HistoryEvent("Assyria Captures Samaria", -721, -720, "Assyria took the northern kingdom’s capital and deported part of its population.",
        listOf("2 Kings 17:6"), levant),
    HistoryEvent("Sennacherib’s Reign", -704, -680, "Kings, Isaiah and Chronicles describe the Assyrian crisis from Judah’s perspective.",
        listOf("2 Kings 18:13", "Isaiah 36:1", "2 Chronicles 32:1"), assyria, HistoryTrack.RULERS),
    HistoryEvent("Assyrian Campaign in Judah", -700, -700, "Sennacherib attacked Judah and captured Lachish.",
        listOf("2 Kings 18:13", "Isaiah 36:1", "2 Chronicles 32:9"), assyria),
    HistoryEvent("Neo-Babylonian Empire", -611, -538, "Daniel 7 situates its vision in the reign of Belshazzar. The period shown is the empire’s approximate span.",
        listOf("Daniel 7:1", "Daniel 5:1", "2 Kings 24:1"),
        "https://resources.metmuseum.org/resources/metpublications/pdf/Assyria_to_Iberia_Art_and_Culture_in_the_Iron_Age.pdf", HistoryTrack.EMPIRES),
    HistoryEvent("Jerusalem Falls to Babylon", -586, -585, "Babylon’s army captured Jerusalem and destroyed the Temple.",
        listOf("2 Kings 25:8", "Jeremiah 52:12", "2 Chronicles 36:19"), levant, place = "Jerusalem"),
    HistoryEvent("Cyrus Takes Babylon", -538, -538, "Cyrus took Babylon in 539 BCE. Ezra opens with a proclamation about rebuilding the Temple.",
        listOf("Ezra 1:1", "2 Chronicles 36:22", "Isaiah 45:1"),
        "https://www.metmuseum.org/de/perspectives/cyrus-and-the-judean-diaspora"),
    HistoryEvent("Achaemenid Rule in the Region", -538, -330, "Ezra, Haggai and Zechariah situate the Temple rebuilding in the Persian period.",
        listOf("Ezra 5:1", "Haggai 1:1", "Zechariah 1:1"), levant, HistoryTrack.EMPIRES),
    HistoryEvent("David’s Reign", -999, -959, "One published chronology places David around 1000–960 BCE. The extent of the early monarchy remains debated.",
        listOf("2 Samuel 5:4"), "https://resources.metmuseum.org/resources/metpublications/pdf/Assyrian_Reliefs_and_Ivories_in_The_Metropolitan_Museum_of_Art_Palace_Reliefs_of_Assurnasirpal_II_an.pdf",
        HistoryTrack.RULERS, "Approximate Chronology", "Jerusalem", "David"),
    HistoryEvent("Tiberius Reigns", 14, 37, "Luke places the opening of John the Baptist’s ministry in Tiberius’s fifteenth year.",
        listOf("Luke 3:1"), "https://www.metmuseum.org/it/toah/ht/05/eust", HistoryTrack.RULERS, "Documented Reign"),
    HistoryEvent("Paul in Macedonia and Greece", 49, 52, "Acts traces Paul’s travels through Macedonia and Greece. The range is an approximate period of activity, not a lifetime.",
        listOf("Acts 16:11", "Acts 17:1", "Acts 18:1"), "https://bible.usccb.org/bible/1thessalonians/0",
        HistoryTrack.PEOPLE, "Estimated Activity", "journey", "Paul"),
    HistoryEvent("Paul at Corinth", 50, 52, "Acts describes Paul’s stay with Aquila and Priscilla and his appearance before Gallio.",
        listOf("Acts 18:1", "Acts 18:12"), "https://bible.usccb.org/bible/acts/18",
        HistoryTrack.JOURNEYS, "Approximate Date", "Corinth", "Paul"),
    HistoryEvent("Destruction of Jerusalem and Its Temple", 70, 70, "Roman troops under Titus took Jerusalem and destroyed the Second Temple.",
        emptyList(), "https://www.metmuseum.org/it/toah/ht/05/eust", dating = "Documented Event", place = "Jerusalem"),
    HistoryEvent("Council of Nicaea", 325, 325, "The council formulated a creed addressing disputes about the relationship of the Son to the Father.",
        emptyList(), "https://www.vatican.va/roman_curia/congregations/cfaith/cti_documents/rc_cti_doc_20250403_1700-nicea_en.html"),
    HistoryEvent("The Flood Account", null, null, "Genesis describes Noah, the ark and the covenant that follows the flood.",
        listOf("Genesis 6:13", "Genesis 9:9"), null, HistoryTrack.EVENTS, "Biblical Narrative", null, "Noah"),
    HistoryEvent("Call of Abraham", null, null, "Genesis recounts Abram’s call and his journey to Canaan.",
        listOf("Genesis 12:1", "Genesis 12:5"), null, HistoryTrack.JOURNEYS, "Biblical Narrative", null, "Abraham"),
    HistoryEvent("Birth of Isaac", null, null, "Genesis presents Isaac’s birth as the fulfillment of a promise to Abraham and Sarah.",
        listOf("Genesis 21:2", "Genesis 21:3"), null, HistoryTrack.EVENTS, "Biblical Narrative", null, "Isaac"),
    HistoryEvent("Jacob Returns to Canaan", null, null, "Genesis describes Jacob leaving Laban and later meeting Esau.",
        listOf("Genesis 31:17", "Genesis 33:4"), null, HistoryTrack.JOURNEYS, "Biblical Narrative", null, "Jacob"),
    HistoryEvent("Joseph and His Family in Egypt", null, null, "Genesis recounts Joseph identifying himself and inviting his family to settle in Egypt.",
        listOf("Genesis 45:4", "Genesis 46:5"), null, HistoryTrack.PEOPLE, "Biblical Narrative", null, "Joseph of Egypt"),
    HistoryEvent("Israel at Sinai", null, null, "Exodus places the covenant and the giving of the commandments at Sinai.",
        listOf("Exodus 19:1", "Exodus 20:1"), null, HistoryTrack.EVENTS, "Biblical Narrative", null, "Moses"),
    HistoryEvent("Crossing the Jordan", null, null, "Joshua describes Israel crossing the Jordan into Canaan.",
        listOf("Joshua 3:17", "Joshua 4:19"), null, HistoryTrack.EVENTS, "Biblical Narrative", null, "Joshua"),
    HistoryEvent("Ruth and Naomi in Bethlehem", null, null, "Ruth follows Naomi to Bethlehem, where the book introduces Boaz.",
        listOf("Ruth 1:19", "Ruth 2:1"), null, HistoryTrack.PEOPLE, "Biblical Narrative", "Bethlehem 1", "Ruth"),
    HistoryEvent("Samuel Anoints Saul", null, null, "Samuel anoints Saul before Saul is publicly recognized as king.",
        listOf("1 Samuel 10:1", "1 Samuel 11:15"), null, HistoryTrack.RULERS, "Biblical Narrative", null, "Saul, King of Israel"),
    HistoryEvent("Solomon’s Reign", -959, -929, "One published chronology places Solomon’s reign around 960–930 BCE. Kings associates his reign with building the Temple.",
        listOf("1 Kings 2:12", "1 Kings 6:1"), "https://resources.metmuseum.org/resources/metpublications/pdf/Assyrian_Reliefs_and_Ivories_in_The_Metropolitan_Museum_of_Art_Palace_Reliefs_of_Assurnasirpal_II_an.pdf", HistoryTrack.RULERS, "Approximate Chronology", "Jerusalem", "Solomon"),
    HistoryEvent("Elijah at Mount Carmel", null, null, "Kings describes Elijah’s confrontation with the prophets of Baal.",
        listOf("1 Kings 18:19", "1 Kings 18:39"), null, HistoryTrack.PEOPLE, "Biblical Narrative", null, "Elijah"),
    HistoryEvent("Jehoiachin Taken to Babylon", -596, -596, "Kings recounts the surrender of Jerusalem and the deportation of Jehoiachin and others.",
        listOf("2 Kings 24:12", "2 Kings 24:15"), "https://www.metmuseum.org/es/perspectives/cyrus-and-the-judean-diaspora", HistoryTrack.EVENTS, "Historical Chronology", "Jerusalem", null),
    HistoryEvent("Temple Work Resumes", -519, -514, "Ezra associates the restoration with Darius’s reign. Haggai and Zechariah encourage the builders.",
        listOf("Ezra 5:1", "Ezra 6:15", "Haggai 2:18"), "https://bible.usccb.org/bible/ezra/4", HistoryTrack.EVENTS, "Approximate Chronology", "Jerusalem", null),
    HistoryEvent("Nehemiah’s First Term", -444, -431, "Nehemiah says he served as governor of Judah from Artaxerxes’s twentieth to his thirty-second year.",
        listOf("Nehemiah 5:14", "Nehemiah 6:15"), "https://bible.usccb.org/bible/nehemiah/0", HistoryTrack.PEOPLE, "Historical Chronology", "Jerusalem", "Nehemiah"),
    HistoryEvent("Temple Rededication", -163, -163, "The Temple was rededicated during the Maccabean revolt. John later mentions the Feast of Dedication in Jerusalem.",
        listOf("John 10:22"), "https://bible.usccb.org/bible/1maccabees/6", HistoryTrack.EVENTS, "Historical Chronology", "Jerusalem", null),
    HistoryEvent("Herod the Great’s Reign", -36, -3, "Matthew places the birth of Jesus during the reign of Herod the Great.",
        listOf("Matthew 2:1"), "https://resources.metmuseum.org/resources/metpublications/pdf/The_World_between_Empires_Art_and_Identity_in_the_Ancient_Middle_East.pdf", HistoryTrack.RULERS, "Documented Reign", "Jerusalem", null),
    HistoryEvent("Augustus and the Roman Principate", -26, 14, "Augustus received his title in 27 BCE. Luke names Caesar Augustus in the birth narrative.",
        listOf("Luke 2:1"), "https://www.metmuseum.org/it/toah/hd/roru/hd_roru.htm", HistoryTrack.RULERS, "Documented Reign", "Rome", null),
    HistoryEvent("Julio-Claudian Dynasty", -26, 68, "The line from Augustus through Nero ruled the Roman Empire across much of the period described in the Gospels and Acts.",
        listOf("Luke 2:1", "Luke 3:1", "Acts 18:2"), "https://www.metmuseum.org/it/essays/the-roman-empire-27-b-c-393-a-d", HistoryTrack.EMPIRES, "Documented Period", "Rome", null),
    HistoryEvent("Claudius’s Reign", 41, 54, "Acts names Claudius in connection with a famine and with Aquila and Priscilla’s departure from Italy.",
        listOf("Acts 11:28", "Acts 18:2"), "https://www.metmuseum.org/it/toah/hd/roru/hd_roru.htm", HistoryTrack.RULERS, "Documented Reign", "Rome", null),
    HistoryEvent("Flavian Dynasty", 69, 96, "The Flavian dynasty began with Vespasian. Titus captured Jerusalem in 70 CE and later succeeded Vespasian.",
        listOf(), "https://www.metmuseum.org/it/toah/hd/roru/hd_roru.htm", HistoryTrack.EMPIRES, "Documented Period", "Rome", null),
    HistoryEvent("John the Baptist’s Ministry", null, null, "Luke dates the beginning of John’s ministry relative to the reign of Tiberius. The Gospels describe John baptizing Jesus.",
        listOf("Luke 3:1", "Luke 3:3", "Matthew 3:13"), "https://bible.usccb.org/bible/luke/3", HistoryTrack.PEOPLE, "Relative Gospel Chronology", null, "John the Baptist"),
    HistoryEvent("Jesus’ Early Years", null, null, "Luke’s birth narrative names Nazareth, Bethlehem and Jerusalem.",
        listOf("Luke 2:4", "Luke 2:22", "Luke 2:39"), null, HistoryTrack.JOURNEYS, "Biblical Narrative", "journey-childhood", "Jesus Christ"),
    HistoryEvent("Crucifixion and Resurrection Accounts", null, null, "The Gospels recount Jesus’ crucifixion and the discovery of the empty tomb.",
        listOf("Mark 15:25", "Luke 23:33", "Luke 24:6"), null, HistoryTrack.EVENTS, "Biblical Narrative", "Jerusalem", "Jesus Christ"),
    HistoryEvent("Pentecost", null, null, "Acts describes the disciples receiving the Holy Spirit and Peter addressing the crowd.",
        listOf("Acts 2:1", "Acts 2:14"), null, HistoryTrack.EVENTS, "Biblical Narrative", "Jerusalem", "Peter"),
    HistoryEvent("Peter Visits Joppa and Caesarea", null, null, "Acts describes Peter visiting Joppa and then traveling to the household of Cornelius in Caesarea.",
        listOf("Acts 9:38", "Acts 10:24"), null, HistoryTrack.JOURNEYS, "Biblical Narrative", "journey-peter", "Peter"),
    HistoryEvent("Paul and Barnabas Travel to Cyprus", null, null, "Acts describes Paul and Barnabas departing through Seleucia and traveling across Cyprus before reaching Perga.",
        listOf("Acts 13:4", "Acts 13:5", "Acts 13:13"), "https://bible.usccb.org/bible/acts/13", HistoryTrack.JOURNEYS, "Biblical Narrative", "journey-cyprus", "Paul"),
    HistoryEvent("Paul’s Voyage to Rome", null, null, "Acts recounts a shipwreck near Malta and the later journey to Rome.",
        listOf("Acts 28:1", "Acts 28:13", "Acts 28:16"), "https://bible.usccb.org/bible/acts/0", HistoryTrack.JOURNEYS, "Biblical Narrative", "journey-rome", "Paul")
)

private val connectionPresets = listOf(
    Triple("Gen ↔ Rev", 1, 66),
    Triple("Isa ↔ Luke", 23, 42),
    Triple("Ps ↔ Heb", 19, 58),
    Triple("Dan ↔ Rev", 27, 66),
    Triple("Exod ↔ John", 2, 43)
)

@Composable
private fun Connections(bible: Scripture, open: (Address) -> Unit) {
    var from by rememberSaveable { mutableIntStateOf(1) }
    var to by rememberSaveable { mutableIntStateOf(66) }
    var alternate by rememberSaveable { mutableStateOf(false) }
    var subTab by rememberSaveable { mutableStateOf("bridges") }
    var path by remember { mutableStateOf(emptyList<Connection>()) }
    var samples by remember { mutableStateOf(emptyList<Reference>()) }
    var neighbors by remember { mutableStateOf(emptyList<Connection>()) }
    var ready by remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    LaunchedEffect(from, to, alternate) {
        ready = false
        val result = withContext(Dispatchers.IO) {
            val edges = bible.connectionPath(from, to, alternate)
            val links = edges.flatMap { bible.examples(it.source, it.target).take(8) }
            val topNeighbors = bible.connections
                .filter { it.source == from && it.target != from }
                .sortedByDescending { it.count }
            Triple(edges, links, topNeighbors)
        }
        path = result.first
        samples = result.second
        neighbors = result.third
        ready = true
    }

    val directCount = remember(neighbors, to) { neighbors.firstOrNull { it.target == to }?.count ?: 0 }
    val maxNeighborCount = remember(neighbors) { (neighbors.firstOrNull()?.count ?: 1).coerceAtLeast(1) }

    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            CenteredHeading("Scripture Connections")
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Picker("From", bible.books, from, Modifier.weight(1f)) { from = it }
                        OutlinedButton(
                            onClick = { val prev = from; from = to; to = prev },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("⇄") }
                        Picker("To", bible.books, to, Modifier.weight(1f)) { to = it }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        connectionPresets.forEach { (label, f, t) ->
                            val selected = from == f && to == t
                            FilterChip(
                                selected = selected,
                                onClick = { from = f; to = t; alternate = false },
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        }
        item {
            BookNetwork(bible.books, neighbors, path, from, to) { tapped ->
                if (tapped == from) return@BookNetwork
                to = tapped
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                when {
                                    !ready -> "Finding Scripture links…"
                                    from == to -> "Select two different books"
                                    path.isEmpty() -> "No matching path"
                                    else -> (listOf(from) + path.map { it.target }).joinToString(" → ") { bible.books[it - 1].name }
                                },
                                fontFamily = FontFamily.Serif,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (ready && from != to && path.isNotEmpty()) {
                                Text(
                                    if (!alternate && directCount > 0) "$directCount direct verse links between these books"
                                    else "${path.size}-hop indirect path via intermediate books",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FilterChip(
                            selected = alternate,
                            onClick = { alternate = !alternate },
                            label = { Text("Indirect Only", maxLines = 1, softWrap = false) }
                        )
                    }
                    if (!ready) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = subTab == "bridges",
                    onClick = { subTab = "bridges" },
                    label = { Text("Verse Bridges (${samples.size})") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = subTab == "books",
                    onClick = { subTab = "books" },
                    label = { Text("Connected Books (${neighbors.size})") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (ready && subTab == "bridges") {
            if (samples.isEmpty()) {
                item { Text("No sample verse links for this pair. Try another book or preset above.") }
            } else {
                items(samples) { ref ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Origin verse
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    bible.label(ref.origin.address),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = { open(ref.origin.address) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) { Text("Read ›") }
                            }
                            Text(ref.origin.text, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)

                            // Shared anchor bridge badge
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        "↔ ${ref.anchor}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                            }

                            // Linked target verse
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    referenceLabel(bible, ref),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                TextButton(
                                    onClick = { open(ref.first.address) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) { Text("Read ›") }
                            }
                            Text(ref.first.text, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        if (ready && subTab == "books") {
            items(neighbors.take(30), key = { it.target }) { edge ->
                val targetBook = bible.books[edge.target - 1]
                val fraction = (edge.count.toFloat() / maxNeighborCount).coerceIn(0.06f, 1f)
                Surface(
                    onClick = { to = edge.target; subTab = "bridges" },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        if (edge.target == to) 1.5.dp else 1.dp,
                        if (edge.target == to) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(targetBook.name, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium)
                            Text("${edge.count} links", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Box(
                            Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(RoundedCornerShape(4.dp))
                                    .background(if (edge.target <= 39) atlasForest else atlasTerracotta)
                            )
                        }
                    }
                }
            }
        }
        item {
            TextButton(onClick = { uri.openUri("https://crossreferences.org/project/data/") }) {
                Text("Source: CrossReferences.org · BSB v2.3 · CC BY 4.0", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun Picker(label: String, books: List<Book>, selected: Int, modifier: Modifier, choose: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    Box(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text("$label: ${books[selected - 1].abbreviation} ▾", maxLines = 1, softWrap = false)
        }
        DropdownMenu(expanded, { expanded = false }, modifier = Modifier.heightIn(max = 400.dp)) {
            OutlinedTextField(query, { query = it }, label = { Text("Find a Book") }, singleLine = true, modifier = Modifier.width(220.dp))
            books.filter { it.name.contains(query.trim(), true) }.forEach { book ->
                DropdownMenuItem(text = { Text(book.name) }, onClick = {
                    choose(book.id)
                    query = ""
                    expanded = false
                })
            }
        }
    }
}

internal val harmony = linkedMapOf(
    "Baptism of Jesus" to listOf("Matthew 3:13", "Mark 1:9", "Luke 3:21", "John 1:32"),
    "Calming the Storm" to listOf("Matthew 8:23", "Mark 4:35", "Luke 8:22"),
    "Feeding the Five Thousand" to listOf("Matthew 14:13", "Mark 6:30", "Luke 9:10", "John 6:1"),
    "Peter’s Confession" to listOf("Matthew 16:13", "Mark 8:27", "Luke 9:18", "John 6:68"),
    "Transfiguration" to listOf("Matthew 17:1", "Mark 9:2", "Luke 9:28"),
    "Triumphal Entry" to listOf("Matthew 21:1", "Mark 11:1", "Luke 19:28", "John 12:12"),
    "Last Supper" to listOf("Matthew 26:26", "Mark 14:22", "Luke 22:19", "John 13:1"),
    "Crucifixion" to listOf("Matthew 27:32", "Mark 15:21", "Luke 23:26", "John 19:16"),
    "Resurrection Morning" to listOf("Matthew 28:1", "Mark 16:1", "Luke 24:1", "John 20:1")
)

private val harmonyPassageRanges = mapOf(
    "Baptism of Jesus" to listOf("Matthew 3:13-17", "Mark 1:9-11", "Luke 3:21-22", "John 1:32-34"),
    "Calming the Storm" to listOf("Matthew 8:23-27", "Mark 4:35-41", "Luke 8:22-25"),
    "Feeding the Five Thousand" to listOf("Matthew 14:13-21", "Mark 6:30-44", "Luke 9:10-17", "John 6:1-14"),
    "Peter’s Confession" to listOf("Matthew 16:13-20", "Mark 8:27-30", "Luke 9:18-21", "John 6:66-69"),
    "Transfiguration" to listOf("Matthew 17:1-8", "Mark 9:2-8", "Luke 9:28-36"),
    "Triumphal Entry" to listOf("Matthew 21:1-11", "Mark 11:1-10", "Luke 19:28-38", "John 12:12-16"),
    "Last Supper" to listOf("Matthew 26:26-30", "Mark 14:22-26", "Luke 22:14-20", "John 13:1-5"),
    "Crucifixion" to listOf("Matthew 27:32-44", "Mark 15:21-32", "Luke 23:26-43", "John 19:16-27"),
    "Resurrection Morning" to listOf("Matthew 28:1-10", "Mark 16:1-8", "Luke 24:1-12", "John 20:1-10")
)

private data class HarmonyPassage(val label: String, val startAddress: Address, val verses: List<Verse>)

@Composable
private fun Harmony(bible: Scripture, open: (Address) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(harmony.keys.first()) }
    var fullPassage by rememberSaveable { mutableStateOf(true) }
    val accounts by produceState(emptyList<HarmonyPassage>(), selected) {
        value = withContext(Dispatchers.IO) {
            val refs = harmonyPassageRanges[selected] ?: harmony.getValue(selected)
            refs.mapNotNull { ref ->
                val range = bible.parser.parseRange(ref) ?: return@mapNotNull null
                val chapterVerses = bible.chapter(range.start)
                val startV = range.start.verse ?: 1
                val endV = range.endVerse ?: startV
                val slice = chapterVerses.filter { (it.address.verse ?: 0) in startV..endV }
                if (slice.isEmpty()) null else HarmonyPassage(bible.rangeLabel(range), range.start, slice)
            }
        }
    }
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            CenteredHeading("Gospel Harmony")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                harmony.keys.forEach { FilterChip(it == selected, { selected = it }, label = { Text(it) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(fullPassage, { fullPassage = true }, label = { Text("Full Parallel Passages") })
                FilterChip(!fullPassage, { fullPassage = false }, label = { Text("Opening Verses") })
            }
        }
        items(accounts, key = { it.label }) { account ->
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            account.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = { open(account.startAddress) }) { Text("Open in Reader ›") }
                    }
                    val shown = if (fullPassage) account.verses else account.verses.take(1)
                    shown.forEach { v ->
                        Text(
                            "${v.address.verse}. ${v.text}",
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImmersiveExplore(back: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TextButton(onClick = back, modifier = Modifier.padding(horizontal = 8.dp)) { Text("‹ Back") }
        Box(Modifier.weight(1f)) { content() }
    }
}