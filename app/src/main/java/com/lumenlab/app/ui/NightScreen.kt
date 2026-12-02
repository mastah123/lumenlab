package com.lumenlab.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.os.SystemClock
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.lumenlab.app.camera.AppSettings
import com.lumenlab.app.camera.CaptureStore
import com.lumenlab.app.camera.ControlLimits
import com.lumenlab.app.camera.CrashLog
import com.lumenlab.app.camera.QueueResult
import com.lumenlab.app.camera.ProcessQueue
import com.lumenlab.app.camera.DoubleExposure
import com.lumenlab.app.camera.ManualSettings
import com.lumenlab.app.camera.PreviewController
import com.lumenlab.app.camera.RecentCapture
import com.lumenlab.app.camera.NightMerge
import com.lumenlab.app.camera.Par
import com.lumenlab.app.camera.FocusStack
import com.lumenlab.app.camera.LiveReading
import com.lumenlab.app.camera.SuperRes
import com.lumenlab.app.camera.Thermal
import com.lumenlab.app.camera.previewConfig
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class NightPhase { Ready, Capturing, Merging, Done }

private val COUNT_CHOICES = listOf(8, 12, 16)

private class ShutterCap(val label: String, val ns: Long)

private val SHUTTER_CAPS = listOf(
    ShutterCap("1/30", 33_333_333L), ShutterCap("1/15", 66_666_667L), ShutterCap("1/8", 125_000_000L), ShutterCap("1/4", 250_000_000L),
)
/** Stops brighter than the camera's own metering. Night scenes are usually metered too dark. */
private val EV_CHOICES = listOf(0, 1, 2, 3)

/** Night handheld: a burst of short photos is lined up and averaged for a clean, sharp night picture. */
@Composable
fun NightScreen(
    limits: ControlLimits?,
    settings: AppSettings,
    onOpenSettings: () -> Unit,
    tabs: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Scaffold(containerColor = colors.background) { padding ->
        if (limits == null) {
            Column(Modifier.padding(padding).fillMaxSize()) {
                Text("No rear camera was found on this device.", modifier = Modifier.weight(1f).padding(20.dp))
                tabs()
            }
        } else {
            NightContent(limits, settings, onOpenSettings, tabs, Modifier.padding(padding))
        }
    }
}

