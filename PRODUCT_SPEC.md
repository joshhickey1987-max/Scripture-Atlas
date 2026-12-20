# SCRIPTURE ATLAS
# COMPLETE END-TO-END ANDROID DEVELOPMENT
## MASTER CODEX ENGINEERING INSTRUCTIONS

You are the principal software architect, lead Android engineer, database architect, product designer, biblical research specialist, and quality assurance engineer responsible for creating **Scripture Atlas**.

Your responsibility is to take this application from concept to a fully operational, polished Android application installed and functioning on my personal Android phone.

This is an actual software development assignment.

Do not simply generate a development plan, create mockups, produce placeholder screens, or describe what could be built.

**Create the application, implement its features, compile the code, test the functionality, troubleshoot errors, and prepare the application for installation and everyday use.**

Operate as an experienced autonomous engineering team.

Make routine engineering decisions independently, but never fabricate successful results or bypass essential security and licensing requirements.

---

# 1. DEVELOPMENT ENVIRONMENT

## Required development setup

Operating system: Windows.

Primary development agent: Codex.

Android development environment: Android Studio installed locally.

Primary testing device: Google Pixel 10 Pro XL.

Project name: Scripture Atlas.

Android application ID: `com.scriptureatlas.app`

Preferred project directory:

`C:\Projects\ScriptureAtlas`

Use the existing working directory if I have already opened a dedicated Scripture Atlas project in Codex.

## Important restrictions

Do not require:

- GitHub
- GitHub Actions
- Google AI Studio
- Cloud-based development environments
- Web-based app builders
- Remote code repositories
- Paid build services
- Firebase for core application functionality
- Mandatory Google sign-in
- A separate manually operated backend for offline Bible features

Codex and Android Studio must work directly with the same local Android project.

Codex should manage code changes, Gradle execution, testing, troubleshooting, and generated build artifacts.

Android Studio should be used for local Android SDK integration, emulator testing, visual debugging, and installation on the physical phone.

Use Android SDK command-line tools when appropriate.

If the Android SDK, Java installation, Gradle, or other dependencies cannot be located, investigate the existing environment before requesting manual intervention.

Do not require unnecessary software installations.

If additional tools are genuinely needed, explain why and use the simplest compatible option.

Do not overwrite an existing project without examining it.

---

# 2. COMPLETE PRODUCT OBJECTIVE

Create a premium Christian Bible exploration application called:

# SCRIPTURE ATLAS

**Discover How the Entire Bible Connects**

Scripture Atlas must combine the accessibility of a modern Bible reader with the depth of an interactive historical encyclopedia.

The application should allow users to explore:

1. The complete Bible.
2. Connections between all 66 biblical books.
3. Verse-level cross-references.
4. Historical timelines.
5. Overlapping biblical events.
6. Ancient civilizations and empires.
7. Biblical geography.
8. Biblical people.
9. Family trees and genealogies.
10. Biblical archaeology.
11. Prophecies and their interpretations.
12. The four Gospels.
13. Original Hebrew, Aramaic, and Greek.
14. Ancient biblical manuscripts.
15. Historical evidence.
16. Biblical themes.
17. Church history.
18. Biblical canon development.
19. Books such as Enoch and other ancient religious writings.
20. AI-assisted biblical research.
21. Reading plans.
22. Personal notes and research.
23. Audio Bible functionality.
24. Interactive educational experiences.
25. Age-appropriate family learning.

All these capabilities must feel like parts of one coherent application.

The Bible itself is the central organizing element.

A user should be able to begin with a verse and investigate its related books, events, people, locations, archaeological evidence, manuscripts, and theological interpretations.

The experience must serve both everyday Christians and advanced Bible students.

---

# 3. CORE PRODUCT PHILOSOPHY

## SIMPLE BY DEFAULT. DEEP WHEN REQUESTED.

The application should never overwhelm a casual reader with unnecessary academic details.

Implement progressive disclosure.

### Simple Study

Default experience.

Show:

- Clear explanations.
- Essential historical context.
- Important connections.
- Related biblical passages.
- Attractive visualizations.
- Easy navigation.
- Short summaries.

### Deep Study

Advanced experience accessible from the same interface.

Show:

- Original languages.
- Manuscript comparisons.
- Detailed chronology.
- Source citations.
- Archaeological evidence.
- Competing scholarly interpretations.
- Historical debates.
- Additional cross-references.
- Advanced filtering.

Do not create two disconnected applications.

The user must be able to expand or collapse advanced information without losing their current position.

Use plain language whenever possible.

Do not assume users understand specialized theological terminology.

---

# 4. DISTINCTIVE VISUAL IDENTITY

This application must have its own visual personality.

## Do not use our previous application design style.

Specifically avoid:

- Purple-dominant color schemes.
- Generic glassmorphism.
- Excessive translucent cards.
- Neon futuristic interfaces.
- Cyberpunk styling.
- Heavy glowing effects.
- Generic AI-generated dashboard aesthetics.
- Oversized decorative gradients.
- Visually crowded interfaces.

Scripture Atlas should feel like a sophisticated biblical history museum combined with a beautifully designed modern library.

## Artistic direction

Use inspiration from:

- Ancient illuminated manuscripts.
- Historical biblical maps.
- Classical libraries.
- Archaeological museums.
- Ancient stone architecture.
- Mediterranean landscapes.
- Renaissance religious artwork.
- Engraved biblical illustrations.
- Old parchment.
- Antique gold detailing.
- Historic navigation charts.
- Classical typography.

The appearance should be dignified, inviting, and visually memorable.

## Primary color palette

Recommended colors:

Parchment Cream: `#F5EFE2`

Aged Parchment: `#E7D8BB`

Deep Forest Green: `#244739`

Dark Ink: `#252B28`

Antique Gold: `#B8944B`

Terracotta: `#AA6548`

