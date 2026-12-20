# SCRIPTURE ATLAS
## COMPLETE APPLICATION UPGRADE — MASTER CODEX INSTRUCTIONS

### ROLE AND PRIMARY OBJECTIVE

You are the principal Android engineer, software architect, biblical research specialist, historical data engineer, UX/UI designer, database architect, and quality assurance engineer responsible for upgrading the existing Scripture Atlas application.

Your assignment is to transform the existing working application into a premium, comprehensive, interactive biblical research and exploration platform.

**Do not create a new application or replace the existing project.**

Inspect the existing codebase, preserve working functionality, and implement the complete approved upgrade specification.

The finished application must provide an exceptional experience for everyday Bible readers and advanced biblical students.

It must connect Scripture, history, people, geography, archaeology, prophecy, languages, manuscripts, and theological interpretations into one interconnected research environment.

The application must be genuinely functional.

Do not create decorative controls that do nothing, fabricated research content, disconnected demonstration screens, or features that only appear complete.

Implement the underlying databases, interaction logic, navigation, data import systems, and automated testing required to make the application operational.

---

# 1. DEVELOPMENT ENVIRONMENT AND RESTRICTIONS

Development environment:

- Windows computer.
- Codex as the primary development agent.
- Android Studio installed locally.
- Existing Scripture Atlas Android project.
- Google Pixel 10 Pro XL as the primary physical testing device.

Do not require:

- GitHub.
- Google AI Studio.
- Cloud development environments.
- Paid cloud infrastructure.
- Subscription-based APIs.
- Recurring service fees.
- Commercial mapping subscriptions.
- Unauthorized copyrighted content.
- Mandatory user accounts.

Use Android Studio, the installed Android SDK, Gradle, and ADB as appropriate.

Keep the application native Android.

Prefer the existing Kotlin and Jetpack Compose architecture.

Use Room, SQLite, DataStore, Kotlin Coroutines, and other appropriate Android libraries.

Do not introduce unnecessary frameworks or dependencies.

## Preservation requirements

Before changing anything:

1. Inspect the complete existing project.
2. Identify implemented screens and functionality.
3. Inspect the existing database and assets.
4. Determine the current application architecture.
5. Identify existing tests.
6. Execute a baseline build.
7. Record current compilation and test results.
8. Create a recoverable local backup or checkpoint.
9. Preserve existing application data.
10. Create an upgrade implementation plan.

Do not remove working functionality to simplify development.

Use database migrations to preserve existing bookmarks, notes, reading progress, and settings.

Do not assume the existing project uses a particular package name or directory structure without inspecting it.

Maintain a permanent `DEVELOPMENT_STATUS.md` file describing implementation progress, actual verification results, and outstanding work.

---

# 2. PRODUCT EXPERIENCE AND DESIGN PHILOSOPHY

Scripture Atlas should feel like an interactive biblical history museum combined with a premium modern Bible.

The application should be beautiful, educational, accurate, and easy to navigate.

The primary design principle is:

**SIMPLE BY DEFAULT. ADVANCED WHEN REQUESTED.**

Everyday readers should see clear explanations and intuitive interfaces.

Advanced users should be able to expand deeper tools for historical research, original languages, manuscripts, textual criticism, and theological interpretation.

Do not divide these experiences into separate applications.

Maintain seamless navigation between Scripture and research tools.

## Visual identity

Preserve and improve the existing Christian-inspired appearance.

Use:

- Deep midnight navy.
- Warm parchment.
- Antique gold.
- Forest green.
- Sandstone.
- Muted terracotta.
- Classical serif typography.
- Historical illustrations.
- Religious artwork.
- Appropriate Christian symbols.

Avoid:

- Purple-dominant interfaces.
- Generic glassmorphism.
- Excessive transparency.
- Neon colors.
- Futuristic dashboard aesthetics.
- Visually crowded layouts.

The desired appearance is elegant, historically inspired, and professionally designed.

## Christian artwork

Appropriate visual elements include:

- Crosses.
- Open Bibles.
- Doves.
- Scrolls.
- Olive branches.
- Ancient Jerusalem.
- Biblical landscapes.
- Historical religious paintings.
- Christian architectural details.
- Ancient manuscript imagery.

Use original illustrations, locally created vector artwork, public-domain images, or appropriately licensed assets.

Do not bundle copyrighted religious artwork without permission.

Historical reconstructions and artistic depictions must be clearly distinguished from authentic historical photographs or archaeological evidence.

## Navigation

Maintain five primary navigation destinations:

**Home | Bible | Explore | Study | Library**

Use meaningful Christian-inspired icons.

Suggested iconography:

- Home: a small church or house with a subtle cross.
- Bible: an open book.
- Explore: a compass or illuminated navigation symbol.
- Study: a cross, lamp, or scroll.
- Library: a manuscript or bookmark.

