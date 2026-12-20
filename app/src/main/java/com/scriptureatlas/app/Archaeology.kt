package com.scriptureatlas.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp

private data class Evidence(val name: String, val date: String, val findspot: String, val category: String,
                            val summary: String, val limit: String, val passages: List<String>, val source: String,
                            val mappedPlace: String? = null)

private val evidence = listOf(
    Evidence("Tel Dan Stele", "9th century BCE", "Tel Dan", "Direct attestation · royal dynasty",
        "Fragments of an Aramaic victory monument include a reference read as the House of David.",
        "A reference to a dynasty does not establish the dates, borders, or individual events of David’s reign.",
        listOf("2 Samuel 5:4", "1 Kings 12:19"), "https://thejewishmuseum.org/exhibitions/tel-dan-stele/"),
    Evidence("Sennacherib Prism", "691 BCE", "Nineveh", "Contextual corroboration",
        "The Israel Museum’s clay prism describes Sennacherib’s campaign in Judah and names Hezekiah.",
        "The royal inscription presents the Assyrian account. It does not report the capture of Jerusalem.",
        listOf("2 Kings 18:13", "Isaiah 36:1", "2 Chronicles 32:1"),
        "https://www.imj.org.il/en/exhibitions/special-display-assyrian-campaign-judah-told-sennacherib-prism", "Jerusalem"),
    Evidence("Cyrus Cylinder", "Late 6th century BCE", "Babylon", "Contextual corroboration",
        "The royal inscription presents Cyrus’s takeover of Babylon and his restoration of cult images and sanctuaries.",
        "The cylinder does not name Jerusalem or quote the decree described in Ezra.",
        listOf("Ezra 1:1", "2 Chronicles 36:22"), "https://artsandculture.google.com/asset/cyrus-cylinder/4wHjbQnYhZgzVQ?hl=en")
)

@Composable
internal fun Archaeology(name: String, bible: Scripture, navigate: (String) -> Unit, open: (Address) -> Unit) {
    val uri = LocalUriHandler.current
    val artifact = evidence.firstOrNull { it.name == name }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (artifact == null) {
            item { Heading("Archaeology and Evidence") }
            items(evidence) { item -> Entry(item.name, item.date + " · " + item.category) { navigate("Archaeology/" + item.name) } }
        } else item {
            TextButton(onClick = { navigate("Archaeology") }) { Text("‹ All artifacts") }
            Heading(artifact.name)
            Text(artifact.date + " · " + artifact.findspot)
            Text(artifact.category, color = MaterialTheme.colorScheme.primary)
            Text(artifact.summary, Modifier.padding(vertical = 10.dp))
            Text(artifact.limit, style = MaterialTheme.typography.bodyMedium)
            for (passage in artifact.passages) bible.resolve(passage)?.let { address ->
                TextButton(onClick = { open(address) }) { Text(passage) }
            }
            artifact.mappedPlace?.let { place ->
                TextButton(onClick = { navigate("Biblical Atlas/" + place) }) { Text(place + " on the map") }
            }
            TextButton(onClick = { uri.openUri(artifact.source) }) { Text("Museum Record and Images") }
        }
    }
}

