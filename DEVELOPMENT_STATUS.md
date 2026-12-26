# Development status

Checkpoint on November 11, 2026. The project is an active development build. The full acceptance criteria remain in PRODUCT_SPEC.md.

| Feature | Status | Coverage |
|---|---|---|
| Native project and five destinations | VERIFIED ON DEVICE | Debug APK installed on Pixel 10 Pro XL. Rendered reader and reference navigation inspected with ADB. |
| Branding, adaptive icon, splash, light and dark themes | IMPLEMENTED | Original compass and open-book branding. Full visual and accessibility matrix pending. |
| Complete offline BSB | VERIFIED ON DEVICE | 66 books, 1,189 chapters and 31,102 publisher verses. Data integrity and content counts validated. The installed SQLite package was queried by the device smoke suite. |
| Reference navigation and offline Scripture search | VERIFIED ON DEVICE | Search opened Daniel 7:13 on the Pixel. Parser and FTS checks passed. |
| Verse tools, notes, bookmarks and highlights | IMPLEMENTED | Verse tools rendered on the Pixel. The schema migration preserved a synthetic note, highlight, and bookmark in a temporary database. Android sharing still needs UI verification. |
| Scripture network and Find the Connection | VERIFIED ON DEVICE | 336,848 indexed anchor links, 3,969 directed book-pair aggregates, zero unresolved links. Offline graph, verse links and alternate paths. Direct and alternate paths were validated by the device smoke suite. The UI rendered Genesis to Revelation. Interactive graph controls are limited. |
| Timeline, overlapping chronology, and Time Machine | IMPLEMENTED | Eleven curated entries, ranges and undated records. Zoom controls, horizontal scroll, and year filter. The 700 BCE filter displayed Sennacherib on the Pixel. Comprehensive chronology and map synchronization remain pending. |
| Historical encyclopedia and people and rulers | IN PROGRESS | Selected historical context linked from timeline entries. Comprehensive profiles and source acquisition pending. |
| Four-Gospel comparison | IMPLEMENTED | Opening verses for four parallel events with reader navigation. Full passage and side-by-side views pending. |
| Theme tracking | IMPLEMENTED | Four curated themes with links into the BSB. |
| Reading plans | IMPLEMENTED | Canon, New Testament, Gospels and a 365-day plan with local completion. Custom, chronological and thematic schedules pending. |
| Personal collections and study export | IMPLEMENTED | Store saved verses in named collections and share a text export with verse references, notes, and the translation source. |
| Audio Bible | IMPLEMENTED | Chapter play and stop via installed Android text-to-speech. Playback controls and voice checks remain. |
| Universal search | IN PROGRESS | Verse text, book names and local notes. Other indexes and filters pending. |
| Genealogy, historical maps and biblical journeys | NOT STARTED | Require source acquisition and data import. |
| Prophecy and Revelation explorers | NOT STARTED | Verse links available through the cross-reference engine. |
| Archaeology, Hebrew, Aramaic and Greek | NOT STARTED | Require separately licensed and validated datasets. |
| Manuscripts, canon traditions and ancient writings | NOT STARTED | Full profiles and text rights review pending. |
| Church history | IN PROGRESS | Initial Nicaea entry in the timeline. |
| Grounded AI and AI citations | NOT STARTED | Provider selection, integration, credential configuration, and citation validation pending. |
| Interactive quizzes and family learning | NOT STARTED | Content and experiences pending. |
| Religious and historical art library | NOT STARTED | Original app branding is present. The art library requires licensed assets and attribution. |
| Room, content packages and migrations | IN PROGRESS | Android SQLite separates immutable content and personal records. Versioned asset and personal schema migrations exist. Room and optional dataset updates pending. |
| Release readiness | IN PROGRESS | Minified release build configured. Signing and full verification pending. |

## Verification commands

- `python tools/import_content.py` validated the pinned datasets and regenerated the SQLite package with zero unresolved cross-references.
- `python tools/verify_content.py` passed four dataset tests.
- `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:assembleRelease` compiled the development build, unit tests, device test APK, and unsigned release successfully. All four Kotlin unit tests passed.
- ADB installed the debug build and launched the main activity on the Pixel. The UI displayed Genesis 1 and opened Daniel 7:13 through search. The verse explorer showed Babylonian context, followed an indexed link to Psalm 8, and restored Daniel 7:13 on Android Back.