All icons must have accessible labels.

Use immersive full-screen experiences for the Timeline, Connections Explorer, and Biblical Atlas.

Provide clear back navigation.

Prevent overlap with Android system navigation.

---

# 3. COMPLETE BIBLE TRANSLATION LIBRARY

Upgrade the Bible reader to support multiple locally installed translations.

## Required translations

Research, verify licensing, acquire, and import the following specific editions where legally permitted:

1. Berean Standard Bible (BSB).
2. King James Version (KJV).
3. World English Bible (WEB).
4. American Standard Version (ASV).
5. Young's Literal Translation (YLT).

All imported texts must come from authentic, identifiable sources.

Prefer structured formats such as USFM, USX, OSIS, or properly formatted verse-level files.

Do not generate biblical text using AI.

Verify translation completeness and exact source editions.

Different editions may have differences in verse numbering, headings, and textual traditions.

Preserve these distinctions.

## NIV and other copyrighted translations

Investigate the legal availability of:

- NIV.
- NKJV.
- ESV.
- NASB.
- NLT.

If a translation requires a paid subscription, unavailable licensing agreement, or additional copyright permission that has not been granted, **do not include that translation**.

Do not download or convert unauthorized copyrighted PDFs into the application database.

Do not scrape protected Bible websites.

Do not generate approximate NIV wording.

The application architecture should support adding additional properly licensed translations later without rewriting the Bible reader.

## Translation library features

Implement:

- Translation selection.
- Downloaded/installed translation management.
- Edition information.
- Translation descriptions.
- Offline reading.
- Per-translation Scripture search.
- Book and chapter navigation.
- Personal default translation.
- Reading preferences.
- Proper copyright or licensing attribution.

Preserve existing bookmarks across translation changes using stable canonical verse identifiers.

---

# 4. VERSE COMPARISON STUDIO

Create a premium Scripture comparison interface.

Users must be able to select any Bible verse and immediately see that verse in every installed translation.

Example:

**John 3:16**

Display individual translation cards for:

KJV, BSB, WEB, ASV, and YLT.

Use the actual wording from each installed translation.

## Required functionality

- Compare an individual verse.
- Compare verse ranges.
- Compare complete chapters.
- Display translations simultaneously.
- Select which translations appear.
- Reorder translation cards.
- Highlight wording differences.
- Show translation names and editions.
- Open verses in their original chapter context.
- Copy or share legally permitted text.
- Connect selected words to available original-language information.
- Preserve comparison settings.

On phones, use beautiful vertically stacked comparison cards.

On tablets, support side-by-side columns.

For chapter comparisons, implement synchronized navigation based on actual verse alignment.

Do not assume all editions have identical verse numbering.

## Difference highlighting

Create a text comparison engine that identifies wording differences.

Use appropriate diff algorithms.

Highlight changes without implying that every wording difference changes the theological meaning.

Allow users to disable highlighting.

Provide an explanation of how comparisons are calculated.

---

# 5. BIBLICAL TIMELINE 2.0 — COMPLETE REDESIGN

This is one of the application's primary signature features.

The existing timeline must receive a substantial visual and functional upgrade.

Replace simple charts with a sophisticated, immersive historical timeline.

## Required visual features

- Full-screen timeline.
- Horizontal scrolling.
- Pinch-to-zoom.
- Smooth animated navigation.
- Century and year labels.
- BC/BCE and AD/CE notation.
- Clearly differentiated historical tracks.
- Visually prominent event markers.
- Historical illustrations.
- Expandable event cards.
- Category filtering.
- Search.
- Timeline reset.
- Jump-to-date controls.
- Portrait and landscape support.

Timeline labels must remain readable.

Avoid overlapping labels.

Use intelligent clustering and density management.

Support zoom levels suitable for viewing entire historical eras or individual decades.

## Timeline tracks

Implement separate selectable layers for:

**Biblical Books**

Display the historical periods described by each book.

Separately display estimated composition dates.

**Biblical People**

Display estimated lifetimes and documented periods of activity.

**Kings and Rulers**

Display historical reigns.

**Prophets and Apostles**

Display ministry periods.

**Kingdoms and Empires**

Display historical periods of political influence.

**Major Events**

Display significant biblical and historical events.

**Biblical Journeys**

Display important travel periods and associated events.

Users must be able to enable or disable individual tracks.

## Biblical people

Include major figures throughout Scripture, such as:

Abraham, Sarah, Isaac, Jacob, Joseph, Moses, Aaron, Miriam, Joshua, Ruth, Samuel, Saul, David, Solomon, Elijah, Elisha, Isaiah, Jeremiah, Ezekiel, Daniel, Esther, Ezra, Nehemiah, Mary, Joseph, John the Baptist, Jesus, Peter, James, John, Paul, Barnabas, Timothy, and Luke.

Expand the dataset with additional sourced figures.

