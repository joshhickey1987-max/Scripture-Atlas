package com.scriptureatlas.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val parchment = Color(0xFFF5EADB)
private val light = lightColorScheme(
    primary = atlasForest, onPrimary = Color.White,
    secondary = Color(0xFF785017), onSecondary = Color.White,
    tertiary = atlasTerracotta, onTertiary = Color.White,
    background = parchment, onBackground = Color(0xFF2D231C),
    surface = parchment, onSurface = Color(0xFF2D231C),
    surfaceContainer = Color(0xFFFFF6EB), surfaceVariant = Color(0xFFEBDAC2),
    onSurfaceVariant = Color(0xFF534435), outlineVariant = Color(0xFFD7C5AE),
    secondaryContainer = Color(0xFFF2D79F), onSecondaryContainer = Color(0xFF35230D)
)
private val dark = darkColorScheme(
    primary = atlasGold, onPrimary = atlasInk,
    secondary = Color(0xFF8DB5A2), onSecondary = atlasInk,
    tertiary = Color(0xFFE0977B), onTertiary = atlasInk,
    background = Color(0xFF18232E), onBackground = atlasIvory,
    surface = Color(0xFF18232E), onSurface = atlasIvory,
    surfaceContainer = Color(0xFF24323D), surfaceVariant = Color(0xFF3D3B35),
    onSurfaceVariant = Color(0xFFE8D7BD), outlineVariant = Color(0xFF605644),
    secondaryContainer = Color(0xFF503E26), onSecondaryContainer = atlasIvory
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            var bible by remember { mutableStateOf<Scripture?>(null) }
            var failed by remember { mutableStateOf(false) }
            var retry by remember { mutableIntStateOf(0) }
            val library = remember { StudyLibrary(applicationContext) }
            LaunchedEffect(retry) {
                failed = false
                try {
                    bible = withContext(Dispatchers.IO) { Scripture.open(applicationContext) }
                } catch (failure: Exception) {
                    if (failure is CancellationException) throw failure
                    android.util.Log.e("ScriptureAtlas", "Offline content failed to load", failure)
                    failed = true
                }
            }
            val loaded = bible
            if (loaded != null) Atlas(loaded, library)
            else MaterialTheme(colorScheme = light) {
                Surface(Modifier.fillMaxSize(), color = atlasInk, contentColor = atlasIvory) {
                    Column(Modifier.safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.Center) {
                        Heading("Scripture Atlas")
                        if (failed) {
                            Text("The offline Bible could not be opened.")
                            Button(onClick = { retry++ }) { Text("Retry") }
                        } else Text("Opening the offline Bible…")
                    }
                }
            }
        }
    }
}

private data class View(val tab: Tab, val page: String, val address: Address, val translation: Translation)

private val historySaver = listSaver<SnapshotStateList<View>, String>(
    save = { entries ->
        entries.flatMap { (tab, page, address, translation) ->
            listOf(
                tab.name, page, address.book.toString(), address.chapter.toString(),
                address.verse?.toString().orEmpty(), translation.name
            )
        }
    },
    restore = { values ->
        mutableStateListOf<View>().apply {
            for (record in values.chunked(6)) if (record.size == 6) {
                add(
                    View(
                        Tab.valueOf(record[0]), record[1],
                        Address(record[2].toInt(), record[3].toInt(), record[4].toIntOrNull()),
                        Translation.valueOf(record[5])
                    )
                )
            }
        }
    }
)