- The raw ADB instrumentation run passed with code -1. It exercised installed canon counts, chapter boundaries, reference parsing and validation, Scripture search, Daniel-to-Revelation links, direct and alternate graph paths, a version-1 personal schema migration, and a collection round trip.
- Android package inspection confirmed API 26 minimum, API 36 target, and no internet permission. An airplane-mode UI pass remains pending.
- The debug APK SHA-256 is 176d261093a5beff6417ee21928cd98036b293ebe9196f828607175fe9462b36.

- The Pixel UI rendered the Genesis to Revelation path and displayed Sennacherib’s reign when the Time Machine was set to 700 BCE.
- The debug APK and unsigned release APK are in app/build/outputs/apk. The source snapshot is in backups/ScriptureAtlas-0.1.0-source.zip.

## Resume

Use the checks above as the baseline for the remaining UI and accessibility matrix. Expand sourced historical and research datasets after hardening passage state restoration and migrating the database architecture to Room. No release signing credentials or external AI configuration are present.


## Visual refresh

The refreshed debug APK includes original sunrise and stained-glass artwork, a cross-and-open-Bible adaptive icon and splash, gold-accented navigation, parchment reading surfaces, and an illustrated Bible catalog grouped by testament. The Pixel 10 Pro XL received the APK with adb install -r. The Home screen, Bible catalog, and Continue Reading into Daniel 7 rendered on the device.

The Gradle debug assembly and four Kotlin unit tests passed for the refresh. The current debug APK SHA-256 is 1e39c1b05756734855f308edd7bd07c18eb2700c813b20ebd95ebc3bc044d588. The earlier unsigned release APK predates this visual refresh.

## Narration and translation comparison

The BSB chapter player now streams the public-domain recordings by Bob Souer, Barry Hays, and Jordan Scott Gilbert. The reader remembers the chosen narrator. The offline Android voice can read all three installed translations.

The reader now switches among BSB, KJV, and WEB. Tapping a verse and choosing Compare translations shows its readings together, with alternate numbering shown for the WEB Romans doxology. The reader remembers the selected edition. BSB remains the source for keyword search, cross-reference excerpts, and study exports. NIV requires publisher licensing.

The debug build and ten JVM tests passed. The added translation import validated 1,189 chapters for each edition. The Pixel instrumentation suite passed translation lookups, missing WEB verse handling, the Romans numbering match, and existing database regressions. The updated debug APK SHA-256 is 7d86162d4e29fb4a234ac4e2753c1f660cea77071ce8a4978c6bf495d20faa83.
The Pixel UI rendered the KJV reader and all three Genesis 1:1 comparison readings. Barry Hays and Jordan Scott Gilbert both started playback and paused successfully.

## November 11, 2026 application upgrade

Baseline Gradle assembly and unit-test task succeeded with cached results. The baseline APK matched SHA-256 7d86162d4e29fb4a234ac4e2753c1f660cea77071ce8a4978c6bf495d20faa83. The pre-upgrade source archive was verified to contain the wrapper and translation database. See UPGRADE_SPEC.md for full scope.

| Feature | Status | Verified scope and continuation |
|---|---|---|
| Five installed editions and search | VERIFIED ON DEVICE | ASV and YLT added to BSB, KJV and WEB. Instrumentation queried all five edition indexes. Edition download management and licensed copyrighted editions are pending. |
| Comparison Studio | TESTED | Single verse, within-chapter ranges and chapter rows, optional word highlighting, edition inclusion and ordering, open/copy/share, tablet columns. Unit tests cover token alignment and known alternate numbering. |
| Timeline 2.0 | TESTED | Full-screen viewport, date jump, pinch/pan, five tracks, source-linked details and year overlap. Unit tests cover range overlap. Book composition, broader chronology and multi-track selection remain pending. |
| Connections 2.0 | TESTED | Full-screen canonical network, curved weighted edges, focused selection, pan/zoom/reset, searchable book pickers and accessible list. Device instrumentation passed the existing indexed paths. Verse-to-verse path search and additional verified relationship classes are pending. |
| Biblical Atlas | VERIFIED ON DEVICE | Device instrumentation opened the offline map package and verified a linked Jerusalem address. Includes Natural Earth vector basemap, searchable locations, clustered markers, testament filters and saved places. Historical and satellite layers are pending. |
| Journeys | TESTED | Paul in Macedonia and Greece includes seven Acts stops and a schematic connector. Host validation confirmed each stop exists in the bundled atlas. Remaining routes and timed tour playback are pending. |
| People and archaeology | IMPLEMENTED | Ten linked profiles and three sourced artifact entries. Broader genealogy trees, dated lifetimes and large evidence corpus remain pending. |
| Advanced research and learning | NOT STARTED | Continue with licensed language and manuscript sources, then prophecy, canon, Enoch, church history, interactive learning, and authorized AI. Existing Gospel harmony and themes remain available. |
| Copyrighted translation import | BLOCKED | No verified authorization for a standalone NIV download or app import. See LICENSES.md for publisher links and the other copyrighted editions. |

