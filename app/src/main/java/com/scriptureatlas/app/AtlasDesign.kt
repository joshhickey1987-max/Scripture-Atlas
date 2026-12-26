package com.scriptureatlas.app

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val atlasInk = Color(0xFF111E2B)
internal val atlasGold = Color(0xFFF1C989)
internal val atlasIvory = Color(0xFFFFF2DA)
internal val atlasForest = Color(0xFF244739)
internal val atlasTerracotta = Color(0xFFAA6548)

internal enum class Tab(val label: String, @DrawableRes val icon: Int) {
    HOME("Home", R.drawable.ic_home),
    BIBLE("Bible", R.drawable.ic_book),
    EXPLORE("Explore", R.drawable.atlas_emblem),
    STUDY("Study", R.drawable.ic_search),
    LIBRARY("Library", R.drawable.ic_library)
}

@Composable
internal fun CenteredHeading(text: String) {
    Text(text, modifier = Modifier.fillMaxWidth().semantics { heading() },
        textAlign = TextAlign.Center, fontFamily = FontFamily.Serif,
        style = MaterialTheme.typography.headlineMedium)
}

@Composable
internal fun AtlasNavigation(tab: Tab, select: (Tab) -> Unit) {
    Surface(
        color = atlasInk,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = BorderStroke(1.dp, atlasGold.copy(alpha = .38f))
    ) {
        NavigationBar(containerColor = Color.Transparent) {
            Tab.entries.forEach { destination ->
                val selected = tab == destination
                NavigationBarItem(
                    selected = selected,
                    onClick = { select(destination) },
                    icon = {
                        val featured = destination == Tab.EXPLORE
                        Box(Modifier.size(38.dp).then(
                            if (featured) Modifier.background(
                                if (selected) atlasGold else Color(0xFF2B3C49), CircleShape
                            ) else Modifier
                        ), contentAlignment = Alignment.Center) {
                            Icon(painterResource(destination.icon), contentDescription = null,
                                modifier = Modifier.size(if (featured) 30.dp else 23.dp),
                                tint = if (featured && selected) atlasInk else atlasGold)
                        }
                    },
                    label = { Text(destination.label, style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = Color(0xFF314456), selectedTextColor = atlasGold,
                        unselectedTextColor = atlasIvory, unselectedIconColor = atlasIvory
                    )
                )
            }
        }
    }
}

@Composable
internal fun ArtworkHeader(@DrawableRes art: Int, minHeight: Int, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = minHeight.dp)) {
        Image(painterResource(art), contentDescription = null, modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            0f to atlasInk.copy(alpha = .80f), .65f to atlasInk.copy(alpha = .42f), 1f to Color.Transparent
        )))
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 24.dp, vertical = 25.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
    }
}

private val dailyScriptureChoices = listOf(
    Address(1, 1, 1), Address(5, 6, 5), Address(6, 1, 9), Address(19, 19, 1),
    Address(19, 23, 1), Address(19, 27, 1), Address(19, 46, 1), Address(19, 103, 8),
    Address(19, 119, 105), Address(19, 121, 1), Address(20, 3, 5), Address(23, 40, 31),
    Address(23, 41, 10), Address(24, 29, 11), Address(25, 3, 22), Address(33, 6, 8),
    Address(40, 5, 14), Address(40, 6, 33), Address(40, 11, 28), Address(43, 1, 14),
    Address(43, 3, 16), Address(43, 8, 12), Address(43, 14, 27), Address(45, 8, 28),
    Address(45, 12, 2), Address(47, 5, 17), Address(49, 2, 8), Address(50, 4, 6),
    Address(58, 11, 1), Address(66, 21, 5)
)

@Composable
internal fun Home(
    bible: Scripture, address: Address, open: (Address) -> Unit,
    browse: () -> Unit, search: () -> Unit, plans: () -> Unit, explore: (String) -> Unit, openDaily: (Address) -> Unit
) {
    val daily by androidx.compose.runtime.produceState<Verse?>(null, bible) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            bible.verse(dailyScriptureChoices[Math.floorMod(java.time.LocalDate.now().toEpochDay(), dailyScriptureChoices.size)])
        }
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            ArtworkHeader(R.drawable.atlas_sunrise, 250) {
                HorizontalDivider(Modifier.width(36.dp), color = atlasGold, thickness = 2.dp)
                Text("Discover How the Bible Connects", fontFamily = FontFamily.Serif,
                    fontSize = 34.sp, lineHeight = 39.sp, color = atlasIvory)
                Button(onClick = { open(address) }, colors = ButtonDefaults.buttonColors(
                    containerColor = atlasGold, contentColor = atlasInk
                )) { Text("Continue Reading · " + bible.label(address)) }
            }
        }
        item {
            Surface(onClick = search, modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    Icon(painterResource(R.drawable.ic_search), contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("Search Scripture, Places, People & Notes")
                }
            }
        }
        daily?.let { verse ->
            item {
                Surface(onClick = { openDaily(verse.address) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    shape = RoundedCornerShape(18.dp), color = atlasInk, contentColor = atlasIvory,
                    border = BorderStroke(1.dp, atlasGold.copy(alpha = .75f))) {
                    Column(Modifier.padding(17.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Today’s Scripture", color = atlasGold, style = MaterialTheme.typography.labelLarge)
                        Text(verse.text, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
                            fontSize = 20.sp, lineHeight = 27.sp)
                        Text(bible.label(verse.address) + "  ·  BSB", color = atlasGold,
                            style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Shortcut("Read Scripture", R.drawable.ic_book, Modifier.weight(1f), browse)
                    Shortcut("Reading Plans", R.drawable.ic_calendar, Modifier.weight(1f), plans)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Shortcut("Timeline", R.drawable.ic_timeline, Modifier.weight(1f)) { explore("Timeline") }
                    Shortcut("Connections", R.drawable.atlas_emblem, Modifier.weight(1f)) { explore("Connections") }
                }
                Entry("Biblical Atlas", "Aerial & parchment maps with 628 places and guided journeys") { explore("Biblical Atlas") }
                Entry("Gospel Harmony", "Compare parallel accounts across the four Gospels") { explore("Gospel harmony") }
            }
        }
    }
}

@Composable
private fun Shortcut(label: String, @DrawableRes icon: Int, modifier: Modifier, click: () -> Unit) {
    Surface(onClick = click, modifier = modifier.heightIn(min = 86.dp), shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp))
            Text(label, textAlign = TextAlign.Center, fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.titleMedium)
        }
    }
}

