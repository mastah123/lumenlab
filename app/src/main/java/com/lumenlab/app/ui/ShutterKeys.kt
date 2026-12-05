package com.lumenlab.app.ui

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * Lets a Bluetooth remote or the phone's volume keys work as the shutter.
 * The camera screen on show registers its shutter. Other screens leave the keys alone.
 */
object ShutterKeys {
    @Volatile
    var enabled: Boolean = true

    @Volatile
    private var handler: (() -> Unit)? = null

    fun register(h: (() -> Unit)?) {
        handler = h
    }

    fun isRegistered(h: () -> Unit): Boolean = handler === h

    fun isShutterKey(code: Int): Boolean = when (code) {
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_CAMERA,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER,
        -> true
        else -> false
    }

    /** Returns true when the key was used as the shutter, so the system does not also change the volume. */
    fun handle(event: KeyEvent): Boolean {
        if (!enabled || !isShutterKey(event.keyCode)) return false
        val h = handler ?: return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) h()
        return true
    }
}

/** Put this next to a mode's shutter button. [onShutter] is what the button does. */
@Composable
fun ShutterKeyHandler(enabled: Boolean, onShutter: () -> Unit) {
    val current by rememberUpdatedState(onShutter)
    val active by rememberUpdatedState(enabled)
    DisposableEffect(Unit) {
        val h: () -> Unit = { if (active) current() }
        ShutterKeys.register(h)
        onDispose { if (ShutterKeys.isRegistered(h)) ShutterKeys.register(null) }
    }
}