Gradle assembly, 13 JVM tests and the instrumentation APK build passed. The original dataset suite passed four tests and the upgrade dataset suite passed two. Pixel install succeeded with adb install -r. The instrumented database suite reported code -1 and passed alternate edition lookups, edition search, atlas asset loading, reference checks, graph paths, personal schema migration and collection round trip.

Debug APK SHA-256 3261be0ed59cf311f13e1e7830fa447979feb7d6b3c7caa5ff43db30a0e72149. The unsigned release APK from the earlier checkpoint predates this upgrade.

### Physical UI checks

Passed on the Pixel 10 Pro XL: Genesis 1:1 comparison with difference controls, open KJV and return to BSB, Jerusalem search and selection, Genesis-to-Revelation path and graph zoom, Daniel-to-Revelation selection and opening a verified verse with selection restored on Back, Paul timeline search and profile, and journey stop navigation to Acts 16 with Neapolis restored on Back. The app process reported no AndroidRuntime or ScriptureAtlas errors during the log check. The tablet, large-font, TalkBack and airplane-mode matrices remain unexecuted.

### Continuation point

Continue from backups/ScriptureAtlas-0.1.0-exploration-upgrade-source.zip. Expand the shared history and geography models next, starting with book narrative versus composition tracks, sourced historical overlays and additional journeys. Then continue the people, research, library and AI stages in UPGRADE_SPEC.md. Keep the previously verified baseline archive as a separate recovery point.

## November 12, 2026 usability and content update

Baseline recovery archive: backups/ScriptureAtlas-0.1.0-exploration-upgrade-source.zip.

- Implemented centered headings and shortcuts, Title Case labels, clearer selected navigation, larger clickable rows and responsive controls. Scripture quotations retain the source wording and casing.
- Timeline chart gives overlapping records separate rows, clips drawing to the chart, allows vertical scrolling around gestures, reveals selected details, and provides BCE/CE entry, era shortcuts, earlier/later controls and a list view. It now has 43 records including undated biblical narratives and separately sourced historical dates and estimates.
- Atlas search offers quick results above the map. Clusters open a choice of locations, place details have a return to map control, and projection fits both portrait and wider viewports. The updated offline atlas contains 628 location identifications. Approximate and possible identifications are labeled. Five mapped journeys have Scripture-linked stops and schematic lines.
- People of Scripture now has 43 searchable profiles and testament filters. Biblical Themes now has a searchable directory of 20 topics and linked passages.
- Built the debug and instrumentation APKs. All 15 JVM tests and six host dataset tests passed. The Pixel install and instrumentation suite passed, including validation of the new profile references, relationships, themes, timeline passages, all five journeys and map assets.
- Debug APK SHA-256: ef687c35d10c8b65ca1f120bc48a57b6cc325d1aff5c84e0bae8c4a709bacb7e.

The final capitalization pass was rebuilt and installed. The Pixel smoke suite passed again and the refreshed Home screen rendered. The wireless connection dropped during the first interactive run. After reconnection the phone stopped exposing the app controls to UI Automator, so the full gesture and accessibility walkthrough remains pending. The current source checkpoint is backups/ScriptureAtlas-0.1.0-usability-and-content-source.zip.

### Follow-up Pixel UI Verification

With the device unlocked, verified opening Sennacherib’s details and returning to the timeline, using the First Century shortcut, and searching for and opening Nehemiah’s First Term. Verified searching the atlas for Jerusalem, opening its identification card, returning to the map, choosing Paul’s Voyage to Rome, and advancing to Puteoli. The device went offline during a follow-up attempt to open the journey passage. Pinch gestures, large-text and TalkBack are still pending.

## November 12, 2026 release audit and candidate