Never invent exact birth and death years.

Use estimated date ranges and confidence levels.

Clearly distinguish a person's estimated lifetime from their documented ministry or activities.

## Major historical events

Include important events from across biblical history.

Examples:

- Creation narratives, without fabricated calendar dates.
- Flood traditions.
- Abraham's covenant.
- Joseph in Egypt.
- The Exodus.
- Sinai.
- Settlement and conquest traditions.
- Saul becoming king.
- David's reign.
- Solomon's Temple.
- Division of Israel and Judah.
- Assyrian conquest.
- Babylonian destruction of Jerusalem.
- Exile.
- Return from exile.
- Second Temple construction.
- Birth of Jesus.
- Baptism of Jesus.
- Crucifixion.
- Resurrection accounts.
- Pentecost.
- Paul's conversion.
- Paul's missionary journeys.
- Jerusalem Council.
- Destruction of Jerusalem in AD 70.

Use historically defensible date estimates.

Never treat theological claims, historical estimates, and independently documented events as equivalent evidence.

## Event interactions

Selecting an event opens a detail panel containing:

- Event title.
- Date or estimated date range.
- Historical explanation.
- Related biblical passages.
- People involved.
- Associated locations.
- Contemporary rulers.
- Related books.
- Supporting sources.
- Dating uncertainty.
- View on Map.
- View Connections.
- Save Event.

Use actual relationships from the biblical knowledge database.

---

# 6. BIBLICAL HISTORY TIME MACHINE

Create a synchronized historical exploration system.

Users should be able to select a year, century, or date range.

The application identifies the people, events, rulers, books, and geographical context associated with that period.

## Example: AD 30

Display relevant information involving:

- Jesus' ministry and the relevant Gospel chronology.
- Pontius Pilate.
- Tiberius.
- Contemporary religious leadership.
- Relevant biblical passages.
- Important locations.
- Events within the selected date range.

## Example: 600 BC

Display relevant information involving:

- Babylon.
- Judah.
- Jeremiah.
- Ezekiel where chronologically appropriate.
- Historical events.
- Geographic context.
- Related Scripture.

Use the same historical database as Timeline 2.0.

Do not create conflicting chronologies.

## Chronology uncertainty

Support:

- Established historical dates.
- Approximate dates.
- Traditional dates.
- Disputed dates.
- Multiple scholarly reconstructions.
- Unknown dates.

The Exodus chronology, patriarchal dates, Job's historical setting, and certain biblical composition dates require special care.

Do not display unsupported exact years.

---

# 7. WHO WAS ALIVE AT THE SAME TIME?

Create a dedicated feature for identifying biblical contemporaries.

When a user selects a biblical figure, display other people whose estimated lifetimes overlapped.

## Example: Paul

Show contemporaries associated with the early Christian period.

Distinguish between:

- Documented personal interactions.
- People mentioned together in Scripture.
- Probable contemporaries.
- People with overlapping estimated lifetimes but no documented interaction.

Allow comparisons between two people.

Display their lifetimes or activity periods on a shared timeline.

Use appropriate uncertainty calculations.

Do not claim two individuals met merely because they lived during the same period.

---

# 8. SCRIPTURE CONNECTIONS 2.0 — COMPLETE REDESIGN

The Connections Explorer is another signature feature.

Completely upgrade its visual presentation.

## Circular Bible network

Arrange all 66 biblical books around an interactive circle.

Maintain canonical ordering.

Clearly distinguish:

- Old Testament.
- New Testament.
- Biblical categories.

Display readable book labels around the circumference.

Do not use a tiny unreadable graph.

Provide an immersive full-screen mode.

## Connection graphics

Use elegant curved lines connecting biblical books.

Connection brightness or thickness should represent actual indexed relationship counts.

Use a restrained historical color palette.

Different relationship types may use different colors when their classifications are verified.

Examples:

- Indexed cross-references.
- Direct quotations.
- Parallel historical accounts.
- Shared people.
- Shared events.
- Thematic relationships.
- Prophetic interpretations.

Never classify an ordinary cross-reference as a quotation or prophecy without additional supporting evidence.

## Interactive functionality

Users must be able to:

- Select a book.
- Highlight its connections.
- Fade unrelated connections.
- Zoom.
- Pan.
- Search for books.
- Select two books.
- Inspect relationship counts.
- View connecting verses.
- Filter relationship types.
- Open connected Bible passages.
- Reset the graph.

Display all 66 books while allowing focused interaction.

Implement an accessible list-based alternative to the graph.

## Real data

Use verified cross-reference datasets.

Investigate the Cross References Data Project and its CC BY 4.0 licensing.

Import genuine verse-level connections.

Create book-level aggregates from those records.

Do not invent connections or relationship counts.

---

# 9. FIND THE CONNECTION

Upgrade the existing connection functionality.

Users should be able to select any two biblical books or passages and investigate how they connect.

