package com.scriptureatlas.app

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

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
internal fun AtlasLaunchScreen(failed: Boolean, onRetry: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "splash_pulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val ringScale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFF0B1520),
                    0.5f to atlasInk,
                    1f to Color(0xFF172733)
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Subtle ambient radial halo behind compass medallion
        Canvas(Modifier.fillMaxSize()) {
            val haloCenter = Offset(size.width / 2f, size.height * 0.43f)
            val maxR = minOf(size.width, size.height) * 0.46f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(atlasGold.copy(alpha = glowAlpha), Color.Transparent),
                    center = haloCenter,
                    radius = maxR
                ),
                radius = maxR,
                center = haloCenter
            )
            drawCircle(
                color = atlasGold.copy(alpha = 0.14f),
                radius = 74.dp.toPx() * ringScale,
                center = haloCenter,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = atlasGold.copy(alpha = 0.24f),
                radius = 56.dp.toPx(),
                center = haloCenter,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF192B3B),
                border = BorderStroke(1.5.dp, atlasGold.copy(alpha = 0.72f)),
                modifier = Modifier.size(92.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(R.drawable.atlas_emblem),
                        contentDescription = null,
                        modifier = Modifier.size(54.dp),
                        tint = atlasGold
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Scripture Atlas",
                fontFamily = FontFamily.Serif,
                fontSize = 34.sp,
                fontWeight = FontWeight.Medium,
                color = atlasIvory,
                textAlign = TextAlign.Center
            )
            HorizontalDivider(Modifier.width(48.dp), thickness = 1.5.dp, color = atlasGold.copy(alpha = 0.8f))
            Text(
                "OFFLINE BIBLE  ·  CHRONOLOGY  ·  ATLAS",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 2.sp,
                color = atlasGold.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            if (failed) {
                Text(
                    "The offline Bible could not be opened.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = atlasIvory.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = atlasGold, contentColor = atlasInk)
                ) { Text("Retry") }
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.width(168.dp).height(3.dp).clip(CircleShape),
                    color = atlasGold,
                    trackColor = atlasGold.copy(alpha = 0.18f)
                )
                Text(
                    "Preparing five translations & 336,000 cross-references…",
                    style = MaterialTheme.typography.bodySmall,
                    color = atlasIvory.copy(alpha = 0.68f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
internal fun CenteredHeading(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().semantics { heading() },
        textAlign = TextAlign.Center,
        fontFamily = FontFamily.Serif,
        style = MaterialTheme.typography.headlineMedium
    )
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
                        Box(
                            Modifier.size(38.dp).then(
                                if (featured) Modifier.background(
                                    if (selected) atlasGold else Color(0xFF2B3C49), CircleShape
                                ) else Modifier
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painterResource(destination.icon),
                                contentDescription = null,
                                modifier = Modifier.size(if (featured) 30.dp else 23.dp),
                                tint = if (featured && selected) atlasInk else atlasGold
                            )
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
        Image(
            painterResource(art),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.CenterEnd
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.horizontalGradient(
                    0f to atlasInk.copy(alpha = .86f),
                    .65f to atlasInk.copy(alpha = .48f),
                    1f to atlasInk.copy(alpha = .18f)
                )
            )
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Home(
    bible: Scripture,
    address: Address,
    open: (Address) -> Unit,
    browse: () -> Unit,
    search: () -> Unit,
    openGuide: () -> Unit,
    plans: () -> Unit,
    openNotebook: () -> Unit,
    explore: (String) -> Unit,
    openDaily: (Address) -> Unit
) {
    val daily by androidx.compose.runtime.produceState<Verse?>(null, bible) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            bible.verse(dailyScriptureChoices[Math.floorMod(java.time.LocalDate.now().toEpochDay(), dailyScriptureChoices.size)])
        }
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        item {
            ArtworkHeader(R.drawable.atlas_sunrise, 248) {
                HorizontalDivider(Modifier.width(36.dp), color = atlasGold, thickness = 2.dp)
                Text(
                    "Discover How the Bible Connects",
                    fontFamily = FontFamily.Serif,
                    fontSize = 32.sp,
                    lineHeight = 37.sp,
                    color = atlasIvory
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { open(address) },
                        colors = ButtonDefaults.buttonColors(containerColor = atlasGold, contentColor = atlasInk)
                    ) { Text("Continue · " + bible.label(address)) }
                    OutlinedButton(
                        onClick = openGuide,
                        border = BorderStroke(1.dp, atlasGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = atlasIvory)
                    ) { Text("Ask AI Guide") }
                }
            }
        }
        item {
            Surface(
                onClick = search,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_search),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        "Search Scripture, Glossary, Places, People & Notes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        daily?.let { verse ->
            item {
                val context = androidx.compose.ui.platform.LocalContext.current
                val cardScope = androidx.compose.runtime.rememberCoroutineScope()
                Surface(
                    onClick = { openDaily(verse.address) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = atlasInk,
                    contentColor = atlasIvory,
                    border = BorderStroke(1.dp, atlasGold.copy(alpha = .75f))
                ) {
                    Column(
                        Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("TODAY’S SCRIPTURE", color = atlasGold, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.4.sp)
                        Text(
                            "“${verse.text}”",
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 19.sp,
                            lineHeight = 27.sp,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                bible.label(verse.address) + "  ·  BSB",
                                color = atlasGold,
                                style = MaterialTheme.typography.labelLarge
                            )
                            TextButton(
                                onClick = {
                                    cardScope.launch {
                                        VerseCardRenderer.shareParchmentCard(
                                            context,
                                            bible.label(verse.address),
                                            Translation.BSB,
                                            verse.text
                                        )
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = atlasIvory.copy(alpha = 0.86f))
                            ) { Text("Share Card", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Shortcut("Read Bible", "5 offline translations", R.drawable.ic_book, Modifier.weight(1f), browse)
                    Shortcut("AI Study Guide", "Private on-device Q&A", R.drawable.ic_search, Modifier.weight(1f), openGuide)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Shortcut("Biblical Atlas", "Street-level satellite", R.drawable.atlas_emblem, Modifier.weight(1f)) { explore("Biblical Atlas") }
                    Shortcut("Timeline", "66 books in history", R.drawable.ic_timeline, Modifier.weight(1f)) { explore("Timeline") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Shortcut("Connections", "336k cross-references", R.drawable.atlas_emblem, Modifier.weight(1f)) { explore("Connections") }
                    Shortcut("Reading Plans", "Chronological 365-day", R.drawable.ic_calendar, Modifier.weight(1f), plans)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Study Companions",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Entry("Study Notebook", "Sermon notes, reflections & auto-linked Scripture") { openNotebook() }
                Entry("The Big Story", "Ten movements tracing Genesis to Revelation") { explore("Big Story") }
                Entry("Gospel Harmony", "Full parallel passages across Matthew, Mark, Luke & John") { explore("Gospel harmony") }
            }
        }
    }
}

@Composable
private fun Shortcut(
    label: String,
    subtitle: String,
    @DrawableRes icon: Int,
    modifier: Modifier,
    click: () -> Unit
) {
    Surface(
        onClick = click,
        modifier = modifier.heightIn(min = 94.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                label,
                textAlign = TextAlign.Center,
                fontFamily = FontFamily.Serif,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                subtitle,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