Candidate 1.0.0-rc1, version code 2. Source recovery points are `backups/ScriptureAtlas-0.1.0-usability-and-content-source.zip` and `backups/ScriptureAtlas-1.0.0-rc1-source.zip`.

- Saved the navigation history across Activity recreation and consolidated Back handling. Canonical links from the home, study, library, reader and exploration screens now map to the current edition's verse numbering. Search clears stale results when a query or edition changes.
- Added centered chapter headings, larger verse targets, wrapping reader and comparison controls, scrollable settings, and visible save errors. Added an About screen with source attribution and a privacy disclosure. Recorded audio pauses or cancels buffering when backgrounded, and device speech stops.
- Reused timeline rows for records with enough horizontal separation to keep individual tap targets. Centered year labels and prevented them from colliding. Grouped map markers by distance to keep adjacent bubbles apart, with the selected place as its group's anchor. Added unit tests for both cases.
- Enabled resource shrinking, added the themed launcher icon for Android 13 and later, disabled cleartext connections, and explicitly excluded app storage from Android 12+ backup and device transfer.
- Ran `gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest :app:assembleRelease :app:bundleRelease :app:lintRelease --console=plain`. The final run succeeded. All 17 JVM tests passed. Release lint reported 0 errors and 21 warnings, including dependency and toolchain advisories and a warning on the fallback launcher icon.
- Ran `python tools/verify_content.py` and `python tools/verify_upgrade.py`. All six dataset tests passed. Inspected the unsigned APK manifest for application ID, API levels, version, and permissions. Verified that the AAB contains the Scripture, translation, and atlas assets.
- Installed the debug candidate on the Pixel 10 Pro XL with `adb install -r`. Home rendered. The on-device `AtlasSmoke` run reported PASS and instrumentation code -1. Installed a QA-only copy of the optimized APK in place using the existing debug certificate. The optimized app launched and stayed running. The debug instrumentation runner failed against that optimized build at a Kotlin runtime class removed by R8, so the passing smoke suite applies to the debug candidate.
- On the optimized audit build before the final timeline and map polish, verified Settings, the privacy disclosure and source list, Genesis 1:1 comparison, and opening KJV. Increased Android font scale from 1.0 to 1.30, verified the passage and edition survived Activity recreation, and confirmed Back restored BSB. Restored the original font scale. Also opened the timeline, atlas, and journey picker.
- On the final debug candidate, reran the full smoke suite successfully after the last layout fixes. Verified the timeline renders, the First Century preset leaves the chart visible, and the atlas renders with distinct markers. Tapped a numbered map marker to open the two-place group for Spain and Tarshish.
- Installed the final optimized candidate in place for QA with the debug certificate. Verified the package reports version 1.0.0-rc1, code 2. Tapped the 70 CE event marker, opened the Destruction of Jerusalem and Its Temple details, and followed View on Map to Jerusalem's identification and Scripture links.
- On the final optimized candidate, started the default recorded narrator, left the app with Android Home, and reopened it. The control changed from Pause Narration to Resume Narration, confirming playback was paused.

| Artifact | SHA-256 |
|---|---|
| Debug APK | `a9a14179a03efde897fd4d995bff6210743713fe48cb595e785b50469b8d99f5` |
| Unsigned release APK | `a6170ac16e143953e11f0dfd1bbb3c7b57dd70a6632445b10c91c57a6337404b` |
| Unsigned release AAB | `59c8b452288a8a28a39c97517636bbf0a534388b635100f8e5ecd5266520b245` |

The full TalkBack, tablet, landscape, airplane-mode, alternate narrator, offline voice, and Play-signed test matrix is pending. Production signing, public privacy policy hosting, store declarations, and any required Play closed test are pending. See RELEASE_READINESS.md for the launch sequence. No store upload or publication took place.

## December 26, 2026 aerial atlas, 66-book timeline, on-device AI, and polish update

Baseline git checkpoint: `fcfd31d`.