Example:

**Genesis → Revelation**

The application searches actual indexed relationships and presents meaningful connection paths.

Display:

- Related passages.
- Intermediate biblical books.
- Relationship types.
- Source references.
- Ranked alternative paths.
- Relevant thematic connections where independently curated.

Every step must link to actual biblical verses.

Use a graph traversal algorithm suited to the dataset.

Avoid presenting mere graph connectivity as proof of a theological interpretation.

Allow saving interesting connection paths.

---

# 10. BIBLICAL ATLAS — NEW MAJOR FEATURE

Create a dedicated interactive geographical exploration experience.

This should be a major feature, not merely a button that opens an external map.

Place it within:

**Explore → Biblical Atlas**

Also provide contextual View on Map actions throughout Scripture Atlas.

## Main map experience

Implement:

- Free map navigation.
- Pan and zoom.
- Location search.
- Biblical location markers.
- Marker clustering.
- Historical event markers.
- Biblical person filters.
- Historical time filtering.
- Search results that zoom to locations.
- Historical journey overlays.
- Place detail panels.
- Related Scripture.
- Related events.
- Historical sources.
- Saved locations.

Users should be able to explore the map independently without first selecting a Bible verse.

## Map viewing modes

Provide legally available options for:

1. Geographic map.
2. Historical map.
3. Satellite imagery.
4. Hybrid satellite/map labels.
5. Historical overlays.

Satellite and hybrid viewing must only be offered when appropriate imagery can be accessed legally without violating the no-subscription requirement.

## Mapping engine

Prefer MapLibre or another suitable free and open-source map renderer.

Do not require Google Maps billing or a paid mapping service.

Verify the licenses and operating conditions of any imagery or tile provider.

A satellite imagery dataset being freely downloadable does not automatically mean its associated online map tile service is freely usable.

If legally usable, zero-required-cost embedded satellite imagery cannot be established, retain a functional geographic atlas using permitted data and provide an external Open in Google Earth or Google Maps action.

Do not create fake high-resolution satellite imagery.

## Biblical geographic database

Investigate OpenBible.info Bible Geocoding and other appropriately licensed geographic sources.

Import supported biblical place identifications.

Store:

- Ancient name.
- Modern name.
- Coordinates.
- Geographic region.
- Related passages.
- Historical period.
- Source citations.
- Identification confidence.
- Alternative proposed locations.
- Geographic extent when available.

A database location is not automatically archaeologically verified.

Classify locations appropriately:

- Well established.
- Probable.
- Traditional.
- Disputed.
- Unknown.

Do not place precise markers for unidentified locations.

Use regions or uncertainty indicators where appropriate.

---

# 11. THEN & NOW MAP COMPARISON

Create a feature comparing modern geography with historical reconstructions.

For supported places, users should be able to compare:

**Today**

Present-day terrain and geographic features.

**Historical Period**

Supported reconstructions of relevant ancient features.

Examples:

- Jerusalem in different historical periods.
- Ancient Jericho.
- Ephesus.
- Corinth.
- Other important archaeological sites.

Implement a layer-opacity slider where appropriate.

Historical city boundaries, roads, temples, and other reconstructed features must be sourced.

Label reconstructions clearly.

Do not claim an artistic reconstruction represents a verified aerial view of an ancient city.

---

# 12. BIBLICAL JOURNEYS

Create an interactive biblical journeys explorer.

Include sourced journeys associated with:

- Abraham.
- Jacob.
- Joseph and his family.
- Moses and the Exodus traditions.
- Joshua.
- David.
- Elijah.
- Jesus.
- Paul.

## Journey features

- Interactive route lines.
- Individual stops.
- Route selection.
- Tour playback.
- Next/previous stops.
- Historical dates when supportable.
- Related people.
- Associated Bible passages.
- Historical event connections.
- Zoom to location.
- Save journey.
- Timeline integration.

Distinguish documented stops from reconstructed paths.

Do not present the exact route of the Exodus or other disputed journeys as historically established.

Use different line styles for certain and uncertain route segments.

---

# 13. BIBLICAL PEOPLE AND GENEALOGY

Substantially expand the People Explorer.

Each important person should have a detailed profile containing:

- Name.
- Alternative names.
- Biblical references.
- Biography.
- Historical setting.
- Estimated lifetime.
- Period of activity.
- Major events.
- Family relationships.
- Related biblical books.
- Related locations.
- Historical evidence.
- Relevant illustrations.
- Source citations.

## Interactive genealogies

Implement zoomable family trees.

Support:

- Parents.
- Children.
- Spouses.
- Siblings.
- Ancestors.
- Descendants.
- Tribal relationships.
- Royal succession.

Include important genealogical relationships involving Adam, Noah, Abraham, Jacob, the twelve tribes, David, and Jesus.

Preserve differences between Matthew's and Luke's genealogical presentations.