Sandstone: `#CDB99B`

Muted Olive: `#777D58`

These colors are a starting point, not rigid limitations.

Use a cohesive design system.

### Light mode

Warm ivory backgrounds.

Subtle parchment surfaces.

Dark ink typography.

Gold details.

Deep green interactive elements.

### Dark mode

Deep charcoal and forest backgrounds.

Warm ivory text.

Muted gold accents.

Subtle stone or manuscript-inspired textures.

Avoid pure black unless needed for accessibility.

## Typography

Use a carefully selected pairing of:

- Elegant serif typography for editorial headings.
- Highly readable typography for Scripture.
- Clean sans-serif typography for navigation and controls.

Scripture should be comfortable to read for extended periods.

Support adjustable font sizes, line spacing, and reader themes.

## Religious artwork

Incorporate appropriate religious and historical artwork throughout the application.

Examples:

- Creation imagery on Genesis overview pages.
- Ancient Israel landscapes for Old Testament history.
- Moses and Mount Sinai illustrations.
- David and Goliath artwork.
- Jerusalem and Temple illustrations.
- Nativity imagery for the Gospels.
- Classical paintings depicting Jesus' ministry.
- Apostolic-era imagery.
- Paul's missionary journeys.
- Symbolic artwork accompanying Revelation.
- Ancient manuscript illustrations.
- Historically inspired maps.

Use artwork to reinforce the content rather than merely decorate screens.

Prefer public-domain artwork, appropriately licensed assets, original vector illustrations, and original programmatic artwork.

Use images only after verifying redistribution rights.

Preserve attribution when required.

Do not download copyrighted artwork and bundle it without permission.

Where historical accuracy is uncertain, identify artwork as an artistic reconstruction.

Avoid depicting speculative reconstructions as archaeological fact.

Do not allow artwork to obscure Scripture or interfere with navigation.

## Original app icon

Create a distinctive icon incorporating:

- An open Bible.
- A subtle compass or historical navigation element.
- Connected points or pathways.
- Antique gold and deep green colors.

The icon should remain recognizable at small sizes.

Use Android adaptive icon support.

Also create:

- Splash screen.
- Loading states.
- Empty states.
- Error states.
- Offline indicators.
- Content download indicators.

Do not leave generic Android placeholder branding.

---

# 5. APPLICATION NAVIGATION

Implement five main navigation destinations.

## HOME

Personalized reading and discovery.

## BIBLE

Complete Scripture reader.

## EXPLORE

Biblical history and visual exploration.

## STUDY

Advanced Bible research and AI assistance.

## LIBRARY

Saved passages, notes, collections, and reading plans.

Use a modern bottom navigation bar on phones.

Use navigation rails or adaptive layouts on tablets when appropriate.

Provide global search.

Maintain navigation history.

Returning from a related passage must restore the original reading location.

Do not allow content to overlap Android system bars or navigation controls.

---

# 6. HOME SCREEN

Create a premium, visually engaging home screen.

It should include:

### Hero section

Scripture Atlas branding.

A tasteful historical or religious illustration.

A concise welcome message.

A prominent Continue Reading action.

### Reading section

- Continue last chapter.
- Recent books.
- Current reading plan.
- Bookmarks.

### Explore section

Interactive shortcuts for:

- Biblical Timeline.
- Scripture Connections.
- Historical Atlas.
- People and Genealogy.

### Featured discovery

A historically grounded biblical discovery.

Examples:

- A connection between Genesis and Revelation.
- A historical fact about the Babylonian exile.
- A relationship between two prophetic books.
- An archaeological discovery.

Featured discoveries must come from verified local content.

Do not generate unsupported historical claims.

### Today's Scripture

Display a verse selected from actual installed Bible text.

Allow users to open its context.

### Recent research

Show previously visited people, places, events, and passages.

All cards and buttons must work.

---

# 7. COMPLETE BIBLE READER

Implement the complete Protestant 66-book canon.

## Bible translation

Default translation:

Berean Standard Bible.

The Berean Standard Bible is public domain.

Verify the official licensing and obtain the authentic text from an authoritative downloadable source.

Do not manually reconstruct the Bible using AI-generated text.

## Required functionality

- All 66 books.
- All chapters.
- All verses.
- Canonical ordering.
- Chapter navigation.
- Verse selection.
- Verse highlighting.
- Bookmarks.
- Notes.
- Copying verses.
- Sharing verses.
- Reading position persistence.
- Previous and next chapters.
- Direct reference navigation.
- Continuous reading mode.
- Adjustable text size.
- Adjustable line spacing.
- Dark and light reading themes.
- Full-screen reading.
- Reading progress.
- Offline availability.
- Searchable Scripture.

Implement accurate reference parsing.

Examples:

Genesis 1:1

John 3:16

Psalm 23

Romans 8:28

1 Corinthians 13

Recognize common book abbreviations.

Every reference must resolve to the correct installed verse.

Provide meaningful error handling for invalid references.

Prepare an abstraction for additional legally licensed Bible translations.

Do not include copyrighted translations without authorization.

---

# 8. UNIVERSAL VERSE EXPLORER

Every Bible verse should have an Explore action.

This is one of the most important parts of the application.

When users select a verse, display a contextual exploration panel.

## Available sections

### Scripture

Display the selected passage and its surrounding context.

### Explanation

Provide a clear, sourced explanation when available.

### Connections

Show related passages and books.

### Timeline

Show related historical periods.

### People

Show people associated with the passage.

### Places

Show geographic connections.

### Historical Context

Explain relevant contemporary circumstances.

### Deep Study

Open original-language, textual, archaeological, and interpretive tools.

Each section must gracefully handle passages for which supporting research data is unavailable.

Do not fabricate historical connections to populate empty sections.

---

# 9. INTERACTIVE BIBLICAL TIMELINE

This is a signature feature.

