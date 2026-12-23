package com.so.svg599.musique

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.unit.DpSize

// Palette « bureau » : fond très sombre, accent choisi dans les paramètres.
internal val ShellDark = Color(0xFF0A0A0F)
internal val ShellPanel = Color(0xFF13131A)
internal val ShellMuted = Color(0xFFA7A7B3)

internal fun fmtTime(ms: Long): String { val s = (ms / 1000).coerceAtLeast(0); return "%d:%02d".format(s / 60, s % 60) }

/** Survol à la souris : léger voile clair. */
@Composable
internal fun Modifier.hoverHighlight(shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(8.dp)): Modifier {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    return this.hoverable(source).background(if (hovered) Color.White.copy(alpha = 0.07f) else Color.Transparent, shape)
        .pointerHoverIcon(PointerIcon.Hand)
}

private data class SideEntry(val source: String, val label: String, val icon: ImageVector, val hint: String)

private val sideGroups = listOf(
    "Bibliothèque" to listOf(
        SideEntry("Tout", "Toute la musique", Icons.Default.LibraryMusic, "Ctrl+1"),
        SideEntry("Local", "Cet ordinateur", Icons.Default.Computer, "Ctrl+2"),
    ),
    "Cloud et réseau" to listOf(
        SideEntry("pCloud", "pCloud", Icons.Default.Cloud, "Ctrl+3"),
        SideEntry("SMB", "Dossiers SMB", Icons.Default.Dns, "Ctrl+4"),
        SideEntry("FTP", "Serveurs FTP", Icons.Default.Storage, "Ctrl+5"),
    ),
    "En ligne" to listOf(
        SideEntry("YouTube", "YouTube Music", Icons.Default.PlayCircle, "Ctrl+6"),
        SideEntry("SoundCloud", "SoundCloud", Icons.Default.GraphicEq, "Ctrl+7"),
    ),
)

@Composable
internal fun DesktopSidebar(state: PlayerUiState, accent: Color, compact: Boolean, queueOpen: Boolean, onSelectSource: (String) -> Unit, onToggleQueue: () -> Unit) {
    Column(
        Modifier.width(if (compact) 72.dp else 236.dp).fillMaxHeight().background(ShellDark).padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 14.dp),
    ) {
        Row(Modifier.padding(start = if (compact) 0.dp else 6.dp, bottom = 18.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (compact) Arrangement.Center else Arrangement.Start) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.45f)))), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.GraphicEq, null, tint = Color.Black, modifier = Modifier.size(22.dp))
            }
            if (!compact) {
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Lecteur Audio", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("so-svg599", color = ShellMuted, fontSize = 12.sp)
                }
            }
        }
        sideGroups.forEach { (group, entries) ->
            val visible = entries.filter { it.source !in state.hiddenSources }
            if (visible.isNotEmpty()) {
                if (!compact) Text(group.uppercase(), color = ShellMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp))
                else Spacer(Modifier.height(10.dp))
                visible.forEach { e ->
                    val badge = (e.source == "YouTube" && state.ytLoggedIn) || (e.source == "SoundCloud" && state.scLoggedIn) || (e.source == "pCloud" && state.webDavConnected)
                    SidebarItem(e.icon, e.label, state.selectedSource == e.source, accent, compact, badge, e.hint) { onSelectSource(e.source) }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        SidebarItem(Icons.Default.QueueMusic, "File d'attente", queueOpen, accent, compact, false, "Ctrl+L") { onToggleQueue() }
        SidebarItem(Icons.Default.Settings, "Paramètres", false, accent, compact, false, "Ctrl+,") { DesktopBridge.settingsRequest.value += 1 }
        SidebarItem(Icons.Default.Keyboard, "Raccourcis clavier", false, accent, compact, false, "F1") { DesktopBridge.showShortcuts.value = true }
    }
}

