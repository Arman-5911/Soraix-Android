package com.example.ui.screens.reader

import android.view.KeyEvent

/**
 * Lightweight lifecycle-scoped dispatcher allowing the active ReaderScreen to consume hardware
 * volume button presses for page turning without leaking Activity references.
 */
object VolumeKeyDispatcher {
    @Volatile
    private var handler: ((isVolumeDown: Boolean) -> Boolean)? = null

    fun register(onVolumeKey: (isVolumeDown: Boolean) -> Boolean) {
        handler = onVolumeKey
    }

    fun unregister(expected: ((isVolumeDown: Boolean) -> Boolean)? = null) {
        if (expected == null || handler === expected) {
            handler = null
        }
    }

    fun dispatch(event: KeyEvent): Boolean {
        val active = handler ?: return false
        if (event.action != KeyEvent.ACTION_DOWN) return false
        return when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_DOWN -> active(true)
            KeyEvent.KEYCODE_VOLUME_UP -> active(false)
            else -> false
        }
    }
}