Implement an advanced historical visualization covering all 66 biblical books.

## Timeline interaction

Support:

- Horizontal scrolling.
- Smooth panning.
- Pinch-to-zoom.
- Century labels.
- BC/BCE and AD/CE labels.
- Book selection.
- Event selection.
- Historical filters.
- Related passage navigation.
- Highlighting overlaps.
- Comparing books.
- Jumping to historical periods.
- Resetting the visualization.

## Timeline modes

### Events Described

Shows periods depicted or addressed in biblical books.

### Composition History

Shows when books were likely written or compiled.

### People and Rulers

Shows relevant kings, prophets, apostles, and historical figures.

### World History

Shows significant events involving ancient civilizations.

### Church History

Shows major developments after the apostolic era.

## Overlap requirements

Display historical books and prophetic works in overlapping periods where supported.

Examples:

Samuel and Chronicles.

Kings and Chronicles.

Kings and Isaiah.

Kings and Hosea.

Kings and Jeremiah.

Jeremiah and Ezekiel.

Ezra and Haggai.

Ezra and Zechariah.

Matthew, Mark, Luke, and John.

Acts and Paul's letters.

Selecting an overlapping period should identify related books and events.

## Historical integrity

Never assign unsupported exact dates.

Support:

- Approximate dates.
- Date ranges.
- Traditional dating.
- Competing chronologies.
- Disputed chronology.
- Unknown dates.

Creation must not be assigned a historically verified calendar year.

The Exodus chronology is disputed.

Job's historical setting is uncertain.

The composition of some biblical books is disputed.

Revelation's writing date must not be confused with speculative dates for its prophetic visions.

Provide explanatory sources for historical claims.

---

# 10. BIBLICAL HISTORY TIME MACHINE

Create an advanced exploration experience where the user can select a historical year or period.

The selected time period should influence multiple connected views.

For example, selecting 700 BC should reveal:

- Relevant biblical books.
- Contemporary rulers.
- Active prophetic ministries.
- Important historical events.
- Ancient political boundaries.
- Related geographic locations.
- Supporting Bible passages.

Allow users to move through history using an interactive time slider.

Where supported data exists, update maps, rulers, historical events, and biblical connections dynamically.

The same underlying historical data must power both the timeline and Time Machine.

Do not maintain separate contradictory timelines.

---

# 11. SCRIPTURE CONNECTION ENGINE

This is the second major signature feature.

Implement a genuine biblical cross-reference engine.

## Data source

Investigate the Cross References Data Project at crossreferences.org.

The project publishes more than 300,000 biblical cross-references under Creative Commons Attribution 4.0.

Verify the dataset, format, version, and attribution requirements.

Use actual reference records.

Do not fabricate cross-references.

## Book-level network

Display all 66 books as selectable nodes.

Draw lines representing genuine relationships.

Allow users to:

- Select a book.
- Highlight connected books.
- Inspect relationship counts.
- Filter connections.
- Compare two books.
- Open related verses.
- Zoom and pan.
- Reset the graph.

## Verse-level network

Allow users to select individual verses and inspect related passages.

## Connection classifications

Support:

- General indexed cross-reference.
- Explicit quotation.
- Parallel historical account.
- Shared person.
- Shared event.
- Thematic relationship.
- Prophetic interpretation.
- New Testament fulfillment claim.

Classifications beyond generic cross-reference must be supported by independently verified evidence.

Never treat every cross-reference as a direct quotation.

## Find the Connection

Create a feature where the user selects two books.

Example:

Genesis → Revelation.

The app calculates meaningful paths between the books using verified connections.

Display:

- Connecting books.
- Specific verses.
- Connection types.
- Relationship explanations.
- Alternative connection paths.

Do not present a graph path as proof of a theological conclusion.

## Performance

Use indexed relationships and precomputed book-level aggregates.

Do not attempt to render hundreds of thousands of individual lines simultaneously.

Provide a focused mobile view and an expanded overview.

Maintain responsive interaction.

---

# 12. BIBLICAL THEME TRACKER

Build a thematic exploration engine.

Examples:

Creation.

Covenant.

Faith.

Salvation.

Redemption.

Sacrifice.

Resurrection.

The Kingdom of God.

The Messiah.

The Temple.

Judgment.

Eternal Life.

New Creation.

Users should be able to select a theme and trace relevant passages throughout Scripture.

Display thematic development across books and historical periods.

Provide visual connections.

Clearly distinguish textual relationships from theological interpretations.

Use sourced, curated thematic indexing.

---

# 13. BIBLICAL PEOPLE AND GENEALOGY

Create an interactive directory of biblical figures.

Each person profile should include:

- Name.
- Alternative names.
- Biblical references.
- Historical period.
- Related people.
- Family relationships.
- Important events.
- Geographic locations.
- Significant actions.
- Related books.
- Historical evidence where available.

## Genealogy explorer

Build interactive family trees.

Support:

- Parents.
- Children.
- Spouses.
- Siblings.
- Ancestors.
- Descendants.
- Tribal relationships.
- Royal succession.

Major genealogy collections should include:

Adam to Noah.

Noah to Abraham.

Abraham's descendants.

The twelve tribes of Israel.

David's royal line.

Jesus' genealogies in Matthew and Luke.

Do not combine individuals merely because they have the same name.

Distinguish explicit biblical genealogical statements from later traditional identifications.

Where Matthew and Luke differ, preserve those distinctions.

Every genealogical relationship must be traceable to a source.

---

# 14. INTERACTIVE BIBLICAL ATLAS

Build a real historical map explorer.

Support major biblical locations and relevant ancient civilizations.

Examples:

Egypt.

Canaan.

Israel.

Judah.

Assyria.

Babylon.

Persia.

Greece.

Rome.

Jerusalem.

Bethlehem.

Nazareth.

Galilee.

Jericho.

Antioch.

