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
import com.lumenlab.app.camera.NightMerge
import com.lumenlab.app.camera.PreviewController
import com.lumenlab.app.camera.RecentCapture
import com.lumenlab.app.camera.Bracket
import com.lumenlab.app.camera.FocusStack
import com.lumenlab.app.camera.Par
import com.lumenlab.app.camera.HdrFuser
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

private enum class HdrPhase { Ready, Capturing, Merging, Done }

private val COUNT_CHOICES = listOf(3, 5)

/** Photos taken at each brightness. They are lined up and averaged first, which removes the grain. */
private val FRAME_CHOICES = listOf(1, 3, 5, 8)

private class HdrStep(val label: String, val ev: Float)

/** The middle photo's brightness against the camera's own metering, in stops. */
private val HDR_BIAS = listOf(-1, 0, 1)

private val HDR_STEPS = listOf(HdrStep("Mild", 1f), HdrStep("Normal", 1.5f), HdrStep("Strong", 2f))

/** HDR: several photos are taken at each exposure level and stacked like ASTRO, then the levels are blended, so shadows and highlights keep detail without grain. */
@Composable
fun HdrScreen(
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
            HdrContent(limits, settings, onOpenSettings, tabs, Modifier.padding(padding))
        }
    }
}

@Composable
private fun HdrContent(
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

    var wanted by rememberSaveable { mutableStateOf(3) }
    var stepIndex by rememberSaveable { mutableStateOf(1) }
    var biasIndex by rememberSaveable { mutableStateOf(1) }
    var frames by rememberSaveable { mutableStateOf(5) }
    val total = wanted * frames
    val canHdr = limits.manualAvailable
    var phase by remember { mutableStateOf(HdrPhase.Ready) }
    var taken by remember { mutableStateOf(0) }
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
            phase = HdrPhase.Capturing
            taken = 0
            result = null
            message = null
            val reading = live[0]
            val baseNs = (reading?.exposureNs ?: 16_000_000L).coerceIn(limits.minExposureNs, limits.maxExposureNs)
            val baseIso = (reading?.iso ?: 400).coerceIn(limits.isoMin, limits.isoMax)
            val plan = Bracket.plan(
                NightMerge.brighten(baseNs, HDR_BIAS[biasIndex]).coerceIn(limits.minExposureNs, limits.maxExposureNs), baseIso, Bracket.evSteps(wanted, HDR_STEPS[stepIndex].ev),
                limits.minExposureNs, limits.maxExposureNs, limits.isoMin, limits.isoMax,
            )
            val jpegs = ArrayList<ByteArray>()
            try {
                for (shot in plan) {
                    // Everything is fixed by hand except the brightness, so the photos differ only in exposure.
                    val s = ManualSettings(manual = true, exposureNs = shot.exposureNs, iso = shot.iso, focusDiopters = 0f, autoFocus = true, lock = true)
                    controller.update(s)
                    controller.awaitSettled(s)
                    for (k in 0 until frames) {
                        val outcome = controller.capture(s, cfg.sensorOrientation, false)
                        if (outcome != null) {
                            jpegs.add(outcome.jpeg)
                            taken = jpegs.size
                        }
                    }
                }
            } finally {
                controller.update(auto)
            }
            if (jpegs.size < total) {
                message = "Not every photo was taken. Keep the phone still and try again."
                phase = HdrPhase.Ready
                return@launch
            }

            val queued = ProcessQueue.enqueue(context, "HDR") { p ->
                val saved = try {
                    withContext(ProcessQueue.dispatcher) {
                        class Loaded(val px: IntArray, val luma: FloatArray, val w: Int, val h: Int)
                        // The next photo is opened on another core while this one is lined up.
                        fun load(i: Int): java.util.concurrent.Future<Loaded?>? =
                            if (i >= jpegs.size) null else Par.submit {
                                val bmp = DoubleExposure.decodeUpright(jpegs[i], cfg.sensorOrientation, 2000)
                                if (bmp == null) null else {
                                    val bw = bmp.width
                                    val bh = bmp.height
                                    val pixels = IntArray(bw * bh)
                                    bmp.getPixels(pixels, 0, bw, 0, 0, bw, bh)
                                    bmp.recycle()
                                    Loaded(pixels, SuperRes.luma(pixels), bw, bh)
                                }
                            }
                        var w = 0
                        var h = 0
                        var used = 0
                        val levelImages = ArrayList<IntArray>()
                        var next = load(0)
                        // Step 1: every brightness level is stacked on its own, the way ASTRO does it, so its grain averages out.
                        for (level in 0 until wanted) {
                            var acc: NightMerge.Accumulator? = null
                            var levelRef: FloatArray? = null
                            for (k in 0 until frames) {
                                val i = level * frames + k
                                val current = next
                                next = load(i + 1)
                                val loaded = current?.get() ?: continue
                                if (w == 0) { w = loaded.w; h = loaded.h }
                                if (loaded.w != w || loaded.h != h) continue
                                val a = acc
                                if (a == null) {
                                    acc = NightMerge.Accumulator(w, h).also { it.setReference(loaded.px) }
                                    levelRef = loaded.luma
                                    used++
                                } else {
                                    val shift = SuperRes.estimateShift(levelRef!!, loaded.luma, w, h)
                                    if (SuperRes.usable(shift, w)) {
                                        a.add(FocusStack.warp(loaded.px, w, h, shift.dx, shift.dy))
                                        used++
                                    }
                                }
                                p.label = "Stacking level ${level + 1} of $wanted · photo ${k + 1} of $frames"
                                p.progress = 0.6f * (i + 1) / jpegs.size
                            }
                            acc?.let { levelImages.add(it.result()) } ?: levelImages.add(IntArray(0))
                        }
                        if (w == 0) return@withContext null
                        // Step 2: the stacked levels are lined up with the middle one and blended.
                        val refIndex = wanted / 2
                        if (levelImages[refIndex].isEmpty()) return@withContext null
                        val refPx = levelImages[refIndex]
                        val refLuma = HdrFuser.normalise(SuperRes.luma(refPx))
                        val fuser = HdrFuser(w, h)
                        val aligned = ArrayList<IntArray>()
                        for (level in 0 until wanted) {
                            val img = levelImages[level]
                            if (img.isEmpty()) continue
                            var px: IntArray? = null
                            if (level == refIndex) px = img else {
                                val shift = SuperRes.estimateShift(refLuma, HdrFuser.normalise(SuperRes.luma(img)), w, h)
                                // The levels differ in brightness, so only the movement is checked.
                                if (SuperRes.usable(shift, w, maxError = 60f)) px = FocusStack.warp(img, w, h, shift.dx, shift.dy)
                            }
                            if (px != null) {
                                fuser.addWeights(px)
                                aligned.add(px)
                            }
                            levelImages[level] = IntArray(0)
                            p.label = "Judging level ${level + 1} of $wanted"
                            p.progress = 0.6f + 0.15f * (level + 1) / wanted
                        }
                        if (aligned.size < 2) return@withContext null
                        for ((n, px) in aligned.withIndex()) {
                            fuser.accumulate(n, px)
                            p.label = "Blending level ${n + 1} of ${aligned.size}"
                            p.progress = 0.75f + 0.2f * (n + 1) / aligned.size
                        }
                        val merged = fuser.result()
                        p.label = "Saving"
                        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bitmap.setPixels(merged, 0, w, 0, 0, w, h)
                        val jpeg = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 93, it) }.toByteArray()
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                        val location = CaptureStore.saveStacked(context, jpeg, "LUMEN_HDR_$stamp.jpg", "Lumenlab/HDR")
                        val preview = Bitmap.createScaledBitmap(bitmap, 720, (720f * bitmap.height / bitmap.width).roundToInt(), true)
                        bitmap.recycle()
                        val skippedText = if (used < jpegs.size) " · ${jpegs.size - used} skipped" else ""
                        val levelText = "${aligned.size} levels"
                        Triple(location, preview, "$used photos stacked into $levelText$skippedText · $w × $h")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    CrashLog.record(context, e)
                    null
                }
                jpegs.clear()
                if (saved == null) {
                    QueueResult(null, "The photos could not be blended. Put the phone on a support and try again.")
                } else {
                    QueueResult(saved.first?.location, if (saved.first != null) "Saved to the gallery ✓ · ${saved.third}." else "The photo could not be saved.")
                }
            }
            if (queued < 0) {
                message = "The queue is full. Wait for a shot to finish."
                phase = HdrPhase.Ready
                return@launch
            }
            message = "Added to the queue ✓ · you can shoot again"
            phase = HdrPhase.Ready
        }
    }

    val hint: String = when (phase) {
                        HdrPhase.Ready -> if (canHdr) "Put the phone on a support. Photos are taken darker and brighter, several at each level. Each level is stacked to remove grain, then the levels are blended"
                        else "This camera cannot set exposure by hand, so HDR is not available"
                        HdrPhase.Capturing -> "Keep still. Photo ${minOf(taken + 1, total)} of $total"
                        HdrPhase.Merging -> "Blending the photos"
                        HdrPhase.Done -> "Done"
                    }
    val inPreview = phase == HdrPhase.Ready || phase == HdrPhase.Capturing

    Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f).padding(top = 8.dp)) {
                Text("HDR", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (!inPreview) Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            QuickBar(settings, showTimer = true)
            Column(horizontalAlignment = Alignment.End) {
                BarIcon(Icons.Filled.Settings, "Settings", false, phase != HdrPhase.Capturing) { onOpenSettings() }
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
            HdrPhase.Ready, HdrPhase.Capturing -> {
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
                        if (phase == HdrPhase.Capturing) {
                            Column(
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.6f)).padding(12.dp),
                            ) {
                                Text("Photos $taken of $total", color = colors.onBackground, style = MaterialTheme.typography.bodyMedium)
                                LinearProgressIndicator(progress = taken.toFloat() / total, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                            }
                        }
                    }
                    GridOverlay(settings.grid)
                    CountdownOverlay(countdown)
                    FloatingInfo(listOf(hint, note), previewError != null)
                    if (phase == HdrPhase.Ready) {
                        OptionStrip(listOf(
                            StripOption("Levels", COUNT_CHOICES.map { "$it" }, COUNT_CHOICES.indexOf(wanted).coerceAtLeast(0), onPick = { wanted = COUNT_CHOICES[it] }),
                            StripOption("Per level", FRAME_CHOICES.map { "$it" }, FRAME_CHOICES.indexOf(frames).coerceAtLeast(0), onPick = { frames = FRAME_CHOICES[it] }),
                            StripOption("Strength", HDR_STEPS.map { s -> s.label }, stepIndex, onPick = { stepIndex = it }),
                            StripOption("Brightness", HDR_BIAS.map { if (it == 0) "Auto" else if (it > 0) "+$it EV" else "$it EV" }, biasIndex, onPick = { biasIndex = it }),
                        ))
                    }
                }
                }
            }
            HdrPhase.Merging -> {
                Column(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                    Text("$progressLabel · ${(progress * 100).roundToInt()}%", color = colors.onSurfaceVariant)
                }
            }
            HdrPhase.Done -> {
                val shown = result
                Column(Modifier.weight(1f, fill = false).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (shown != null) {
                        Image(
                            bitmap = shown.asImageBitmap(),
                            contentDescription = "HDR result",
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
                            onClick = { result = null; message = null; phase = HdrPhase.Ready },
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
            HdrShutter(
                enabled = phase != HdrPhase.Capturing && phase != HdrPhase.Merging && ready && canHdr,
                capturing = phase == HdrPhase.Capturing,
            ) {
                when (phase) {
                    HdrPhase.Capturing -> Unit
                    HdrPhase.Ready, HdrPhase.Done -> start()
                    HdrPhase.Merging -> Unit
                }
            }
            Spacer(Modifier.size(56.dp))
        }
    }
}

@Composable
private fun HdrShutter(enabled: Boolean, capturing: Boolean, onClick: () -> Unit) {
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