private enum class ThemeMode(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Atlas(bible: Scripture, library: StudyLibrary) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("reader", 0) }
    val scope = rememberCoroutineScope()
    val writeLock = remember { Mutex() }
    var translation by rememberSaveable {
        mutableStateOf(Translation.entries.find { it.name == prefs.getString("translation", null) } ?: Translation.BSB)
    }
    var compareBook by rememberSaveable { mutableIntStateOf(0) }
    var compareChapter by rememberSaveable { mutableIntStateOf(0) }
    var compareVerse by rememberSaveable { mutableIntStateOf(0) }
    var compareEndVerse by rememberSaveable { mutableIntStateOf(0) }
    var themeMode by remember {
        mutableStateOf(
            ThemeMode.entries.find { it.name == prefs.getString("theme_mode", null) }
                ?: if (prefs.contains("night")) {
                    if (prefs.getBoolean("night", false)) ThemeMode.DARK else ThemeMode.LIGHT
                } else ThemeMode.SYSTEM
        )
    }
    val systemDark = isSystemInDarkTheme()
    val night = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    var size by remember { mutableIntStateOf(prefs.getInt("size", 20)) }
    var spacing by remember { mutableIntStateOf(prefs.getInt("spacing", 10)) }
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var page by rememberSaveable { mutableStateOf("") }
    var book by rememberSaveable { mutableIntStateOf(prefs.getInt("book", 1)) }
    var chapter by rememberSaveable { mutableIntStateOf(prefs.getInt("chapter", 1)) }
    var number by rememberSaveable { mutableIntStateOf(prefs.getInt("verse", 1)) }
    var navigation by rememberSaveable { mutableIntStateOf(0) }
    val address = Address(book, chapter, number)
    val history = rememberSaveable(saver = historySaver) { mutableStateListOf<View>() }
    val snackbar = remember { SnackbarHostState() }
    var about by rememberSaveable { mutableStateOf(false) }
    var selectedBook by rememberSaveable { mutableIntStateOf(0) }
    var selectedChapter by rememberSaveable { mutableIntStateOf(0) }
    var selectedVerseNum by rememberSaveable { mutableIntStateOf(0) }
    var preferences by rememberSaveable { mutableStateOf(false) }
    var full by rememberSaveable { mutableStateOf(false) }
    var saved by remember { mutableStateOf(emptyList<SavedVerse>()) }
    LaunchedEffect(library) { saved = withContext(Dispatchers.IO) { library.all() } }

    val selectedVerse by produceState<Verse?>(null, selectedBook, selectedChapter, selectedVerseNum, translation) {
        value = if (selectedBook in 1..66 && selectedChapter > 0 && selectedVerseNum > 0) {
            withContext(Dispatchers.IO) {
                bible.verse(Address(selectedBook, selectedChapter, selectedVerseNum), translation)
            }
        } else null
    }

    fun selectVerse(verse: Verse?) {
        if (verse == null) {
            selectedBook = 0; selectedChapter = 0; selectedVerseNum = 0
        } else {
            selectedBook = verse.address.book
            selectedChapter = verse.address.chapter
            selectedVerseNum = verse.address.verse ?: 1
        }
    }

    fun openCompare(at: Address, endVerse: Int? = null) {
        compareBook = at.book
        compareChapter = at.chapter
        compareVerse = at.verse ?: 1
        compareEndVerse = endVerse ?: 0
    }

    fun clearCompare() {
        compareBook = 0; compareChapter = 0; compareVerse = 0; compareEndVerse = 0
    }

    fun position(at: Address) {
        book = at.book
        chapter = at.chapter
        number = at.verse ?: 1
        prefs.edit().putInt("book", book).putInt("chapter", chapter).putInt("verse", number).apply()
    }
    fun pushView() {
        if (history.size >= 80) history.removeAt(0)
        history.add(View(tab, page, Address(book, chapter, number), translation))
    }
    fun show(next: Tab, route: String = "") {
        if (next == tab && route == page) return
        pushView()
        full = false
        tab = next
        page = route
    }
    fun open(at: Address, push: Boolean = true) {
        if (push) pushView()
        position(at)
        selectVerse(null)
        tab = Tab.BIBLE
        page = "chapter"
        navigation++
    }
    fun openCanonical(at: Address) = open(comparisonAddress(at, translation))
    fun back() {
        if (full) full = false
        else if (history.isNotEmpty()) {
            val previous = history.removeAt(history.lastIndex)
            translation = previous.translation
            prefs.edit().putString("translation", translation.name).apply()
            position(previous.address)
            tab = previous.tab
            page = previous.page
            navigation++
        } else {
            tab = Tab.HOME
            page = ""
        }
    }
    BackHandler(full || history.isNotEmpty() || tab != Tab.HOME) { back() }
    val exploreState = rememberSaveableStateHolder()
    val immersiveExplore = tab == Tab.EXPLORE && page.substringBefore('/') in setOf("Connections", "Timeline", "Biblical Atlas")
    SideEffect {
        val activity = context as? ComponentActivity
        val transparent = android.graphics.Color.TRANSPARENT
        val bars = if ((full || immersiveExplore) && !night) SystemBarStyle.light(transparent, android.graphics.Color.BLACK)
        else SystemBarStyle.dark(transparent)
        activity?.enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
    }
    val browser = LocalUriHandler.current
    val safeLinks = remember(browser, snackbar) {
        object : UriHandler {
            override fun openUri(uri: String) {
                try {
                    browser.openUri(uri)
                } catch (_: IllegalArgumentException) {
                    scope.launch { snackbar.showSnackbar("No app is available to open this link.") }
                } catch (_: android.content.ActivityNotFoundException) {
                    scope.launch { snackbar.showSnackbar("No app is available to open this link.") }
                }
            }
        }
    }
    CompositionLocalProvider(LocalUriHandler provides safeLinks) {
        MaterialTheme(colorScheme = if (night) dark else light) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    if (!full && !immersiveExplore) TopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(painterResource(R.drawable.atlas_emblem), null, Modifier.size(24.dp), tint = atlasGold)
                                Text("Scripture Atlas", fontFamily = FontFamily.Serif, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = atlasInk, titleContentColor = atlasIvory, actionIconContentColor = atlasGold
                        ),
                        actions = {
                            IconButton(onClick = { show(Tab.STUDY) }) {
                                Icon(painterResource(R.drawable.ic_search), "Search")
                            }
                            TextButton(
                                onClick = { preferences = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = atlasGold)
                            ) { Text("Settings") }
                        }
                    )
                },
                bottomBar = {
                    if (!full && !immersiveExplore) AtlasNavigation(tab) { show(it) }
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when (tab) {
                        Tab.HOME -> Home(
                            bible, address, { open(it) }, { show(Tab.BIBLE) },
                            { show(Tab.STUDY) }, { show(Tab.LIBRARY, "plans") }, { show(Tab.EXPLORE, it) }, ::openCanonical
                        )
                        Tab.BIBLE -> if (page == "chapter") key(navigation) {
                            Reader(
                                bible = bible,
                                address = address,
                                translation = translation,
                                selectTranslation = { version ->
                                    position(comparisonAddress(canonicalComparisonAddress(Address(book, chapter, number), translation), version))
                                    translation = version
                                    prefs.edit().putString("translation", version.name).apply()
                                    navigation++
                                },
                                size = size,
                                spacing = spacing,
                                saved = saved,
                                full = full,
                                toggle = { full = !full },
                                books = { full = false; show(Tab.BIBLE) },
                                openTimeline = { bookId -> full = false; show(Tab.EXPLORE, "Timeline/book:$bookId") },
                                open = { open(it, false) },
                                choose = { position(it.address); selectVerse(it) },
                                position = { position(it) }
                            )
                        } else Books(bible, translation) { open(it) }
                        Tab.EXPLORE -> exploreState.SaveableStateProvider(page) {
                            Explore(page, bible, { show(Tab.EXPLORE, it) }, ::openCanonical, ::back)
                        }
                        Tab.STUDY -> Column(Modifier.fillMaxSize()) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = page != "guide",
                                    onClick = { page = "" },
                                    label = { Text("Universal Search") },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = page == "guide",
                                    onClick = { page = "guide" },
                                    label = { Text("AI Study Guide") },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (page == "guide") {
                                StudyAssistantScreen(
                                    bible = bible,
                                    translation = translation,
                                    currentAddress = address,
                                    openVerse = ::openCanonical,
                                    explore = { route -> show(Tab.EXPLORE, route) }
                                )
                            } else {
                                Search(
                                    bible = bible,
                                    translation = translation,
                                    saved = saved,
                                    openSaved = ::openCanonical,
                                    open = { open(it) },
                                    compareRange = { range -> openCompare(canonicalComparisonAddress(range.start, translation), range.endVerse) },
                                    explore = { route -> show(Tab.EXPLORE, route) }
                                )
                            }
                        }
                        Tab.LIBRARY -> when (page) {
                            "plans" -> ReadingPlans(bible, ::openCanonical)
                            "collections" -> Collections(bible, library, saved, ::openCanonical)
                            else -> Library(
                                bible = bible,
                                library = library,
                                saved = saved,
                                onRestored = {
                                    scope.launch {
                                        saved = withContext(Dispatchers.IO) { library.all() }
                                        snackbar.showSnackbar("Backup restored to your Library.")
                                    }
                                },
                                section = { show(Tab.LIBRARY, it) },
                                open = ::openCanonical
                            )
                        }
                    }
                }
            }
            if (preferences) AlertDialog(
                onDismissRequest = { preferences = false },
                title = { Text("Reading Settings") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Appearance", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = {
                                        themeMode = mode
                                        prefs.edit()
                                            .putString("theme_mode", mode.name)
                                            .putBoolean("night", mode == ThemeMode.DARK)
                                            .apply()
                                    },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                        Text("Text Size · $size")
                        Slider(
                            size.toFloat(),
                            { size = it.toInt(); prefs.edit().putInt("size", size).apply() },
                            valueRange = 16f..36f
                        )
                        Text("Line Spacing · $spacing")
                        Slider(
                            spacing.toFloat(),
                            { spacing = it.toInt(); prefs.edit().putInt("spacing", spacing).apply() },
                            valueRange = 4f..20f
                        )
                        TextButton(onClick = { preferences = false; about = true }) { Text("About Scripture Atlas") }
                    }
                },
                confirmButton = { TextButton(onClick = { preferences = false }) { Text("Done") } }
            )
            if (about) AboutAtlas { about = false }
            if (compareBook in 1..66 && compareChapter > 0) {
                ComparisonStudio(
                    bible = bible,
                    address = Address(compareBook, compareChapter, compareVerse.takeIf { it > 0 }),
                    dismiss = ::clearCompare,
                    initialEndVerse = compareEndVerse.takeIf { it > 0 }
                ) { at, edition ->
                    clearCompare()
                    open(at)
                    translation = edition
                    prefs.edit().putString("translation", edition.name).apply()
                }
            }
            selectedVerse?.let { verse ->
                ModalBottomSheet(
                    onDismissRequest = { selectVerse(null) },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ) {
                    val canonicalAddr = canonicalComparisonAddress(verse.address, translation)
                    VerseSheet(
                        bible = bible,
                        library = library,
                        verse = verse,
                        translation = translation,
                        compare = {
                            selectVerse(null)
                            openCompare(canonicalAddr)
                        },
                        current = saved.find { it.address == canonicalAddr } ?: saved.find { it.address == verse.address },
                        onMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
                        save = { item ->
                            scope.launch {
                                try {
                                    writeLock.withLock {
                                        withContext(Dispatchers.IO) { library.save(item) }
                                        saved = (saved.filterNot { it.address == item.address } + listOf(item)
                                            .filter { it.bookmarked || it.highlighted || it.note.isNotBlank() })
                                            .sortedWith(compareBy({ it.address.book }, { it.address.chapter }, { it.address.verse }))
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: android.database.sqlite.SQLiteException) {
                                    snackbar.showSnackbar("Could not save your changes. Please try again.")
                                }
                            }
                        },
                        open = ::openCanonical
                    )
                }
            }
        }
    }
}

