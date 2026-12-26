package com.scriptureatlas.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// 1. "The Big Story" 10-stage overview of the Bible
internal data class BigStoryStage(
    val number: Int,
    val title: String,
    val span: String,
    val summary: String,
    val keyPassage: String,
    val era: BiblicalEra,
    val place: String? = null
)

internal val bigStoryStages = listOf(
    BigStoryStage(1, "Creation & Calling", "Genesis 1–11",
        "God creates a good world and bears his image in humanity; sin fractures creation, yet God promises restoration.",
        "Genesis 1:1", BiblicalEra.BEGINNINGS, "Canaan"),
    BigStoryStage(2, "Covenant with Abraham", "Genesis 12–50",
        "God calls Abraham and Sarah, promising a family through whom all nations on earth will be blessed.",
        "Genesis 12:1", BiblicalEra.BEGINNINGS, "Canaan"),
    BigStoryStage(3, "Exodus & Sinai", "Exodus–Deuteronomy",
        "God rescues Israel from slavery in Egypt, forms a covenant people at Mount Sinai, and dwells in their midst.",
        "Exodus 19:5", BiblicalEra.EXODUS_CONQUEST, "Mount Sinai"),
    BigStoryStage(4, "Land & Judges", "Joshua–Ruth",
        "Israel enters Canaan and struggles through cycles of faithfulness and crisis before the rise of monarchy.",
        "Joshua 1:9", BiblicalEra.JUDGES_MONARCHY, "Shiloh"),
    BigStoryStage(5, "United Kingdom & Worship", "1–2 Samuel, Psalms, Proverbs",
        "David unites Israel in Jerusalem and receives a lasting royal promise; Solomon builds the First Temple.",
        "2 Samuel 7:12", BiblicalEra.JUDGES_MONARCHY, "Jerusalem"),
    BigStoryStage(6, "Divided Kingdom & Prophets", "1–2 Kings, Isaiah, Amos, Hosea, Micah",
        "Israel splits north and south; prophets confront injustice and idolatry while pointing to a coming king.",
        "Isaiah 9:6", BiblicalEra.DIVIDED_PROPHETS, "Samaria 1"),
    BigStoryStage(7, "Exile in Babylon", "Jeremiah, Lamentations, Ezekiel, Daniel",
        "Jerusalem falls in 586 BCE; prophets sustain hope in Babylon and promise a new heart and new covenant.",
        "Jeremiah 31:31", BiblicalEra.EXILE_RETURN, "Babylon 1"),
    BigStoryStage(8, "Return & Rebuilding", "Ezra, Nehemiah, Esther, Haggai, Zechariah, Malachi",
        "Under Persian rule, exiles return to rebuild the Temple and Jerusalem’s walls while awaiting God’s messenger.",
        "Ezra 1:1", BiblicalEra.EXILE_RETURN, "Jerusalem"),
    BigStoryStage(9, "Jesus & the Kingdom of God", "Matthew, Mark, Luke, John",
        "Jesus proclaims God’s kingdom, heals the broken, dies on the cross, and rises from the dead.",
        "Mark 1:15", BiblicalEra.GOSPELS, "Jerusalem"),
    BigStoryStage(10, "Early Church & New Creation", "Acts, Epistles, Revelation",
        "The Spirit empowers the church from Jerusalem to Rome; Revelation closes with God making all things new.",
        "Revelation 21:5", BiblicalEra.EARLY_CHURCH, "Rome")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BigStoryExplorer(bible: Scripture, open: (Address) -> Unit, navigate: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            CenteredHeading("The Big Story")
            Text(
                "Ten movements tracing how all 66 books fit into one unified narrative from Genesis to Revelation.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        items(bigStoryStages, key = { it.number }) { stage ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Act ${stage.number} · ${stage.span}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(stage.title, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleLarge)
                    Text(stage.summary, style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        bible.resolve(stage.keyPassage)?.let { addr ->
                            OutlinedButton(onClick = { open(addr) }) { Text("Read ${stage.keyPassage}") }
                        }
                        val firstBookInEra = bookChronologies.firstOrNull { it.era == stage.era }?.bookId
                        if (firstBookInEra != null) {
                            TextButton(onClick = { navigate("Timeline/book:$firstBookInEra") }) { Text("See on Timeline") }
                        }
                        stage.place?.let { place ->
                            TextButton(onClick = { navigate("Biblical Atlas/$place") }) { Text("Map: $place") }
                        }
                    }
                }
            }
        }
    }
}

