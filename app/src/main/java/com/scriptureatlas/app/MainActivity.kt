package com.scriptureatlas.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val parchment = Color(0xFFF5EADB)
private val light = lightColorScheme(
    primary = Color(0xFF785017), onPrimary = Color.White,
    background = parchment, onBackground = Color(0xFF2D231C),
    surface = parchment, onSurface = Color(0xFF2D231C),
    surfaceContainer = Color(0xFFFFF5E8), surfaceVariant = Color(0xFFEBDAC2),
    onSurfaceVariant = Color(0xFF534435), outlineVariant = Color(0xFFD7C5AE),
    secondaryContainer = Color(0xFFF2D79F), onSecondaryContainer = Color(0xFF35230D)
)
private val dark = darkColorScheme(
    primary = atlasGold, onPrimary = atlasInk,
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
                    if (failure is kotlinx.coroutines.CancellationException) throw failure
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
            listOf(tab.name, page, address.book.toString(), address.chapter.toString(),
                address.verse?.toString().orEmpty(), translation.name)
        }
    },
    restore = { values ->
        mutableStateListOf<View>().apply {
            for (record in values.chunked(6)) if (record.size == 6) {
                add(View(Tab.valueOf(record[0]), record[1],
                    Address(record[2].toInt(), record[3].toInt(), record[4].toIntOrNull()),
                    Translation.valueOf(record[5])))
            }
        }
    }
)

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
    var compare by remember { mutableStateOf<Address?>(null) }
    var night by remember { mutableStateOf(prefs.getBoolean("night", false)) }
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
    var selected by remember { mutableStateOf<Verse?>(null) }
    var preferences by remember { mutableStateOf(false) }
    var full by rememberSaveable { mutableStateOf(false) }
    var saved by remember { mutableStateOf(emptyList<SavedVerse>()) }
    LaunchedEffect(library) { saved = withContext(Dispatchers.IO) { library.all() } }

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
        selected = null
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
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }, topBar = {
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
                    TextButton(onClick = { preferences = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = atlasGold)) { Text("Settings") }
                }
            )
        }, bottomBar = {
            if (!full && !immersiveExplore) AtlasNavigation(tab) { show(it) }
        }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    Tab.HOME -> Home(bible, address, { open(it) }, { show(Tab.BIBLE) },
                        { show(Tab.STUDY) }, { show(Tab.LIBRARY, "plans") }, { show(Tab.EXPLORE, it) }, ::openCanonical)
                    Tab.BIBLE -> if (page == "chapter") key(navigation) {
                        Reader(bible, address, translation, { version ->
                            position(comparisonAddress(canonicalComparisonAddress(Address(book, chapter, number), translation), version))
                            translation = version
                            prefs.edit().putString("translation", version.name).apply()
                            navigation++
                        }, size, spacing, saved, full, { full = !full },
                            { full = false; show(Tab.BIBLE) }, { open(it, false) },
                            { position(it.address); selected = it }, { position(it) })
                    } else Books(bible, translation) { open(it) }
                    Tab.EXPLORE -> exploreState.SaveableStateProvider(page) {
                        Explore(page, bible, { show(Tab.EXPLORE, it) }, ::openCanonical, ::back)
                    }
                    Tab.STUDY -> Search(bible, translation, saved, ::openCanonical) { open(it) }
                    Tab.LIBRARY -> when (page) {
                        "plans" -> ReadingPlans(bible, ::openCanonical)
                        "collections" -> Collections(bible, library, saved, ::openCanonical)
                        else -> Library(bible, saved, { show(Tab.LIBRARY, it) }, ::openCanonical)
                    }
                }
            }
        }
        if (preferences) AlertDialog(onDismissRequest = { preferences = false },
            title = { Text("Reading Settings") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Dark Theme", Modifier.weight(1f))
                        Switch(night, { night = it; prefs.edit().putBoolean("night", it).apply() })
                    }
                    Text("Text Size · " + size)
                    Slider(size.toFloat(), { size = it.toInt(); prefs.edit().putInt("size", size).apply() },
                        valueRange = 16f..36f)
                    Text("Line Spacing · " + spacing)
                    Slider(spacing.toFloat(), { spacing = it.toInt(); prefs.edit().putInt("spacing", spacing).apply() },
                        valueRange = 4f..20f)
                    TextButton(onClick = { preferences = false; about = true }) { Text("About Scripture Atlas") }
                }
            }, confirmButton = { TextButton(onClick = { preferences = false }) { Text("Done") } })
        if (about) AboutAtlas { about = false }
        compare?.let { addressToCompare ->
            ComparisonStudio(bible, addressToCompare, { compare = null }) { at, edition ->
                compare = null
                open(at)
                translation = edition
                prefs.edit().putString("translation", edition.name).apply()
            }
        }
        selected?.let { verse ->
            ModalBottomSheet(onDismissRequest = { selected = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                VerseSheet(bible, verse, translation, { selected = null; compare = canonicalComparisonAddress(verse.address, translation) }, saved.find { it.address == canonicalComparisonAddress(verse.address, translation) } ?: saved.find { it.address == verse.address }, { item ->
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
                }, ::openCanonical)
            }
        }
    }
}
}