@Composable
internal fun Heading(text: String) = Text(
    text,
    modifier = Modifier.semantics { heading() },
    fontFamily = FontFamily.Serif,
    style = MaterialTheme.typography.headlineMedium
)

@Composable
internal fun Entry(title: String, subtitle: String = "", click: () -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = click).padding(vertical = 13.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium)
    }
    HorizontalDivider()
}

@Composable
private fun Books(bible: Scripture, translation: Translation, open: (Address) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val book = bible.books.getOrNull(selected - 1)
    LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
        item {
            if (book == null) {
                ArtworkHeader(R.drawable.atlas_chapel, 174) {
                    Text("The Holy Bible", fontFamily = FontFamily.Serif, fontSize = 36.sp, color = atlasIvory)
                    Text(translation.title + " · Offline", color = atlasGold)
                }
            } else Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                TextButton(onClick = { selected = 0 }) { Text("‹ All Books") }
                Heading(book.name)
            }
        }
        if (book == null) {
            bible.books.groupBy { if (it.id < 40) "Old Testament" else "New Testament" }.forEach { (testament, books) ->
                item {
                    Text(
                        testament,
                        Modifier.padding(start = 20.dp, top = 20.dp, bottom = 6.dp),
                        fontFamily = FontFamily.Serif,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                items(books, key = { it.id }) {
                    val eraLabel = bookChronology(it.id)?.era?.title
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        Entry(
                            it.name,
                            if (eraLabel != null) "${it.chapters} chapters · $eraLabel" else "${it.chapters} chapters"
                        ) { selected = it.id }
                    }
                }
            }
        } else items(book.chapters) { index ->
            Box(Modifier.padding(horizontal = 20.dp)) {
                Entry("Chapter " + (index + 1)) { open(Address(book.id, index + 1)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Reader(
    bible: Scripture,
    address: Address,
    translation: Translation,
    selectTranslation: (Translation) -> Unit,
    size: Int,
    spacing: Int,
    saved: List<SavedVerse>,
    full: Boolean,
    toggle: () -> Unit,
    books: () -> Unit,
    openTimeline: (Int) -> Unit,
    open: (Address) -> Unit,
    choose: (Verse) -> Unit,
    position: (Address) -> Unit
) {
    val verses by produceState<List<Verse>?>(null, address.book, address.chapter, translation) {
        value = withContext(Dispatchers.IO) { bible.chapter(address, translation) }
    }
    val loadedVerses = verses.orEmpty()
    val savedByAddress = remember(saved) { saved.associateBy { it.address } }
    val state = rememberLazyListState()
    var initialScrolled by remember(address.book, address.chapter, translation) { mutableStateOf(false) }
    LaunchedEffect(verses) {
        val list = verses ?: return@LaunchedEffect
        if (!initialScrolled && list.isNotEmpty()) {
            val targetIdx = list.indexOfFirst { (it.address.verse ?: 1) >= (address.verse ?: 1) }
                .takeIf { it >= 0 } ?: list.lastIndex.coerceAtLeast(0)
            state.scrollToItem(targetIdx)
            initialScrolled = true
        }
    }
    val onPosition by rememberUpdatedState(position)
    LaunchedEffect(state, loadedVerses) {
        if (loadedVerses.isEmpty()) return@LaunchedEffect
        snapshotFlow { state.firstVisibleItemIndex }.collect { index ->
            loadedVerses.getOrNull(index)?.address?.let(onPosition)
        }
    }

    var speakingVerseId by remember(address.book, address.chapter, translation) { mutableStateOf<Int?>(null) }
    var chapterPickerOpen by rememberSaveable { mutableStateOf(false) }
    val currentBook = bible.books[address.book - 1]
    val chronology = remember(address.book) { bookChronology(address.book) }
    val alongsidePreview = remember(chronology, bible) {
        chronology?.alongside.orEmpty().take(2).joinToString(" & ") { bible.books[it - 1].name }
    }

    Column(Modifier.fillMaxSize()) {
        FlowRow(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = books) { Text("Books") }
            TranslationPicker(translation, selectTranslation)
            TextButton(onClick = toggle) { Text(if (full) "Exit Full Screen" else "Full Screen") }
        }
        Surface(
            onClick = { chapterPickerOpen = true },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(horizontal = 15.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HorizontalDivider(Modifier.width(28.dp), color = MaterialTheme.colorScheme.primary)
                CenteredHeading(bible.label(address.copy(verse = null)) + " ▾")
                Text(
                    translation.name + " · Tap title for chapters · Tap a verse to study",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                chronology?.let { entry ->
                    val pillText = buildString {
                        append(entry.era.title)
                        if (alongsidePreview.isNotEmpty()) append(" · Alongside $alongsidePreview")
                        append(" →")
                    }
                    Surface(
                        onClick = { openTimeline(address.book) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            pillText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        ChapterAudio(currentBook.name, address.chapter, loadedVerses, translation) { speakingVerseId = it }
        if (verses == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(Modifier.weight(1f), state = state, contentPadding = PaddingValues(20.dp)) {
                items(loadedVerses, key = { it.id }) { verse ->
                    val canonical = canonicalComparisonAddress(verse.address, translation)
                    val record = savedByAddress[canonical] ?: savedByAddress[verse.address]
                    val marked = record?.highlighted == true
                    val isSpoken = speakingVerseId == verse.id
                    val bgColor = when {
                        isSpoken -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        marked -> MaterialTheme.colorScheme.secondaryContainer
                        else -> Color.Transparent
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(bgColor)
                            .heightIn(min = 48.dp).clickable(role = Role.Button) { choose(verse) }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.width(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                verse.address.verse.toString(),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium
                            )
                            val badges = buildString {
                                if (record?.bookmarked == true) append("★")
                                if (record?.note?.isNotBlank() == true) append("✎")
                            }
                            if (badges.isNotEmpty()) {
                                Text(badges, fontSize = 10.sp, color = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                        Text(verse.text, fontFamily = FontFamily.Serif, fontSize = size.sp, lineHeight = (size + spacing).sp)
                    }
                }
                bible.adjacent(address, 1)?.let { next ->
                    item {
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { open(next) }) { Text("Continue to " + bible.label(next)) }
                    }
                }
            }
        }
        val progress = remember(loadedVerses.size) {
            derivedStateOf {
                if (loadedVerses.isEmpty()) 0f
                else if (!state.canScrollForward) 1f
                else ((state.firstVisibleItemIndex + 1f) / loadedVerses.size).coerceIn(0f, 1f)
            }
        }
        LinearProgressIndicator(progress = { progress.value }, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val previous = bible.adjacent(address, -1)
            val next = bible.adjacent(address, 1)
            TextButton(onClick = { previous?.let(open) }, enabled = previous != null) { Text("‹ Previous") }
            TextButton(onClick = { next?.let(open) }, enabled = next != null) { Text("Next ›") }
        }
    }

    if (chapterPickerOpen) {
        AlertDialog(
            onDismissRequest = { chapterPickerOpen = false },
            title = { Text(currentBook.name + " · Chapters", fontFamily = FontFamily.Serif) },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (ch in 1..currentBook.chapters) {
                            val current = ch == address.chapter
                            if (current) {
                                Button(
                                    onClick = { chapterPickerOpen = false },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) { Text(ch.toString()) }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        chapterPickerOpen = false
                                        open(Address(currentBook.id, ch, 1))
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) { Text(ch.toString()) }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { chapterPickerOpen = false }) { Text("Close") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerseSheet(
    bible: Scripture,
    library: StudyLibrary,
    verse: Verse,
    translation: Translation,
    compare: () -> Unit,
    current: SavedVerse?,
    onMessage: (String) -> Unit,
    save: (SavedVerse) -> Unit,
    open: (Address) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val canonicalAddr = canonicalComparisonAddress(verse.address, translation)
    val saved = current ?: SavedVerse(canonicalAddr, false, false, "")
    var note by remember(verse.id) { mutableStateOf(saved.note) }
    var explore by remember(verse.id) { mutableStateOf(false) }
    var showCollections by remember(verse.id) { mutableStateOf(false) }
    var collections by remember(verse.id) { mutableStateOf(emptyList<ResearchCollection>()) }
    var memberIds by remember(verse.id) { mutableStateOf(emptySet<Long>()) }
    var links by remember(verse.id) { mutableStateOf<List<Reference>?>(null) }

    LaunchedEffect(verse.id, explore) {
        if (explore && links == null) {
            links = withContext(Dispatchers.IO) { bible.references(verse.copy(address = canonicalAddr)) }
        }
    }
    LaunchedEffect(verse.id, showCollections) {
        if (showCollections) {
            val loaded = withContext(Dispatchers.IO) {
                library.collections() to library.collectionsContaining(canonicalAddr)
            }
            collections = loaded.first
            memberIds = loaded.second
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Heading(bible.label(verse.address))
            Text(verse.text, fontFamily = FontFamily.Serif, fontSize = 20.sp, modifier = Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { explore = !explore }, modifier = Modifier.weight(1f)) {
                    Text(if (explore) "Hide Connections" else "Explore Verse")
                }
                OutlinedButton(onClick = compare, modifier = Modifier.weight(1f)) {
                    Text("Compare")
                }
            }
            val share = bible.label(verse.address) + " (" + translation.name + ")\n" + verse.text
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = saved.bookmarked,
                    onClick = { save(saved.copy(bookmarked = !saved.bookmarked)) },
                    label = { Text(if (saved.bookmarked) "★ Bookmarked" else "Bookmark") }
                )
                FilterChip(
                    selected = saved.highlighted,
                    onClick = { save(saved.copy(highlighted = !saved.highlighted)) },
                    label = { Text(if (saved.highlighted) "Highlighted" else "Highlight") }
                )
                AssistChip(
                    onClick = {
                        clipboard.setText(AnnotatedString(share))
                        onMessage("Copied " + bible.label(verse.address))
                    },
                    label = { Text("Copy") }
                )
                AssistChip(
                    onClick = {
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, share)
                        }, null))
                    },
                    label = { Text("Share") }
                )
                FilterChip(
                    selected = showCollections,
                    onClick = { showCollections = !showCollections },
                    label = { Text("+ Collection") }
                )
            }
            if (showCollections) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Research Collections", style = MaterialTheme.typography.labelLarge)
                        if (collections.isEmpty()) {
                            Text("Create a collection in Library → Research Collections first.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                collections.forEach { col ->
                                    val included = col.id in memberIds
                                    FilterChip(
                                        selected = included,
                                        onClick = {
                                            val nextIncluded = !included
                                            scope.launch {
                                                withContext(Dispatchers.IO) {
                                                    library.setCollectionPassage(col.id, canonicalAddr, nextIncluded)
                                                }
                                                memberIds = if (nextIncluded) memberIds + col.id else memberIds - col.id
                                            }
                                        },
                                        label = { Text(if (included) "✓ ${col.title}" else col.title) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            OutlinedTextField(
                note, { note = it },
                label = { Text(if (note != saved.note) "Personal Note (unsaved)" else "Personal Note") },
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = { save(saved.copy(note = note)); onMessage("Note saved.") }, enabled = note != saved.note) {
                Text("Save Note")
            }
            OnDeviceStudyGuideCard(bible = bible, verse = verse, translation = translation, links = links)
        }
        if (explore) {
            items(historyEvents.filter { event ->
                event.passages.any { ref ->
                    bible.parser.parse(ref)?.let { it.book == verse.address.book && it.chapter == verse.address.chapter } == true
                }
            }) { event ->
                val uri = LocalUriHandler.current
                Text(event.name, style = MaterialTheme.typography.titleLarge)
                Text(event.description)
                event.source?.let { source -> TextButton(onClick = { uri.openUri(source) }) { Text("Historical Source") } }
            }
            item {
                Text("Indexed Cross-References", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (links == null) "Loading…"
                    else if (links.isNullOrEmpty()) "No indexed references."
                    else "CrossReferences.org · CC BY 4.0"
                )
            }
            items(links.orEmpty()) { ref ->
                Entry(referenceLabel(bible, ref), ref.anchor + " · " + ref.first.text) { open(ref.first.address) }
            }
        }
    }
}

internal fun referenceLabel(bible: Scripture, ref: Reference) =
    bible.label(ref.first.address) + if (ref.first.id == ref.last.id) "" else "–" + bible.label(ref.last.address)

@Composable
private fun Search(
    bible: Scripture,
    translation: Translation,
    saved: List<SavedVerse>,
    openSaved: (Address) -> Unit,
    open: (Address) -> Unit,
    compareRange: (VerseRange) -> Unit,
    explore: (String) -> Unit
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var scopeFilter by rememberSaveable { mutableStateOf("All") }
    var results by remember { mutableStateOf(emptyList<Verse>()) }
    var directRange by remember { mutableStateOf<VerseRange?>(null) }
    var busy by remember { mutableStateOf(false) }
    val places by produceState(emptyList<AtlasPlace>(), context) {
        value = withContext(Dispatchers.IO) {
            try { AtlasContent.load(context).places } catch (_: Exception) { emptyList() }
        }
    }
    LaunchedEffect(query, translation) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            directRange = null
            results = emptyList()
            busy = false
            return@LaunchedEffect
        }
        busy = true
        delay(150)
        val (parsed, verses) = withContext(Dispatchers.IO) {
            val range = bible.parser.parseRange(trimmed)?.takeIf { bible.verse(it.start, translation) != null }
            range to bible.search(trimmed, translation)
        }
        directRange = parsed
        results = verses
        busy = false
    }

    val q = query.trim()
    val matchingNotes = remember(q, saved) { if (q.isEmpty()) emptyList() else saved.filter { it.note.contains(q, true) } }
    val matchingBooks = remember(q, bible) { if (q.isEmpty()) emptyList() else bible.books.filter { it.name.contains(q, true) } }
    val matchingPlaces = remember(q, places) {
        if (q.isEmpty()) emptyList()
        else places.filter { it.name.contains(q, true) || it.modern.contains(q, true) }.take(12)
    }
    val matchingPeople = remember(q) {
        if (q.isEmpty()) emptyList()
        else profiles.filter { it.name.contains(q, true) || it.detail.contains(q, true) }.take(10)
    }
    val matchingEvents = remember(q) {
        if (q.isEmpty()) emptyList()
        else historyEvents.filter { it.name.contains(q, true) || it.description.contains(q, true) }.take(10)
    }
    val matchingThemes = remember(q) {
        if (q.isEmpty()) emptyList()
        else themes.filter { it.title.contains(q, true) || it.text.contains(q, true) }.take(8)
    }

    val showScripture = scopeFilter == "All" || scopeFilter == "Scripture"
    val showPlaces = scopeFilter == "All" || scopeFilter == "Places"
    val showPeople = scopeFilter == "All" || scopeFilter == "People"
    val showTimeline = scopeFilter == "All" || scopeFilter == "Timeline"
    val showThemes = scopeFilter == "All" || scopeFilter == "Themes"
    val showNotes = scopeFilter == "All" || scopeFilter == "Notes"

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item {
            Heading("Study & Search")
            OutlinedTextField(
                query, { query = it },
                label = { Text("Search " + translation.name + ", places, people, timeline, notes") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") }
                }
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Scripture", "Places", "People", "Timeline", "Themes", "Notes").forEach { option ->
                    FilterChip(scopeFilter == option, { scopeFilter = option }, label = { Text(option) })
                }
            }
            if (q.isEmpty()) {
                Text("Try Daniel 7:13, John 3:16-18, Corinth, David, or covenant", Modifier.padding(vertical = 12.dp))
            } else if (busy) {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 6.dp))
            }
        }
        directRange?.let { range ->
            item {
                Entry(bible.rangeLabel(range), "Open Passage") { open(range.start) }
                if (range.endVerse != null && range.start.verse != null && range.endVerse > range.start.verse) {
                    TextButton(onClick = { compareRange(range) }) {
                        Text("Compare Translations · " + bible.rangeLabel(range))
                    }
                }
            }
        }
        if (q.isNotEmpty()) {
            if (showNotes && matchingNotes.isNotEmpty()) {
                items(matchingNotes) { Entry(bible.label(it.address), "Note · " + it.note) { openSaved(it.address) } }
            }
            if (showScripture && matchingBooks.isNotEmpty()) {
                items(matchingBooks, key = { "book:${it.id}" }) { Entry(it.name, "Bible Book") { open(Address(it.id, 1)) } }
            }
            if (showPlaces && matchingPlaces.isNotEmpty()) {
                items(matchingPlaces, key = { "place:${it.id}" }) {
                    Entry(it.name, "Biblical Atlas · " + it.modern) { explore("Biblical Atlas/" + it.name) }
                }
            }
            if (showPeople && matchingPeople.isNotEmpty()) {
                items(matchingPeople, key = { "person:${it.name}" }) {
                    Entry(it.name, "Person · " + it.passages.first()) { explore("People/" + it.name) }
                }
            }
            if (showTimeline && matchingEvents.isNotEmpty()) {
                items(matchingEvents, key = { "event:${it.name}" }) {
                    Entry(it.name, "Timeline · " + it.date()) { explore("Timeline/" + it.name) }
                }
            }
            if (showThemes && matchingThemes.isNotEmpty()) {
                items(matchingThemes, key = { "theme:${it.title}" }) {
                    Entry(it.title, "Theme · ${it.passages.size} passages") { explore("Themes") }
                }
            }
            if (showScripture && results.isNotEmpty()) {
                items(results, key = { "verse:${it.id}" }) { Entry(bible.label(it.address), it.text) { open(it.address) } }
            }
            val emptyAll = !busy && directRange == null &&
                (!showScripture || (results.isEmpty() && matchingBooks.isEmpty())) &&
                (!showNotes || matchingNotes.isEmpty()) &&
                (!showPlaces || matchingPlaces.isEmpty()) &&
                (!showPeople || matchingPeople.isEmpty()) &&
                (!showTimeline || matchingEvents.isEmpty()) &&
                (!showThemes || matchingThemes.isEmpty())
            if (emptyAll) item { Text("No matching results.") }
        }
    }
}

@Composable
private fun Library(
    bible: Scripture,
    library: StudyLibrary,
    saved: List<SavedVerse>,
    onRestored: () -> Unit,
    section: (String) -> Unit,
    open: (Address) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable { mutableStateOf("All") }
    var backupOpen by rememberSaveable { mutableStateOf(false) }
    var restoreText by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf<String?>(null) }

    val visible = remember(saved, filter) {
        saved.filter {
            when (filter) {
                "Bookmarks" -> it.bookmarked
                "Highlights" -> it.highlighted
                "Notes" -> it.note.isNotBlank()
                else -> true
            }
        }
    }
    val previews by produceState<Map<Address, String>>(emptyMap(), visible) {
        value = withContext(Dispatchers.IO) {
            visible.filter { it.note.isBlank() }.associate { it.address to bible.verse(it.address)?.text.orEmpty() }
        }
    }

    LazyColumn(contentPadding = PaddingValues(20.dp)) {
        item {
            Heading("Library")
            Entry("Reading Plans", "Follow a schedule and track your progress") { section("plans") }
            Entry("Research Collections", "Organize, rename, and export saved passages") { section("collections") }
            Entry("Backup & Restore", "Export or import notes, bookmarks, collections, and plans as JSON") {
                backupStatus = null
                backupOpen = true
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Bookmarks", "Highlights", "Notes").forEach {
                    FilterChip(filter == it, { filter = it }, label = { Text(it) })
                }
            }
            if (visible.isEmpty()) Text("Bookmark, highlight, or annotate a verse from the Bible reader.", Modifier.padding(top = 8.dp))
        }
        items(visible, key = { "${it.address.book}:${it.address.chapter}:${it.address.verse}" }) {
            Entry(bible.label(it.address), it.note.ifBlank { previews[it.address].orEmpty() }) { open(it.address) }
        }
    }

    if (backupOpen) {
        AlertDialog(
            onDismissRequest = { backupOpen = false },
            title = { Text("Backup & Restore") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Export your local bookmarks, highlights, notes, collections, saved places, and reading plans as portable JSON.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            scope.launch {
                                val json = withContext(Dispatchers.IO) { PersonalBackup.exportFromDevice(context, library) }
                                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "Scripture Atlas Backup")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }, null))
                            }
                        }) { Text("Share JSON") }
                        OutlinedButton(onClick = {
                            scope.launch {
                                val json = withContext(Dispatchers.IO) { PersonalBackup.exportFromDevice(context, library) }
                                clipboard.setText(AnnotatedString(json))
                                backupStatus = "Backup JSON copied to clipboard."
                            }
                        }) { Text("Copy JSON") }
                    }
                    HorizontalDivider()
                    OutlinedTextField(
                        value = restoreText,
                        onValueChange = { restoreText = it },
                        label = { Text("Paste Backup JSON to Restore") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(enabled = restoreText.isNotBlank(), onClick = {
                        val payload = restoreText.trim()
                        scope.launch {
                            try {
                                val count = withContext(Dispatchers.IO) {
                                    PersonalBackup.restoreToDevice(context, library, payload)
                                }
                                restoreText = ""
                                backupStatus = "Restored $count records."
                                onRestored()
                            } catch (_: Exception) {
                                backupStatus = "Could not parse backup JSON. Check that the full text was pasted."
                            }
                        }
                    }) { Text("Restore Backup") }
                    backupStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                }
            },
            confirmButton = { TextButton(onClick = { backupOpen = false }) { Text("Close") } }
        )
    }
}
