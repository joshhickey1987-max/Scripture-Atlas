package com.scriptureatlas.app

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class ResearchCollection(val id: Long, val title: String)

@Composable
internal fun Collections(bible: Scripture, library: StudyLibrary, saved: List<SavedVerse>,
                         open: (Address) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var collections by remember { mutableStateOf(emptyList<ResearchCollection>()) }
    var selection by rememberSaveable { mutableLongStateOf(0) }
    var passages by remember { mutableStateOf(emptyList<Address>()) }
    var error by remember { mutableStateOf<String?>(null) }
    var writing by remember { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(library) {
        try { collections = withContext(Dispatchers.IO) { library.collections() } }
        catch (_: android.database.sqlite.SQLiteException) { error = "Could not load your collections." }
    }
    LaunchedEffect(library, selection) {
        passages = emptyList()
        try { passages = withContext(Dispatchers.IO) { library.collectionPassages(selection) } }
        catch (_: android.database.sqlite.SQLiteException) { error = "Could not load saved passages." }
    }

    fun updatePassage(id: Long, address: Address, include: Boolean) {
        if (writing) return
        writing = true
        error = null
        scope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    library.setCollectionPassage(id, address, include)
                    library.collectionPassages(id)
                }
                if (selection == id) passages = updated
            } catch (_: android.database.sqlite.SQLiteException) {
                error = "Could not update this collection. Please try again."
            } finally {
                writing = false
            }
        }
    }
    val collection = collections.firstOrNull { it.id == selection }
    LazyColumn(contentPadding = PaddingValues(20.dp)) {
        item {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (collection == null) {
                Heading("Research Collections")
                OutlinedTextField(title, { title = it }, label = { Text("Collection Name") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                Button(onClick = {
                    val name = title.trim()
                    if (!writing) {
                        writing = true
                        error = null
                        scope.launch {
                            try {
                                val created = withContext(Dispatchers.IO) {
                                    library.createCollection(name)
                                    library.collections()
                                }
                                collections = created
                                val collectionId = created.firstOrNull { it.title == name }?.id
                                    ?: created.firstOrNull { it.title.equals(name, true) }?.id
                                if (collectionId != null) {
                                    title = ""
                                    selection = collectionId
                                }
                            } catch (_: android.database.sqlite.SQLiteException) {
                                error = "Could not create the collection. Please try again."
                            } finally {
                                writing = false
                            }
                        }
                    }
                }, enabled = title.isNotBlank() && !writing) { Text("Create Collection") }
            } else {
                TextButton(onClick = { selection = 0 }) { Text("All Collections") }
                Heading(collection.title)
                TextButton(onClick = {
                    scope.launch {
                        val text = withContext(Dispatchers.IO) {
                            buildString {
                                appendLine(collection.title)
                                for (address in passages) {
                                    val verse = bible.verse(address) ?: continue
                                    appendLine()
                                    appendLine(bible.label(address) + " (Berean Standard Bible)")
                                    appendLine(verse.text)
                                    saved.firstOrNull { it.address == address }?.note?.takeIf { it.isNotBlank() }
                                        ?.let { appendLine("Note: " + it) }
                                }
                                appendLine()
                                appendLine("Bible source: https://berean.bible/downloads.htm")
                            }
                        }
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, collection.title)
                            putExtra(Intent.EXTRA_TEXT, text)
                        }, null))
                    }
                }, enabled = passages.isNotEmpty()) { Text("Export Study") }
            }
        }
        if (collection == null) items(collections, key = { it.id }) {
            Entry(it.title) { selection = it.id }
        } else {
            items(passages) { address ->
                Entry(bible.label(address), bible.verse(address)?.text.orEmpty()) { open(address) }
                TextButton(enabled = !writing, onClick = { updatePassage(collection.id, address, false) }) { Text("Remove from Collection") }
            }
            item { Text("Add Saved Passages", style = MaterialTheme.typography.titleMedium) }
            items(saved.filter { it.address !in passages }) { item ->
                TextButton(enabled = !writing, onClick = { updatePassage(collection.id, item.address, true) }) { Text("Add " + bible.label(item.address)) }
            }
        }
    }
}