Do not merge people merely because they share the same name.

## Visual design

Create premium illustrated biography pages.

Artwork depicting biblical people should be identified as artistic representation where appropriate.

Connect every person profile to the timeline, Scripture, map, events, genealogy, and relationship network.

---

# 14. HISTORICAL CONTEXT EXPLORER

Expand the application's biblical historical encyclopedia.

For relevant periods and places, provide sourced information about:

- Governments.
- Kings and rulers.
- Ancient economies.
- Trade.
- Currency.
- Agriculture.
- Cultural practices.
- Marriage customs.
- Inheritance.
- Religious institutions.
- Temples.
- Ancient law.
- Languages.
- Warfare.
- Architecture.
- Transportation.
- Everyday life.

Create a feature titled:

**What Else Was Happening?**

Selecting an event or historical period reveals significant contemporary developments elsewhere in the biblical world.

All results must respect dating uncertainty.

---

# 15. ARCHAEOLOGY AND HISTORICAL EVIDENCE

Expand the Archaeology Explorer.

Include research profiles for verified artifacts and archaeological sites.

Examples:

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

- Artifact or site name.
- Description.
- Estimated date.
- Discovery location.
- Archaeological context.
- Historical significance.
- Related Bible passages.
- Source references.
- Available legally usable photographs.
- Scholarly uncertainty.
- Limitations of the evidence.

Classify relationships as direct attestation, contextual corroboration, possible association, disputed identification, or no established connection.

Do not claim an archaeological artifact proves more than the evidence establishes.

Link archaeological sites to the Biblical Atlas when their locations are supportable.

---

# 16. ADVANCED BIBLICAL RESEARCH

Preserve and improve the existing advanced study tools.

## Biblical themes

Implement a Biblical Theme Tracker.

Examples:

- Creation.
- Covenant.
- Redemption.
- Sacrifice.
- Salvation.
- Resurrection.
- The Messiah.
- The Kingdom of God.
- The Temple.
- Judgment.
- Eternal Life.
- New Creation.

Show how each theme develops across Scripture.

Use sourced thematic relationships.

## Gospel comparison

Compare Matthew, Mark, Luke, and John.

Provide:

- Parallel passages.
- Event matching.
- Side-by-side comparison.
- Similarities.
- Differences.
- Unique details.
- Historical context.
- Related geographic locations.

Do not fabricate Gospel parallels.

## Prophecy Explorer

Expand Old and New Testament prophecy connections.

Provide:

- Historical setting.
- Related passages.
- New Testament fulfillment claims.
- Traditional interpretations.
- Scholarly interpretations.
- Jewish interpretations where relevant.
- Source citations.

## Revelation Explorer

Create detailed comparisons involving Revelation, Daniel, Ezekiel, Isaiah, Zechariah, and other relevant writings.

Explain major interpretive approaches fairly.

Do not present disputed prophetic interpretations as established historical facts.

## Original languages

Expand Hebrew, Aramaic, and Greek study.

Use verified, appropriately licensed datasets for:

- Original script.
- Lemmas.
- Morphology.
- Transliteration.
- Definitions.
- Concordance.
- Word occurrences.
- Original-language comparison.

Do not invent grammatical information or lexical definitions.

## Manuscripts

Provide an explorer for ancient biblical manuscripts and significant textual variants.

Distinguish actual manuscript evidence from later critical reconstructions and translation decisions.

## Biblical canon

Expand the canon explorer.

Include educational comparisons among Jewish, Protestant, Catholic, Orthodox, and Ethiopian Orthodox traditions.

## Ancient writings

Include historical information about 1 Enoch, 2 Enoch, 3 Enoch, Jubilees, Maccabees, and relevant ancient Jewish and Christian writings.

Explain the historical relationship between Enoch and Jude.

Do not mischaracterize these writings as universally hidden or suppressed.

Only provide full translated texts when their particular editions are legally reusable.

## Church history

Expand the historical Christianity timeline.

Include major church councils, historical developments, Bible translations, the Reformation, and other relevant events.

Use sourced historical information.

---

# 17. AI BIBLE RESEARCH ASSISTANT

Upgrade the AI assistant to use actual Scripture Atlas knowledge records.

The assistant should support:

- Biblical questions.
- Historical questions.
- Timeline comparisons.
- People and genealogy questions.
- Geographic questions.
- Prophecy research.
- Original-language research.
- Scripture comparisons.

## Answer modes

Simple.

Detailed.

Scholarly.

## Accuracy requirements

Use retrieval-grounded responses.

Validate every cited Bible reference against the installed database.

Provide clickable Scripture references.

Do not fabricate historical citations.

Distinguish interpretation from evidence.

Identify areas of scholarly disagreement.

Do not use copyrighted NIV text in AI processing without appropriate authorization.

## Cost and security restrictions