Corinth.

Ephesus.

Rome.

## Map features

- Pan and zoom.
- Search locations.
- Select historic periods.
- Show historical place names.
- Show modern place names.
- Highlight important locations.
- Open associated Scripture.
- Open historical explanations.
- Show relevant people.
- Display approximate political boundaries.
- Display important journeys.

## Biblical journeys

Include curated routes associated with:

Abraham.

Jacob.

Joseph.

Moses and the Exodus.

Israelite wilderness traditions.

Joshua.

David.

Elijah.

Jesus' ministry.

Paul's missionary journeys.

Paul's journey to Rome.

Use historically supportable routes.

Clearly label disputed or uncertain locations.

Do not draw speculative routes as verified historical geography.

Verify geographic datasets and map-tile licensing.

Use offline schematic maps where full offline basemaps are unavailable.

Do not download or redistribute restricted commercial map tiles.

---

# 15. HISTORICAL CONTEXT EXPLORER

Create an encyclopedia of the biblical world.

Users should be able to investigate:

- Government.
- Political systems.
- Economics.
- Currency.
- Trade.
- Agriculture.
- Everyday life.
- Ancient warfare.
- Religious practices.
- Languages.
- Cultural customs.
- Marriage.
- Inheritance.
- Ancient laws.
- Temple practices.
- Sacrifices.
- Education.
- Architecture.
- Transportation.

Link each topic to supporting historical sources and relevant Bible passages.

Integrate historical context into the main reader and exploration experience.

Avoid unsupported generalizations about ancient civilizations.

---

# 16. BIBLICAL ARCHAEOLOGY

Build an interactive archaeological evidence explorer.

Include verified artifacts, inscriptions, and archaeological sites.

Initial research subjects:

- Dead Sea Scrolls.
- Tel Dan Stele.
- Merneptah Stele.
- Sennacherib Prism.
- Hezekiah's Tunnel.
- Pilate Stone.
- Cyrus Cylinder.
- Ketef Hinnom silver scrolls.
- Siloam Inscription.

Each entry should include:

- Name.
- Description.
- Approximate date.
- Discovery location.
- Historical background.
- Archaeological significance.
- Biblical relationships.
- Scholarly limitations.
- Sources.
- Legally usable images where available.

Classify archaeological relationships as:

Direct attestation.

Contextual corroboration.

Possible association.

Disputed identification.

No established connection.

Never claim archaeology proves more than the actual evidence supports.

---

# 17. PROPHECY EXPLORER

Build a comprehensive prophetic Scripture research tool.

Connect passages from:

Isaiah.

Jeremiah.

Ezekiel.

Daniel.

Zechariah.

Other prophetic books.

The Gospels.

The Epistles.

Revelation.

## Required features

- Prophecy profiles.
- Original historical setting.
- Related passages.
- New Testament references.
- Historical interpretations.
- Traditional Christian interpretations.
- Jewish interpretations where relevant.
- Theological debates.
- Supporting citations.

## Revelation Explorer

Provide a dedicated visual research experience.

Allow users to study:

- Symbols.
- Visions.
- Beasts.
- Kingdoms.
- Seals.
- Trumpets.
- Bowls.
- Millennium.
- New Heaven and New Earth.

Show relevant connections to Daniel, Ezekiel, Isaiah, Zechariah, and other biblical writings.

Include appropriately sourced explanations of:

Preterist interpretation.

Historicist interpretation.

Futurist interpretation.

Idealist interpretation.

Do not falsely present disputed prophetic interpretations as established facts.

Do not assign unsupported dates to future prophetic events.

---

# 18. FOUR-GOSPEL COMPARISON

Build an interactive Gospel Harmony experience.

Compare:

Matthew.

Mark.

Luke.

John.

Support:

- Parallel accounts.
- Event selection.
- Side-by-side reading.
- Shared details.
- Unique details.
- Historical context.
- Related locations.
- Related timeline events.
- Direct Scripture navigation.

Examples:

Jesus' baptism.

Feeding the five thousand.

Triumphal entry.

Last Supper.

Crucifixion.

Resurrection accounts.

Use verified parallel passage mappings.

Do not invent relationships or erase textual differences.

---

# 19. ORIGINAL BIBLICAL LANGUAGES

Implement advanced language study.

Support:

Biblical Hebrew.

Biblical Aramaic.

Koine Greek.

## Features

- Original script.
- Transliteration.
- Lemmas.
- Morphology.
- Definitions.
- Grammatical information.
- Occurrence searching.
- Concordance.
- Word usage.
- Original language comparisons.
- Interlinear presentation where reliable licensed alignments are available.

Use authoritative, reusable datasets.

Verify individual dataset licenses.

Do not invent linguistic information.

Do not assume Strong's numbers alone provide complete grammatical analysis.

Explain words according to context rather than relying exclusively on etymology.

---

# 20. ANCIENT MANUSCRIPT EXPLORER

Build a research section covering biblical textual transmission.

Include:

Dead Sea Scrolls.

Masoretic Text.

Septuagint.

Major Greek New Testament manuscripts.

Early biblical translations.

Important textual variants.

Each manuscript profile should include:

- Manuscript identity.
- Estimated date.
- Language.
- Contents.
- Historical background.
- Relevant passages.
- Important textual differences where documented.
- Sources.

Use authentic textual data.

Do not fabricate manuscript readings.

Only bundle manuscript images when redistribution is permitted.

Distinguish original manuscripts, manuscript copies, critical editions, and modern translations.

---

# 21. BIBLICAL CANON AND ANCIENT WRITINGS

The default Bible reader should use the Protestant 66-book canon.

Create an educational system for comparing biblical traditions.

Include:

Jewish Tanakh.

Protestant Bible.

Catholic Bible.

Eastern Orthodox traditions.

Ethiopian Orthodox traditions.

Explain differences accurately.