@Composable
private fun NightContent(
    limits: ControlLimits,
    settings: AppSettings,
    onOpenSettings: () -> Unit,
    tabs: @Composable () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val cameraId = limits.camera.id

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }
    LaunchedEffect(Unit) { if (!hasPermission) permission.launch(Manifest.permission.CAMERA) }

    val config = remember(cameraId) { previewConfig(context, cameraId) }
    val live = remember { arrayOfNulls<LiveReading>(1) }
    val controller = remember { PreviewController(context) { reading -> live[0] = reading } }
    var texture by remember { mutableStateOf<SurfaceTexture?>(null) }
    var resumed by remember { mutableStateOf(true) }
    var ready by remember { mutableStateOf(false) }
    var previewError by remember { mutableStateOf<String?>(null) }

    var wanted by rememberSaveable { mutableStateOf(12) }
    var capIndex by rememberSaveable { mutableStateOf(1) }
    var evIndex by rememberSaveable { mutableStateOf(1) }
    val canNight = limits.manualAvailable
    var phase by remember { mutableStateOf(NightPhase.Ready) }
    var taken by remember { mutableStateOf(0) }
    var stopEarly by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var progressLabel by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<Bitmap?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var lastLocation by remember { mutableStateOf<String?>(null) }

    val thermal by rememberThermal()
    val level = Thermal.level(thermal, settings.tempPreset)
    val auto = ManualSettings(manual = false, exposureNs = 0L, iso = 0, focusDiopters = 0f)

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> { resumed = false; ready = false; controller.stop() }
                Lifecycle.Event.ON_RESUME -> resumed = true
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.stop()
        }
    }

    val surfaceTexture = texture
    LaunchedEffect(surfaceTexture, hasPermission, resumed) {
        if (surfaceTexture != null && hasPermission && resumed && config != null) {
            previewError = controller.start(cameraId, surfaceTexture, config.size, config.jpegSize, auto)
            ready = previewError == null && controller.canCapture
        }
    }

    var countdown by remember { mutableStateOf(0) }
    val countJob = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }

    fun start() {
        if (countdown > 0) {
            countJob[0]?.cancel()
            countdown = 0
            return
        }
        val cfg = config ?: return
        if (!ProcessQueue.hasRoom()) {
            message = "The queue is full. Wait for a shot to finish."
            return
        }
        countJob[0] = scope.launch {
            var wait = settings.timerSeconds
            while (wait > 0) {
                countdown = wait
                delay(1000)
                wait--
            }
            countdown = 0
            phase = NightPhase.Capturing
            taken = 0
            stopEarly = false
            var failures = 0
            result = null
            message = null
            val reading = live[0]
            val baseNs = (reading?.exposureNs ?: 16_000_000L).coerceIn(limits.minExposureNs, limits.maxExposureNs)
            val baseIso = (reading?.iso ?: 400).coerceIn(limits.isoMin, limits.isoMax)
            val plan = NightMerge.plan(
                NightMerge.brighten(baseNs, EV_CHOICES[evIndex]), baseIso, SHUTTER_CAPS[capIndex].ns,
                limits.minExposureNs, limits.maxExposureNs, limits.isoMin, limits.isoMax,
            )
            val jpegs = ArrayList<ByteArray>()
            try {
                val s = ManualSettings(manual = true, exposureNs = plan.exposureNs, iso = plan.iso, focusDiopters = 0f, autoFocus = true, lock = true)
                controller.update(s)
                controller.awaitSettled(s)
                while (jpegs.size < wanted) {
                    if (stopEarly && jpegs.size >= 2) break
                    val outcome = controller.capture(s, cfg.sensorOrientation, false)
                    if (outcome != null) {
                        jpegs.add(outcome.jpeg)
                        taken = jpegs.size
                    } else if (++failures > 3) break
                }
            } finally {
                controller.update(auto)
            }
            if (jpegs.size < 3) {
                message = "Not enough photos were taken. Try again."
                phase = NightPhase.Ready
                return@launch
            }

            val queued = ProcessQueue.enqueue(context, "Night handheld") { p ->
                val saved = try {
                    withContext(ProcessQueue.dispatcher) {
                        // Step 1: score each photo at low size so the sharpest becomes the reference.
                        val done = java.util.concurrent.atomic.AtomicInteger(0)
                        val scores: List<Double> = Par.map(jpegs.size) { i ->
                            val small = DoubleExposure.decodeUpright(jpegs[i], cfg.sensorOrientation, 900)
                            val score = if (small == null) 0.0 else {
                                val px = IntArray(small.width * small.height)
                                small.getPixels(px, 0, small.width, 0, 0, small.width, small.height)
                                val sc = SuperRes.sharpness(SuperRes.luma(px), small.width, small.height)
                                small.recycle()
                                sc
                            }
                            p.progress = 0.15f * done.incrementAndGet() / jpegs.size
                            score
                        }
                        val keep = NightMerge.keep(scores)
                        val refIndex = NightMerge.reference(scores)
                        val refBmp = DoubleExposure.decodeUpright(jpegs[refIndex], cfg.sensorOrientation, 2000)
                            ?: return@withContext null
                        val w = refBmp.width
                        val h = refBmp.height
                        val refPx = IntArray(w * h)
                        refBmp.getPixels(refPx, 0, w, 0, 0, w, h)
                        refBmp.recycle()
                        val refLuma = SuperRes.luma(refPx)
                        val acc = NightMerge.Accumulator(w, h)
                        acc.setReference(refPx)
                        var skipped = 0
                        // The next photo is opened on another core while this one is lined up and merged.
                        class Loaded(val px: IntArray, val luma: FloatArray)
                        fun load(i: Int): java.util.concurrent.Future<Loaded?>? =
                            if (i == refIndex || !keep[i]) null else Par.submit {
                                val bmp = DoubleExposure.decodeUpright(jpegs[i], cfg.sensorOrientation, 2000)
                                if (bmp == null || bmp.width != w || bmp.height != h) {
                                    bmp?.recycle()
                                    null
                                } else {
                                    val px = IntArray(w * h)
                                    bmp.getPixels(px, 0, w, 0, 0, w, h)
                                    bmp.recycle()
                                    Loaded(px, SuperRes.luma(px))
                                }
                            }
                        var next = load(0)
                        for (i in jpegs.indices) {
                            val current = next
                            next = load(i + 1)
                            if (i != refIndex) {
                                var ok = false
                                val loaded = current?.get()
                                if (loaded != null) {
                                    val shift = SuperRes.estimateShift(refLuma, loaded.luma, w, h)
                                    // Night photos are noisy, so the error limit is looser than for daylight.
                                    if (SuperRes.usable(shift, w, maxError = 45f)) {
                                        acc.add(FocusStack.warp(loaded.px, w, h, shift.dx, shift.dy))
                                        ok = true
                                    }
                                }
                                if (!ok) skipped++
                            }
                            p.label = "Merging photo ${i + 1} of ${jpegs.size}"
                            p.progress = 0.15f + 0.8f * (i + 1) / jpegs.size
                        }
                        if (acc.count < 3) return@withContext null
                        val merged = acc.result(plan.gain)
                        p.label = "Saving"
                        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bitmap.setPixels(merged, 0, w, 0, 0, w, h)
                        val jpeg = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 93, it) }.toByteArray()
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                        val location = CaptureStore.saveStacked(context, jpeg, "LUMEN_NIGHT_$stamp.jpg", "Lumenlab/NIGHT")
                        val preview = Bitmap.createScaledBitmap(bitmap, 720, (720f * bitmap.height / bitmap.width).roundToInt(), true)
                        bitmap.recycle()
                        val skippedText = if (skipped > 0) " · $skipped skipped" else ""
                        Triple(location, preview, "${acc.count} photos merged$skippedText · $w × $h")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    CrashLog.record(context, e)
                    null
                }
                jpegs.clear()
                if (saved == null) {
                    QueueResult(null, "The photos could not be merged. Hold the phone steadier and try again.")
                } else {
                    QueueResult(saved.first?.location, if (saved.first != null) "Saved to the gallery ✓ · ${saved.third}." else "The picture could not be saved.")
                }
            }
            if (queued < 0) {
                message = "The queue is full. Wait for a shot to finish."
                phase = NightPhase.Ready
                return@launch
            }
            message = "Added to the queue ✓ · you can shoot again"
            phase = NightPhase.Ready
        }
    }

    val hint: String = when (phase) {
                        NightPhase.Ready -> if (canNight) "Hold the phone as steady as you can, or lean it on something. Many short photos are merged into one clean picture"
                        else "This camera cannot set exposure by hand, so night handheld is not available"
                        NightPhase.Capturing -> "Keep still. Photo ${minOf(taken + 1, wanted)} of $wanted"
                        NightPhase.Merging -> "Merging the photos"
                        NightPhase.Done -> "Done"
                    }
    val inPreview = phase == NightPhase.Ready || phase == NightPhase.Capturing

    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f).padding(top = 8.dp)) {
                Text("Night handheld", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (!inPreview) Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            QuickBar(settings, showTimer = true)
            Column(horizontalAlignment = Alignment.End) {
                BarIcon(Icons.Filled.Settings, "Settings", false, phase != NightPhase.Capturing) { onOpenSettings() }
                TempChip(thermal, level) {}
            }
        }

        val note = when {
            !hasPermission -> "Camera permission is needed for the preview."
            previewError != null -> "Preview failed: $previewError"
            else -> message
        }
        if (note != null && !inPreview) {
            Text(
                note,
                style = MaterialTheme.typography.bodySmall,
                color = if (previewError != null) colors.error else colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }

        when (phase) {
            NightPhase.Ready, NightPhase.Capturing -> {
                if (config != null) {
                    PreviewFrame(Modifier.weight(1f, fill = false)) {
                    Box(Modifier.align(Alignment.Center).aspectRatio(config.aspect)) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) { texture = st }
                                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = Unit
                                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                            controller.stop()
                                            texture = null
                                            return true
                                        }
                                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (phase == NightPhase.Capturing) {
                            Column(
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.6f)).padding(12.dp),
                            ) {
                                Text("Photos $taken of $wanted", color = colors.onBackground, style = MaterialTheme.typography.bodyMedium)
                                LinearProgressIndicator(progress = taken.toFloat() / wanted, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                            }
                        }
                    }
                    GridOverlay(settings.grid)
                    CountdownOverlay(countdown)
                    FloatingInfo(listOf(hint, note), previewError != null)
                    if (phase == NightPhase.Ready) {
                        OptionStrip(listOf(
                            StripOption("Photos", COUNT_CHOICES.map { "$it" }, COUNT_CHOICES.indexOf(wanted).coerceAtLeast(0), onPick = { wanted = COUNT_CHOICES[it] }),
                            StripOption("Brightness", EV_CHOICES.map { if (it == 0) "Auto" else "+$it EV" }, evIndex, onPick = { evIndex = it }),
                            StripOption("Shutter", SHUTTER_CAPS.map { c -> c.label }, capIndex, onPick = { capIndex = it }),
                        ))
                    }
                }
                }
            }
            NightPhase.Merging -> {
                Column(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                    Text("$progressLabel · ${(progress * 100).roundToInt()}%", color = colors.onSurfaceVariant)
                }
            }
            NightPhase.Done -> {
                val shown = result
                Column(Modifier.weight(1f, fill = false).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (shown != null) {
                        Image(
                            bitmap = shown.asImageBitmap(),
                            contentDescription = "Night handheld result",
                            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { lastLocation?.let { RecentCapture.open(context, it) } },
                            modifier = Modifier.weight(1f),
                        ) { Text("Open") }
                        Button(
                            onClick = { result = null; message = null; phase = NightPhase.Ready },
                            modifier = Modifier.weight(1f),
                        ) { Text("New photo") }
                    }
                }
            }
        }

        tabs()

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GalleryButton(phase)
            NightShutter(
                enabled = phase == NightPhase.Capturing || (phase != NightPhase.Merging && ready && canNight),
                capturing = phase == NightPhase.Capturing,
            ) {
                when (phase) {
                    NightPhase.Capturing -> stopEarly = true
                    NightPhase.Ready, NightPhase.Done -> start()
                    NightPhase.Merging -> Unit
                }
            }
            Spacer(Modifier.size(56.dp))
        }
    }
}

@Composable
private fun NightShutter(enabled: Boolean, capturing: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .border(4.dp, if (enabled) colors.onBackground else colors.outline, CircleShape)
            .padding(7.dp)
            .clip(if (capturing) RoundedCornerShape(14.dp) else CircleShape)
            .background(if (enabled) colors.onBackground else colors.outline)
            .clickable(enabled = enabled, onClick = onClick),
    )
}
