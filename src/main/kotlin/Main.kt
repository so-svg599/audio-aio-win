package com.so.svg599.musique

import android.widget.ToastHost
import androidx.activity.compose.BackDispatcher
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.delay
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.UIManager

/** Passerelle entre l'interface (Ui.kt) et le contrôleur pour les fonctions propres au bureau. */
object DesktopBridge {
    var pickMusicFolder: () -> Unit = {}
    var pickEqualizer: () -> Unit = {}
    var clearEqualizer: () -> Unit = {}
    var quit: () -> Unit = {}
    var toggleFullscreen: () -> Unit = {}
    val videoFullscreen = mutableStateOf(false)
    val lyricsSize = mutableStateOf("medium")
    val lyricsPosition = mutableStateOf("center")
    val lyricsDim = mutableStateOf("light")
    val lyricsFrenchOnly = mutableStateOf(false)
    var savePref: (String, String) -> Unit = { _, _ -> }
    var setVideoFullscreen: (Boolean) -> Unit = { videoFullscreen.value = it }
    var toggleQueue: () -> Unit = {}
    var selectSource: (String) -> Unit = {}
    val settingsRequest = mutableStateOf(0)
    val focusSearch = mutableStateOf(0)
    val showShortcuts = mutableStateOf(false)
    val volume = mutableStateOf(1f)
    var onVolume: (Float) -> Unit = { volume.value = it }
    val equalizerExe = mutableStateOf<String?>(null)
    val musicFolders = mutableStateOf<List<String>>(emptyList())
}

object DesktopDialogs {
    fun pickExecutable(initial: String?): String? {
        var result: String? = null
        val task = Runnable {
            val chooser = JFileChooser(initial?.let { java.io.File(it).parentFile }).apply {
                fileSelectionMode = JFileChooser.FILES_ONLY
                dialogTitle = "Choisir l'égaliseur (.exe)"
                fileFilter = javax.swing.filechooser.FileNameExtensionFilter("Programmes (*.exe)", "exe")
            }
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) result = chooser.selectedFile.absolutePath
        }
        if (SwingUtilities.isEventDispatchThread()) task.run() else SwingUtilities.invokeAndWait(task)
        return result
    }

    fun pickFolder(initial: String?): String? {
        var result: String? = null
        val task = Runnable {
            val chooser = JFileChooser(initial).apply {
                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                dialogTitle = "Choisir le dossier de musique"
            }
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) result = chooser.selectedFile.absolutePath
        }
        if (SwingUtilities.isEventDispatchThread()) task.run() else SwingUtilities.invokeAndWait(task)
        return result
    }
}