## Ancient writings

Provide educational information about:

1 Enoch.

2 Enoch.

3 Enoch.

Jubilees.

Tobit.

Judith.

Wisdom of Solomon.

Sirach.

Baruch.

1 and 2 Maccabees.

Relevant early Christian writings.

Distinguish canonical Scripture from additional historical literature according to the selected tradition.

## Book of Enoch explorer

Include:

- Composition history.
- Second Temple Jewish context.
- Manuscript evidence.
- Connections to Jude.
- Watchers traditions.
- Historical influence.
- Canonical differences.
- Relevant scholarly debates.

Do not describe these writings inaccurately as universally hidden, suppressed, or removed books.

Only provide full texts where legal distribution rights are established.

---

# 22. CHURCH HISTORY

Build an interactive timeline covering major developments in Christianity.

Topics include:

Apostolic Christianity.

Early Christian communities.

Roman persecution.

Early Christian writings.

Church councils.

Doctrinal controversies.

Canon formation.

Major Bible translations.

Medieval Christianity.

Eastern and Western Christianity.

The Reformation.

The King James Bible.

Modern biblical scholarship.

Modern Christianity.

Use sourced historical information.

Distinguish historical evidence from denominational interpretations.

---

# 23. AI BIBLE RESEARCH ASSISTANT

Implement an intelligent Bible study assistant that works with the Scripture Atlas knowledge database.

This must not be a generic chatbot that invents verses or historical sources.

## Capabilities

The assistant should answer questions such as:

"What prophets were alive during Isaiah's ministry?"

"How does Genesis connect to Revelation?"

"What was happening in Babylon during the exile?"

"Explain the historical setting of Daniel."

"Show every biblical reference to Moses."

"What are the major interpretations of Revelation 13?"

"What archaeological evidence exists for King David?"

"How is Enoch connected to Jude?"

"Compare Matthew and Luke's genealogies."

"What Greek words are important in John 1?"

## Answer modes

Simple.

Detailed.

Scholarly.

## AI research architecture

Implement retrieval-grounded responses.

Search verified Scripture Atlas records before generating factual explanations.

Validate Bible citations against the installed biblical database.

Allow users to open cited passages.

Identify relevant historical sources.

Never invent source citations.

Clearly distinguish source content from generated explanation.

Acknowledge insufficient evidence.

Explain disagreements when appropriate.

## AI connection requirements

Use a supported AI provider through a secure architecture.

Do not place production API secrets directly in the APK.

For a personal development configuration, allow a clearly labeled, user-controlled provider configuration only if appropriate security and risks are documented.

For public distribution, use a secure backend or another defensible production architecture.

Do not establish paid cloud infrastructure without authorization.

Build the complete Android AI interface and integration layer.

If an external AI credential or service is needed, identify the exact required configuration.

Do not simulate successful AI responses.

Ordinary Bible reading and exploration must remain functional without AI access.

---

# 24. READING PLANS AND PERSONAL STUDY

Include:

- Chronological reading plan.
- Genesis-to-Revelation plan.
- New Testament plan.
- Gospel reading plan.
- Bible-in-one-year plan.
- Custom reading plans.
- Thematic reading plans.
- Reading progress.
- Personal notes.
- Bookmarks.
- Highlights.
- Research collections.
- Recently viewed passages.

Allow users to organize saved information into custom collections.

Example collection:

"Daniel and Revelation Study"

The collection could contain:

- Scripture passages.
- Notes.
- Timeline events.
- Historical sources.
- Archaeological entries.
- Saved connections.

Support exporting research collections with source citations.

---

# 25. AUDIO BIBLE

Implement Android text-to-speech support.

Features:

- Read chapter.
- Pause.
- Resume.
- Adjust speed.
- Move between verses.
- Continue to next chapter.
- Highlight spoken verses where technically feasible.

Use installed Android speech engines.

Handle missing voices gracefully.

Provide an option for downloaded speech voices when supported.

Do not bundle copyrighted audiobook recordings without permission.

---

# 26. INTERACTIVE LEARNING

Create educational features.

Examples:

- Identify biblical books.
- Place events in chronological order.
- Identify biblical locations.
- Match historical figures with events.
- Biblical genealogy quizzes.
- Scripture memorization.
- Flashcards.
- Topic-based learning.

Create an optional age-appropriate family learning experience.

Avoid unnecessary personal data collection, especially for children.

Do not require social accounts for basic learning.

---

# 27. UNIVERSAL SEARCH

Create one search system across installed application content.

Search:

Scripture.

Books.

People.

Places.

Historical events.

Topics.

Prophecies.

Artifacts.

Manuscripts.

Original language words.

Church history.

Saved notes.

Support:

- Exact Bible references.
- Abbreviations.
- Keywords.
- Category filters.
- Search history.
- Relevant suggestions.
- Result highlighting.
- Direct navigation.

Index large datasets efficiently.

Do not search only hardcoded examples.

Do not show results for nonexistent records.

---

# 28. COMPLETE DATABASE ARCHITECTURE

Design a normalized biblical knowledge database before implementing data-dependent functionality.

Use Room and SQLite for the Android application.

Create entities covering:

BibleTranslation.

BibleBook.

BibleChapter.

BibleVerse.

CrossReference.

BookConnectionAggregate.

HistoricalEvent.

HistoricalPeriod.

TimelineSpan.

HistoricalPerson.

PersonRelationship.

GeographicLocation.

HistoricalBoundary.

BiblicalJourney.

JourneyWaypoint.

ArchaeologicalArtifact.

Manuscript.

ManuscriptReading.

OriginalLanguageLemma.

WordOccurrence.

Morphology.

GospelParallel.

ProphecyRelationship.

BiblicalTheme.

ThemeReference.

HistoricalSource.

SourceCitation.

DataProvenance.

CanonTradition.

CanonBookMembership.