@Composable
internal fun Heading(text: String) = Text(text, modifier = Modifier.semantics { heading() }, fontFamily = FontFamily.Serif,
    style = MaterialTheme.typography.headlineMedium)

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
                TextButton(onClick = { selected = 0 }) { Text("‹ All books") }
                Heading(book.name)
            }
        }
        if (book == null) {
            bible.books.groupBy { if (it.id < 40) "Old Testament" else "New Testament" }.forEach { (testament, books) ->
                item {
                    Text(testament, Modifier.padding(start = 20.dp, top = 20.dp, bottom = 6.dp),
                        fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleLarge)
                }
                items(books, key = { it.id }) {
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        Entry(it.name, it.chapters.toString() + " chapters") { selected = it.id }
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
private fun Reader(bible: Scripture, address: Address, translation: Translation, selectTranslation: (Translation) -> Unit, size: Int, spacing: Int, saved: List<SavedVerse>,
                   full: Boolean, toggle: () -> Unit, books: () -> Unit, open: (Address) -> Unit,
                   choose: (Verse) -> Unit, position: (Address) -> Unit) {
    val verses = remember(address.book, address.chapter, translation) { bible.chapter(address, translation) }
    val state = rememberLazyListState(verses.indexOfFirst { (it.address.verse ?: 1) >= (address.verse ?: 1) }.takeIf { it >= 0 } ?: verses.lastIndex.coerceAtLeast(0))
    val onPosition by rememberUpdatedState(position)
    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex }.collect { index ->
            verses.getOrNull(index)?.address?.let(onPosition)
        }
    }
    Column(Modifier.fillMaxSize()) {
        FlowRow(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = books) { Text("Books") }
            TranslationPicker(translation, selectTranslation)
            TextButton(onClick = toggle) { Text(if (full) "Exit Full Screen" else "Full Screen") }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
            .padding(horizontal = 15.dp, vertical = 11.dp)) {
            HorizontalDivider(Modifier.width(28.dp).padding(bottom = 6.dp), color = MaterialTheme.colorScheme.primary)
            CenteredHeading(bible.label(address.copy(verse = null)))
            Text(translation.name + " · Tap a verse to study it.", style = MaterialTheme.typography.labelMedium)
        }
        ChapterAudio(bible.books[address.book - 1].name, address.chapter, verses, translation)
        LazyColumn(Modifier.weight(1f), state = state, contentPadding = PaddingValues(20.dp)) {
            items(verses, key = { it.id }) { verse ->
                val marked = saved.any { (it.address == canonicalComparisonAddress(verse.address, translation) || it.address == verse.address) && it.highlighted }
                val color = if (marked) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(color)
                    .heightIn(min = 48.dp).clickable(role = Role.Button) { choose(verse) }.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(verse.address.verse.toString(), Modifier.width(30.dp),
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    Text(verse.text, fontFamily = FontFamily.Serif, fontSize = size.sp, lineHeight = (size + spacing).sp)
                }
            }
            bible.adjacent(address, 1)?.let { next ->
                item { Button(onClick = { open(next) }) { Text("Continue to " + bible.label(next)) } }
            }
        }
        LinearProgressIndicator(progress = {
            ((state.firstVisibleItemIndex + 1f) / verses.size.coerceAtLeast(1)).coerceAtMost(1f)
        }, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val previous = bible.adjacent(address, -1)
            val next = bible.adjacent(address, 1)
            TextButton(onClick = { previous?.let(open) }, enabled = previous != null) { Text("‹ Previous") }
            TextButton(onClick = { next?.let(open) }, enabled = next != null) { Text("Next ›") }
        }
    }
}