@Composable
private fun SidebarItem(icon: ImageVector, label: String, selected: Boolean, accent: Color, compact: Boolean, badge: Boolean, hint: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val bg = when { selected -> accent.copy(alpha = 0.18f); hovered -> Color.White.copy(alpha = 0.07f); else -> Color.Transparent }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(10.dp)).background(bg)
            .hoverable(source).pointerHoverIcon(PointerIcon.Hand).clickable { onClick() }
            .padding(horizontal = if (compact) 0.dp else 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (compact) Arrangement.Center else Arrangement.Start,
    ) {
        Box {
            Icon(icon, contentDescription = label, tint = if (selected) accent else Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
            if (badge) Box(Modifier.align(Alignment.TopEnd).size(8.dp).clip(CircleShape).background(accent))
        }
        if (!compact) {
            Spacer(Modifier.width(12.dp))
            Text(label, color = if (selected) Color.White else Color.White.copy(alpha = 0.85f), fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (hovered) Text(hint, color = ShellMuted, fontSize = 11.sp)
        }
    }
}

/** Barre de lecture permanente (style lecteur de bureau) : pochette, commandes, progression, volume. */
@Composable
internal fun DesktopPlayerBar(state: PlayerUiState, accent: Color, queueOpen: Boolean, onToggle: () -> Unit, onNext: () -> Unit, onPrev: () -> Unit, onSeek: (Long) -> Unit, onOpenNow: () -> Unit, onToggleQueue: () -> Unit) {
    val cur = state.current ?: return
    var dragValue by remember { mutableStateOf<Float?>(null) }
    val duration = state.duration.coerceAtLeast(1L).toFloat()
    val position = (dragValue ?: state.position.toFloat()).coerceIn(0f, duration)
    Row(
        Modifier.fillMaxWidth().height(92.dp).background(Brush.verticalGradient(listOf(ShellPanel, ShellDark))).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Titre en cours
        Row(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).hoverHighlight().clickable { onOpenNow() }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
            val page = cur.mediaId.removePrefix("stream:")
            val videoOn = state.youtubeVideoEnabled && cur.mediaId.startsWith("stream:") && (page.contains("youtube.com/", true) || page.contains("youtu.be/", true))
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))) {
                if (videoOn) YoutubeVideoArtwork(page, state.position, state.isPlaying, "fill", state.videoQuality)   // miniature animée
                else ArtworkImage(YouTubeArtwork.resolve(cur.mediaId, cur.localConfiguration?.uri?.toString(), cur.mediaMetadata.artworkUri),
                    Modifier.fillMaxSize(), showArtwork = state.showArtwork, fallbackUri = cur.localConfiguration?.uri)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(cur.mediaMetadata.title?.toString() ?: "", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(cur.mediaMetadata.artist?.toString() ?: "", color = accent, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Cliquer pour le grand lecteur", color = ShellMuted, fontSize = 10.sp, maxLines = 1)
            }
        }
        // Commandes + progression
        Column(Modifier.weight(1.6f).padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(onClick = onPrev) { Icon(Icons.Default.SkipPrevious, "Précédent", tint = Color.White, modifier = Modifier.size(30.dp)) }
                Box(Modifier.size(46.dp).clip(CircleShape).background(accent).hoverable(remember { MutableInteractionSource() }).pointerHoverIcon(PointerIcon.Hand).clickable { onToggle() }, contentAlignment = Alignment.Center) {
                    Icon(if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Lecture / pause", tint = Color.Black, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, "Suivant", tint = Color.White, modifier = Modifier.size(30.dp)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(fmtTime(position.toLong()), color = ShellMuted, fontSize = 11.sp, modifier = Modifier.width(40.dp))
                ThinSlider(position, { dragValue = it }, { dragValue?.let { onSeek(it.toLong()) }; dragValue = null }, 0f..duration, accent, Modifier.weight(1f))
                Text(fmtTime(state.duration), color = ShellMuted, fontSize = 11.sp, modifier = Modifier.width(40.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
        }
        // Files d'attente + volume, alignés à droite
        Row(Modifier.weight(1f).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onToggleQueue) { Icon(Icons.Default.QueueMusic, "File d'attente", tint = if (queueOpen) accent else Color.White) }
            Spacer(Modifier.width(8.dp))
            val volume = DesktopBridge.volume.value
            IconButton(onClick = { DesktopBridge.onVolume(if (volume > 0f) 0f else 1f) }) {
                Icon(when { volume <= 0f -> Icons.Default.VolumeOff; volume < 0.5f -> Icons.Default.VolumeDown; else -> Icons.Default.VolumeUp }, "Volume", tint = Color.White)
            }
            ThinSlider(volume, { DesktopBridge.onVolume(it) }, null, 0f..1f, accent, Modifier.width(120.dp))
        }
    }
}

/** Panneau de droite : file d'attente, clic = lecture directe. */
@Composable
internal fun DesktopQueuePanel(state: PlayerUiState, accent: Color, onPlayQueueTrack: (Int) -> Unit, onOpenQueue: () -> Unit, onClose: () -> Unit) {
    LaunchedEffect(state.current?.mediaId) { onOpenQueue() }
    val listState = rememberLazyListState()
    val currentIndex = state.queueTracks.indexOfFirst { it.mediaId == state.current?.mediaId }
    LaunchedEffect(currentIndex, state.queueTracks.size) { if (currentIndex >= 0) listState.animateScrollToItem((currentIndex - 1).coerceAtLeast(0)) }
    Column(Modifier.width(340.dp).fillMaxHeight().background(ShellPanel)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("File d'attente", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Fermer", tint = Color.White) }
        }
        if (state.queueTracks.isEmpty()) Text("Aucun titre en attente.", color = ShellMuted, modifier = Modifier.padding(16.dp))
        LazyColumn(state = listState, modifier = Modifier.weight(1f)) {
            itemsIndexed(state.queueTracks) { index, item ->
                val isCurrent = index == currentIndex
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (isCurrent) accent.copy(alpha = 0.16f) else Color.Transparent).hoverHighlight().clickable { onPlayQueueTrack(index) }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(22.dp), contentAlignment = Alignment.Center) {
                        if (isCurrent) Icon(Icons.Default.GraphicEq, null, tint = accent, modifier = Modifier.size(16.dp))
                        else Text("${index + 1}", color = ShellMuted, fontSize = 11.sp)
                    }
                    ArtworkImage(YouTubeArtwork.resolve(item.mediaId, item.localConfiguration?.uri?.toString(), item.mediaMetadata.artworkUri),
                        Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)), fallbackSize = 18.dp, showArtwork = state.showArtwork, fallbackUri = item.localConfiguration?.uri)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(item.mediaMetadata.title?.toString() ?: "", color = if (isCurrent) accent else Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.mediaMetadata.artist?.toString() ?: "", color = ShellMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShortcutsDialog(accent: Color, onDismiss: () -> Unit) {
    val rows = listOf(
        "Espace" to "Lecture / pause", "Ctrl + ← / →" to "Reculer / avancer de 10 s", "Alt + ← / →" to "Titre précédent / suivant",
        "Ctrl + ↑ / ↓" to "Volume + / −", "M" to "Couper le son", "Ctrl + K" to "Rechercher", "Ctrl + 1 … 7" to "Changer de source",
        "Ctrl + L" to "File d'attente", "Ctrl + ," to "Paramètres", "Entrée" to "Lancer la recherche en ligne",
        "Échap" to "Retour / fermer", "F11" to "Plein écran", "Ctrl + Q" to "Quitter", "F1" to "Cette aide",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Raccourcis clavier") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { (k, d) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(k, color = accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(130.dp).border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp), fontSize = 12.sp)
                        Spacer(Modifier.width(12.dp))
                        Text(d, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } },
    )
}

/** Curseur fin (pastille ronde de 14 dp) au lieu de la grosse barre blanche par défaut. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThinSlider(value: Float, onChange: (Float) -> Unit, onFinished: (() -> Unit)?, range: ClosedFloatingPointRange<Float>, accent: Color, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.18f))
    Slider(
        value = value, onValueChange = onChange, valueRange = range, onValueChangeFinished = onFinished,
        modifier = modifier.height(22.dp).pointerHoverIcon(PointerIcon.Hand), colors = colors, interactionSource = source,
        thumb = { SliderDefaults.Thumb(interactionSource = source, colors = colors, thumbSize = DpSize(14.dp, 14.dp)) },
    )
}

/** LazyColumn avec une barre de défilement visible et utilisable à la souris. */
@Composable
internal fun ScrollLazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: LazyListScope.() -> Unit,
) {
    Box(modifier) {
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxWidth(), state = state, contentPadding = contentPadding,
            verticalArrangement = verticalArrangement, horizontalAlignment = horizontalAlignment, content = content,
        )
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(state),
                modifier = Modifier.fillMaxHeight(),
                style = LocalScrollbarStyle.current.copy(thickness = 10.dp, hoverColor = Color.White.copy(alpha = 0.7f), unhoverColor = Color.White.copy(alpha = 0.28f)),
            )
        }
    }
}