fun main() {
    System.setProperty("jna.encoding", "UTF-8")
    runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
    application {
        val app = remember { AppController().also { it.start() } }
        LaunchedEffect(Unit) {
            // Signale tout de suite si libmpv-2.dll est introuvable.
            app.controller?.ensureEngine()?.onFailure { EngineStatus.error.value = it.message }
        }
        var windowVisible by remember { mutableStateOf(true) }
        val quit = { app.shutdown(); exitApplication() }
        DesktopBridge.quit = quit
        val windowState = rememberWindowState(width = 1220.dp, height = 780.dp)
        // Réduit + icône de notification activée : la fenêtre disparaît de la barre des tâches.
        LaunchedEffect(windowState.isMinimized, app.trayEnabled) {
            if (windowState.isMinimized && app.trayEnabled) { windowVisible = false; windowState.isMinimized = false }
        }
        if (app.trayEnabled) {
            Tray(
                icon = painterResource("icon.png"),
                tooltip = app.trayTooltip,
                onAction = { windowState.isMinimized = false; windowVisible = true },
                menu = {
                    Item("Ouvrir le lecteur", onClick = { windowState.isMinimized = false; windowVisible = true })
                    Item(if (app.trayIsPlaying) "Pause" else "Lecture", onClick = { app.controller?.run { if (isPlaying) pause() else play() } })
                    Item("Suivant", onClick = { app.controller?.seekToNext() })
                    Item("Précédent", onClick = { app.controller?.seekToPrevious() })
                    Separator()
                    Item("Quitter", onClick = { quit() })
                },
            )
        }
        var fullscreen by remember { mutableStateOf(false) }
        var savedPosition by remember { mutableStateOf<WindowPosition?>(null) }
        var savedSize by remember { mutableStateOf<DpSize?>(null) }
        val windowHolder = remember { arrayOfNulls<java.awt.Window>(1) }
        val exitFullscreen = {
            fullscreen = false
            savedPosition?.let { windowState.position = it }
            savedSize?.let { windowState.size = it }
        }
        // Plein écran « fenêtré sans bordure » : couvre l'écran où se trouve la fenêtre (même le second écran),
        // reste au premier plan et ne se réduit pas quand on clique sur un autre écran.
        val enterFullscreen = {
            windowHolder[0]?.let { w ->
                savedPosition = windowState.position; savedSize = windowState.size
                val b = w.graphicsConfiguration.bounds
                windowState.placement = WindowPlacement.Floating
                windowState.position = WindowPosition(b.x.dp, b.y.dp)
                windowState.size = DpSize(b.width.dp, b.height.dp)
                fullscreen = true
            }
            Unit
        }
        SideEffect { DesktopBridge.toggleFullscreen = { if (fullscreen) exitFullscreen() else enterFullscreen() } }
        LaunchedEffect(Unit) {
            MediaKeys.start(
                onPlayPause = { app.controller?.run { if (isPlaying) pause() else play() } },
                onNext = { app.controller?.seekToNext() },
                onPrevious = { app.controller?.seekToPrevious() },
                onStop = { app.controller?.pause() },
            )
        }
        key(fullscreen) {
        Window(
            visible = windowVisible,
            undecorated = fullscreen,
            alwaysOnTop = fullscreen,
            resizable = !fullscreen,
            // La croix ferme l'application. Le bouton « réduire » envoie dans la zone de notification (si activée) ou la barre des tâches.
            onCloseRequest = { quit() },
            title = "Lecteur Audio",
            icon = painterResource("icon.png"),
            state = windowState,
            onKeyEvent = { e ->
                if (e.type != KeyEventType.KeyDown) return@Window false
                val player = app.controller
                when (e.key) {
                    Key.Q -> if (e.isCtrlPressed) { quit(); true } else false
                    Key.Escape -> if (BackDispatcher.dispatch()) true else if (fullscreen) { exitFullscreen(); true } else false
                    Key.F1 -> { DesktopBridge.showShortcuts.value = true; true }
                    Key.F11 -> { if (fullscreen) exitFullscreen() else enterFullscreen(); true }
                    Key.K -> if (e.isCtrlPressed) { DesktopBridge.focusSearch.value += 1; true } else false
                    Key.L -> if (e.isCtrlPressed) { DesktopBridge.toggleQueue(); true } else false
                    Key.Comma -> if (e.isCtrlPressed) { DesktopBridge.settingsRequest.value += 1; true } else false
                    Key.M -> { DesktopBridge.onVolume(if (DesktopBridge.volume.value > 0f) 0f else 1f); true }
                    Key.Spacebar, Key.MediaPlayPause -> { player?.run { if (isPlaying) pause() else play() }; true }
                    Key.MediaNext -> { player?.seekToNext(); true }
                    Key.MediaPrevious -> { player?.seekToPrevious(); true }
                    Key.DirectionRight -> when { e.isCtrlPressed -> { player?.run { seekTo(currentPosition + 10_000L) }; true }; e.isAltPressed -> { player?.seekToNext(); true }; else -> false }
                    Key.DirectionLeft -> when { e.isCtrlPressed -> { player?.run { seekTo(currentPosition - 10_000L) }; true }; e.isAltPressed -> { player?.seekToPrevious(); true }; else -> false }
                    Key.DirectionUp -> if (e.isCtrlPressed) { DesktopBridge.onVolume((DesktopBridge.volume.value + 0.05f).coerceAtMost(1f)); true } else false
                    Key.DirectionDown -> if (e.isCtrlPressed) { DesktopBridge.onVolume((DesktopBridge.volume.value - 0.05f).coerceAtLeast(0f)); true } else false
                    Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven -> if (e.isCtrlPressed) {
                        val idx = when (e.key) { Key.One -> 0; Key.Two -> 1; Key.Three -> 2; Key.Four -> 3; Key.Five -> 4; Key.Six -> 5; else -> 6 }
                        ALL_SOURCES.getOrNull(idx)?.let { DesktopBridge.selectSource(it) }; true
                    } else false
                    else -> false
                }
            },
        ) {
            SideEffect { windowHolder[0] = window }
            LaunchedEffect(Unit) { window.minimumSize = java.awt.Dimension(880, 600) }
            Box(Modifier.fillMaxSize().background(Color(0xFF121212)), contentAlignment = Alignment.TopStart) {
                // L'interface occupe toute la fenêtre (fenêtré comme plein écran).
                Box(Modifier.fillMaxSize()) { app.Content() }
                ToastOverlay()
                EngineBanner()
            }
        }
        }
    }
}

@Composable
private fun BoxScope.ToastOverlay() {
    val msg = ToastHost.current.value
    LaunchedEffect(msg?.id) {
        if (msg != null) { delay(msg.durationMs); if (ToastHost.current.value?.id == msg.id) ToastHost.current.value = null }
    }
    if (msg != null) Surface(
        color = Color(0xFF333333), shape = RoundedCornerShape(24.dp),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp, start = 16.dp, end = 16.dp),
    ) { Text(msg.text, color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) }
}

@Composable
private fun BoxScope.EngineBanner() {
    val err = EngineStatus.error.value ?: return
    Surface(color = Color(0xFF7A1F1F), modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
        Text("Moteur audio indisponible : $err", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
    }
}