@Composable
private fun VerseSheet(bible: Scripture, verse: Verse, translation: Translation, compare: () -> Unit, current: SavedVerse?,
                       save: (SavedVerse) -> Unit, open: (Address) -> Unit) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val saved = current ?: SavedVerse(canonicalComparisonAddress(verse.address, translation), false, false, "")
    var note by remember(verse.id) { mutableStateOf(saved.note) }
    var explore by remember(verse.id) { mutableStateOf(false) }
    var links by remember(verse.id) { mutableStateOf<List<Reference>?>(null) }
    LaunchedEffect(verse.id, explore) {
        if (explore) links = withContext(Dispatchers.IO) { bible.references(verse.copy(address = canonicalComparisonAddress(verse.address, translation))) }
    }
    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
        item {
            Heading(bible.label(verse.address))
            TextButton(onClick = compare) { Text("Compare Translations") }
            Button(onClick = { explore = !explore }) { Text(if (explore) "Hide Exploration" else "Explore Verse") }
            Text(verse.text, fontFamily = FontFamily.Serif, fontSize = 20.sp, modifier = Modifier.padding(vertical = 12.dp))
            Row {
                TextButton(onClick = { save(saved.copy(bookmarked = !saved.bookmarked)) }) {
                    Text(if (saved.bookmarked) "Remove Bookmark" else "Bookmark")
                }
                TextButton(onClick = { save(saved.copy(highlighted = !saved.highlighted)) }) {
                    Text(if (saved.highlighted) "Clear Highlight" else "Highlight")
                }
            }
            Row {
                val share = bible.label(verse.address) + " (" + translation.name + ")\n" + verse.text
                TextButton(onClick = { clipboard.setText(AnnotatedString(share)) }) { Text("Copy") }
                TextButton(onClick = {
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, share)
                    }, null))
                }) { Text("Share") }
            }
            OutlinedTextField(note, { note = it }, label = { Text("Personal Note") }, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { save(saved.copy(note = note)) }, enabled = note != saved.note) { Text("Save Note") }

        }
        if (explore) {
            items(historyEvents.filter { event -> event.passages.any { ref ->
                bible.parser.parse(ref)?.let { it.book == verse.address.book && it.chapter == verse.address.chapter } == true
            } }) { event ->
                val uri = androidx.compose.ui.platform.LocalUriHandler.current
                Text(event.name, style = MaterialTheme.typography.titleLarge)
                Text(event.description)
                event.source?.let { source -> TextButton(onClick = { uri.openUri(source) }) { Text("Historical Source") } }
            }
            item {
                Text("Indexed Cross-References", style = MaterialTheme.typography.titleLarge)
                Text(if (links == null) "Loading…" else if (links.isNullOrEmpty()) "No indexed references."
                    else "CrossReferences.org · CC BY 4.0")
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
private fun Search(bible: Scripture, translation: Translation, saved: List<SavedVerse>, openSaved: (Address) -> Unit, open: (Address) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<Verse>()) }
    var direct by remember { mutableStateOf<Address?>(null) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(query, translation) {
        direct = null
        results = emptyList()
        busy = true
        val (reference, verses) = withContext(Dispatchers.IO) { bible.parser.parse(query)?.takeIf { bible.verse(it, translation) != null } to bible.search(query, translation) }
        direct = reference
        results = verses
        busy = false
    }
    LazyColumn(contentPadding = PaddingValues(20.dp)) {
        item {
            Heading("Study")
            OutlinedTextField(query, { query = it }, label = { Text("Search " + translation.name + " or notes") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            if (query.isBlank()) Text("Try Daniel 7:13, Ps 23 or covenant", Modifier.padding(vertical = 12.dp))
            else if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        direct?.let { item { Entry(bible.label(it), "Open Passage") { open(it) } } }
        if (query.isNotBlank()) {
            items(saved.filter { it.note.contains(query, true) }) { Entry(bible.label(it.address), it.note) { openSaved(it.address) } }
            items(bible.books.filter { it.name.contains(query, true) }) { Entry(it.name, "Bible Book") { open(Address(it.id, 1)) } }
            items(results, key = { it.id }) { Entry(bible.label(it.address), it.text) { open(it.address) } }
            if (!busy && direct == null && results.isEmpty() &&
                saved.none { it.note.contains(query, true) } && bible.books.none { it.name.contains(query, true) }) item { Text("No matching verses.") }
        }
    }
}

@Composable
private fun Library(bible: Scripture, saved: List<SavedVerse>, section: (String) -> Unit, open: (Address) -> Unit) {
    var filter by rememberSaveable { mutableStateOf("All") }
    val visible = saved.filter {
        when (filter) {
            "Bookmarks" -> it.bookmarked
            "Highlights" -> it.highlighted
            "Notes" -> it.note.isNotBlank()
            else -> true
        }
    }
    LazyColumn(contentPadding = PaddingValues(20.dp)) {
        item {
            Heading("Library")
            Entry("Reading Plans", "Follow a schedule and track your progress") { section("plans") }
            Entry("Research Collections", "Organize and export saved passages") { section("collections") }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Bookmarks", "Highlights", "Notes").forEach {
                    FilterChip(filter == it, { filter = it }, label = { Text(it) })
                }
            }
            if (visible.isEmpty()) Text("Bookmark, highlight or annotate a verse from the Bible reader.")
        }
        items(visible) {
            Entry(bible.label(it.address), it.note.ifBlank { bible.verse(it.address)?.text.orEmpty() }) { open(it.address) }
        }
    }
}