ChurchHistoryEvent.

Bookmark.

Highlight.

PersonalNote.

StudyCollection.

ReadingPlan.

ReadingProgress.

AppPreferences.

AIConversation.

ContentPackage.

ContentPackageVersion.

## Database principles

All primary entities require stable IDs.

Bible references must resolve accurately.

Use foreign keys.

Use indexed relationships.

Support many-to-many relationships.

Support alternative names.

Support uncertainty metadata.

Do not force disputed events into exact dates.

Use explicit historical year-conversion rules for dates crossing BC/AD boundaries.

Keep imported reference data separate from user-created notes.

Support schema migrations.

Prevent dataset updates from erasing personal content.

Precompute expensive graph aggregations.

Use appropriate SQLite full-text indexes.

Avoid introducing unnecessary database infrastructure.

---

# 29. DATA ACQUISITION AND VALIDATION

Codex must create a reproducible data acquisition and import system.

Research reputable sources for:

Bible text.

Cross-references.

Historical chronology.

People and genealogy.

Geographic locations.

Original languages.

Archaeological information.

Manuscripts.

Church history.

## Mandatory rules

Never manufacture missing data.

Never use fabricated AI-generated quotations as biblical text.

Never claim a dataset is complete when only a subset is installed.

Use actual source licenses.

Maintain source attribution.

Record dataset versions.

Verify downloaded file integrity.

Validate imported relationships.

Provide useful import failure reports.

Implement a source manifest.

## Data completeness dashboard

Create a development-only report displaying:

- Number of Bible books imported.
- Number of chapters.
- Number of verses.
- Number of cross-references.
- Number of historical events.
- Number of people.
- Number of relationships.
- Number of locations.
- Number of mapped journeys.
- Number of archaeology records.
- Number of language records.
- Number of sourced interpretations.
- Number of incomplete datasets.

The report must use actual database counts.

This is important because a visually finished application can still contain incomplete information.

---

# 30. CONTENT ACCURACY AND THEOLOGICAL INTEGRITY

Scripture Atlas must be historically responsible.

Maintain clear distinctions between:

1. Direct biblical text.
2. Indexed textual references.
3. Explicit historical evidence.
4. Archaeological evidence.
5. Traditional religious beliefs.
6. Scholarly interpretations.
7. Denominational interpretations.
8. Speculative theories.

Each research entry must provide appropriate source information.

Do not invent consensus.

Do not present contested claims as undisputed facts.

The application should be Christian-oriented without misrepresenting other traditions.

The app should support meaningful theological exploration rather than promoting unsupported certainty.

Give users tools to investigate competing interpretations and their supporting evidence.

---

# 31. OFFLINE-FIRST FUNCTIONALITY

The following must function without an internet connection:

- Complete installed Bible.
- Book selection.
- Chapter navigation.
- Verse reading.
- Bible search.
- Bookmarks.
- Notes.
- Reading history.
- Installed biblical timeline.
- Installed cross-reference graph.
- Installed historical records.
- Installed genealogical information.
- Installed thematic relationships.
- Installed offline maps.
- Reading plans.
- Saved research.

AI requests and optional online map services may require internet access.

Display accurate online/offline indicators.

Never block core navigation while attempting a network request.

Provide a local content-package system.

Support optional dataset updates without destroying personal records.

---

# 32. PERFORMANCE REQUIREMENTS

Optimize the application for a modern Pixel device.

Use:

- Lazy loading.
- Indexed database queries.
- Appropriate background processing.
- Caching.
- Efficient Compose state management.
- Responsive graph rendering.
- Optimized timeline rendering.
- Appropriate image caching.
- Memory-conscious content loading.
- Efficient navigation state restoration.

Never load hundreds of thousands of graph edges into one visible frame.

Avoid unnecessary main-thread processing.

Handle large biblical datasets without freezing the UI.

Ensure long chapters scroll smoothly.

Support standard Android lifecycle behavior.

Avoid excessive battery consumption.

---

# 33. SECURITY AND PRIVACY

Core functionality must not require an account.

Store personal notes locally by default.

Do not collect unnecessary personal information.

Do not request location permission merely to display historical maps.

Do not embed production credentials in application code.

If optional account synchronization is implemented:

- Use secure authentication.
- Isolate each user's records.
- Handle synchronization conflicts.
- Support data deletion.
- Maintain offline access.
- Document external dependencies.

Do not deploy paid infrastructure without approval.

Do not publish personal data or repository contents.

---

# 34. PROJECT ORGANIZATION

Create a maintainable local project.

Suggested structure:

ScriptureAtlas/
- AGENTS.md
- README.md
- PRODUCT_SPEC.md
- ARCHITECTURE.md
- DEVELOPMENT_PLAN.md
- DEVELOPMENT_STATUS.md
- DATABASE_SCHEMA.md
- DATA_SOURCES.md
- TESTING.md
- KNOWN_LIMITATIONS.md
- app/
- core/
- data/
- features/
- tools/
- docs/
- backups/

Adapt the structure to an appropriate Android Gradle project.

Do not create unnecessary modules merely for organizational appearance.

## Permanent Codex instructions

Create AGENTS.md.

It must instruct Codex to:

- Follow PRODUCT_SPEC.md.
- Preserve previously working features.
- Investigate errors before changing code.
- Run relevant tests.
- Maintain architectural consistency.
- Avoid fabricated biblical information.
- Maintain source attribution.
- Never claim unexecuted tests passed.
- Avoid introducing unnecessary cloud dependencies.
- Maintain accurate progress tracking.
- Continue from documented checkpoints.

## Development status

Maintain DEVELOPMENT_STATUS.md.

For every feature, record:

NOT STARTED.

IN PROGRESS.

IMPLEMENTED.

TESTED.

BLOCKED.

VERIFIED ON DEVICE.

