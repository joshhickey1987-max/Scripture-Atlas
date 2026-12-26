package com.scriptureatlas.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutAtlas(dismiss: () -> Unit) {
    val uri = LocalUriHandler.current
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(topBar = {
            TopAppBar(title = { Text("About Scripture Atlas", fontFamily = FontFamily.Serif) },
                navigationIcon = { TextButton(onClick = dismiss) { Text("‹ Back") } })
        }) { insets ->
            LazyColumn(Modifier.fillMaxSize().padding(insets),
                contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    CenteredHeading("Scripture Atlas · v1.0.0")
                    Text("Privacy Policy", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Scripture Atlas stores notes, bookmarks, highlights, reading progress, collections, saved places and preferences on your device. The app has no account, advertising, or analytics SDK.")
                    Text("When you play recorded narration, Bible Hub and Open Bible receive requests for the selected chapter and narrator, along with standard network information such as your IP address. Device Voice uses Android’s installed offline speech engine.")
                    Text("When you choose Satellite or Streets map views, Scripture Atlas downloads high-resolution map tiles from Esri ArcGIS (server.arcgisonline.com / services.arcgisonline.com) or CARTO / OpenStreetMap (basemaps.cartocdn.com) and caches them locally. Switch to Offline view for fully offline maps.")
                    Text("When available on supported devices, the On-Device Study Guide runs locally via Android AICore (Gemini Nano) with no cloud API key or external prompt upload.")
                    Text("Share and Export send content to the app you choose. Map and source links open a separate service. You can remove individual saved items in the app or remove its local data in Android’s App Info settings.")
                }
                item { Heading("Content Sources") }
                item { Entry("Berean Standard Bible", "Public-domain text and audio") { uri.openUri("https://berean.bible/licensing.htm") } }
                item { Entry("eBible.org", "KJV, WEB, ASV and YLT editions") { uri.openUri("https://ebible.org/Scriptures/") } }
                item { Entry("CrossReferences.org", "Indexed Cross-References · CC BY 4.0") { uri.openUri("https://crossreferences.org/project/data/") } }
                item { Entry("OpenBible.info", "Selected and reformatted place identifications · CC BY 4.0") { uri.openUri("https://www.openbible.info/geo/") } }
                item { Entry("Esri World Imagery & Labels", "Street-level satellite imagery & modern overlays (Esri, Maxar, Earthstar Geographics, TomTom)") { uri.openUri("https://www.arcgis.com/home/item.html?id=10df2279f9684e4a9f6a7f08febac2a9") } }
                item { Entry("OpenStreetMap & CARTO Voyager", "Modern street map tiles · © OpenStreetMap contributors, © CARTO") { uri.openUri("https://www.openstreetmap.org/copyright") } }
                item { Entry("Natural Earth", "Adapted public-domain offline basemap") { uri.openUri("https://www.naturalearthdata.com/about/terms-of-use/") } }
                item {
                    TextButton(onClick = { uri.openUri("https://creativecommons.org/licenses/by/4.0/") }) {
                        Text("Creative Commons Attribution 4.0 License")
                    }
                }
            }
        }
    }
}