// 2. Prophecy & New Testament Echoes
internal data class ProphecyEcho(
    val title: String,
    val otRef: String,
    val ntRef: String,
    val otSetting: String,
    val connectionNote: String
)

internal val prophecyEchoes = listOf(
    ProphecyEcho("Offspring Who Crushes the Serpent", "Genesis 3:15", "Romans 16:20",
        "Eden narrative at the opening of Genesis.",
        "Early Christian readers trace Genesis’s promise of victory over the serpent to Christ and the church."),
    ProphecyEcho("Blessing to All Nations", "Genesis 12:3", "Galatians 3:8",
        "God’s covenant promise to Abram.",
        "Paul explicitly cites Genesis 12:3 as an advance announcement of Gentile inclusion by faith."),
    ProphecyEcho("A Prophet Like Moses", "Deuteronomy 18:15", "Acts 3:22",
        "Moses’ final covenant speeches on the plains of Moab.",
        "Peter quotes Deuteronomy 18 in his Temple address to identify Jesus as the promised prophet."),
    ProphecyEcho("An Enduring House for David", "2 Samuel 7:12", "Luke 1:32",
        "Nathan’s oracle to King David in Jerusalem.",
        "Gabriel’s announcement to Mary echoes David’s throne and an unending kingdom."),
    ProphecyEcho("Pierced Hands and Divided Garments", "Psalm 22:18", "John 19:24",
        "Davidic psalm of lament turning to worldwide praise.",
        "The Gospel Passion accounts quote Psalm 22 both in Jesus’ cry on the cross and the soldiers’ lots."),
    ProphecyEcho("The Cornerstone Rejected", "Psalm 118:22", "Matthew 21:42",
        "Festival Hallel psalm sung at Passover.",
        "Jesus and Peter apply the rejected cornerstone directly to his rejection and vindication."),
    ProphecyEcho("Child Born & Prince of Peace", "Isaiah 9:6", "Luke 2:11",
        "8th-century BCE crisis in Judah under Assyrian pressure.",
        "Isaiah’s royal hope for Galilee and David’s throne frames Matthew and Luke’s birth and Galilee narratives."),
    ProphecyEcho("The Suffering Servant", "Isaiah 53:5", "1 Peter 2:24",
        "Exilic servant song describing vicarious suffering and healing.",
        "Acts 8 and 1 Peter 2 read Isaiah 53 directly in light of Jesus’ crucifixion."),
    ProphecyEcho("Good News to the Poor", "Isaiah 61:1", "Luke 4:18",
        "Announcement of release and Jubilee renewal.",
        "Jesus reads Isaiah 61 aloud in the Nazareth synagogue and declares it fulfilled in their hearing."),
    ProphecyEcho("The New Covenant", "Jeremiah 31:31", "Hebrews 8:8",
        "Delivered as Jerusalem faced Babylonian siege (~587 BCE).",
        "Jesus at the Last Supper and the author of Hebrews quote Jeremiah’s promise of a covenant written on the heart."),
    ProphecyEcho("One Like a Son of Man", "Daniel 7:13", "Mark 14:62",
        "Daniel’s vision of four kingdoms and lasting dominion.",
        "Jesus adopts Daniel’s Son of Man imagery during his ministry, trial, and in Revelation 1."),
    ProphecyEcho("Outpouring of the Spirit", "Joel 2:28", "Acts 2:17",
        "Prophetic call to return and promise of Spirit renewal.",
        "Peter quotes Joel 2 at Pentecost to interpret the Spirit poured out on all people."),
    ProphecyEcho("Ruler from Bethlehem", "Micah 5:2", "Matthew 2:6",
        "8th-century BCE contemporary of Isaiah.",
        "Chief priests and scribes in Matthew 2 cite Micah 5 to point the Magi to Bethlehem."),
    ProphecyEcho("Humble King on a Donkey", "Zechariah 9:9", "Matthew 21:5",
        "Post-exilic promise of peace to restored Jerusalem.",
        "The Gospels cite Zechariah 9 directly during Jesus’ triumphal entry into Jerusalem.")
)