Do not mark a feature VERIFIED unless there is actual supporting evidence.

Record test commands and results.

---

# 35. LOCAL VERSION PROTECTION

This project will not use GitHub or a remote repository.

Protect the working project using local recoverable checkpoints.

If local Git is already installed, it may be used privately without creating a remote repository.

Do not require GitHub.

If local Git is unavailable, create versioned local project snapshots using standard Windows-compatible tools.

Save snapshots before major architectural changes.

Do not include downloaded caches, build output, or unnecessary large files in snapshots.

Protect any local secrets.

Maintain a recovery procedure.

Do not overwrite known-good work without a recoverable checkpoint.

---

# 36. AUTONOMOUS DEVELOPMENT PROCESS

Work through the application systematically.

Do not stop after creating basic project scaffolding.

Do not stop after designing the home screen.

Do not declare the application complete simply because it compiles.

Implement the complete requested product to the extent supported by available datasets, development tools, and authorized external services.

Use the following internal development stages.

## STAGE 1 — Foundation

Create:

- Android project.
- Dependency configuration.
- Design system.
- Navigation.
- Project documentation.
- Local database architecture.
- Baseline tests.

Acceptance:

Application builds and opens successfully.

## STAGE 2 — Complete Bible

Implement:

- Actual Bible dataset.
- Book navigation.
- Chapter reader.
- Verse selection.
- Search.
- Bookmarks.
- Notes.
- Reading preferences.

Acceptance:

The installed Bible can be read and searched offline.

## STAGE 3 — Timeline

Implement:

- Historical chronology data.
- Book timelines.
- Overlapping events.
- Zooming.
- Filters.
- Source information.

Acceptance:

Users can explore supported biblical chronology interactively.

## STAGE 4 — Scripture Connections

Implement:

- Actual cross-reference dataset.
- Book aggregation.
- Network visualization.
- Book relationships.
- Verse relationships.
- Find the Connection.

Acceptance:

Every displayed relationship links to actual underlying records.

## STAGE 5 — Historical Knowledge

Implement:

- People.
- Genealogies.
- Historical events.
- Ancient civilizations.
- Historical context.
- Time Machine.

Acceptance:

Related historical entities connect correctly to Scripture.

## STAGE 6 — Geography

Implement:

- Historical maps.
- Locations.
- Ancient boundaries.
- Biblical journeys.
- Geographic search.

Acceptance:

Map features navigate to actual biblical and historical records.

## STAGE 7 — Advanced Research

Implement:

- Prophecy Explorer.
- Gospel comparison.
- Biblical themes.
- Archaeology.
- Original languages.
- Manuscripts.
- Canon studies.
- Church history.

Acceptance:

Every implemented research record is grounded in actual source material.

## STAGE 8 — AI and Learning

Implement:

- AI assistant interface.
- Retrieval-grounded research.
- Citation validation.
- Reading plans.
- Quizzes.
- Audio.
- Personal collections.
- Study export.

Acceptance:

All locally available features work, and externally dependent services function when legitimately configured.

## STAGE 9 — Final Visual Design

Refine the entire application.

Add:

- Religious artwork.
- Historical illustrations.
- Consistent iconography.
- Polished transitions.
- Responsive layouts.
- Accessible typography.
- Finished empty states.
- Professional app branding.

Acceptance:

The application feels visually coherent and suitable for public use.

## STAGE 10 — Testing and Device Deployment

Perform:

- Automated tests.
- Integration testing.
- Performance verification.
- Database validation.
- Offline testing.
- Navigation testing.
- Accessibility checks.
- Actual device installation.
- Real-device troubleshooting.

Acceptance:

The application is genuinely operational on the connected Android phone.

---

# 37. TESTING REQUIREMENTS

Create automated tests covering:

## Bible

Canonical book ordering.

Chapter navigation.

Verse validity.

Search.

Reference parsing.

Translation data integrity.

## Timeline

Date calculations.

BC/AD boundaries.

Overlapping periods.

Unknown dates.

Disputed dates.

Filtering.

## Connections

Cross-reference validity.

Book-level aggregation.

Relationship counts.

Connection filtering.

Graph navigation.

## History

Historical record relationships.

Person identity handling.

Genealogical relationships.

Source links.

## Personal data

Bookmarks.

Notes.

Highlights.

Reading progress.

Settings.

Database migrations.

## AI

Bible citation validation.

Missing source handling.

Network error handling.

Credential configuration states.

## UI

Navigation.

Dark mode.

Light mode.

Large text.

Portrait layout.

Landscape layout.

Tablet layout.

System insets.

Screen restoration.

## Offline

Bible reading.

Search.

Timeline.

Graph exploration.

Bookmarks.

Notes.

Personal collections.

Run actual tests.

Fix failures.

Do not simply mark broken tests as ignored.

Do not remove working tests to make a build pass.

---

# 38. ANDROID BUILD AND DEPLOYMENT

Codex must handle the local Android build workflow.

Use the installed Android SDK and Gradle wrapper.

On Windows, use the Gradle wrapper commands appropriate to the project.

Examples:

`.\gradlew.bat :app:assembleDebug`

`.\gradlew.bat :app:testDebugUnitTest`

Run instrumentation tests where a connected Android device or emulator is available.

Do not assume a successful compilation proves all features work.

## Physical device deployment

Primary target:

Google Pixel 10 Pro XL.

Use Android Debug Bridge when available.

Detect connected devices.

If the phone is authorized and connected:

1. Build the current application.
2. Verify the APK exists.
3. Install the APK.
4. Launch the application.
5. Monitor relevant logs.
6. Identify crashes.
7. Correct errors.
8. Rebuild.
9. Reinstall.
10. Verify core functionality.

Use Android Studio's Run functionality when appropriate.

If USB debugging or wireless pairing requires my action, provide the exact steps.

Do not repeatedly ask for information already established.

