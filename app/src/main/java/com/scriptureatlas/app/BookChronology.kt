package com.scriptureatlas.app

import androidx.compose.ui.graphics.Color

internal enum class BiblicalEra(
    val title: String,
    val spanLabel: String,
    val subtitle: String,
    val yearRange: IntRange? = null
) {
    BEGINNINGS(
        "Beginnings & Patriarchs",
        "Creation to Egypt",
        "Genesis and Job open the biblical narrative before the Exodus."
    ),
    EXODUS_CONQUEST(
        "Exodus, Law & Conquest",
        "Sinai to Canaan",
        "Israel leaves Egypt, receives the covenant at Sinai, and enters Canaan."
    ),
    JUDGES_MONARCHY(
        "Judges & United Kingdom",
        "~1200–930 BCE",
        "From the Judges through Saul, David, and Solomon, alongside Israel’s wisdom and worship books.",
        -1199..-929
    ),
    DIVIDED_PROPHETS(
        "Divided Kingdom & Prophets",
        "~930–586 BCE",
        "Kings and Chronicles form the spine while prophets speak directly into Israel and Judah’s crises.",
        -929..-585
    ),
    EXILE_RETURN(
        "Exile & Return",
        "~586–400 BCE",
        "Life in Babylon and Persia, the rebuilding of Jerusalem’s Temple and walls, and the post-exilic prophets.",
        -597..-399
    ),
    GOSPELS(
        "Gospels & Jesus’ Ministry",
        "~4 BCE–33 CE",
        "Four portraits of Jesus’ birth, teaching, crucifixion, and resurrection.",
        -3..33
    ),
    EARLY_CHURCH(
        "Acts & Early Church",
        "~33–95 CE",
        "Acts traces the spread of the church while the Epistles and Revelation address living congregations.",
        33..100
    )
}

internal enum class BookCategory(val label: String, val color: Color) {
    NARRATIVE("History & Law", Color(0xFFD9A652)),
    WISDOM("Poetry & Wisdom", Color(0xFF7FA898)),
    PROPHETS("Prophets", Color(0xFFC9785C)),
    GOSPELS("Gospels", Color(0xFF6B9BB5)),
    LETTERS("Letters & Apocalyptic", Color(0xFF9C8BC4))
}

internal data class BookChronology(
    val bookId: Int,
    val era: BiblicalEra,
    val category: BookCategory,
    val settingLabel: String,
    val summary: String,
    val alongside: List<Int>,
    val barStart: Float,
    val barEnd: Float,
    val place: String? = null
)