- **Biblical Atlas aerial & hybrid views (`AtlasTiles.kt`, `BiblicalAtlas.kt`)**: Added `Parchment | Aerial | Hybrid` map layer selector using EOX Sentinel-2 Cloudless (`s2cloudless_3857`, CC BY 4.0) with Web Mercator tile projection, memory + disk tile caching, automatic offline Parchment fallback, *Then & Now* blend slider, compact floating `+ / − / Reset` controls, TalkBack semantics, and animated **Play Tour** playback for all five journeys. Updated attribution and privacy disclosures in `AboutAtlas.kt`, `LICENSES.md`, and `PRIVACY_POLICY.md`.
- **66-Book Chronological Alignment & readable Timeline (`BookChronology.kt`, `TimelineStudio.kt`, `PeopleExplorer.kt`)**: Added a 66-book *Books in Time* era alignment board covering all 7 biblical eras with color-coded category bars, honest dating/setting notes, *Happening Alongside* cross-book links, and verified Atlas place links. Upgraded the *Events & Overlap* chart with larger legible year ticks, alternating lanes, inline labeled event pills, a color legend, and era-grouped event cards. Linked all 43 people profiles dynamically to their timeline events or eras.
- **On-Device Study Guide (`OnDeviceGuide.kt`, `app/build.gradle.kts`)**: Integrated Google ML Kit GenAI Prompt API (`com.google.mlkit:genai-prompt:1.0.0`) running Gemini Nano locally via Android AICore with zero API keys or cloud credits. Grounded prompts strictly in the active verse, book chronology, and indexed cross-references; automatically hidden on unsupported devices.
- **Reader, Search, Audio, Library & Performance (`MainActivity.kt`, `Scripture.kt`, `Translations.kt`, `StudyLibrary.kt`, `PersonalBackup.kt`, `ChapterAudio.kt`, `RecordedChapter.kt`, `ComparisonStudio.kt`, `ReadingPlans.kt`, `Collections.kt`, `AtlasDesign.kt`, `BookNetwork.kt`, `Explore.kt`)**:
  - Replaced full-chapter lookups in `Scripture.verse` / `Translations.verse` with direct single-verse SQL queries and moved Reader, Comparison Studio, Home, Gospel Harmony, Collections, and Library queries off the main thread.
  - Added Deep Forest Green / Terracotta parchment palette accents, `System / Light / Dark` theme mode, Reader *"In Time"* era pill, tappable chapter header grid, bookmark/note verse indicators, accurate chapter progress bar, cleaner grouped `VerseSheet` actions with Copy snackbar and direct `+ Collection` assignment, and rotation-safe dialog state.
  - Upgraded Search to Universal Search (`All`, `Scripture`, `Places`, `People`, `Timeline`, `Themes`, `Notes`) with 150 ms debounce and multi-verse range parsing (`John 3:16-18`).
  - Added `AudioFocus`, headphone-unplug pause (`ACTION_AUDIO_BECOMING_NOISY`), playback speed (`0.85×–1.5×`) + seek bar for BSB recordings, and live spoken-verse highlighting for Device Voice.
  - Added Rename/Delete in Collections, Jump to Next Unread in Reading Plans, JSON Backup & Restore in Library, expanded Today’s Scripture (30 verses) with distinct `ic_timeline.xml`, expanded Gospel Harmony (9 events), OT/NT legend + Swap in Connections, and dynamic baseline highlighting in Comparison Studio.

### Verification commands executed (host VM)

- `python3 tools/verify_content.py` — 4/4 tests passed.
- `python3 tools/verify_upgrade.py` — 2/2 tests passed.
- `bash ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:lintRelease --console=plain` — BUILD SUCCESSFUL.
  - JVM unit tests: 21/21 passed (`RecordedChapterTest` 3, `ReferenceTest` 5, `TranslationTest` 3, `UpgradeTest` 10).
  - Release lint: 0 errors.
  - Debug APK SHA-256: `5aaf40226127775bf1420f344ec4ea5564df2293a4affc8ea321047782c9c766`
  - Unsigned Release APK SHA-256: `abc865382c362d74010ec3abbc6bafe13eb07ca71e9d298f52d118a113fc6d79`
- Physical device installation and `AtlasSmoke` instrumentation run on Pixel 10 Pro XL / Samsung device remain pending pull and local install.

## December 26, 2026 Robust Bible Study Companion & Natural Female Voice bundle

Baseline git checkpoint: `daceef0`.

