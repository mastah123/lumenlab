package com.lumenlab.app.ui

import com.lumenlab.app.camera.formatExposure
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
import com.lumenlab.app.camera.Par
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

private enum class SuperPhase { Ready, Capturing, Merging, Done }

/** Every whole number from 2 to 10, so the Photos chip is a slider. */
private val SUPER_SHUTTERS = listOf(1_000_000L, 2_000_000L, 4_000_000L, 8_000_000L, 16_000_000L, 33_000_000L, 66_000_000L)
private val SUPER_ISOS = listOf(100, 200, 400, 800, 1600, 3200)

private val FRAME_CHOICES = (2..10).toList()

/** Super resolution: hold the phone, press the shutter, and a burst of photos is merged into one finer picture. */
@Composable
fun SuperResScreen(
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
            SuperContent(limits, settings, onOpenSettings, tabs, Modifier.padding(padding))
        }
    }
}

@Composable
private fun SuperContent(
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
    val controller = remember { PreviewController(context) { } }
    var texture by remember { mutableStateOf<SurfaceTexture?>(null) }
    var resumed by remember { mutableStateOf(true) }
    var ready by remember { mutableStateOf(false) }
    var previewError by remember { mutableStateOf<String?>(null) }

    var wanted by rememberPref("super.wanted", 8)
    var phase by remember { mutableStateOf(SuperPhase.Ready) }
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
    var manualOn by rememberPref("super.manual", false)
    var shutterIndex by rememberPref("super.shutter", 4)
    var isoChoice by rememberPref("super.isoChoice", 2)
    // Auto lets the phone choose. Manual keeps the shutter and ISO set here, with autofocus on.
    val shot = if (manualOn) ManualSettings(
        manual = true,
        exposureNs = SUPER_SHUTTERS[shutterIndex.coerceIn(0, SUPER_SHUTTERS.lastIndex)].coerceIn(limits.minExposureNs, limits.maxExposureNs),
        iso = com.lumenlab.app.camera.LightPaint.iso(SUPER_ISOS[isoChoice.coerceIn(0, SUPER_ISOS.lastIndex)], limits.isoMin, limits.isoMax),
        focusDiopters = 0f,
        autoFocus = true,
    ) else auto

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
    LaunchedEffect(shot, ready) { if (ready && phase == SuperPhase.Ready) controller.update(shot) }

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
            phase = SuperPhase.Capturing
            taken = 0
            stopEarly = false
            result = null
            message = null
            val jpegs = ArrayList<ByteArray>()
            try {
                // Lock exposure and white balance, so every photo matches.
                controller.update(shot.copy(lock = true))
                controller.awaitSettled(shot.copy(lock = true))
                while (jpegs.size < wanted && !(stopEarly && jpegs.size >= 2)) {
                    val outcome = controller.capture(shot.copy(lock = true), cfg.sensorOrientation, false)
                    if (outcome == null) { delay(150); if (!ready) break else continue }
                    jpegs.add(outcome.jpeg)
                    taken = jpegs.size
                    delay(120)
                }
            } finally {
                controller.update(shot)
            }
            if (jpegs.size < 2) {
                message = "Not enough photos were taken. Hold the phone and try again."
                phase = SuperPhase.Ready
                return@launch
            }

            val queued = ProcessQueue.enqueue(context, "Super resolution") { p ->
                val saved = try {
                    withContext(ProcessQueue.dispatcher) {
                        class Opened(val px: IntArray, val w: Int, val h: Int, val score: Double)
                        val done = java.util.concurrent.atomic.AtomicInteger(0)
                        // Every photo is opened and scored on its own core.
                        val opened = Par.map(jpegs.size) { i ->
                            val bmp = DoubleExposure.decodeUpright(jpegs[i], cfg.sensorOrientation, 1800)
                            val result = if (bmp == null) null else {
                                val px = IntArray(bmp.width * bmp.height)
                                bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                                val o = Opened(px, bmp.width, bmp.height, SuperRes.sharpness(SuperRes.luma(px), bmp.width, bmp.height))
                                bmp.recycle()
                                o
                            }
                            p.progress = 0.2f * done.incrementAndGet() / jpegs.size
                            result
                        }.filterNotNull()
                        val w = opened.firstOrNull()?.w ?: 0
                        val h = opened.firstOrNull()?.h ?: 0
                        val sameSize = opened.filter { it.w == w && it.h == h }
                        val decoded = ArrayList<IntArray>(sameSize.map { it.px })
                        val scores = ArrayList<Double>(sameSize.map { it.score })
                        jpegs.clear()
                        if (decoded.isEmpty()) return@withContext null
                        val refIndex = scores.indices.maxByOrNull { scores[it] } ?: 0
                        val refLuma = SuperRes.luma(decoded[refIndex])
                        p.label = "Lining up photos"
                        val shifts = ArrayList<SuperRes.Shift?>()
                        var used = 0
                        for ((i, px) in decoded.withIndex()) {
                            if (i == refIndex) { shifts += SuperRes.Shift(0f, 0f, 0f); used++ }
                            else {
                                val s = SuperRes.estimateShift(refLuma, SuperRes.luma(px), w, h)
                                if (SuperRes.usable(s, w)) shifts += s else shifts += SuperRes.Shift(0f, 0f, 0f)
                                used++
                            }
                            p.progress = 0.2f + 0.4f * (i + 1) / decoded.size
                        }
                        if (used < 1) return@withContext null
                        p.label = "Merging"
                        val merged = SuperRes.merge(decoded, shifts, refIndex, w, h, 2) { f -> p.progress = 0.6f + 0.35f * f }
                        decoded.clear()
                        p.label = "Saving"
                        val bitmap = Bitmap.createBitmap(w * 2, h * 2, Bitmap.Config.ARGB_8888)
                        bitmap.setPixels(merged, 0, w * 2, 0, 0, w * 2, h * 2)
                        val jpeg = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 93, it) }.toByteArray()
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                        val location = CaptureStore.saveStacked(context, jpeg, "LUMEN_SUPER_$stamp.jpg", "Lumenlab/SUPERRES")
                        val preview = Bitmap.createScaledBitmap(bitmap, 720, (720f * bitmap.height / bitmap.width).roundToInt(), true)
                        bitmap.recycle()
                        Triple(location, preview, "$used of ${shifts.size} photos used · ${w * 2} × ${h * 2}")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    CrashLog.record(context, e)
                    null
                }
                if (saved == null) {
                    QueueResult(null, "The photos could not be merged. Hold the phone as steady as you can and try again.")
                } else {
                    QueueResult(saved.first?.location, if (saved.first != null) "Saved to the gallery ✓ · ${saved.third}" else "The photo could not be saved.")
                }
            }
            if (queued < 0) {
                message = "The queue is full. Wait for a shot to finish."
                phase = SuperPhase.Ready
                return@launch
            }
            message = "Added to the queue ✓ · you can shoot again"
            phase = SuperPhase.Ready
        }
    }

    val hint: String = when (phase) {
                        SuperPhase.Ready -> "Hold the phone in your hands, as still as you can. Do not use a tripod: the tiny shake is what adds detail"
                        SuperPhase.Capturing -> "Hold still. Taking photo ${taken + 1} of $wanted"
                        SuperPhase.Merging -> "Building the finer photo"
                        SuperPhase.Done -> "Done"
                    }
    val inPreview = phase == SuperPhase.Ready || phase == SuperPhase.Capturing

    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f).padding(top = 8.dp)) {
                Text("Super resolution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (!inPreview) Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            QuickBar(settings, showTimer = true)
            Column(horizontalAlignment = Alignment.End) {
                BarIcon(Icons.Filled.Settings, "Settings", false, phase != SuperPhase.Capturing) { onOpenSettings() }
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
            SuperPhase.Ready, SuperPhase.Capturing -> {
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
                        if (phase == SuperPhase.Capturing) {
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
                    FloatingInfo(listOf(hint, "$wanted photos · merged to twice the width and height · done in the queue", note), previewError != null)
                    if (phase == SuperPhase.Ready) {
                        OptionStrip(listOfNotNull(
                            StripOption("Mode", listOf("Auto", "Manual"), if (manualOn) 1 else 0, onPick = { manualOn = it == 1 }),
                            if (manualOn) StripOption("Shutter", SUPER_SHUTTERS.map { formatExposure(it) }, shutterIndex.coerceIn(0, SUPER_SHUTTERS.lastIndex), onPick = { shutterIndex = it }) else null,
                            if (manualOn) StripOption("ISO", SUPER_ISOS.map { "$it" }, isoChoice.coerceIn(0, SUPER_ISOS.lastIndex), onPick = { isoChoice = it }) else null,
                            StripOption("Photos", FRAME_CHOICES.map { "$it" }, FRAME_CHOICES.indexOf(wanted).coerceAtLeast(0), onPick = { wanted = FRAME_CHOICES[it] }),
                        ))
                    }
                }
                }
            }
            SuperPhase.Merging -> {
                Column(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                    Text("$progressLabel · ${(progress * 100).roundToInt()}%", color = colors.onSurfaceVariant)
                }
            }
            SuperPhase.Done -> {
                val shown = result
                Column(Modifier.weight(1f, fill = false).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (shown != null) {
                        Image(
                            bitmap = shown.asImageBitmap(),
                            contentDescription = "Super resolution result",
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
                            onClick = { result = null; message = null; phase = SuperPhase.Ready },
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
            SuperShutter(
                enabled = phase == SuperPhase.Capturing || (phase != SuperPhase.Merging && ready),
                capturing = phase == SuperPhase.Capturing,
            ) {
                when (phase) {
                    SuperPhase.Capturing -> stopEarly = true
                    SuperPhase.Ready, SuperPhase.Done -> start()
                    SuperPhase.Merging -> Unit
                }
            }
            Spacer(Modifier.size(56.dp))
        }
    }
}

@Composable
private fun SuperShutter(enabled: Boolean, capturing: Boolean, onClick: () -> Unit) {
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
