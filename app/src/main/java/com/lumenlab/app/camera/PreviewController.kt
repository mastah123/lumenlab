package com.lumenlab.app.camera

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.hardware.camera2.params.MeteringRectangle
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureFailure
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Size
import android.view.Surface
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** Flash for photos. Torch keeps the light on, which helps with close-ups. */
enum class FlashMode { Off, Auto, On, Torch }

data class ManualSettings(
    val manual: Boolean,
    val exposureNs: Long,
    val iso: Int,
    val focusDiopters: Float,
    val autoFocus: Boolean = false,
    val flash: FlashMode = FlashMode.Off,
    val lock: Boolean = false,
)

/** What the camera says it used for a frame. */
data class LiveReading(val exposureNs: Long?, val iso: Int?, val frameNs: Long?)

class CaptureOutcome(val jpeg: ByteArray, val reading: LiveReading)

data class PreviewConfig(
    val size: Size,
    val aspect: Float,
    val sensorOrientation: Int,
    val jpegSize: Size?,
)

/** Picks a preview size matching the sensor shape, the portrait aspect to show it at, and the photo size. */
fun previewConfig(context: Context, cameraId: String): PreviewConfig? {
    val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val c = runCatching { manager.getCameraCharacteristics(cameraId) }.getOrNull() ?: return null
    val map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: return null
    val sensor = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
    val sensorAspect = sensor?.let { it.width.toFloat() / it.height } ?: (4f / 3f)
    val sizes = map.getOutputSizes(SurfaceTexture::class.java)?.toList().orEmpty()
        .filter { it.width <= 1920 }
    val matching = sizes.filter { abs(it.width.toFloat() / it.height - sensorAspect) < 0.02f }
    val size = matching.ifEmpty { sizes }.maxByOrNull { it.width * it.height } ?: return null
    val orientation = c.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
    val aspect = if (orientation % 180 == 90) size.height.toFloat() / size.width
    else size.width.toFloat() / size.height
    // Photos always use the biggest size the camera offers.
    val jpegSizes = map.getOutputSizes(ImageFormat.JPEG)?.toList().orEmpty()
    val picked = PictureSize.pick(jpegSizes.map { it.width to it.height }, sensorAspect, true)
    val jpeg = picked?.let { p -> jpegSizes.firstOrNull { it.width == p.first && it.height == p.second } }
        ?: jpegSizes.maxByOrNull { it.width * it.height }
    return PreviewConfig(size, aspect, orientation, jpeg)
}

private fun CaptureRequest.Builder.applyControls(
    s: ManualSettings,
    forCapture: Boolean = false,
    focusRegion: Array<MeteringRectangle>? = null,
    meterRegion: Array<MeteringRectangle>? = null,
) {
    if (s.manual) {
        set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
        set(CaptureRequest.SENSOR_EXPOSURE_TIME, s.exposureNs)
        set(CaptureRequest.SENSOR_SENSITIVITY, s.iso)
        set(CaptureRequest.SENSOR_FRAME_DURATION, maxOf(s.exposureNs, 33_333_333L))
        if (s.lock) set(CaptureRequest.CONTROL_AWB_LOCK, true)
        if (s.autoFocus) {
            set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
        } else {
            set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
            set(CaptureRequest.LENS_FOCUS_DISTANCE, s.focusDiopters)
        }
    } else {
        // The flash only fires for the photo. The viewfinder stays unlit unless the torch is on.
        val ae = when {
            forCapture && s.flash == FlashMode.On -> CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH
            forCapture && s.flash == FlashMode.Auto -> CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH
            else -> CaptureRequest.CONTROL_AE_MODE_ON
        }
        set(CaptureRequest.CONTROL_AE_MODE, ae)
        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
        // A tap on the preview points focus and the light measurement at that spot.
        focusRegion?.let { set(CaptureRequest.CONTROL_AF_REGIONS, it) }
        meterRegion?.let { set(CaptureRequest.CONTROL_AE_REGIONS, it) }
        if (s.lock) {
            // A panorama needs every frame to share the same exposure and white balance.
            set(CaptureRequest.CONTROL_AE_LOCK, true)
            set(CaptureRequest.CONTROL_AWB_LOCK, true)
        }
    }
    set(
        CaptureRequest.FLASH_MODE,
        if (s.flash == FlashMode.Torch) CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF,
    )
}

