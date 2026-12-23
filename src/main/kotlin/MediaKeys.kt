package com.so.svg599.musique

import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinUser
import javax.swing.SwingUtilities

/**
 * Touches multimédia du clavier (lecture/pause, suivant, précédent, stop), actives même quand la fenêtre
 * n'est pas au premier plan : enregistrement de raccourcis globaux Windows (RegisterHotKey).
 */
object MediaKeys {
    private const val WM_HOTKEY = 0x0312
    private const val MOD_NOREPEAT = 0x4000
    private const val VK_MEDIA_NEXT_TRACK = 0xB0
    private const val VK_MEDIA_PREV_TRACK = 0xB1
    private const val VK_MEDIA_STOP = 0xB2
    private const val VK_MEDIA_PLAY_PAUSE = 0xB3
    @Volatile private var started = false

    fun start(onPlayPause: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit, onStop: () -> Unit) {
        if (started || !System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)) return
        started = true
        Thread({
            val user32 = User32.INSTANCE
            val keys = mapOf(1 to VK_MEDIA_PLAY_PAUSE, 2 to VK_MEDIA_NEXT_TRACK, 3 to VK_MEDIA_PREV_TRACK, 4 to VK_MEDIA_STOP)
            val registered = keys.filter { (id, vk) -> runCatching { user32.RegisterHotKey(null, id, MOD_NOREPEAT, vk) }.getOrDefault(false) }
            if (registered.isEmpty()) return@Thread
            val msg = WinUser.MSG()
            while (user32.GetMessage(msg, null, 0, 0) > 0) {
                if (msg.message == WM_HOTKEY) {
                    val action: () -> Unit = when (msg.wParam.toInt()) {
                        1 -> onPlayPause; 2 -> onNext; 3 -> onPrevious; 4 -> onStop; else -> continue
                    }
                    SwingUtilities.invokeLater { runCatching(action) }
                }
            }
            registered.keys.forEach { runCatching { user32.UnregisterHotKey(null, it) } }
        }, "media-keys").apply { isDaemon = true; start() }
    }
}
