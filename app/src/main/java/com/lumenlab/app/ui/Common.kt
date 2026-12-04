package com.lumenlab.app.ui

import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lumenlab.app.camera.Thermal
import com.lumenlab.app.camera.ThermalLevel
import com.lumenlab.app.camera.ThermalReading
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** A short buzz, for example when stacking is done. */
internal fun buzz(context: android.content.Context, ms: Long = 150) {
    runCatching {
        context.getSystemService(android.os.Vibrator::class.java)
            ?.vibrate(android.os.VibrationEffect.createOneShot(ms, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
    }
}

@Composable
internal fun SectionTitle(text: String, icon: ImageVector? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        if (icon != null) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

/** The back arrow used in every screen's top bar. */
@Composable
internal fun BackButton(onClick: () -> Unit, enabled: Boolean = true) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
    }
}

/** The share icon used in top bars. */
@Composable
internal fun ShareButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(Icons.Filled.Share, "Share") }
}

/** A switch row: title, optional detail, switch on the right. */
@Composable
internal fun SwitchRow(title: String, detail: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
internal fun OptionRow(
    selected: Boolean,
    title: String,
    detail: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick, enabled = enabled)
        Column {
            Text(title)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Heat readings that refresh every couple of seconds while the screen is shown. */
@Composable
internal fun rememberThermal(intervalMs: Long = 2000L): State<ThermalReading> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(Thermal.read(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(intervalMs)
            state.value = withContext(Dispatchers.IO) { Thermal.read(context) }
        }
    }
    return state
}

@Composable
internal fun TempChip(reading: ThermalReading, level: ThermalLevel, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val hot = level >= ThermalLevel.Hot
    val symbol = when {
        hot -> "⚠ "
        level == ThermalLevel.Warm -> "▲ "
        else -> ""
    }
    val temp = reading.batteryC?.let { "%.0f°C".format(Locale.US, it) } ?: "—"
    Text(
        text = symbol + (if (reading.charging) "⚡" else "") + temp,
        style = MaterialTheme.typography.labelLarge,
        color = if (hot) colors.onPrimary else colors.onBackground,
        modifier = Modifier
            .clip(shape)
            .background(if (hot) colors.primary else Color.Transparent)
            .border(1.dp, if (level == ThermalLevel.Normal) colors.outline else colors.primary, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Every camera screen shows its preview in a box of this shape, so the preview is the same size and place in every mode. */
const val PREVIEW_ASPECT = 3f / 4f

@Composable
fun PreviewFrame(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier.fillMaxWidth().aspectRatio(PREVIEW_ASPECT).background(Color.Black),
        content = content,
    )
}


/** A value kept across openings of the app, so a mode's options are as you left them. */
class PrefState<T>(initial: T, private val save: (T) -> Unit) : androidx.compose.runtime.MutableState<T> {
    private val state = mutableStateOf(initial)
    override var value: T
        get() = state.value
        set(v) {
            state.value = v
            save(v)
        }
    override fun component1(): T = value
    override fun component2(): (T) -> Unit = { value = it }
}

private const val MODE_PREFS = "lumenlab_mode_options"

@Composable
fun rememberPref(key: String, default: Int): androidx.compose.runtime.MutableState<Int> {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(key) {
        val prefs = context.getSharedPreferences(MODE_PREFS, android.content.Context.MODE_PRIVATE)
        PrefState(prefs.getInt(key, default)) { prefs.edit().putInt(key, it).apply() }
    }
}

@Composable
fun rememberPref(key: String, default: Boolean): androidx.compose.runtime.MutableState<Boolean> {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(key) {
        val prefs = context.getSharedPreferences(MODE_PREFS, android.content.Context.MODE_PRIVATE)
        PrefState(prefs.getBoolean(key, default)) { prefs.edit().putBoolean(key, it).apply() }
    }
}

/**
 * Details floating over the top left of the preview, one per line. Text with " · " in it is split into lines.
 * The arrow above them hides or shows the details, in every mode.
 */
@Composable
fun androidx.compose.foundation.layout.BoxScope.FloatingInfo(lines: List<String?>, error: Boolean = false, topPad: androidx.compose.ui.unit.Dp = 0.dp) {
    val parts = lines.filterNotNull().flatMap { it.split(" · ") }.filter { it.isNotBlank() }
    if (parts.isEmpty()) return
    var shown by rememberPref("details_shown", true)
    Column(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp, top = 8.dp + topPad)
            .widthIn(max = 240.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier
                .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                .clickable { shown = !shown }
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            androidx.compose.material3.Icon(
                if (shown) androidx.compose.material.icons.Icons.Filled.ExpandLess else androidx.compose.material.icons.Icons.Filled.ExpandMore,
                if (shown) "Hide details" else "Show details",
                tint = if (error) MaterialTheme.colorScheme.error else Color.White,
            )
        }
        if (shown || error) {
            Column(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp),
            ) {
                parts.forEach {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = if (error) MaterialTheme.colorScheme.error else Color.White)
                }
            }
        }
    }
}


/** One setting for the strip over the preview: a name, its possible values, the chosen one and what to do when it changes. */
class StripOption(
    val label: String,
    val choices: List<String>,
    val index: Int,
    val enabled: Boolean = true,
    val hint: String = "",
    val onPick: (Int) -> Unit,
)

/**
 * The same strip every mode uses: one chip per setting along the bottom of the preview. Tapping a chip opens its slider
 * above the strip, over the preview, so the preview never changes size.
 */
@Composable
fun androidx.compose.foundation.layout.BoxScope.OptionStrip(options: List<StripOption>) {
    var open by remember { mutableStateOf(-1) }
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
        val o = options.getOrNull(open)
        if (o != null && o.choices.isNotEmpty()) {
            val n = o.choices.size
            val at = o.index.coerceIn(0, n - 1)
            val snaps = o.choices.mapIndexed { i, c -> Snap(if (n <= 1) 0f else i.toFloat() / (n - 1), c) }
            SliderPanel(
                o.label, o.choices[at], if (n <= 1) 0f else at.toFloat() / (n - 1),
                { f -> o.onPick((f * (n - 1)).let { Math.round(it) }.coerceIn(0, n - 1)) },
                snaps, o.hint, Modifier,
            )
        }
        val scroll = options.size > 4
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.55f))
                .let { if (scroll) it.horizontalScroll(rememberScrollState()) else it }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
        ) {
            options.forEachIndexed { i, opt ->
                StripChip(
                    opt.label.uppercase(Locale.US), opt.choices.getOrElse(opt.index) { "" }, open == i, opt.enabled,
                    if (scroll) Modifier.width(84.dp) else Modifier.weight(1f),
                ) { open = if (open == i) -1 else i }
            }
        }
    }
}