- **Natural Female Voice & Smooth Sentence-Chunked Narration (`ChapterAudio.kt`, `app/build.gradle.kts`)**: Added Google ML Kit GenAI Text-to-Speech (`com.google.mlkit:genai-text-to-speech:1.0.0-alpha2`) preferring on-device US English female neural voices, backed by sentence/paragraph-chunked Android TTS (`buildSpeechChunks`) scoring installed high-quality female voices with relaxed `0.93×` default pacing (`0.85×–1.15×`), voice Tone picker, and live spoken-verse highlighting. Exposed `"Natural Female Voice · offline"` alongside BSB recorded narrators.
- **Reader Enhancements (`MainActivity.kt`, `StudyCompanions.kt`, `VerseCardRenderer.kt`, `AndroidManifest.xml`, `res/xml/file_paths.xml`)**:
  - **Parallel Translation Mode** (`ParallelPicker`) rendering a second offline translation beneath each verse while scrolling.
  - **Paragraph vs. Verse-by-Verse Layout** toggle in Reading Settings with superscript verse links and preserved highlight shading.
  - **5-Color Highlights** (`HighlightColor`: Gold, Forest, Terracotta, Slate, Olive) with light/dark tints across Reader, `VerseSheet`, and Library.
  - **Multi-Verse Selection** (`− / +` range controls in `VerseSheet`) supporting batch highlighting, range comparison, copy, share text, batch collection assignment, and **Parchment Verse Card PNG sharing** via `FileProvider`.
  - **Book Introductions & Outlines** (`BookIntroductionDialog`) for all 66 books accessible from the Reader chapter header and Books view.
  - **Cross-Reference Study Trail** breadcrumbs in the Reader with one-tap **Save Trail** to a Research Collection, plus **Recent Reading History** (last 25 chapters) in Library.
- **Study Notebook & AI Save/Copy (`StudyNotebook.kt`, `StudyLibrary.kt`, `PersonalBackup.kt`, `OnDeviceGuide.kt`, `StudyRag.kt`)**:
  - Upgraded personal SQLite schema to v3 (`v1→v3` and `v2→v3` migrations) with `highlight_color`, `study_note`, and `recent_history`.
  - Created freeform **Study Notebook** with automatic clickable Scripture reference detection (`extractNoteReferences`) and upgraded JSON Backup/Restore to v2 (backwards-compatible with v1).
  - Added **Copy** and **Save to Notebook** actions on AI Study Guide turns and verse summaries, and indexed the Glossary and Prophecy Echoes into `StudyRag`.
- **Deep Bible Study Companions (`ReadingPlans.kt`, `StudyCompanions.kt`, `Explore.kt`, `PeopleExplorer.kt`, `BiblicalAtlas.kt`)**:
  - Added **Chronological 66-Book Reading Plan** (all 1,189 chapters in historical order over 365 days, default plan).
  - Upgraded **Gospel Harmony** to load **Full Parallel Passages** across Matthew, Mark, Luke, and John (with toggle back to Opening Verses).
  - Added **The Big Story** (10-stage Bible arc), **Prophecy & NT Echoes** (14 OT→NT pairs), and **Offline Biblical Glossary** (35 terms) to Explore and Universal Search.
  - Added **Visual Family Trees & Ministry Networks** (Patriarchs, House of David, Paul’s Ministry Network) in People Explorer, and **7-Era Filter chips** on the Aerial/Hybrid/Parchment Biblical Atlas.

### Verification commands executed (host VM)

- `python3 tools/verify_content.py` — 4/4 tests passed.
- `python3 tools/verify_upgrade.py` — 2/2 tests passed.
- `bash ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:lintRelease --console=plain` — BUILD SUCCESSFUL.
  - JVM unit tests: 27/27 passed (`RecordedChapterTest` 3, `ReferenceTest` 5, `TranslationTest` 3, `UpgradeTest` 16).
  - Release lint: 0 errors.
  - Debug APK SHA-256: `04c055308a202119da18c368ccaaa46481f37c9905e77720d4eb3dc409226dc5`
  - Unsigned Release APK SHA-256: `02228b188c1e964149d0cf044e814e356c3bb89fe80f271c42b6b2e7b6f06518`
- Physical device installation and `AtlasSmoke` instrumentation run remain pending install of the published APK.

## December 26, 2026 Splash Screen, Street-Level Atlas, Connections Facelift, Smarter On-Device AI & Audiobook Voice Rework

Baseline git checkpoint: `7d43508`.