Do not require paid AI subscriptions.

Do not expose API credentials in the Android application.

Investigate genuinely free, authorized options, including feasible on-device models.

If a secure, legally permitted zero-required-cost AI solution is unavailable, preserve all non-AI research functionality and document the limitation.

Do not pretend an AI service is functioning when it has not been configured.

Do not introduce a mandatory paid backend.

---

# 18. PERSONAL STUDY AND RESEARCH LIBRARY

Upgrade the existing Library section.

Allow users to save:

- Bible verses.
- Books.
- Notes.
- Highlights.
- Timeline events.
- People.
- Biblical locations.
- Journeys.
- Archaeological discoveries.
- Connection paths.
- Translation comparisons.
- Historical research.

Create custom study collections.

Example:

**Daniel and Revelation Study**

This collection could contain passages, historical events, interpretations, and saved connections.

## Additional functionality

- Chronological reading plans.
- Thematic reading plans.
- Reading history.
- Study history.
- Bookmark organization.
- Scripture memorization.
- Flashcards.
- Bible quizzes.
- Optional family learning.
- Android text-to-speech audio.
- Exportable study summaries.
- Citation-preserving exports.

Preserve existing personal data.

Do not require a user account.

---

# 19. UNIFIED BIBLICAL KNOWLEDGE DATABASE

All major features must use one coherent data architecture.

Do not create disconnected hardcoded databases for individual screens.

Implement or migrate appropriate entities for:

- Bible translations.
- Canonical books.
- Chapters.
- Verses.
- Translation-specific verse text.
- Verse alignments.
- Cross-references.
- Connection aggregates.
- Biblical people.
- Person aliases.
- Family relationships.
- Life and activity periods.
- Historical events.
- Event-to-verse relationships.
- Historical periods.
- Alternative chronology models.
- Rulers and reigns.
- Kingdoms and empires.
- Geographic locations.
- Alternative location identifications.
- Geographic regions.
- Historical map layers.
- Biblical journeys.
- Journey stops.
- Journey segments.
- Archaeological artifacts.
- Historical sites.
- Manuscripts.
- Original-language lemmas.
- Word occurrences.
- Gospel parallels.
- Prophecy relationships.
- Biblical themes.
- Source citations.
- Licensing metadata.
- Content package versions.
- Bookmarks.
- Notes.
- Highlights.
- Research collections.
- Reading progress.
- Exploration history.

## Data integrity

Use stable identifiers.

Support many-to-many relationships.

Use indexed queries.

Maintain referential integrity.

Separate static biblical datasets from user data.

Preserve existing personal information during migrations.

Implement source provenance and content versioning.

Store historical uncertainty explicitly.

Use appropriate date representations for BC/BCE and AD/CE.

Support alternative dates and disputed identifications.

Do not treat a historical event's date as the same thing as a book's composition date.

---

# 20. DATA SOURCES AND COPYRIGHT VERIFICATION

Every imported dataset must have a verifiable origin.

Before importing content, record:

- Source.
- Publisher.
- Source URL.
- Dataset version.
- License.
- Attribution.
- Redistribution permissions.
- Offline storage permissions.
- AI-related permissions where relevant.
- Import date.
- Checksum.
- Validation results.

Suggested resources to investigate include:

- Official Berean Standard Bible resources.
- Cross References Data Project.
- eBible.org.
- OpenBible.info's geographic dataset.
- MapLibre.
- Public-domain historical artwork.
- Appropriately licensed original-language datasets.
- Scholarly primary-source repositories.

Do not assume that information visible on the internet is freely redistributable.

Avoid OCR when a legitimate structured source exists.

Do not use unauthorized copyrighted PDFs.

If licensing is unclear, exclude that material until rights are established.

Do not exclude an entire functional feature merely because one candidate dataset is unavailable.

Look for lawful alternatives.

---

# 21. OFFLINE FUNCTIONALITY

The following should work without internet access:

- Installed Bible translations.
- Scripture search.
- Book navigation.
- Verse comparison.
- Bookmarks.
- Notes.
- Reading history.
- Timeline.
- Historical event exploration.
- Installed cross-reference data.
- Connections visualization.
- Genealogy.
- Installed historical records.
- Installed maps.
- Reading plans.
- Saved research.

Live satellite imagery and externally hosted AI services may require internet access.

Provide accurate offline status messages.

Never display fake imagery or generated responses as a substitute for unavailable live services.

---

# 22. PERFORMANCE AND ACCESSIBILITY

The application must run smoothly on a modern Android phone.

Requirements:

- Responsive navigation.
- Efficient database queries.
- Lazy content loading.
- Background data processing.
- Indexed Scripture search.
- Precomputed book-level relationships.
- Viewport-aware graph drawing.
- Efficient timeline rendering.
- Map marker clustering.
- Image caching.
- Appropriate Android lifecycle handling.
- Preserved navigation state.
- Low unnecessary battery usage.

