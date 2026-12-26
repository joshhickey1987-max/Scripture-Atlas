package com.scriptureatlas.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp

internal data class PersonLink(val person: String, val relationship: String, val passage: String)
internal data class Profile(val name: String, val detail: String, val passages: List<String>,
                           val places: List<String> = emptyList(), val relationships: List<PersonLink> = emptyList())

internal val profiles = listOf(
    Profile("Paul", "Acts calls him both Saul and Paul. Acts and his letters document his mission among Gentiles. The timeline places selected travels and encounters in approximate periods of activity.",
        listOf("Acts 9:3", "Acts 13:9", "Galatians 1:15"), listOf("Corinth", "Philippi", "Ephesus"),
        listOf(PersonLink("Barnabas", "Missionary companion", "Acts 13:2"),
            PersonLink("Silas", "Travel companion", "Acts 15:40"), PersonLink("Timothy", "Coworker", "Acts 16:3"),
            PersonLink("Peter", "Documented encounter", "Galatians 1:18"))),
    Profile("Barnabas", "Acts introduces Barnabas as Joseph, a Levite from Cyprus. He and Paul were commissioned together in Antioch.",
        listOf("Acts 4:36", "Acts 13:2"), relationships = listOf(PersonLink("Paul", "Missionary companion", "Acts 13:2"))),
    Profile("Silas", "Acts names Silas among the delegates sent from Jerusalem. He later traveled with Paul and was imprisoned with him in Philippi.",
        listOf("Acts 15:22", "Acts 16:23"), listOf("Philippi"), listOf(PersonLink("Paul", "Travel companion", "Acts 15:40"))),
    Profile("Timothy", "Acts identifies Timothy as a disciple who joined Paul’s travels. Paul names him alongside Silvanus in the greeting of 1 Thessalonians.",
        listOf("Acts 16:1", "1 Thessalonians 1:1"), relationships = listOf(PersonLink("Paul", "Coworker", "Acts 16:3"))),
    Profile("Peter", "The Gospels name Simon Peter as a disciple of Jesus. Galatians recounts Paul visiting Cephas, another name for Peter.",
        listOf("John 1:42", "Acts 2:14", "Galatians 1:18"),
        relationships = listOf(PersonLink("Paul", "Documented encounter", "Galatians 1:18"))),
    Profile("David", "Samuel presents David as Jesse’s son. He first reigned over Judah in Hebron and later over all Israel. Kings describes Solomon succeeding him.",
        listOf("1 Samuel 16:13", "2 Samuel 5:4", "1 Kings 2:12"), listOf("Jerusalem"),
        listOf(PersonLink("Jesse", "Father", "1 Samuel 16:13"), PersonLink("Solomon", "Son", "2 Samuel 12:24"),
            PersonLink("Bathsheba", "Wife", "2 Samuel 12:24"), PersonLink("Ruth", "Great-grandmother in Ruth’s genealogy", "Ruth 4:17"))),
    Profile("Jesse", "Ruth’s genealogy identifies Jesse as a son of Obed and the father of David.",
        listOf("Ruth 4:17", "Ruth 4:22"), relationships = listOf(PersonLink("David", "Son", "Ruth 4:22"))),
    Profile("Solomon", "Samuel names Solomon as the son of David and Bathsheba. Kings recounts his reign and the building of the Temple.",
        listOf("2 Samuel 12:24", "1 Kings 2:12", "1 Kings 6:1"), listOf("Jerusalem"),
        listOf(PersonLink("David", "Father", "2 Samuel 12:24"), PersonLink("Bathsheba", "Mother", "2 Samuel 12:24"))),
    Profile("Bathsheba", "Samuel identifies Bathsheba as Solomon’s mother. Kings recounts her role in Solomon’s succession.",
        listOf("2 Samuel 12:24", "1 Kings 1:15"), listOf("Jerusalem"),
        listOf(PersonLink("David", "Husband", "2 Samuel 12:24"), PersonLink("Solomon", "Son", "2 Samuel 12:24"))),
    Profile("Ruth", "Ruth tells of a Moabite woman who accompanied Naomi to Bethlehem. Its closing genealogy connects Ruth’s son Obed to Jesse and David.",
        listOf("Ruth 1:16", "Ruth 4:17"), relationships = listOf(PersonLink("David", "Great-grandson in Ruth’s genealogy", "Ruth 4:17"))),
    Profile("Adam", "Genesis names Adam in the account of the first humans and in the genealogy leading to Seth.",
        listOf("Genesis 2:7", "Genesis 3:20", "Genesis 5:3"),
        relationships = listOf(PersonLink("Eve", "Wife", "Genesis 3:20"))),
    Profile("Eve", "Genesis calls Eve the mother of all the living and names her as the mother of Cain, Abel and Seth.",
        listOf("Genesis 3:20", "Genesis 4:1", "Genesis 4:25"),
        relationships = listOf(PersonLink("Adam", "Husband", "Genesis 3:20"))),
    Profile("Noah", "Genesis describes Noah building the ark and receiving a covenant after the flood.",
        listOf("Genesis 6:13", "Genesis 8:20", "Genesis 9:9")),
    Profile("Abraham", "God calls Abram to leave his homeland and later gives him the name Abraham in the covenant account.",
        listOf("Genesis 12:1", "Genesis 15:6", "Genesis 17:5"),
        relationships = listOf(PersonLink("Sarah", "Wife", "Genesis 17:15"), PersonLink("Isaac", "Son", "Genesis 21:3"))),
    Profile("Sarah", "Genesis recounts the promise of a son to Sarah and the birth of Isaac.",
        listOf("Genesis 17:15", "Genesis 18:12", "Genesis 21:2"),
        relationships = listOf(PersonLink("Abraham", "Husband", "Genesis 17:15"), PersonLink("Isaac", "Son", "Genesis 21:3"))),
    Profile("Isaac", "Isaac is the son of Abraham and Sarah. Genesis names his sons Jacob and Esau.",
        listOf("Genesis 21:3", "Genesis 24:67", "Genesis 25:26"),
        relationships = listOf(PersonLink("Rebekah", "Wife", "Genesis 24:67"), PersonLink("Jacob", "Son", "Genesis 25:26"))),
    Profile("Rebekah", "Rebekah becomes Isaac’s wife and the mother of Esau and Jacob.",
        listOf("Genesis 24:67", "Genesis 25:23", "Genesis 27:6"),
        relationships = listOf(PersonLink("Isaac", "Husband", "Genesis 24:67"), PersonLink("Jacob", "Son", "Genesis 25:26"))),
    Profile("Jacob", "Genesis recounts Jacob receiving the name Israel and introduces the family from which the tribes take their names.",
        listOf("Genesis 25:26", "Genesis 32:28", "Genesis 35:22"),
        relationships = listOf(PersonLink("Joseph of Egypt", "Son", "Genesis 30:24"))),
    Profile("Joseph of Egypt", "Jacob’s son Joseph is taken to Egypt. Genesis recounts his rise to authority and his reunion with his family.",
        listOf("Genesis 37:28", "Genesis 41:41", "Genesis 45:4"),
        relationships = listOf(PersonLink("Jacob", "Father", "Genesis 30:24"))),
    Profile("Moses", "Exodus presents Moses as God’s messenger to Pharaoh and as Israel’s leader at Sinai.",
        listOf("Exodus 3:10", "Exodus 14:21", "Exodus 19:3"),
        relationships = listOf(PersonLink("Aaron", "Brother", "Exodus 4:14"), PersonLink("Joshua", "Successor", "Deuteronomy 31:23"))),
    Profile("Aaron", "Exodus identifies Aaron as Moses’ brother and names him and his sons for priestly service.",
        listOf("Exodus 4:14", "Exodus 28:1"), relationships = listOf(PersonLink("Moses", "Brother", "Exodus 4:14"))),
    Profile("Miriam", "Exodus calls Miriam a prophetess and describes her leading the women in song after crossing the sea.",
        listOf("Exodus 15:20", "Numbers 12:1"), relationships = listOf(PersonLink("Aaron", "Brother", "Exodus 15:20"))),
    Profile("Joshua", "Joshua succeeds Moses and leads Israel across the Jordan.",
        listOf("Deuteronomy 31:23", "Joshua 1:1", "Joshua 3:17"), relationships = listOf(PersonLink("Moses", "Predecessor", "Joshua 1:1"))),
    Profile("Hannah", "Hannah prays for a child and brings Samuel to serve at the sanctuary.",
        listOf("1 Samuel 1:11", "1 Samuel 1:20", "1 Samuel 2:1"), relationships = listOf(PersonLink("Samuel", "Son", "1 Samuel 1:20"))),
    Profile("Samuel", "Samuel hears God’s call as a child and later anoints Saul and David.",
        listOf("1 Samuel 3:10", "1 Samuel 10:1", "1 Samuel 16:13"),
        relationships = listOf(PersonLink("Hannah", "Mother", "1 Samuel 1:20"), PersonLink("David", "Anointed by Samuel", "1 Samuel 16:13"))),
    Profile("Saul, King of Israel", "First Samuel describes Saul’s anointing and Israel’s recognition of him as king.",
        listOf("1 Samuel 10:1", "1 Samuel 11:15", "1 Samuel 31:6"),
        relationships = listOf(PersonLink("Samuel", "Anointed Saul", "1 Samuel 10:1"), PersonLink("Jonathan", "Son", "1 Samuel 14:1"))),
    Profile("Jonathan", "Jonathan is Saul’s son. First Samuel describes his covenant and friendship with David.",
        listOf("1 Samuel 14:1", "1 Samuel 18:3", "1 Samuel 20:42"),
        relationships = listOf(PersonLink("David", "Friend", "1 Samuel 18:3"), PersonLink("Saul, King of Israel", "Father", "1 Samuel 14:1"))),
    Profile("Elijah", "Kings recounts Elijah’s challenge at Mount Carmel and his call of Elisha.",
        listOf("1 Kings 18:21", "1 Kings 19:19", "2 Kings 2:11"),
        relationships = listOf(PersonLink("Elisha", "Successor", "2 Kings 2:15"))),
    Profile("Elisha", "Elisha follows Elijah and ministers in Israel. One account concerns the healing of Naaman.",
        listOf("1 Kings 19:19", "2 Kings 2:15", "2 Kings 5:14"),
        relationships = listOf(PersonLink("Elijah", "Predecessor", "2 Kings 2:15"))),
    Profile("Isaiah", "Isaiah’s opening names four kings of Judah. The book recounts his call and his message to Hezekiah.",
        listOf("Isaiah 1:1", "Isaiah 6:8", "Isaiah 37:6"),
        relationships = listOf(PersonLink("Hezekiah", "Received Isaiah’s message", "Isaiah 37:6"))),
    Profile("Hezekiah", "Kings describes Hezekiah ruling Judah during the Assyrian campaign and seeking Isaiah’s counsel.",
        listOf("2 Kings 18:1", "2 Kings 19:2", "Isaiah 37:14"), places = listOf("Jerusalem")),
    Profile("Jeremiah", "Jeremiah prophesies in Judah before and during Jerusalem’s fall. Baruch records words that Jeremiah dictates.",
        listOf("Jeremiah 1:2", "Jeremiah 36:4", "Jeremiah 39:2"), places = listOf("Jerusalem")),
    Profile("Ezekiel", "Ezekiel opens among exiles by the River Kebar and describes visions of judgment and restoration.",
        listOf("Ezekiel 1:1", "Ezekiel 11:17", "Ezekiel 37:1")),
    Profile("Daniel", "Daniel’s narrative places him at foreign royal courts and includes visions concerning kingdoms and their rule.",
        listOf("Daniel 1:6", "Daniel 2:48", "Daniel 7:13")),
    Profile("Esther", "Esther becomes queen and risks approaching the king to plead for her people.",
        listOf("Esther 2:7", "Esther 4:16", "Esther 7:3")),
    Profile("Ezra", "Ezra is introduced as a priest and scribe. Nehemiah depicts him reading the Law to the assembly.",
        listOf("Ezra 7:6", "Ezra 7:10", "Nehemiah 8:2"), places = listOf("Jerusalem")),
    Profile("Nehemiah", "Nehemiah secures permission to go to Jerusalem and oversees the rebuilding of its walls.",
        listOf("Nehemiah 2:5", "Nehemiah 5:14", "Nehemiah 6:15"), places = listOf("Jerusalem")),
    Profile("Jesus Christ", "The Gospels recount Jesus’ teaching, ministry, crucifixion and resurrection. Acts begins with his appearances to the disciples.",
        listOf("Matthew 4:23", "Luke 23:33", "Luke 24:6", "Acts 1:3"), places = listOf("Jerusalem"),
        relationships = listOf(PersonLink("Mary, Mother of Jesus", "Mother", "Luke 2:7"), PersonLink("John the Baptist", "Baptized Jesus", "Matthew 3:13"))),
    Profile("Mary, Mother of Jesus", "Luke recounts Gabriel’s announcement to Mary and the birth of Jesus. John places her at the cross.",
        listOf("Luke 1:26", "Luke 2:7", "John 19:25"), relationships = listOf(PersonLink("Jesus Christ", "Son", "Luke 2:7"))),
    Profile("John the Baptist", "John preaches repentance and baptizes in the Jordan region. The Gospels describe him baptizing Jesus.",
        listOf("Luke 3:3", "Matthew 3:13", "John 1:29"), relationships = listOf(PersonLink("Jesus Christ", "Baptized by John", "Matthew 3:13"))),
    Profile("Mary Magdalene", "Luke names Mary Magdalene among Jesus’ followers. John recounts her encounter with the risen Jesus.",
        listOf("Luke 8:2", "John 20:1", "John 20:18"), relationships = listOf(PersonLink("Jesus Christ", "Follower and resurrection witness", "John 20:18"))),
    Profile("Stephen", "Acts names Stephen among the Seven and recounts his speech and death.",
        listOf("Acts 6:5", "Acts 7:59", "Acts 8:1")),
    Profile("Lydia", "Acts introduces Lydia as a seller of purple cloth who listens to Paul and welcomes his group at Philippi.",
        listOf("Acts 16:14", "Acts 16:15", "Acts 16:40"), places = listOf("Philippi"),
        relationships = listOf(PersonLink("Paul", "Hosted Paul’s group", "Acts 16:15")))
)