@Composable
internal fun ProphecyExplorer(bible: Scripture, open: (Address) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim()
    val filtered = remember(q) {
        prophecyEchoes.filter {
            q.isEmpty() || it.title.contains(q, true) || it.otRef.contains(q, true) ||
                it.ntRef.contains(q, true) || it.connectionNote.contains(q, true)
        }
    }
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            CenteredHeading("Prophecy & NT Echoes")
            Text(
                "Compare Old Testament passages in their original setting with how New Testament writers quote and echo them.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Filter prophecies or books") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.title }) { item ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(item.title, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("OT Setting: ${item.otSetting}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(item.connectionNote, style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        bible.resolve(item.otRef)?.let { addr ->
                            OutlinedButton(onClick = { open(addr) }, modifier = Modifier.weight(1f)) { Text("OT · ${item.otRef}") }
                        }
                        bible.resolve(item.ntRef)?.let { addr ->
                            Button(onClick = { open(addr) }, modifier = Modifier.weight(1f)) { Text("NT · ${item.ntRef}") }
                        }
                    }
                }
            }
        }
    }
}

// 3. Offline Biblical Terms & Historical Glossary
internal data class GlossaryTerm(
    val term: String,
    val category: String,
    val definition: String,
    val passages: List<String>
)

internal val biblicalGlossary = listOf(
    GlossaryTerm("Apocalyptic", "Literature", "Symbolic revelatory writing (such as Daniel 7–12 and Revelation) that pulls back the curtain on spiritual reality during times of crisis.", listOf("Daniel 7:13", "Revelation 1:1")),
    GlossaryTerm("Apostle", "Early Church", "From Greek apostolos ('sent one'); refers especially to the Twelve and Paul commissioned as witnesses of the risen Jesus.", listOf("Luke 6:13", "1 Corinthians 9:1")),
    GlossaryTerm("Ark of the Covenant", "Worship", "Gold-covered wooden chest housed in the Tabernacle and First Temple holding the tablets of the Law, symbolizing God’s throne.", listOf("Exodus 25:10", "1 Kings 8:6")),
    GlossaryTerm("Atonement", "Theology", "Reconciliation between God and humanity, pictured in Israel’s Day of Atonement sacrifices and applied to Christ’s death in the New Testament.", listOf("Leviticus 16:30", "Romans 5:11")),
    GlossaryTerm("Babylonian Exile", "History", "Deportation of Judeans to Babylon following 597 and 586 BCE until Cyrus of Persia permitted their return in 539 BCE.", listOf("2 Kings 25:11", "Ezra 1:1")),
    GlossaryTerm("Canon", "Scripture", "The recognized collection of books accepted as authoritative Scripture; 'canon' comes from a Greek word meaning measuring rod.", listOf("2 Timothy 3:16")),
    GlossaryTerm("Covenant", "Theology", "A solemn binding relationship initiated by God with promises and obligations (as with Noah, Abraham, Israel at Sinai, David, and the New Covenant).", listOf("Genesis 17:7", "Jeremiah 31:31")),
    GlossaryTerm("Day of the Lord", "Prophets", "A decisive moment when God intervenes in history to judge evil, vindicate the faithful, and establish justice.", listOf("Amos 5:18", "Joel 2:31")),
    GlossaryTerm("Decapolis", "Geography", "A league of ten Greco-Roman cities mostly east of the Jordan River and Sea of Galilee visited during Jesus’ ministry.", listOf("Mark 5:20", "Matthew 4:25")),
    GlossaryTerm("Diaspora", "History", "Jewish communities living outside the land of Judea—such as in Babylon, Alexandria, Asia Minor, and Rome—after the exile.", listOf("James 1:1", "1 Peter 1:1")),
    GlossaryTerm("Epistle", "Literature", "A formal letter written to churches or individuals; 21 of the 27 New Testament books are letters.", listOf("Colossians 4:16")),
    GlossaryTerm("Gentiles", "People", "Non-Jewish nations and peoples; a major theme of Acts and Paul’s letters is how Gentiles are welcomed into God’s covenant family.", listOf("Isaiah 49:6", "Ephesians 2:11")),
    GlossaryTerm("Gospel", "Theology", "From Greek euangelion ('good news'); the royal announcement of Jesus’ victory, death, and resurrection, and the four books recounting his life.", listOf("Mark 1:1", "1 Corinthians 15:1")),
    GlossaryTerm("Grace", "Theology", "God’s generous, unearned favor and empowering kindness toward people.", listOf("Ephesians 2:8", "2 Corinthians 12:9")),
    GlossaryTerm("Jubilee", "Law", "Every fiftieth year in Israel’s law when debts were released, land returned to ancestral families, and slaves freed.", listOf("Leviticus 25:10", "Luke 4:19")),
    GlossaryTerm("Kingdom of God", "Theology", "God’s active reign and renewing rule over heaven and earth—the central theme of Jesus’ preaching.", listOf("Mark 1:15", "Matthew 6:10")),
    GlossaryTerm("Levite", "People", "Member of the tribe of Levi set apart to assist priests, care for the sanctuary, teach the Law, and lead Temple music.", listOf("Numbers 3:6", "Nehemiah 8:7")),
    GlossaryTerm("Messiah / Christ", "Theology", "Hebrew mashiach / Greek christos, meaning 'anointed one'—originally kings and priests, and later the promised Davidic deliverer.", listOf("Psalm 2:2", "John 1:41")),
    GlossaryTerm("Parable", "Literature", "A brief story or comparison from everyday life used by Jesus to reveal the nature of God’s kingdom and invite response.", listOf("Matthew 13:3", "Luke 15:3")),
    GlossaryTerm("Passover", "Worship", "Annual spring festival commemorating God’s deliverance of Israel from Egypt; Jesus’ Last Supper and crucifixion occurred at Passover.", listOf("Exodus 12:14", "Luke 22:15")),
    GlossaryTerm("Pentateuch / Torah", "Scripture", "The first five books of the Bible (Genesis through Deuteronomy), meaning 'instruction' or 'law.'", listOf("Joshua 1:8", "Luke 24:44")),
    GlossaryTerm("Pentecost", "Worship", "Festival of Weeks celebrated fifty days after Passover; in Acts 2, the Holy Spirit is poured out on the disciples in Jerusalem.", listOf("Leviticus 23:15", "Acts 2:1")),
    GlossaryTerm("Pharisees", "People", "A first-century Jewish renewal movement devoted to careful observance of both written Torah and oral traditions, believing in resurrection.", listOf("Acts 23:6", "Philippians 3:5")),
    GlossaryTerm("Prophet", "People", "A spokesperson called by God to speak truth into a specific historical moment—calling for covenant faithfulness and announcing future hope.", listOf("Amos 3:7", "Hebrews 1:1")),
    GlossaryTerm("Redemption", "Theology", "Buying back or setting free from slavery or debt; applied to the Exodus and to Christ’s saving work.", listOf("Exodus 6:6", "Ephesians 1:7")),
    GlossaryTerm("Sabbath", "Worship", "The seventh day of rest rooted in creation and the Exodus, honoring God as Creator and Liberator.", listOf("Genesis 2:3", "Mark 2:27")),
    GlossaryTerm("Sadducees", "People", "An aristocratic priestly group centered around the Jerusalem Temple who accepted the Pentateuch and rejected belief in bodily resurrection.", listOf("Matthew 22:23", "Acts 5:17")),
    GlossaryTerm("Samaritans", "People", "Inhabitants of Samaria who worshiped the God of Israel on Mount Gerizim and had long-standing religious tensions with Judea.", listOf("John 4:9", "Luke 10:33")),
    GlossaryTerm("Sanhedrin", "History", "The supreme Jewish council in Jerusalem led by the high priest that handled religious and civil cases under Roman rule.", listOf("Matthew 26:59", "Acts 5:27")),
    GlossaryTerm("Second Temple", "History", "The rebuilt Jerusalem Temple completed around 516 BCE (Ezra 6), expanded lavishly by Herod the Great, and destroyed by Rome in 70 CE.", listOf("Ezra 6:15", "Luke 21:5")),
    GlossaryTerm("Septuagint (LXX)", "Scripture", "The ancient Greek translation of the Hebrew Bible produced in Alexandria starting in the 3rd–2nd centuries BCE, frequently quoted by New Testament authors.", listOf("Acts 8:32")),
    GlossaryTerm("Synagogue", "Worship", "Local gathering place for Scripture reading, prayer, and community teaching that flourished across Judea and the Diaspora.", listOf("Luke 4:16", "Acts 17:1")),
    GlossaryTerm("Synoptic Gospels", "Scripture", "Matthew, Mark, and Luke—called 'seeing together' because they share many overlapping events, teachings, and wording.", listOf("Luke 1:1")),
    GlossaryTerm("Tabernacle", "Worship", "The portable tent sanctuary built at Mount Sinai where God’s presence traveled with Israel before Solomon’s Temple.", listOf("Exodus 40:34", "John 1:14")),
    GlossaryTerm("Wisdom Literature", "Literature", "Job, Proverbs, and Ecclesiastes (alongside wisdom psalms and James), exploring how to live skillfully in reverence before God.", listOf("Proverbs 1:7", "James 1:5"))
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GlossaryExplorer(bible: Scripture, open: (Address) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim()
    val filtered = remember(q) {
        biblicalGlossary.filter {
            q.isEmpty() || it.term.contains(q, true) || it.definition.contains(q, true) || it.category.contains(q, true)
        }
    }
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            CenteredHeading("Biblical Glossary")
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search terms (e.g. Covenant, Sanhedrin, LXX)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = { if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") } }
            )
        }
        if (filtered.isEmpty()) item { Text("No glossary entries match your search.") }
        items(filtered, key = { it.term }) { entry ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(entry.term, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(entry.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(entry.definition, style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        entry.passages.forEach { ref ->
                            bible.resolve(ref)?.let { addr ->
                                TextButton(onClick = { open(addr) }) { Text(ref) }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 4. Book Introductions & Outlines (uses BookChronology + concise chapter outline per book)
internal val bookOutlines: Map<Int, List<String>> = mapOf(
    1 to listOf("1–11: Creation, Fall, Flood & Babel", "12–25: Abraham & Sarah", "26–36: Isaac & Jacob", "37–50: Joseph in Egypt"),
    2 to listOf("1–15: Deliverance from Egypt", "16–18: Journey to Sinai", "19–24: Sinai Covenant & Ten Words", "25–40: Tabernacle & God’s Presence"),
    3 to listOf("1–7: Offerings & Sacrifices", "8–10: Priesthood Ordained", "11–16: Purity & Day of Atonement", "17–27: Holiness in Everyday Life"),
    4 to listOf("1–10: Census & Departure from Sinai", "11–21: Wilderness Wanderings", "22–36: Plains of Moab & Next Generation"),
    5 to listOf("1–4: Remembering the Journey", "5–26: Covenant Love & Laws", "27–34: Blessings, Warnings & Moses’ Farewell"),
    6 to listOf("1–5: Crossing the Jordan", "6–12: Battles in Canaan", "13–21: Tribal Territories", "22–24: Covenant Renewal at Shechem"),
    7 to listOf("1–2: Cycle of the Judges", "3–16: Deborah, Gideon, Jephthah & Samson", "17–21: Tribal Breakdown"),
    8 to listOf("1: Naomi & Ruth Return to Bethlehem", "2–3: Boaz Shows Kindness", "4: Redemption & Genealogy to David"),
    9 to listOf("1–7: Birth & Ministry of Samuel", "8–15: Rise & Fall of King Saul", "16–31: David Anointed & Pursued"),
    10 to listOf("1–10: David Reigns in Jerusalem", "11–20: Sin, Family Crisis & Rebellion", "21–24: Closing Songs & Reflections"),
    11 to listOf("1–11: Solomon’s Reign & Temple", "12–16: Kingdom Divides (Israel & Judah)", "17–22: Elijah Confronts Ahab"),
    12 to listOf("1–8: Elisha’s Ministry", "9–17: Fall of Northern Israel (722 BCE)", "18–25: Hezekiah, Josiah & Fall of Jerusalem (586 BCE)"),
    13 to listOf("1–9: Genealogies from Adam to Exile", "10–21: David’s Reign", "22–29: Preparations for the Temple"),
    14 to listOf("1–9: Solomon Builds the Temple", "10–35: Kings of Judah & Reforms", "36: Exile & Cyrus’s Decree"),
    15 to listOf("1–6: First Return & Rebuilding the Temple", "7–10: Ezra Teaches the Law"),
    16 to listOf("1–7: Rebuilding Jerusalem’s Walls", "8–10: Public Reading & Covenant Renewal", "11–13: Community Reforms"),
    17 to listOf("1–2: Esther Becomes Queen in Susa", "3–5: Haman’s Plot & Esther’s Courage", "6–10: Deliverance & Purim"),
    18 to listOf("1–2: Job’s Trials", "3–31: Dialogue with Three Friends", "32–37: Elihu Speaks", "38–42: God Answers & Restores Job"),
    19 to listOf("Book I (1–41): Mostly Davidic Psalms", "Book II–III (42–89): Lament & Kingdom Crisis", "Book IV–V (90–150): God Reigns & Praise"),
    20 to listOf("1–9: Invitation to Lady Wisdom", "10–29: Proverbs of Solomon & Hezekiah’s Scribes", "30–31: Agur, Lemuel & Noble Character"),
    21 to listOf("1–2: Testing Pleasure & Work", "3–10: A Time for Everything", "11–12: Remember Your Creator"),
    22 to listOf("1–3: Longing & Courtship", "4–5: Wedding Joy & Separation", "6–8: Steadfast Love Stronger than Death"),
    23 to listOf("1–39: Assyrian Crisis & Royal Promise", "40–55: Comfort in Exile & Suffering Servant", "56–66: New Creation & Restoration"),
    24 to listOf("1–25: Warnings to Judah", "26–35: Conflict, Hope & New Covenant", "36–45: Fall of Jerusalem", "46–52: Oracles to Nations"),
    25 to listOf("1–2: Grief Over Fallen Jerusalem", "3: Steadfast Love Never Ceases", "4–5: Confession & Cry for Renewal"),
    26 to listOf("1–24: Visions of Glory Leaving the Temple", "25–32: Oracles Against Nations", "33–48: Dry Bones & Restored Temple"),
    27 to listOf("1–6: Faithfulness in Babylon & Persia", "7–12: Visions of Empires & Son of Man"),
    28 to listOf("1–3: Hosea & Gomer’s Marriage", "4–10: Israel’s Unfaithfulness", "11–14: God’s Relentless Compassion"),
    29 to listOf("1–2:17: Locust Crisis & Call to Return", "2:18–3: Spirit Poured Out & Restoration"),
    30 to listOf("1–2: Oracles on Neighbors & Israel", "3–6: Let Justice Roll Like a River", "7–9: Five Visions & Restored Booth"),
    31 to listOf("1–14: Edom’s Pride Confronted", "15–21: Day of the Lord & Kingdom"),
    32 to listOf("1–2: Jonah Flees & Prays in the Deep", "3–4: Nineveh Repents & God’s Mercy"),
    33 to listOf("1–3: Judgment on Samaria & Jerusalem", "4–5: Peace & Ruler from Bethlehem", "6–7: Act Justly, Love Mercy, Walk Humbly"),
    34 to listOf("1: The Lord’s Justice & Refuge", "2–3: Fall of Nineveh Announced"),
    35 to listOf("1–2: Questioning Evil & Living by Faith", "3: Prayer of Trust in Trouble"),
    36 to listOf("1–2: Day of the Lord & Seeking Humility", "3: Purified People & God Singing Over Zion"),
    37 to listOf("1: Call to Rebuild the Temple", "2: Greater Glory & Promise to Zerubbabel"),
    38 to listOf("1–6: Eight Night Visions", "7–8: True Fasting & Restored Jerusalem", "9–14: Humble King & Final Renewal"),
    39 to listOf("1–2: Honoring God in Worship & Marriage", "3–4: Coming Messenger & Day of Refining"),
    40 to listOf("1–4: Birth & Baptism of Jesus", "5–7: Sermon on the Mount", "8–20: Kingdom Ministry & Parables", "21–28: Jerusalem, Cross & Great Commission"),
    41 to listOf("1–8: Authority & Miracles in Galilee", "8–10: On the Way to Jerusalem", "11–16: Passion Week & Empty Tomb"),
    42 to listOf("1–4: Birth Narratives & Nazareth", "4–9: Ministry in Galilee", "9–19: Travel Narrative & Parables", "19–24: Cross, Emmaus & Ascension"),
    43 to listOf("1: The Word Made Flesh", "2–12: Book of Seven Signs", "13–17: Upper Room Farewell", "18–21: Cross, Resurrection & Restoration"),
    44 to listOf("1–7: Pentecost & Jerusalem Church", "8–12: Judea, Samaria & Cornelius", "13–20: Paul’s Missionary Journeys", "21–28: Trials & Voyage to Rome"),
    45 to listOf("1–4: Righteousness by Faith", "5–8: New Life in the Spirit", "9–11: God’s Faithfulness to Israel", "12–16: Living Sacrifice & Unity"),
    46 to listOf("1–4: Healing Church Divisions", "5–10: Ethics, Marriage & Freedom", "11–14: Worship, Gifts & Love", "15–16: Resurrection Hope"),
    47 to listOf("1–7: Comfort & Ministry of Reconciliation", "8–9: Generosity for Jerusalem", "10–13: Power Made Perfect in Weakness"),
    48 to listOf("1–2: Paul’s Gospel & Jerusalem Visit", "3–4: Children of Abraham by Faith", "5–6: Freedom & Fruit of the Spirit"),
    49 to listOf("1–3: Spiritual Blessings & One New Humanity", "4–6: Walk in Unity, Light & Armor of God"),
    50 to listOf("1: Joy Amid Imprisonment", "2: Christ’s Humility & Exaltation", "3–4: Pressing On & Peace of God"),
    51 to listOf("1–2: Supremacy & Fullness of Christ", "3–4: New Self & Everyday Relationships"),
    52 to listOf("1–3: Thanksgiving for Thessalonica", "4–5: Holy Living & Christ’s Return"),
    53 to listOf("1: Encouragement Under Persecution", "2–3: Clarifying the Day of the Lord & Steady Work"),
    54 to listOf("1–3: Sound Teaching & Church Leaders", "4–6: Faithful Ministry & Contentment"),
    55 to listOf("1–2: Fan the Flame & Endure Hardship", "3–4: God-Breathed Scripture & Finishing the Race"),
    56 to listOf("1: Appointing Elders in Crete", "2–3: Grace Training Us for Good Works"),
    57 to listOf("1:1–25: Appeal to Welcome Onesimus as a Brother"),
    58 to listOf("1–4: Jesus Greater Than Angels & Moses", "5–10: Eternal High Priest & New Covenant", "11–13: Cloud of Witnesses & Perseverance"),
    59 to listOf("1–2: Trials, Listening & Active Faith", "3–5: Taming the Tongue, Wisdom & Patient Prayer"),
    60 to listOf("1–2: Living Hope & Royal Priesthood", "3–5: Steadfast Grace Under Suffering"),
    61 to listOf("1: Growing in Christ & Eyewitness Testimony", "2–3: Guarding Truth & Day of the Lord"),
    62 to listOf("1–2: Walking in the Light", "3–5: Children of God & Love Made Complete"),
    63 to listOf("1:1–13: Walking in Truth and Love"),
    64 to listOf("1:1–14: Commending Gaius’s Hospitality"),
    65 to listOf("1:1–25: Contending for the Faith & Doxology"),
    66 to listOf("1–3: Letters to Seven Churches", "4–11: Throne, Seals & Trumpets", "12–20: Dragon, Babylon & Victory", "21–22: New Heaven and New Earth")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BookIntroductionDialog(
    book: Book,
    bible: Scripture,
    dismiss: () -> Unit,
    openTimeline: (Int) -> Unit,
    openPlace: (String) -> Unit
) {
    val chronology = bookChronology(book.id)
    val outline = bookOutlines[book.id].orEmpty()
    val relatedEvents = remember(book.id) {
        historyEvents.filter { ev -> ev.passages.any { bible.parser.parse(it)?.book == book.id } }
    }
    AlertDialog(
        onDismissRequest = dismiss,
        title = {
            Column {
                Text(book.name, fontFamily = FontFamily.Serif)
                chronology?.let {
                    Text(
                        "${it.era.title} · ${it.category.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                chronology?.let { entry ->
                    item {
                        Text(entry.settingLabel, style = MaterialTheme.typography.labelLarge)
                        Text(entry.summary, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (entry.alongside.isNotEmpty()) {
                        item {
                            Text(
                                "Happening Alongside: " + entry.alongside.joinToString(", ") { bible.books[it - 1].name },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (outline.isNotEmpty()) {
                    item {
                        HorizontalDivider()
                        Text("Chapter Outline", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
                    }
                    items(outline) { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (relatedEvents.isNotEmpty()) {
                    item {
                        HorizontalDivider()
                        Text("Key Historical Connections", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
                    }
                    items(relatedEvents.take(3)) { ev ->
                        Text("• ${ev.name} (${ev.date()})", style = MaterialTheme.typography.bodySmall)
                    }
                }
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { dismiss(); openTimeline(book.id) }) { Text("View on Timeline") }
                        chronology?.place?.let { place ->
                            TextButton(onClick = { dismiss(); openPlace(place) }) { Text("Map: $place") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("Close") } }
    )
}