Avoid rendering hundreds of thousands of graph relationships simultaneously.

## Accessibility

Support:

- TalkBack.
- Large text.
- Adjustable reading typography.
- High contrast.
- Accessible touch targets.
- Meaningful icon labels.
- Portrait and landscape layouts.
- Reduced-motion behavior when appropriate.

Do not allow interface elements to overlap system navigation bars.

---

# 23. AUTOMATED TESTING

Create automated tests for all major systems.

## Bible and translations

- Canonical book ordering.
- Chapter navigation.
- Verse validity.
- Translation data integrity.
- Reference parsing.
- Verse alignment.
- Translation switching.
- Offline search.

## Timeline

- Historical date calculations.
- BC/AD boundaries.
- Overlapping date ranges.
- Historical filters.
- Unknown dates.
- Disputed chronologies.
- Time Machine calculations.
- Person lifetime overlaps.

## Connections

- Cross-reference integrity.
- Relationship counts.
- Book-level aggregation.
- Graph filtering.
- Connection path calculations.
- Verse navigation.

## Atlas

- Location search.
- Marker filtering.
- Map zoom commands.
- Geographic identification confidence.
- Journey data.
- Historical overlays.
- Offline behavior.

## Personal data

- Bookmarks.
- Notes.
- Reading progress.
- Research collections.
- Database migrations.
- Export functionality.

## Interface

- Primary navigation.
- Reader-to-study transitions.
- Translation comparisons.
- Full-screen timeline.
- Connection explorer.
- Atlas.
- Back navigation.
- Screen resizing.
- Large-font layouts.

Execute actual tests.

Fix failures.

Do not mark unexecuted tests as passed.

Do not disable working tests simply to obtain a passing build.

---

# 24. REQUIRED USER EXPERIENCE TESTS

Verify these real user journeys.

### Test A — Translation comparison

Open Daniel 7.

Select a verse.

Tap Compare.

Display the verse in the installed translations.

Open the verse in another translation.

Return to the original reading position.

### Test B — Timeline

Open Timeline 2.0.

Navigate to the first century AD.

Select Paul.

View his estimated lifetime, ministry, and important events.

Open a missionary journey.

Navigate to the related biblical passages.

### Test C — Connections

Open the circular 66-book network.

Select Daniel.

Highlight connections with Revelation.

Open a verified relationship.

Read the connecting passages.

Return to the graph.

### Test D — Find the Connection

Select Genesis and Revelation.

Calculate actual indexed connection paths.

Inspect the individual verses establishing those connections.

### Test E — Atlas

Open the Biblical Atlas.

Search Jerusalem.

Zoom to the supported location.

Display associated biblical places and events.

Switch between available map layers.

Open a related Scripture passage.

### Test F — Historical context

Select an event associated with Jesus' ministry.

View contemporary rulers, historical context, people, places, and relevant passages.

### Test G — Genealogy

Open David's profile.

Inspect family relationships.

Navigate to another person.

Open the timeline.

Return to David's profile.

### Test H — Offline

Disable internet access.

Open Scripture.

Switch translations.

Search passages.

Open the timeline.

Explore installed cross-references.

Access bookmarks and notes.

Verify core functionality remains available.

### Test I — Persistence

Save a note and research collection.

Close the application.

Reopen it.

Verify saved content and reading position remain intact.

### Test J — Physical device

Compile the application.

Install it on the connected Pixel 10 Pro XL when authorized.

Launch the application.

Check actual runtime logs.

Verify critical navigation and interactions.

Fix identified failures.

Do not claim device verification unless the application was actually tested on the device.

---

# 25. DEVELOPMENT EXECUTION PLAN

Implement the upgrades in controlled stages.

These are implementation checkpoints, not permission to remove features from the approved product.

## Stage 0 — Inspection and preservation

Inspect the current project.

Back up working functionality.

Document the current implementation.

Run baseline tests.

## Stage 1 — Data architecture

Implement database migrations, source tracking, and the expanded knowledge model.

## Stage 2 — Bible translations

Import authorized translations.

Complete translation management.

Build Verse Comparison Studio.

## Stage 3 — Timeline 2.0

Develop the historical database, event tracks, people timelines, and complete visual redesign.

## Stage 4 — Connections 2.0

Integrate verified cross-references.

Build the circular network.

Implement Find the Connection.

## Stage 5 — Biblical Atlas

Implement geographic data, maps, markers, search, location profiles, and legally available imagery.

## Stage 6 — Historical exploration

Build the Time Machine, journeys, historical context, people, genealogy, and synchronized map/timeline interactions.

## Stage 7 — Advanced research

Expand archaeology, prophecy, Revelation, Gospel comparisons, themes, original languages, manuscripts, Enoch, canon studies, and church history.

## Stage 8 — Personal research and AI