- **Animated Launch Splash Screen & Home/Explore Polish (`AtlasDesign.kt`, `MainActivity.kt`, `Explore.kt`)**:
  - Replaced the plain startup screen with [`AtlasLaunchScreen`](file:///home/antigravity/joshhickey1987-max/Scripture-Atlas/app/src/main/java/com/scriptureatlas/app/AtlasDesign.kt) featuring a centered animated gold compass medallion, subtle radial glow, serif wordmark, slim progress bar, and smooth `Crossfade` transition into Home.
  - Upgraded the Home hero banner with both `Continue` and `Ask AI Guide` actions, refined the 6-card quick-action grid, and grouped the Explore hub into three clean parchment study shelves.
- **Street-Level Biblical Atlas & Full-Screen Mode (`AtlasTiles.kt`, `BiblicalAtlas.kt`, `AboutAtlas.kt`)**:
  - Replaced the beige `Then & Now` fade slider and `z=12` cap with crisp street-level Web Mercator tiles down to **`z=18`** (`ATLAS_MAX_ZOOM = 65536f`): **Satellite** (Esri World Imagery + modern roads at `z>=10` + modern place labels at `z>=4`), **Streets** (CARTO Voyager `@2x` retina modern street map), and **Offline** (Natural Earth parchment).
  - Fixed chip label wrapping, improved floating `+ / − / Reset` contrast, added a live `Street / City / District / Region` scale badge, double-tap zoom, smart cluster tap-to-zoom, `Zoom to Street` button, and a true edge-to-edge **Full-Screen Mode** with floating controls and compact place card.
- **Scripture Connections Facelift (`BookNetwork.kt`, `Explore.kt`)**:
  - Redesigned the circular wheel into a **split OT (right) / NT (left) hemisphere arc** so Genesis and Revelation sit cleanly separated with zero colliding labels, strict radial label collision avoidance, glowing gold endpoint pill badges, and decluttered top-14 arcs plus illuminated multi-hop paths.
  - Added quick-explore presets (`Gen ↔ Rev`, `Isa ↔ Luke`, `Ps ↔ Heb`, `Dan ↔ Rev`, `Exod ↔ John`), rich **Dual-Verse Bridge Cards** showing both source and linked verse text around the shared anchor phrase, and a **Connected Books** tab with proportional link-strength bars.
- **Far More Intelligent On-Device AI (`StudyRag.kt`, `OnDeviceGuide.kt`)**:
  - Added 6-class query intent classification (`PASSAGE_EXEGESIS`, `COMPARISON_CONNECTION`, `TIMELINE_HISTORY`, `PERSON_STUDY`, `PLACE_GEOGRAPHY`, `THEOLOGY_TOPIC`), a 40+ concept biblical synonym expansion map, automatic BSB/KJV/YLT multi-translation comparison on focal verses, live 336k cross-reference graph bridging for book comparisons, balanced OT+NT FTS4 retrieval, **Study Depth** modes (`Clear & Concise`, `Deep Study`, `Historical & Timeline`), and dynamic **"Dig deeper"** follow-up question chips after every turn.
- **More Natural Audiobook-Style Female Narration (`ChapterAudio.kt`)**:
  - Added `normalizeVerseForNaturalSpeech` (`LORD`→`Lord`, `GOD`→`God`, dash/punctuation smoothing, footnote stripping), larger 620-char paragraph chunks, spoken chapter openings with 520 ms / 340 ms natural breath pauses (`playSilentUtterance`), native `1.0f` pitch (eliminating pitch-shift shimmer), relaxed `0.90×` default pace, HD neural voice inclusion, and a one-tap Android `Install More HD Voices…` shortcut.

### Verification commands executed (host VM)

- `python3 tools/verify_content.py` — 4/4 tests passed.
- `python3 tools/verify_upgrade.py` — 2/2 tests passed.
- `bash ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:lintRelease --console=plain` — BUILD SUCCESSFUL.
  - JVM unit tests: 28/28 passed (`RecordedChapterTest` 3, `ReferenceTest` 5, `TranslationTest` 3, `UpgradeTest` 17).
  - Release lint: 0 errors.
  - Debug APK SHA-256: `1d3d038108d5e3a688dfbccfdc90e21041fd5ab08e63d54f258d2933698aebbc`
  - Unsigned Release APK SHA-256: `ac81ef6a10a03f3776d3636cc68cb2ae6b53ee9110412836a460a6a1dc8deb7b`
- Physical device installation and `AtlasSmoke` instrumentation run remain pending install of the published APK.

## December 26, 2026 — Final v1.0.0 Public Release Audit & Prep

Baseline git checkpoint: `5f12e3b`. Version bumped to **`1.0.0` (`versionCode = 3`)**.

- **Bugs Fixed**:
  - **TTS Thread Safety (`ChapterAudio.kt`)**: Dispatched all `TextToSpeech.UtteranceProgressListener` callbacks (`onStart`, `onRangeStart`, `onDone`, `onError`, `onStop`) via `Handler(Looper.getMainLooper())` so Compose state updates never race from binder background threads.
  - **History SQL Pruning Tie-Breaker (`StudyLibrary.kt`)**: Fixed `recent_history` pruning to use `rowid` tie-breaking (`ORDER BY visited_at DESC, rowid DESC LIMIT 25`) and added `clearHistory()`.
  - **Legacy Atlas Layer Migration & Tour Cleanup (`BiblicalAtlas.kt`)**: Migrated saved `"PARCHMENT"` layer preferences cleanly to `AtlasLayer.OFFLINE` and stopped active journey tour playback when jumping to a verse from Full-Screen mode.
  - **Comparison Studio UX (`ComparisonStudio.kt`)**: Added numeric keyboard (`KeyboardType.Number`) on Range inputs and added visible snackbar confirmation when tapping `Copy`.
  - **Abbreviated Book Queries (`StudyRag.kt`)**: Matched book abbreviations (`Gen`, `Ps`, `1 Cor`, `Rom`, `Rev`) in addition to full book names so abbreviated AI queries leverage full chronology & cross-reference bridging.
  - **Launcher Icon Lint (`res/mipmap-anydpi/atlas_launcher.xml`)**: Added `<monochrome>` adaptive icon tag, eliminating the `MonochromeLauncherIcon` lint warning.
  - **Copy & Consistency (`RecordedChapter.kt`, `PeopleExplorer.kt`, `AboutAtlas.kt`)**: Updated audio fallback text to `"Natural Female Voice"`, added `Clear` button & Title Case in People Explorer, and added `Scripture Atlas · v1.0.0` header in About.
- **Final Release Polish Added**:
  - **Auto-Scroll During Narration (`MainActivity.kt`)**: Reader smoothly scrolls to keep the currently spoken verse in view during Natural Female Voice playback.
  - **Full-Screen Journey Tour Controls (`BiblicalAtlas.kt`)**: Floating `Play/Pause`, `‹`, `›`, and passage button right inside edge-to-edge Full-Screen Atlas mode.
  - **One-Tap Today’s Scripture Share Card (`AtlasDesign.kt`)**: Added `Share Card` directly on Home’s daily verse card.
  - **Clear History Control (`MainActivity.kt`)**: Added `Clear` with confirmation dialog on `RecentHistoryScreen`.
  - **4th Family Tree (`PeopleExplorer.kt`)**: Added *"Moses, Leaders & Prophets"* lineage tree.
- **Public Release Metadata & CI (`app/build.gradle.kts`, `PRIVACY_POLICY.md`, `STORE_LISTING.md`, `RELEASE_READINESS.md`, `README.md`, `.github/workflows/build-apk.yml`)**:
  - Updated all release docs, Privacy Policy, Store Listing, and GitHub Actions workflow to verify datasets, run tests + release lint, and publish clean **`v1.0.0`** GitHub Release APKs (`ScriptureAtlas-1.0.0.apk` + `ScriptureAtlas-1.0.0-release-unsigned.apk`).

### Verification commands executed (host VM)

- `python3 tools/verify_content.py` — 4/4 tests passed.
- `python3 tools/verify_upgrade.py` — 2/2 tests passed.
- `bash ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:bundleRelease :app:lintRelease --console=plain` — BUILD SUCCESSFUL.
  - JVM unit tests: 28/28 passed (`RecordedChapterTest` 3, `ReferenceTest` 5, `TranslationTest` 3, `UpgradeTest` 17).
  - Release lint: 0 errors.
  - Debug APK SHA-256: `f853f599279e284a7db177bb274d93370527ffc4871653fd97b5dda95b659e3f`
  - Unsigned Release APK SHA-256: `0db7f9f8881eff7685b906e538f7d68343c285ad2fd05654c21f77420cc2a563`
  - Unsigned Release AAB SHA-256: `8ecbbf522f7126343a3c68c159a0f0145217a1e7baf744ce0a4ce4d482ca3768`
- Final physical device installation and `AtlasSmoke` run remain pending install of the published `v1.0.0` APK.