private data class LineageGroup(val title: String, val subtitle: String, val steps: List<Pair<String, String>>)

private val lineageGroups = listOf(
    LineageGroup(
        "The Patriarchs",
        "Genesis 12–50 · Covenant family line",
        listOf(
            "Abraham" to "Covenant patriarch · Wife: Sarah",
            "Isaac" to "Son of Abraham & Sarah · Wife: Rebekah",
            "Jacob" to "Renamed Israel · Father of the twelve tribes",
            "Joseph of Egypt" to "Son of Jacob · Preserves his family in Egypt"
        )
    ),
    LineageGroup(
        "House of David",
        "Ruth 4 & 1–2 Samuel · Royal lineage",
        listOf(
            "Ruth" to "Moabite ancestor of David (Ruth 4:17)",
            "Jesse" to "Grandson of Ruth · Father of David",
            "David" to "King of Israel · Wife: Bathsheba",
            "Solomon" to "Son of David & Bathsheba · Built First Temple"
        )
    ),
    LineageGroup(
        "Moses, Leaders & Prophets",
        "Exodus–2 Kings · Covenant leaders & prophetic succession",
        listOf(
            "Moses" to "Led Israel from Egypt & received the Law at Sinai",
            "Aaron" to "Brother of Moses · First High Priest",
            "Joshua" to "Successor of Moses · Led Israel across the Jordan",
            "Samuel" to "Prophet & Judge · Anointed Saul and David",
            "Elijah" to "Prophet on Mount Carmel (1 Kings 18)",
            "Elisha" to "Successor of Elijah (2 Kings 2:15)"
        )
    ),
    LineageGroup(
        "Paul’s Ministry Network",
        "Acts 13–28 & Epistles · Documented coworkers",
        listOf(
            "Paul" to "Apostle to the Gentiles",
            "Barnabas" to "Commissioned with Paul in Antioch (Acts 13:2)",
            "Silas" to "Travel companion in Macedonia (Acts 15:40)",
            "Timothy" to "Coworker named in letters (Acts 16:3)",
            "Lydia" to "Hosted the mission team in Philippi (Acts 16:15)",
            "Peter" to "Documented encounter in Jerusalem (Galatians 1:18)"
        )
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PeopleExplorer(name: String, bible: Scripture, navigate: (String) -> Unit, open: (Address) -> Unit) {
    val profile = profiles.firstOrNull { it.name == name }
    var query by rememberSaveable { mutableStateOf("") }
    var testament by rememberSaveable { mutableStateOf("All People") }
    var peopleMode by rememberSaveable { mutableStateOf("Directory") }
    val uri = LocalUriHandler.current
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (profile == null) {
            item {
                CenteredHeading("People of Scripture")
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(peopleMode == "Directory", { peopleMode = "Directory" }, label = { Text("All 43 People") }, modifier = Modifier.weight(1f))
                    FilterChip(peopleMode == "Trees", { peopleMode = "Trees" }, label = { Text("Family Trees") }, modifier = Modifier.weight(1f))
                }
                if (peopleMode == "Directory") {
                    OutlinedTextField(
                        query, { query = it },
                        label = { Text("Find a Person") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = { if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") } }
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All People", "Old Testament", "New Testament").forEach { label ->
                            FilterChip(testament == label, { testament = label }, label = { Text(label) })
                        }
                    }
                }
            }
            if (peopleMode == "Trees") {
                items(lineageGroups, key = { it.title }) { group ->
                    Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(group.title, style = MaterialTheme.typography.titleLarge, fontFamily = androidx.compose.ui.text.font.FontFamily.Serif)
                            Text(group.subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            group.steps.forEachIndexed { idx, (personName, role) ->
                                if (idx > 0) Text("   ↓", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                                OutlinedButton(
                                    onClick = { navigate("People/$personName") },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(personName, style = MaterialTheme.typography.titleSmall)
                                        Text(role, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val matching = profiles.filter { person ->
                    val book = bible.parser.parse(person.passages.first())?.book ?: 1
                    (person.name.contains(query.trim(), true) || person.detail.contains(query.trim(), true)) &&
                        when (testament) {
                            "Old Testament" -> book < 40
                            "New Testament" -> book >= 40
                            else -> true
                        }
                }.sortedBy { it.name }
                if (matching.isEmpty()) item { Text("No people match your search.") }
                items(matching, key = { it.name }) { person ->
                    Entry(person.name, person.passages.first()) { navigate("People/" + person.name) }
                }
            }
        } else {
            item {
                TextButton(onClick = { navigate("People") }) { Text("‹ All People") }
                CenteredHeading(profile.name)
                Text(profile.detail)
                for (passage in profile.passages) bible.resolve(passage)?.let { address ->
                    TextButton(onClick = { open(address) }) { Text(passage) }
                }
                for (place in profile.places) TextButton(onClick = { navigate("Biblical Atlas/" + place) }) {
                    Text(place + " on the map")
                }
                val personEvents = historyEvents.filter { it.person.equals(profile.name, true) }
                val primaryBookId = bible.parser.parse(profile.passages.first())?.book
                if (personEvents.isNotEmpty()) {
                    TextButton(onClick = { navigate("Timeline/" + profile.name) }) { Text(profile.name + " on the Timeline") }
                } else if (primaryBookId != null) {
                    TextButton(onClick = { navigate("Timeline/book:" + primaryBookId) }) { Text("See Era on the Timeline") }
                } else {
                    TextButton(onClick = { navigate("Timeline") }) { Text("Open Biblical Timeline") }
                }
                if (profile.name == "Paul") {
                    TextButton(onClick = { navigate("Biblical Atlas/journey") }) { Text("Explore Paul’s Journey") }
                    TextButton(onClick = { uri.openUri("https://bible.usccb.org/bible/acts/0") }) { Text("Historical Reading · Acts") }
                } else if (profile.name == "David") {
                    TextButton(onClick = { navigate("Archaeology/Tel Dan Stele") }) { Text("Tel Dan Stele") }
                } else if (profile.name == "Hezekiah") {
                    TextButton(onClick = { navigate("Archaeology/Sennacherib Prism") }) { Text("Sennacherib Prism") }
                } else if (profile.name == "Ezra") {
                    TextButton(onClick = { navigate("Archaeology/Cyrus Cylinder") }) { Text("Cyrus Cylinder") }
                }
                if (profile.relationships.isNotEmpty()) {
                    Heading(if (profile.name in listOf("Paul", "Barnabas", "Silas", "Timothy", "Peter", "Lydia"))
                        "Documented encounters and relationships" else "Family relationships")
                }
            }
            items(profile.relationships) { related ->
                Entry(related.person, related.relationship + " · " + related.passage) { navigate("People/" + related.person) }
                bible.resolve(related.passage)?.let { address ->
                    TextButton(onClick = { open(address) }) { Text("Read " + related.passage) }
                }
            }
        }
    }
}