Improve reading plans, personal collections, exports, learning features, audio, and authorized AI integration.

## Stage 9 — Visual refinement

Implement the approved historical design references.

Upgrade artwork, typography, animations, navigation, and consistency.

## Stage 10 — Final verification

Run complete automated testing.

Perform visual and accessibility checks.

Test offline functionality.

Verify data completeness.

Fix regressions.

Build and install the application.

Prepare a truthful completion report.

---

# 26. REGRESSION PROTECTION

Before major changes:

1. Inspect affected components.
2. Preserve a recoverable working version.
3. Implement the upgrade.
4. Execute relevant tests.
5. Run broader regression tests.
6. Fix identified problems.
7. Update progress documentation.

Do not repeatedly redesign foundational systems without a clear reason.

Do not remove working features to resolve unrelated errors.

Do not replace production functionality with simpler demonstrations.

---

# 27. VISUAL DESIGN REFERENCES

Use the provided Scripture Atlas renderings as design references.

Required references:

**Timeline 2.0**

A sophisticated layered historical timeline with books, people, events, rulers, and empires.

**Connections 2.0**

A circular 66-book network with readable labels, curved relationship lines, and focused selection.

**Biblical Atlas**

An immersive geographic map with historical place markers, imagery controls, and detailed location cards.

**Verse Comparison**

Elegant parchment-style translation cards with clear typography and highlighted wording differences.

**People Explorer**

Premium illustrated biography pages connected to timelines, Scripture, geography, and genealogy.

Treat these as visual targets.

Do not copy illustrative historical dates, coordinates, or text from design mockups into the verified knowledge database.

Maintain the existing Scripture Atlas identity while significantly improving visual quality.

---

# 28. REQUIRED PROJECT DOCUMENTATION

Maintain:

- `AGENTS.md`
- `PRODUCT_SPEC.md`
- `ARCHITECTURE.md`
- `DATABASE_SCHEMA.md`
- `DEVELOPMENT_PLAN.md`
- `DEVELOPMENT_STATUS.md`
- `DATA_SOURCES.md`
- `LICENSES.md`
- `TESTING.md`
- `KNOWN_LIMITATIONS.md`

Track every feature using accurate statuses:

NOT STARTED.

IN PROGRESS.

IMPLEMENTED.

TESTED.

VERIFIED ON DEVICE.

BLOCKED.

Every completed feature must have supporting verification evidence.

Do not label a feature completed merely because a screen exists.

---

# 29. FINAL DELIVERABLES

Produce:

1. Upgraded native Android application.
2. Preserved existing user data.
3. Complete verified local Bible datasets.
4. Functional Verse Comparison Studio.
5. Interactive Timeline 2.0.
6. Interactive Connections 2.0.
7. Biblical Atlas.
8. Biblical journeys.
9. People and genealogy tools.
10. Historical and archaeological exploration.
11. Expanded biblical research features.
12. Personal study tools.
13. Professional historical visual design.
14. Automated tests.
15. Build verification results.
16. Installable debug APK.
17. Device verification where available.
18. Source attribution documentation.
19. Complete development status.
20. Accurate report of any unavailable copyrighted or paid features.

Do not declare the project complete while required functionality remains unimplemented.

If a feature cannot be completed without paid infrastructure or unauthorized content, document that limitation and use a lawful alternative whenever possible.

---

# 30. FINAL DIRECTIVE

Your responsibility is to implement every approved Scripture Atlas upgrade described in this specification.

The three primary signature features are:

**1. Biblical Timeline 2.0**

A complete interactive exploration of biblical books, people, events, rulers, empires, and overlapping historical periods.

**2. Scripture Connections 2.0**

A beautiful circular 66-book network connecting actual biblical references and allowing users to investigate relationships between passages.

**3. Biblical Atlas**

A comprehensive geographical exploration experience featuring biblical locations, historic events, journeys, and legally available aerial or satellite imagery.

The fourth major feature is:

**Verse Comparison Studio**

A powerful translation comparison experience using multiple properly licensed Bible texts.

All four must work together through the shared biblical knowledge database.

The user must be able to move naturally between:

Scripture → Historical Event → Person → Timeline → Map → Connections → Scripture.

Do not stop after producing a visual demonstration.

Do not replace existing working functionality.

Do not invent historical information.

Do not introduce mandatory subscriptions.

Do not use unauthorized copyrighted material.

Do not claim successful tests that were not executed.

Work independently on normal engineering decisions.

Preserve progress between development sessions.

Continue implementation through the complete approved scope within the available tools and execution time.

When a session ends, document the exact continuation point rather than claiming unfinished work is complete.

The final goal is a visually exceptional, accurate, deeply interconnected Christian Bible exploration application running on my Pixel 10 Pro XL.

**Begin by inspecting and protecting the existing Scripture Atlas project, then start implementing the approved upgrades.**