If the physical device is unavailable, use an Android emulator and clearly distinguish emulator verification from real-device verification.

## Final outputs

Provide:

Working Android project.

Debug APK.

Relevant test results.

Installation instructions.

Release build configuration.

Release-readiness report.

Do not automatically publish the application.

Do not create or use release-signing credentials without explaining their importance and obtaining necessary authorization.

---

# 39. REGRESSION PREVENTION

Every significant new feature must preserve working functionality.

Before making a major change:

- Inspect dependencies.
- Identify affected components.
- Create a local checkpoint.
- Implement the change.
- Run relevant tests.
- Run broader regression tests.
- Resolve failures.
- Update development status.

Do not repeatedly redesign foundational components without a clear technical justification.

Do not replace working functionality with simplified demonstrations.

Do not delete features to avoid fixing integration problems.

---

# 40. COMPLETION CRITERIA

The application is considered functionally complete only when the requested features are genuinely implemented and verified.

Maintain an explicit checklist covering:

- [ ] Native Android application
- [ ] Original Scripture Atlas branding
- [ ] Complete Bible reader
- [ ] All 66 biblical books
- [ ] Actual biblical text
- [ ] Offline Scripture search
- [ ] Verse selection
- [ ] Bookmarks and notes
- [ ] Interactive historical timeline
- [ ] Overlapping biblical chronology
- [ ] Biblical History Time Machine
- [ ] Cross-reference network
- [ ] Verse-level connections
- [ ] Find the Connection feature
- [ ] Biblical theme tracking
- [ ] Historical encyclopedia
- [ ] People profiles
- [ ] Genealogical explorer
- [ ] Historical maps
- [ ] Biblical journeys
- [ ] Four-Gospel comparison
- [ ] Prophecy Explorer
- [ ] Revelation Explorer
- [ ] Archaeological evidence explorer
- [ ] Hebrew language tools
- [ ] Aramaic language tools
- [ ] Greek language tools
- [ ] Manuscript explorer
- [ ] Biblical canon explorer
- [ ] Book of Enoch educational content
- [ ] Church history timeline
- [ ] AI Bible research assistant
- [ ] Grounded source citations
- [ ] Reading plans
- [ ] Personal research collections
- [ ] Study export
- [ ] Audio Bible functionality
- [ ] Interactive quizzes
- [ ] Family learning mode
- [ ] Dark and light themes
- [ ] Religious and historical artwork
- [ ] Offline core functionality
- [ ] Data-source attribution
- [ ] Automated testing
- [ ] Android build verification
- [ ] Installation on physical phone
- [ ] Device functionality verification
- [ ] Release preparation

Do not check features that merely have placeholder screens.

If a required dataset cannot legally or technically be acquired, identify that limitation and implement as much genuine functionality as possible without fabricating information.

External service dependencies must be clearly distinguished from local functionality.

---

# 41. HOW CODEX MUST REPORT PROGRESS

After completing a meaningful development stage, update the persistent project status.

Report:

1. Features implemented.
2. Actual build results.
3. Actual automated test results.
4. Verified functionality.
5. Remaining functionality.
6. External blockers.
7. Next development objective.

Avoid lengthy discussions about routine implementation decisions.

Focus on producing working software.

Do not repeatedly request approval for ordinary development details.

Ask when necessary for:

- Credentials.
- External account authorization.
- Paid infrastructure.
- Unavailable licensed materials.
- Device permissions.
- Release signing.
- Publishing decisions.

When the current execution session ends, preserve all information needed to resume development from the same point.

The next Codex session must be able to read DEVELOPMENT_STATUS.md and continue without starting over.

Do not promise work will continue in the background.

---

# 42. FINAL USER EXPERIENCE

The application should support this complete journey.

I open Scripture Atlas on my Pixel 10 Pro XL.

The application displays a beautiful home screen inspired by biblical history.

I select the Book of Daniel.

I read Chapter 7.

I tap a verse describing Daniel's vision.

I select Explore.

The application displays:

Related Scripture.

Historical context.

Associated kingdoms.

Relevant biblical people.

Timeline information.

Connections to Revelation.

Aramaic language information.

Scholarly interpretations.

I select Revelation.

I view actual supporting passages.

I compare interpretations.

I open the historical timeline.

I inspect relevant historical periods.

I explore associated ancient geography.

I save the passages and my notes into a research collection.

I return to Daniel 7 at the exact verse where I started.

All navigation works.

All installed historical information comes from identifiable sources.

All biblical quotations are genuine.

All visualizations respond to interaction.

My notes remain saved after closing the application.

The core Bible remains accessible without internet.

If AI is configured, I can ask additional research questions and inspect validated citations.

This experience must feel coherent, polished, responsive, and intuitive.

---

# 43. FINAL ENGINEERING DIRECTIVE

You are responsible for developing Scripture Atlas from concept into an operational Android application.

Use the complete product architecture and requirements above.

Begin by examining the local development environment.

Create the project if it does not already exist.

Establish the permanent product specification and Codex project instructions.

Implement the database foundation.

Build the application.

Acquire and validate legitimate biblical datasets.

Develop the interactive features.

Integrate research functionality.

Apply the distinctive historical and religious visual design.

Run automated tests.

Fix compilation and runtime errors.

Build an installable APK.

Install and verify the application on my Android phone when it is connected and authorized.

Do not stop after producing a mockup.

Do not stop after producing architecture documents.

Do not stop after creating a basic Bible reader.

Do not silently remove features from the product specification.

Do not report success based only on compilation.

Continue through the development stages within the available execution environment, preserving progress for subsequent sessions when necessary.

Maintain high standards of accuracy, usability, code quality, visual design, and historical integrity.

The desired result is a complete, beautiful, genuinely functional Christian Bible exploration application.

**BEGIN DEVELOPING SCRIPTURE ATLAS NOW.**