private fun TotalCaptureResult.toReading() = LiveReading(
    get(CaptureResult.SENSOR_EXPOSURE_TIME),
    get(CaptureResult.SENSOR_SENSITIVITY),
    get(CaptureResult.SENSOR_FRAME_DURATION),
)

/** Runs a live Camera2 preview, applies manual settings as they change, and takes photos. */
class PreviewController(
    private val context: Context,
    private val onReading: (LiveReading) -> Unit,
) {
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var surface: Surface? = null
    private var jpegReader: ImageReader? = null
    private var latest: ManualSettings? = null
    private var lastReadingAt = 0L
    private var noiseMode: Int? = null
    private var edgeMode: Int? = null
    private var awbLockAvailable = false
    private var hqNoiseAvailable = false
    private var activeArray: Rect? = null
    private var sensorTurn = 90
    private var maxFocusRegions = 0
    private var maxMeterRegions = 0
    private var tapRect: Rect? = null

    @Volatile
    private var pendingJpeg: CompletableDeferred<ByteArray>? = null

    val canCapture: Boolean get() = jpegReader != null && session != null

    private class Snap(val seq: Long, val exposureNs: Long?, val iso: Int?, val afState: Int?, val aeState: Int?)

    @Volatile private var snap: Snap? = null
    private var frameSeq = 0L

    /**
     * Waits until the camera is really using [s]: the frames show the asked exposure and ISO (or auto exposure has
     * stopped searching) and focus is no longer scanning. Gives up after a few seconds so a stuck camera cannot hang a
     * session. Returns true when everything settled.
     */
    suspend fun awaitSettled(s: ManualSettings): Boolean {
        val startSeq = snap?.seq ?: 0L
        val timeout = if (s.manual) SettleCheck.timeoutMs(s.exposureNs) else 4_000L
        val need = if (s.manual) SettleCheck.framesNeeded(s.exposureNs) else 3
        val deadline = SystemClock.elapsedRealtime() + timeout
        var lastSeq = startSeq
        var good = 0
        while (SystemClock.elapsedRealtime() < deadline) {
            val c = snap
            if (c != null && c.seq > lastSeq && c.seq > startSeq) {
                lastSeq = c.seq
                val exposureOk = if (s.manual) SettleCheck.manualMatches(s.exposureNs, s.iso, c.exposureNs, c.iso)
                else !SettleCheck.autoExposureSearching(c.aeState)
                val focusOk = !(s.autoFocus || !s.manual) || !SettleCheck.focusScanning(c.afState)
                good = if (exposureOk && focusOk) good + 1 else 0
                if (good >= need) return true
            }
            kotlinx.coroutines.delay(40)
        }
        return false
    }

    private val callback = object : CameraCaptureSession.CaptureCallback() {
        override fun onCaptureCompleted(
            s: CameraCaptureSession, r: CaptureRequest, result: TotalCaptureResult,
        ) {
            frameSeq++
            snap = Snap(
                frameSeq, result.get(CaptureResult.SENSOR_EXPOSURE_TIME), result.get(CaptureResult.SENSOR_SENSITIVITY),
                result.get(CaptureResult.CONTROL_AF_STATE), result.get(CaptureResult.CONTROL_AE_STATE),
            )
            val now = SystemClock.elapsedRealtime()
            if (now - lastReadingAt < 500) return
            lastReadingAt = now
            onReading(result.toReading())
        }
    }

    /** Returns an error message, or null when the preview is running. */
    @SuppressLint("MissingPermission")
    suspend fun start(
        cameraId: String,
        texture: SurfaceTexture,
        previewSize: Size,
        jpegSize: Size?,
        settings: ManualSettings,
    ): String? {
        stop()
        latest = latest ?: settings
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        runCatching {
            val chars = manager.getCameraCharacteristics(cameraId)
            val nr = chars.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)?.toSet().orEmpty()
            noiseMode = when {
                CameraMetadata.NOISE_REDUCTION_MODE_OFF in nr -> CameraMetadata.NOISE_REDUCTION_MODE_OFF
                CameraMetadata.NOISE_REDUCTION_MODE_MINIMAL in nr -> CameraMetadata.NOISE_REDUCTION_MODE_MINIMAL
                else -> null
            }
            hqNoiseAvailable = CameraMetadata.NOISE_REDUCTION_MODE_HIGH_QUALITY in nr
            val edge = chars.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)?.toSet().orEmpty()
            edgeMode = if (CameraMetadata.EDGE_MODE_OFF in edge) CameraMetadata.EDGE_MODE_OFF else null
            awbLockAvailable = chars.get(CameraCharacteristics.CONTROL_AWB_LOCK_AVAILABLE) == true
            activeArray = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
            sensorTurn = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
            maxFocusRegions = chars.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF) ?: 0
            maxMeterRegions = chars.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE) ?: 0
            tapRect = null
        }
        val t = HandlerThread("astro-preview").also { it.start() }
        val h = Handler(t.looper)
        thread = t
        handler = h
        return try {
            texture.setDefaultBufferSize(previewSize.width, previewSize.height)
            val previewSurface = Surface(texture)
            surface = previewSurface
            val dev = ExposureProbe.openCamera(manager, cameraId, h)
            device = dev

            val reader = jpegSize?.let { size ->
                ImageReader.newInstance(size.width, size.height, ImageFormat.JPEG, 2).also { r ->
                    r.setOnImageAvailableListener({ deliverJpeg(it) }, h)
                }
            }
            session = try {
                ExposureProbe.createSession(dev, listOfNotNull(previewSurface, reader?.surface), h)
                    .also { jpegReader = reader }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Some cameras cannot run a preview and a full-size photo stream together.
                runCatching { reader?.close() }
                ExposureProbe.createSession(dev, listOf(previewSurface), h)
            }
            apply()
            null
        } catch (e: CancellationException) {
            stop()
            throw e
        } catch (e: Exception) {
            stop()
            e.message ?: e.javaClass.simpleName
        }
    }

    fun update(settings: ManualSettings) {
        latest = settings
        apply()
    }

    private fun focusRegions(): Array<MeteringRectangle>? =
        tapRect?.takeIf { maxFocusRegions > 0 }?.let { arrayOf(MeteringRectangle(it, MeteringRectangle.METERING_WEIGHT_MAX - 1)) }

    private fun meterRegions(): Array<MeteringRectangle>? =
        tapRect?.takeIf { maxMeterRegions > 0 }?.let { arrayOf(MeteringRectangle(it, MeteringRectangle.METERING_WEIGHT_MAX - 1)) }

    /**
     * Focuses and measures the light at a point of the upright preview. [u] and [v] run from 0 to 1 from the top left.
     * Only works in automatic mode.
     */
    fun focusAt(u: Float, v: Float) {
        val a = activeArray ?: return
        if (maxFocusRegions <= 0 && maxMeterRegions <= 0) return
        // The preview is shown turned by the sensor's mounting angle, so the tap is turned back to sensor space.
        val (sx, sy) = when (sensorTurn) {
            90 -> v to (1f - u)
            270 -> (1f - v) to u
            180 -> (1f - u) to (1f - v)
            else -> u to v
        }
        val half = (minOf(a.width(), a.height()) * 0.08f).toInt()
        val cx = (a.left + sx.coerceIn(0f, 1f) * a.width()).toInt().coerceIn(a.left + half, a.right - half - 1)
        val cy = (a.top + sy.coerceIn(0f, 1f) * a.height()).toInt().coerceIn(a.top + half, a.bottom - half - 1)
        tapRect = Rect(cx - half, cy - half, cx + half, cy + half)
        apply(startFocus = true)
    }

    fun clearFocus() {
        if (tapRect == null) return
        tapRect = null
        apply()
    }

    private fun deliverJpeg(reader: ImageReader) {
        val image = reader.acquireNextImage() ?: return
        try {
            val buffer = image.planes[0].buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)
            pendingJpeg?.complete(bytes)
        } finally {
            image.close()
        }
    }

    /** Takes one photo with the given settings. Returns null if it failed. Minimal mode reduces processing. */
    suspend fun capture(settings: ManualSettings, sensorOrientation: Int, minimal: Boolean = false): CaptureOutcome? {
        synchronized(AppState) { AppState.capturing++ }
        try {
            return captureInner(settings, sensorOrientation, minimal)
        } finally {
            synchronized(AppState) { AppState.capturing-- }
            AppState.lastCaptureEndMs = android.os.SystemClock.elapsedRealtime()
        }
    }

    private suspend fun captureInner(settings: ManualSettings, sensorOrientation: Int, minimal: Boolean): CaptureOutcome? {
        val dev = device ?: return null
        val sess = session ?: return null
        val reader = jpegReader ?: return null
        val h = handler ?: return null
        val deferred = CompletableDeferred<ByteArray>()
        pendingJpeg = deferred
        try {
            val request = dev.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(reader.surface)
                applyControls(settings, forCapture = true, focusRegion = focusRegions(), meterRegion = meterRegions())
                // Ask for an unrotated photo; the real rotation (sensor mounting plus how the phone is held) is written
                // into its EXIF data afterwards, so every phone behaves the same.
                set(CaptureRequest.JPEG_ORIENTATION, 0)
                set(CaptureRequest.JPEG_QUALITY, 95.toByte())
                if (!minimal && hqNoiseAvailable) set(CaptureRequest.NOISE_REDUCTION_MODE, CameraMetadata.NOISE_REDUCTION_MODE_HIGH_QUALITY)
                if (minimal) {
                    // Less processing keeps frames consistent and easier to stack.
                    noiseMode?.let { set(CaptureRequest.NOISE_REDUCTION_MODE, it) }
                    edgeMode?.let { set(CaptureRequest.EDGE_MODE, it) }
                    if (awbLockAvailable) set(CaptureRequest.CONTROL_AWB_LOCK, true)
                }
            }.build()
            val timeoutMs = settings.exposureNs / 1_000_000L + 10_000L
            val result = withTimeoutOrNull(timeoutMs) {
                suspendCancellableCoroutine<TotalCaptureResult?> { cont ->
                    sess.capture(request, object : CameraCaptureSession.CaptureCallback() {
                        override fun onCaptureCompleted(
                            s: CameraCaptureSession, r: CaptureRequest, result: TotalCaptureResult,
                        ) {
                            if (cont.isActive) cont.resume(result)
                        }
                        override fun onCaptureFailed(s: CameraCaptureSession, r: CaptureRequest, f: CaptureFailure) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }, h)
                }
            }
            val bytes = withTimeoutOrNull(5_000L) { deferred.await() }
            if (result == null || bytes == null || bytes.isEmpty()) return null
            return CaptureOutcome(withOrientation(bytes, DeviceOrientation.jpegOrientation(sensorOrientation)), result.toReading())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return null
        } finally {
            pendingJpeg = null
        }
    }

    /** The photo with its EXIF orientation set to [degrees]. */
    private fun withOrientation(bytes: ByteArray, degrees: Int): ByteArray {
        if (ExifPatch.write(bytes, degrees)) return bytes
        // No orientation tag to change in place: let the system's EXIF writer add one.
        return runCatching {
            val f = java.io.File.createTempFile("orient", ".jpg", context.cacheDir)
            try {
                f.writeBytes(bytes)
                val exif = android.media.ExifInterface(f.path)
                exif.setAttribute(android.media.ExifInterface.TAG_ORIENTATION, ExifPatch.valueFor(degrees).toString())
                exif.saveAttributes()
                f.readBytes()
            } finally {
                f.delete()
            }
        }.getOrDefault(bytes)
    }

    private fun apply(startFocus: Boolean = false) {
        val s = latest ?: return
        val dev = device ?: return
        val sess = session ?: return
        val surf = surface ?: return
        val h = handler ?: return
        try {
            val builder = dev.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
            builder.addTarget(surf)
            builder.applyControls(s, focusRegion = focusRegions(), meterRegion = meterRegions())
            sess.setRepeatingRequest(builder.build(), callback, h)
            if (startFocus && !s.manual) {
                // One focus run at the tapped spot; the repeating request keeps the spot afterwards.
                val once = dev.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
                once.addTarget(surf)
                once.applyControls(s, focusRegion = focusRegions(), meterRegion = meterRegions())
                once.set(CaptureRequest.CONTROL_AF_TRIGGER, CameraMetadata.CONTROL_AF_TRIGGER_START)
                sess.capture(once.build(), callback, h)
            }
        } catch (e: Exception) {
            // The session may be closing; the next start() rebuilds it.
        }
    }

    fun stop() {
        pendingJpeg?.complete(ByteArray(0))
        runCatching { session?.stopRepeating() }
        runCatching { session?.close() }
        runCatching { device?.close() }
        runCatching { jpegReader?.close() }
        runCatching { surface?.release() }
        thread?.quitSafely()
        session = null
        device = null
        jpegReader = null
        surface = null
        thread = null
        handler = null
    }
}
