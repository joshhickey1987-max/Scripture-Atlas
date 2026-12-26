package com.scriptureatlas.app

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import java.util.Locale

private val wordPattern = Regex("[\\p{L}\\p{N}]+(?:['’][\\p{L}]+)?")

internal fun changedWords(reference: String, candidate: String): List<IntRange> {
    val base = wordPattern.findAll(reference).map { it.value.lowercase(Locale.ROOT) }.toList()
    val words = wordPattern.findAll(candidate).toList()
    val values = words.map { it.value.lowercase(Locale.ROOT) }
    val lengths = Array(base.size + 1) { IntArray(values.size + 1) }
    for (i in base.indices.reversed()) for (j in values.indices.reversed()) {
        lengths[i][j] = if (base[i] == values[j]) lengths[i + 1][j + 1] + 1
            else maxOf(lengths[i + 1][j], lengths[i][j + 1])
    }
    var i = 0
    var j = 0
    val matched = mutableSetOf<Int>()
    while (i < base.size && j < values.size) {
        when {
            base[i] == values[j] -> { matched.add(j); i++; j++ }
            lengths[i + 1][j] >= lengths[i][j + 1] -> i++
            else -> j++
        }
    }
    return words.indices.filterNot { it in matched }.map { words[it].range }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ComparisonStudio(
    bible: Scripture,
    address: Address,
    dismiss: () -> Unit,
    initialEndVerse: Int? = null,
    open: (Address, Translation) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("comparison", 0) }
    val clipboard = LocalClipboardManager.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var order by remember {
        mutableStateOf(prefs.getString("order", "").orEmpty().split(",")
            .mapNotNull { name -> Translation.entries.find { it.name == name } }.distinct()
            .let { it + Translation.entries.filterNot(it::contains) })
    }
    var editions by remember {
        mutableStateOf(prefs.getStringSet("editions", Translation.entries.map { it.name }.toSet()).orEmpty().toSet())
    }
    var highlight by remember { mutableStateOf(prefs.getBoolean("highlight", false)) }
    var info by remember { mutableStateOf(false) }
    val first = address.verse ?: 1
    val initialLast = initialEndVerse?.takeIf { it >= first } ?: first
    var start by rememberSaveable(address, initialEndVerse) { mutableStateOf(first.toString()) }
    var end by rememberSaveable(address, initialEndVerse) { mutableStateOf(initialLast.toString()) }
    var mode by rememberSaveable(address, initialEndVerse) {
        mutableStateOf(if (initialEndVerse != null && initialEndVerse > first) "Range" else "Verse")
    }
    val readings by produceState<Map<Translation, Map<Address, Verse>>?>(null, bible, address.book, address.chapter) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            Translation.entries.associateWith { edition ->
                val chapter = bible.chapter(address, edition)
                val adjacent = if (edition == Translation.WEB && address.book == 45 && address.chapter == 16)
                    bible.chapter(address.copy(chapter = 14), edition).filter { it.address.verse in 24..26 } else emptyList()
                (chapter + adjacent).associateBy { canonicalComparisonAddress(it.address, edition) }
            }
        }
    }
    val numbers = remember(readings) {
        readings?.get(Translation.BSB)?.keys?.mapNotNull { it.verse }?.sorted().orEmpty()
    }
    val firstNumber = start.toIntOrNull()
    val lastNumber = end.toIntOrNull()
    val verses = when (mode) {
        "Chapter" -> numbers
        "Range" -> if (firstNumber != null && lastNumber != null && firstNumber <= lastNumber)
            numbers.filter { it in firstNumber..lastNumber } else emptyList()
        else -> listOf(first)
    }
    val visible = order.filter { it.name in editions }
    val baselineEdition = visible.firstOrNull() ?: Translation.BSB

    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    TopAppBar(title = { Text("Compare Translations", fontFamily = FontFamily.Serif) },
                        navigationIcon = { TextButton(onClick = dismiss) { Text("‹ Back") } })
                }
            ) { padding ->
                BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
                    val wide = maxWidth >= 840.dp
                    val loadedReadings = readings
                    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Heading(bible.label(address))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (option in listOf("Verse", "Range", "Chapter")) {
                                    FilterChip(mode == option, { mode = option }, label = { Text(option) })
                                }
                            }
                            if (mode == "Range") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    start,
                                    { start = it.filter(Char::isDigit).take(3) },
                                    label = { Text("First Verse") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    end,
                                    { end = it.filter(Char::isDigit).take(3) },
                                    label = { Text("Last Verse") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                            Row(Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (edition in order) {
                                    FilterChip(edition.name in editions, {
                                        editions = if (edition.name in editions && editions.size > 1) editions - edition.name
                                            else editions + edition.name
                                        prefs.edit().putStringSet("editions", editions).apply()
                                    }, label = { Text(edition.name) })
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(highlight, {
                                    highlight = !highlight
                                    prefs.edit().putBoolean("highlight", highlight).apply()
                                }, label = { Text("Highlight Differences") })
                                TextButton(onClick = { info = !info }) { Text("Editions & Order") }
                            }
                            if (highlight) Text(
                                "Gold marks words without a match in ${baselineEdition.name}’s word sequence. Capitalization and punctuation are ignored.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (info) for ((index, edition) in order.withIndex()) {
                                Row {
                                    Text(edition.title + " · " + edition.edition, Modifier.weight(1f))
                                    TextButton(enabled = index > 0, onClick = {
                                        order = order.toMutableList().apply { add(index - 1, removeAt(index)) }
                                        prefs.edit().putString("order", order.joinToString(",") { it.name }).apply()
                                    }) { Text("Move Up") }
                                }
                            }
                            if (loadedReadings == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                            else if (verses.isEmpty()) Text("Enter a verse range within this chapter.")
                        }
                        if (loadedReadings != null) {
                            items(verses, key = { it }) { number ->
                                val target = address.copy(verse = number)
                                val base = loadedReadings[baselineEdition]?.get(target)?.text
                                if (mode != "Verse") Text(bible.label(target), style = MaterialTheme.typography.titleMedium)
                                val cards: @Composable (Translation, Modifier) -> Unit = { edition, modifier ->
                                    val reading = loadedReadings[edition]?.get(target)
                                    val copy = reading?.let { bible.label(it.address) + " (" + edition.name + ")\n" + it.text }
                                    ComparisonCard(edition, reading, target, bible, if (highlight && edition != baselineEdition) base else null,
                                        modifier, { reading?.let { open(it.address, edition) } },
                                        {
                                            copy?.let {
                                                clipboard.setText(AnnotatedString(it))
                                                scope.launch { snackbar.showSnackbar("Copied ${edition.name} reading.") }
                                            }
                                        },
                                        { copy?.let {
                                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, it)
                                            }, null))
                                        } })
                                }
                                if (wide) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    visible.forEach { cards(it, Modifier.weight(1f)) }
                                } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    visible.forEach { cards(it, Modifier.fillMaxWidth()) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonCard(edition: Translation, reading: Verse?, target: Address, bible: Scripture,
                           base: String?, modifier: Modifier, open: () -> Unit, copy: () -> Unit, share: () -> Unit) {
    val words = reading?.text
    val changed = remember(words, base) { if (words != null && base != null) changedWords(base, words) else emptyList() }
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(edition.name + " · " + edition.title, color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge)
            if (reading != null && reading.address != target) {
                Text(bible.label(reading.address), style = MaterialTheme.typography.labelMedium)
            }
            val text = buildAnnotatedString {
                append(words ?: "This verse is absent in this edition.")
                changed.forEach { addStyle(SpanStyle(background = Color(0xFFF1C989), color = atlasInk), it.first, it.last + 1) }
            }
            Text(text, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyLarge)
            if (reading != null) Row(Modifier.horizontalScroll(rememberScrollState())) {
                TextButton(onClick = open) { Text("Open Chapter") }
                TextButton(onClick = copy) { Text("Copy") }
                TextButton(onClick = share) { Text("Share") }
            }
        }
    }
}

