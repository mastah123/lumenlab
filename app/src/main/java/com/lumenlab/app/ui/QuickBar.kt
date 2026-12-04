package com.lumenlab.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import android.graphics.Bitmap
import com.lumenlab.app.camera.RecentCapture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumenlab.app.camera.AppSettings
import com.lumenlab.app.camera.FlashMode

/** Lets the quick bar save a changed setting without every screen passing a callback down. Set once in MainActivity. */
val LocalUpdateSettings = staticCompositionLocalOf<(AppSettings) -> Unit> { {} }

val TIMER_CHOICES = listOf(0, 2, 5, 10, 20, 30)
private val GRID_CHOICES = listOf("Off", "Thirds", "Quarters", "Golden ratio", "Diagonals")

fun flashIcon(mode: FlashMode): ImageVector = when (mode) {
    FlashMode.Off -> Icons.Filled.FlashOff
    FlashMode.Auto -> Icons.Filled.FlashAuto
    FlashMode.On -> Icons.Filled.FlashOn
    FlashMode.Torch -> Icons.Filled.FlashlightOn
}

private fun flashName(mode: FlashMode): String = when (mode) {
    FlashMode.Off -> "Off"
    FlashMode.Auto -> "Auto"
    FlashMode.On -> "On"
    FlashMode.Torch -> "Torch (stays on)"
}

/** One bar icon that opens a small menu right below it. */
@Composable
private fun <T> PopIcon(
    icon: ImageVector,
    description: String,
    active: Boolean,
    enabled: Boolean,
    label: String?,
    choices: List<T>,
    isSelected: (T) -> Boolean,
    name: (T) -> String,
    onPick: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        BarIcon(icon, description, active, enabled, label) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = {
                        Text(
                            name(choice),
                            fontWeight = if (isSelected(choice)) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected(choice)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = {
                        if (isSelected(choice)) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = { onPick(choice); open = false },
                )
            }
        }
    }
}

/**
 * Flash, timer and grid, the same in every mode. Tapping an icon opens its choices in a small menu below it.
 * Pass [flash] as null for a mode that has no flash.
 */
@Composable
fun QuickBar(
    settings: AppSettings,
    flash: FlashMode? = null,
    flashChoices: List<FlashMode> = listOf(FlashMode.Off, FlashMode.Torch),
    onFlash: (FlashMode) -> Unit = {},
    showTimer: Boolean = true,
    enabled: Boolean = true,
    onPlanner: (() -> Unit)? = null,
    trailsTimer: Boolean = false,
) {
    val update = LocalUpdateSettings.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (flash != null) {
            PopIcon(flashIcon(flash), "Flash", flash != FlashMode.Off, enabled, null, flashChoices, { it == flash }, ::flashName, onFlash)
        }
        if (showTimer) {
            // Star trails keep their own timer, which starts at 5 seconds, so it does not change the other modes.
            val timer = if (trailsTimer) settings.trailsTimerSeconds else settings.timerSeconds
            PopIcon(
                Icons.Filled.Timer, "Timer", timer > 0, enabled, if (timer > 0) "${timer}s" else null,
                TIMER_CHOICES, { it == timer }, { if (it == 0) "Off" else "$it seconds" },
            ) { update(if (trailsTimer) settings.copy(trailsTimerSeconds = it) else settings.copy(timerSeconds = it)) }
        }
        PopIcon(
            if (settings.grid == 0) Icons.Filled.GridOff else Icons.Filled.GridOn, "Grid", settings.grid != 0, enabled, null,
            GRID_CHOICES.indices.toList(), { it == settings.grid }, { GRID_CHOICES[it] },
        ) { update(settings.copy(grid = it)) }
        if (onPlanner != null) {
            BarIcon(Icons.Filled.Schedule, "Planner", false, enabled) { onPlanner() }
        }
    }
}

/** The big number counting down over the preview before the first photo. */
@Composable
fun BoxScope.CountdownOverlay(seconds: Int) {
    if (seconds <= 0) return
    Text(
        seconds.toString(),
        style = MaterialTheme.typography.displayLarge,
        color = Color.White,
        modifier = Modifier.align(Alignment.Center),
    )
}

/** Composition guides over the preview: off, thirds, quarters, golden ratio, diagonals. */
@Composable
fun GridOverlay(kind: Int) {
    if (kind == 0) return
    Canvas(Modifier.fillMaxSize()) {
        val line = Color.White.copy(alpha = 0.45f)
        val stroke = 1.dp.toPx()
        val w = size.width
        val h = size.height
        fun across(x: Float) = drawLine(line, Offset(x, 0f), Offset(x, h), stroke)
        fun down(y: Float) = drawLine(line, Offset(0f, y), Offset(w, y), stroke)
        when (kind) {
            1 -> { across(w / 3); across(2 * w / 3); down(h / 3); down(2 * h / 3) }
            2 -> for (i in 1..3) { across(w * i / 4); down(h * i / 4) }
            3 -> { across(w * 0.382f); across(w * 0.618f); down(h * 0.382f); down(h * 0.618f) }
            else -> {
                drawLine(line, Offset(0f, 0f), Offset(w, h), stroke)
                drawLine(line, Offset(w, 0f), Offset(0f, h), stroke)
                across(w / 2)
                down(h / 2)
            }
        }
    }
}


@Composable
internal fun BarIcon(
    icon: ImageVector,
    description: String,
    active: Boolean,
    enabled: Boolean = true,
    label: String? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, description, tint = if (!enabled) colors.outline else if (active) colors.primary else colors.onBackground)
        if (label != null) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.primary, modifier = Modifier.padding(start = 3.dp))
        }
    }
}


/**
 * The newest saved photo as a small tile, shown left of the shutter. Tapping it shows the photo in the phone's gallery, like a finished queue shot. [refreshKey] is
 * anything that changes after a photo has been saved (the mode's phase, say), which reloads the tile.
 */
@Composable
fun GalleryButton(refreshKey: Any? = null) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var thumb by remember { mutableStateOf<Bitmap?>(null) }
    var uri by remember { mutableStateOf<String?>(null) }
    // Coming back from the phone's gallery, the tile is read again, so a deleted photo disappears from it.
    var resumed by remember { mutableStateOf(0) }
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumed++
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(refreshKey, resumed) {
        val latest = withContext(Dispatchers.IO) { RecentCapture.latest(context) }
        thumb = latest?.thumb
        uri = latest?.uri
    }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier.size(56.dp).clip(shape).border(1.dp, colors.outline, shape).clickable { uri?.let { RecentCapture.open(context, it) } ?: RecentCapture.openGallery(context) },
        contentAlignment = Alignment.Center,
    ) {
        val t = thumb
        if (t != null) {
            Image(bitmap = t.asImageBitmap(), contentDescription = "Gallery", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(Icons.Filled.PhotoLibrary, "Gallery", tint = colors.outline)
        }
    }
}