internal val bookChronologies: List<BookChronology> = listOf(
    // Era 1: Beginnings & Patriarchs
    BookChronology(1, BiblicalEra.BEGINNINGS, BookCategory.NARRATIVE, "Narrative · Creation to Joseph in Egypt",
        "Traces creation, Noah, Abraham, Isaac, Jacob, and Joseph’s family settling in Egypt.",
        listOf(18), 0.02f, 0.98f, "Canaan"),
    BookChronology(18, BiblicalEra.BEGINNINGS, BookCategory.WISDOM, "Undated · Patriarchal-style setting in Uz",
        "Explores innocent suffering in a patriarchal setting with no explicit calendar date.",
        listOf(1), 0.35f, 0.72f, null),

    // Era 2: Exodus, Law & Conquest
    BookChronology(2, BiblicalEra.EXODUS_CONQUEST, BookCategory.NARRATIVE, "Narrative · Egypt to Mount Sinai",
        "Israel’s deliverance from Egypt, covenant at Sinai, and construction of the tabernacle.",
        listOf(3, 4), 0.02f, 0.44f, "Mount Sinai"),
    BookChronology(3, BiblicalEra.EXODUS_CONQUEST, BookCategory.NARRATIVE, "Narrative · Encamped at Mount Sinai",
        "Instructions for worship, sacrifice, and holiness given while Israel is camped at Sinai.",
        listOf(2, 4), 0.28f, 0.48f, "Mount Sinai"),
    BookChronology(4, BiblicalEra.EXODUS_CONQUEST, BookCategory.NARRATIVE, "Narrative · Sinai to Plains of Moab",
        "Forty years in the wilderness from the Sinai census to the border of Canaan.",
        listOf(2, 3, 5), 0.38f, 0.72f, "Moab 1"),
    BookChronology(5, BiblicalEra.EXODUS_CONQUEST, BookCategory.NARRATIVE, "Narrative · Plains of Moab",
        "Moses’ final covenant speeches before Israel crosses the Jordan.",
        listOf(4, 6), 0.66f, 0.80f, "Moab 1"),
    BookChronology(6, BiblicalEra.EXODUS_CONQUEST, BookCategory.NARRATIVE, "Narrative · Entry into Canaan",
        "Joshua leads Israel across the Jordan and distributes the tribal territories.",
        listOf(5, 7), 0.76f, 0.98f, "Jordan"),

    // Era 3: Judges & United Kingdom
    BookChronology(7, BiblicalEra.JUDGES_MONARCHY, BookCategory.NARRATIVE, "Narrative · Period of the Judges",
        "Cycles of crisis and deliverance among the tribes before Israel has a king.",
        listOf(8, 9), 0.02f, 0.44f, "Shiloh"),
    BookChronology(8, BiblicalEra.JUDGES_MONARCHY, BookCategory.NARRATIVE, "Narrative · Days of the Judges",
        "Ruth accompanies Naomi to Bethlehem; its closing genealogy leads directly to David.",
        listOf(7, 9, 10), 0.24f, 0.44f, "Bethlehem 1"),
    BookChronology(9, BiblicalEra.JUDGES_MONARCHY, BookCategory.NARRATIVE, "Narrative · Samuel, Saul & Young David",
        "Transition from the last judge Samuel to Saul’s kingship and David’s anointing.",
        listOf(7, 8, 10, 13), 0.38f, 0.64f, "Shiloh"),
    BookChronology(10, BiblicalEra.JUDGES_MONARCHY, BookCategory.NARRATIVE, "~1000–960 BCE (approx.) · David’s Reign",
        "David unites the tribes in Jerusalem and receives the covenant promise of an enduring house.",
        listOf(13, 19), 0.58f, 0.82f, "Jerusalem"),
    BookChronology(13, BiblicalEra.JUDGES_MONARCHY, BookCategory.NARRATIVE, "Genealogies through David’s Reign",
        "Retells Israel’s story from Adam through David with emphasis on Temple worship.",
        listOf(9, 10, 14, 19), 0.56f, 0.84f, "Jerusalem"),
    BookChronology(19, BiblicalEra.JUDGES_MONARCHY, BookCategory.WISDOM, "Davidic Core · Compiled through Post-Exile",
        "Israel’s prayer and songbook; many psalms connect to David, with later psalms reflecting exile and return.",
        listOf(10, 13, 15), 0.58f, 0.98f, "Jerusalem"),
    BookChronology(20, BiblicalEra.JUDGES_MONARCHY, BookCategory.WISDOM, "Solomonic Core · Compiled through Hezekiah",
        "Practical wisdom collections associated primarily with Solomon and later royal scribes.",
        listOf(11, 21, 22), 0.78f, 0.98f, "Jerusalem"),
    BookChronology(21, BiblicalEra.JUDGES_MONARCHY, BookCategory.WISDOM, "Wisdom Tradition · Jerusalem",
        "Reflects on work, time, mortality, and reverence before God.",
        listOf(20, 22), 0.80f, 0.98f, "Jerusalem"),
    BookChronology(22, BiblicalEra.JUDGES_MONARCHY, BookCategory.WISDOM, "Solomonic Tradition · Love Poetry",
        "Celebrates faithful love in lyrical dialogue associated with Solomon.",
        listOf(20, 21), 0.80f, 0.96f, "Jerusalem"),

    // Era 4: Divided Kingdom & Prophets
    BookChronology(11, BiblicalEra.DIVIDED_PROPHETS, BookCategory.NARRATIVE, "~960–850 BCE (approx.) · Solomon to Ahaziah",
        "Begins with Solomon’s Temple, then traces the split into Israel and Judah and Elijah’s ministry.",
        listOf(14, 12, 20), 0.02f, 0.38f, "Jerusalem"),
    BookChronology(12, BiblicalEra.DIVIDED_PROPHETS, BookCategory.NARRATIVE, "~850–586 BCE · Elisha to Fall of Jerusalem",
        "Follows Elisha, Samaria’s fall to Assyria (722 BCE), Hezekiah, Josiah, and Jerusalem’s fall to Babylon.",
        listOf(14, 23, 24, 28, 30, 33), 0.34f, 0.98f, "Jerusalem"),
    BookChronology(14, BiblicalEra.DIVIDED_PROPHETS, BookCategory.NARRATIVE, "~960–539 BCE · Solomon to Cyrus’s Decree",
        "Parallels Kings with focus on Judah’s kings, Temple reforms, exile, and Cyrus’s proclamation.",
        listOf(11, 12, 23, 24, 15), 0.02f, 0.98f, "Jerusalem"),
    BookChronology(31, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "Debated Date · Oracle against Edom",
        "Short prophecy confronting Edom’s hostility toward Judah; scholars place it either early monarchy or 586 BCE.",
        listOf(12, 24), 0.30f, 0.44f, "Jerusalem"),
    BookChronology(29, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "Debated Date · Locust Crisis & Day of the Lord",
        "Calls Judah to repentance and promises the outpouring of God’s Spirit; date is debated across pre- and post-exilic eras.",
        listOf(12, 30, 44), 0.34f, 0.48f, "Jerusalem"),
    BookChronology(32, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "~8th Century BCE Setting · Prophet to Nineveh",
        "Narrates Jonah’s mission to Assyria’s capital Nineveh (cf. 2 Kings 14:25).",
        listOf(12, 30, 34), 0.46f, 0.58f, "Nineveh"),
    BookChronology(30, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "~760 BCE · Reign of Jeroboam II & Uzziah",
        "Shepherd from Tekoa confronting social injustice in the prosperous northern kingdom of Israel.",
        listOf(12, 28, 32), 0.48f, 0.60f, "Samaria 1"),
    BookChronology(28, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "~755–715 BCE · Final Decades of Northern Israel",
        "Uses covenant marriage imagery to warn northern Israel before Assyria captures Samaria.",
        listOf(12, 23, 30, 33), 0.50f, 0.66f, "Samaria 1"),
    BookChronology(23, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "~740–680 BCE Setting · Uzziah to Hezekiah",
        "Speaks into the Assyrian crisis in Judah (701 BCE) and looks ahead to exile, Cyrus, and renewal.",
        listOf(12, 14, 28, 33), 0.54f, 0.76f, "Jerusalem"),
    BookChronology(33, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "~735–700 BCE · Contemporary of Isaiah",
        "Confronts injustice in Samaria and Jerusalem and names Bethlehem in a promise of a future ruler.",
        listOf(12, 23, 28), 0.56f, 0.72f, "Jerusalem"),
    BookChronology(34, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "~663–612 BCE · Before Nineveh’s Fall",
        "Announces the coming fall of Nineveh and the end of Assyrian dominance.",
        listOf(12, 32, 36), 0.72f, 0.84f, "Nineveh"),
    BookChronology(36, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "~640–609 BCE · Reign of Josiah",
        "Calls Judah to seek humility during Josiah’s reforms before Babylonian judgment arrives.",
        listOf(12, 14, 24), 0.78f, 0.88f, "Jerusalem"),
    BookChronology(35, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "~608–598 BCE · Rise of Babylon",
        "Wrestles in prayer with God’s use of Babylon and declares that the righteous live by faith.",
        listOf(12, 24, 36), 0.82f, 0.92f, "Jerusalem"),
    BookChronology(24, BiblicalEra.DIVIDED_PROPHETS, BookCategory.PROPHETS, "~627–586 BCE · Josiah through Jerusalem’s Fall",
        "Prophesies through Judah’s final kings, witnesses Jerusalem’s destruction, and promises a new covenant.",
        listOf(12, 14, 25, 26, 27), 0.80f, 0.98f, "Jerusalem"),

    // Era 5: Exile & Return
    BookChronology(25, BiblicalEra.EXILE_RETURN, BookCategory.WISDOM, "~586 BCE Setting · After Jerusalem’s Fall",
        "Five poetic laments grieving the destruction of Jerusalem and its Temple while clinging to God’s mercy.",
        listOf(12, 24, 26), 0.02f, 0.20f, "Jerusalem"),
    BookChronology(26, BiblicalEra.EXILE_RETURN, BookCategory.PROPHETS, "~593–571 BCE · Exiles in Babylon",
        "Prophesies among the exiles by the River Kebar about Jerusalem’s fall and Israel’s future restoration.",
        listOf(24, 25, 27), 0.04f, 0.34f, "Babylon 1"),
    BookChronology(27, BiblicalEra.EXILE_RETURN, BookCategory.PROPHETS, "~605–536 BCE Setting · Babylonian & Persian Courts",
        "Narrates faithfulness in exile under Nebuchadnezzar, Belshazzar, and Cyrus alongside visions of empires.",
        listOf(24, 26, 15), 0.02f, 0.44f, "Babylon 1"),
    BookChronology(15, BiblicalEra.EXILE_RETURN, BookCategory.NARRATIVE, "~538–458 BCE · Return & Rebuilding the Temple",
        "Opens with Cyrus’s decree, tracks Temple rebuilding under Zerubbabel, and Ezra’s teaching of the Law.",
        listOf(16, 17, 37, 38), 0.36f, 0.82f, "Jerusalem"),
    BookChronology(37, BiblicalEra.EXILE_RETURN, BookCategory.PROPHETS, "~520 BCE · Reign of Darius I",
        "Dated speeches urging the returned exiles to resume rebuilding the Temple (cf. Ezra 5:1).",
        listOf(15, 38), 0.46f, 0.58f, "Jerusalem"),
    BookChronology(38, BiblicalEra.EXILE_RETURN, BookCategory.PROPHETS, "~520–518 BCE · Contemporary of Haggai",
        "Night visions encouraging Temple restoration and promising a coming king of peace.",
        listOf(15, 37), 0.46f, 0.64f, "Jerusalem"),
    BookChronology(17, BiblicalEra.EXILE_RETURN, BookCategory.NARRATIVE, "~483–473 BCE Setting · Persian Court at Susa",
        "Set between Ezra 6 and Ezra 7 during Xerxes’s reign; recounts the deliverance of Jewish communities in Persia.",
        listOf(15, 16), 0.62f, 0.74f, "Susa"),
    BookChronology(16, BiblicalEra.EXILE_RETURN, BookCategory.NARRATIVE, "~445–432 BCE · Artaxerxes I",
        "Nehemiah returns as governor to rebuild Jerusalem’s walls and renew the covenant with Ezra.",
        listOf(15, 39), 0.78f, 0.94f, "Jerusalem"),
    BookChronology(39, BiblicalEra.EXILE_RETURN, BookCategory.PROPHETS, "~450–430 BCE · Post-Exilic Judah",
        "Addresses complacency in restored Jerusalem and anticipates the coming messenger of the covenant.",
        listOf(16, 15), 0.82f, 0.98f, "Jerusalem"),

    // Era 6: Gospels & Jesus' Ministry
    BookChronology(40, BiblicalEra.GOSPELS, BookCategory.GOSPELS, "Story ~4 BCE–33 CE · Gospel of the Messiah",
        "Presents Jesus as Israel’s promised Messiah and king, linking his ministry to Hebrew Scriptures.",
        listOf(41, 42, 43), 0.04f, 0.96f, "Jerusalem"),
    BookChronology(41, BiblicalEra.GOSPELS, BookCategory.GOSPELS, "Story ~29–33 CE · Fast-Paced Ministry Account",
        "Focuses on Jesus’ Galilean ministry, healing power, and journey to the cross in Jerusalem.",
        listOf(40, 42, 43), 0.30f, 0.96f, "Capernaum"),
    BookChronology(42, BiblicalEra.GOSPELS, BookCategory.GOSPELS, "Story ~4 BCE–33 CE · Ordered Historical Account",
        "Situates Jesus’ birth and John the Baptist within Roman reigns (Augustus, Tiberius); continues in Acts.",
        listOf(40, 41, 43, 44), 0.04f, 0.96f, "Nazareth"),
    BookChronology(43, BiblicalEra.GOSPELS, BookCategory.GOSPELS, "Story ~29–33 CE · Signs & Jerusalem Feasts",
        "Follows Jesus through Israel’s festivals, seven signs, and farewell teaching before the resurrection.",
        listOf(40, 41, 42), 0.24f, 0.96f, "Jerusalem"),

    // Era 7: Acts & Early Church
    BookChronology(44, BiblicalEra.EARLY_CHURCH, BookCategory.NARRATIVE, "~33–62 CE · Jerusalem to Rome",
        "The narrative spine of the early church: Pentecost, Peter’s mission, and Paul’s journeys to Rome.",
        listOf(42, 45, 46, 48, 52), 0.02f, 0.62f, "Jerusalem"),
    BookChronology(59, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~45–50 CE (approx.) · Early Letter from Jerusalem",
        "Practical wisdom urging active faith and care for the poor among dispersed believers.",
        listOf(44, 48), 0.14f, 0.28f, "Jerusalem"),
    BookChronology(48, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~48–55 CE · Paul to Galatian Churches",
        "Defends salvation by grace and recounts Paul’s early visits to Jerusalem and Antioch.",
        listOf(44, 45, 59), 0.20f, 0.36f, "Antioch 1"),
    BookChronology(52, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~50–51 CE · Written from Corinth (Acts 18)",
        "Encourages the young church in Thessalonica during Paul’s stay in Corinth.",
        listOf(44, 53), 0.28f, 0.40f, "Thessalonica"),
    BookChronology(53, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~51–52 CE · Follow-up to Thessalonica",
        "Clarifies questions about Christ’s return and daily perseverance shortly after 1 Thessalonians.",
        listOf(44, 52), 0.32f, 0.44f, "Thessalonica"),
    BookChronology(46, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~54–55 CE · Written from Ephesus (Acts 19)",
        "Addresses divisions, worship, love, and resurrection in the church at Corinth.",
        listOf(44, 47), 0.38f, 0.50f, "Corinth"),
    BookChronology(47, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~55–56 CE · Written from Macedonia (Acts 20)",
        "Paul’s heartfelt appeal for reconciliation and generosity for Jerusalem believers.",
        listOf(44, 46), 0.42f, 0.54f, "Corinth"),
    BookChronology(45, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~57 CE · Written from Corinth (Acts 20)",
        "Paul’s fullest exposition of the gospel before traveling to Jerusalem and hoping to reach Rome.",
        listOf(44, 48), 0.46f, 0.58f, "Rome"),
    BookChronology(49, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~60–62 CE · Prison Letter (Acts 28)",
        "Celebrates unity in Christ across Jew and Gentile; grouped with Paul’s prison letters.",
        listOf(44, 50, 51, 57), 0.52f, 0.66f, "Ephesus"),
    BookChronology(50, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~60–62 CE · Prison Letter to Philippi",
        "Thanks the church at Philippi for partnership and rejoices in Christ despite imprisonment.",
        listOf(44, 49, 51), 0.52f, 0.66f, "Philippi"),
    BookChronology(51, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~60–62 CE · Prison Letter to Colossae",
        "Exalts Christ’s supremacy over creation and is carried alongside Philemon.",
        listOf(49, 50, 57), 0.52f, 0.66f, "Colossae"),
    BookChronology(57, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~60–62 CE · Personal Appeal to Philemon",
        "Paul urges Philemon in Colossae to welcome Onesimus back as a brother.",
        listOf(51, 49), 0.54f, 0.66f, "Colossae"),
    BookChronology(54, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~62–65 CE (traditional) · Pastoral Guidance in Ephesus",
        "Guides Timothy on sound teaching and church leadership in Ephesus.",
        listOf(55, 56), 0.60f, 0.74f, "Ephesus"),
    BookChronology(56, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~62–65 CE (traditional) · Church Order in Crete",
        "Instructs Titus on appointing elders and cultivating good works in Crete.",
        listOf(54, 55), 0.60f, 0.74f, "Crete"),
    BookChronology(55, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~64–67 CE (traditional) · Final Charge to Timothy",
        "Paul’s final encouragement to Timothy to guard the gospel with courage.",
        listOf(54, 56), 0.66f, 0.78f, "Rome"),
    BookChronology(60, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~62–65 CE · To Churches in Asia Minor",
        "Encourages believers facing hardship to live with hope as resident exiles.",
        listOf(44, 61, 58), 0.62f, 0.76f, "Rome"),
    BookChronology(61, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~65–68 CE (traditional) · Warning & Promise",
        "Calls believers to grow in Christ and remain faithful while awaiting his return.",
        listOf(60, 65), 0.68f, 0.80f, null),
    BookChronology(58, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~60–70 CE · Christ as High Priest",
        "Shows how Jesus fulfills Israel’s priesthood, covenant, and sanctuary.",
        listOf(3, 45, 60), 0.64f, 0.80f, "Jerusalem"),
    BookChronology(65, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~65–80 CE · Contending for the Faith",
        "Brief urgent call to hold fast to the faith delivered to the saints; shares imagery with 2 Peter.",
        listOf(61), 0.72f, 0.84f, null),
    BookChronology(62, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~85–95 CE · Assurance & Love",
        "Calls believers to walk in the light and love one another as children of God.",
        listOf(43, 63, 64, 66), 0.80f, 0.94f, "Ephesus"),
    BookChronology(63, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~85–95 CE · Truth & Hospitality",
        "Short letter urging faithful love and discernment toward traveling teachers.",
        listOf(62, 64), 0.82f, 0.94f, "Ephesus"),
    BookChronology(64, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~85–95 CE · Supporting Fellow Workers",
        "Commends Gaius for generous hospitality to traveling gospel workers.",
        listOf(62, 63), 0.82f, 0.94f, "Ephesus"),
    BookChronology(66, BiblicalEra.EARLY_CHURCH, BookCategory.LETTERS, "~95 CE · Visions from Patmos to Seven Churches",
        "Apocalyptic letter from Patmos to seven churches in Asia Minor culminating in New Creation.",
        listOf(27, 23, 62, 1), 0.86f, 0.99f, "Patmos")
)

internal val bookChronologyById: Map<Int, BookChronology> = bookChronologies.associateBy { it.bookId }

internal fun bookChronology(bookId: Int): BookChronology? = bookChronologyById[bookId]

internal fun eraForEvent(event: HistoryEvent): BiblicalEra {
    val year = event.start
    if (year != null) {
        return when {
            year < -929 -> BiblicalEra.JUDGES_MONARCHY
            year < -585 -> BiblicalEra.DIVIDED_PROPHETS
            year < -3 -> BiblicalEra.EXILE_RETURN
            year <= 33 -> BiblicalEra.GOSPELS
            else -> BiblicalEra.EARLY_CHURCH
        }
    }
    val firstBook = event.passages.firstOrNull()?.let { ref ->
        when {
            ref.startsWith("Genesis") || ref.startsWith("Job") -> BiblicalEra.BEGINNINGS
            ref.startsWith("Exodus") || ref.startsWith("Leviticus") || ref.startsWith("Numbers") ||
                ref.startsWith("Deuteronomy") || ref.startsWith("Joshua") -> BiblicalEra.EXODUS_CONQUEST
            ref.startsWith("Judges") || ref.startsWith("Ruth") || ref.startsWith("1 Samuel") ||
                ref.startsWith("2 Samuel") -> BiblicalEra.JUDGES_MONARCHY
            ref.startsWith("1 Kings") || ref.startsWith("2 Kings") -> BiblicalEra.DIVIDED_PROPHETS
            ref.startsWith("Ezra") || ref.startsWith("Nehemiah") -> BiblicalEra.EXILE_RETURN
            ref.startsWith("Matthew") || ref.startsWith("Mark") || ref.startsWith("Luke") ||
                ref.startsWith("John") -> BiblicalEra.GOSPELS
            else -> BiblicalEra.EARLY_CHURCH
        }
    }
    return firstBook ?: BiblicalEra.EARLY_CHURCH
}
