package com.lumenlab.app.camera

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

enum class QueueState { Waiting, Running, Done, Failed, Cancelled }

data class QueueItem(
    val id: Long,
    val title: String,
    val state: QueueState,
    val progress: Float = 0f,
    val label: String = "",
    val message: String = "",
    val location: String? = null,
    val waitReason: String? = null,
)

/** What a queued job produced: where the picture went and what to tell the person. */
class QueueResult(val location: String?, val message: String, val ok: Boolean = location != null)

/** Handed to a running job so it can report how far it is. Setting [progress] also lets the queue pause or cancel the job. */
class JobProgress internal constructor(private val id: Long) {
    var progress: Float = 0f
        set(value) {
            field = value
            ProcessQueue.report(id, value, null)
            ProcessQueue.checkpoint(id)
        }
    var label: String = ""
        set(value) {
            field = value
            ProcessQueue.report(id, null, value)
        }
}

private class Pending(val id: Long, val context: Context, val block: suspend (JobProgress) -> QueueResult)

/**
 * Shots whose photos are already taken and now need merging, saving or encoding wait here and are finished one at a time
 * in the background, so the preview stays on and the next shot can start. Lives in memory: a shot is lost if the app is
 * killed, which the foreground notification is there to prevent.
 */
object ProcessQueue {
    @Volatile var speed: QueueSpeed = QueueSpeed.Balanced
    @Volatile var notifyDone: Boolean = false
    @Volatile var tempPreset: TempPreset = TempPreset.Normal

    private val ids = AtomicLong(1)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val channel = Channel<Pending>(Channel.UNLIMITED)
    private val jobs = HashMap<Long, Job>()
    private val cancelled = HashSet<Long>()
    private var workerStarted = false
    private var doneSinceIdle = 0
    private var failedSinceIdle = 0
    private var lastNotifyMs = 0L
    private var lastNotifyPercent = -1
    private var appContext: Context? = null

    private val _items = MutableStateFlow<List<QueueItem>>(emptyList())
    val items: StateFlow<List<QueueItem>> = _items

    /** The thread the heavy work runs on, at the priority the speed setting asks for. */
    val dispatcher: CoroutineDispatcher = Executors.newSingleThreadExecutor { r ->
        Thread(r, "lumenlab-queue").apply { isDaemon = true; priority = QueuePolicy.threadPriority(QueueSpeed.Balanced) }
    }.asCoroutineDispatcher()

    fun pendingCount(): Int = _items.value.count { it.state == QueueState.Waiting || it.state == QueueState.Running }

    fun hasRoom(): Boolean = QueuePolicy.hasRoom(pendingCount())

    /** Adds a job. Returns its id, or -1 when the queue is full. */
    @Synchronized
    fun enqueue(context: Context, title: String, block: suspend (JobProgress) -> QueueResult): Long {
        if (!hasRoom()) return -1L
        val app = context.applicationContext
        appContext = app
        val id = ids.getAndIncrement()
        if (pendingCount() == 0) { doneSinceIdle = 0; failedSinceIdle = 0 }
        _items.value = _items.value + QueueItem(id, title, QueueState.Waiting)
        channel.trySend(Pending(id, app, block))
        startService(app)
        holdAwake(app, true)
        if (!workerStarted) {
            workerStarted = true
            scope.launch { for (p in channel) runOne(p) }
        }
        pushNotification(force = true)
        return id
    }

    fun cancel(id: Long) {
        synchronized(this) { cancelled.add(id) }
        synchronized(this) { jobs[id] }?.cancel()
        update(id) { if (it.state == QueueState.Waiting) it.copy(state = QueueState.Cancelled, message = "Canceled") else it }
        finishIfIdle()
    }

    /** Removes one finished shot from the list, once the person has opened its result. */
    fun dismiss(id: Long) {
        _items.value = _items.value.filter { it.id != id || it.state == QueueState.Waiting || it.state == QueueState.Running }
    }

    fun clearFinished() {
        _items.value = _items.value.filter { it.state == QueueState.Waiting || it.state == QueueState.Running }
    }

    private fun isCancelled(id: Long): Boolean = synchronized(this) { cancelled.contains(id) }

    private fun conditions(context: Context): QueuePolicy.Conditions {
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
        val charging = (battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) > 0
        val hot = Thermal.level(Thermal.read(context), tempPreset).let { it == ThermalLevel.Hot || it == ThermalLevel.Stop }
        val idle = if (AppState.lastCaptureEndMs == 0L) Long.MAX_VALUE / 2 else SystemClock.elapsedRealtime() - AppState.lastCaptureEndMs
        return QueuePolicy.Conditions(AppState.capturing > 0, idle, hot, percent, charging)
    }

    private fun reason(context: Context): String? = QueuePolicy.waitReason(speed, conditions(context))

    private suspend fun runOne(p: Pending) {
        // Wait for a good moment to start, according to the speed setting.
        while (!isCancelled(p.id)) {
            val why = reason(p.context)
            update(p.id) { it.copy(waitReason = why) }
            if (why == null) break
            pushNotification(force = false)
            delay(500)
        }
        if (isCancelled(p.id)) { finishIfIdle(); return }
        update(p.id) { it.copy(state = QueueState.Running, waitReason = null) }
        pushNotification(force = true)
        val job = scope.launch {
            val result = try {
                p.block(JobProgress(p.id))
            } catch (e: CancellationException) {
                null
            } catch (e: Throwable) {
                CrashLog.record(p.context, e)
                QueueResult(null, "Something went wrong while finishing this shot.", false)
            }
            if (result == null) {
                update(p.id) { it.copy(state = QueueState.Cancelled, message = "Canceled", waitReason = null) }
            } else {
                synchronized(this@ProcessQueue) { if (result.ok) doneSinceIdle++ else failedSinceIdle++ }
                update(p.id) {
                    it.copy(
                        state = if (result.ok) QueueState.Done else QueueState.Failed,
                        progress = 1f, message = result.message, location = result.location, waitReason = null,
                    )
                }
            }
        }
        synchronized(this) { jobs[p.id] = job }
        job.join()
        synchronized(this) { jobs.remove(p.id) }
        finishIfIdle()
    }

    internal fun report(id: Long, progress: Float?, label: String?) {
        update(id) { it.copy(progress = progress ?: it.progress, label = label ?: it.label) }
        pushNotification(force = false)
    }

    /** Called by the running job from its worker thread: holds it while the speed setting says wait, and stops it when cancelled. */
    internal fun checkpoint(id: Long) {
        val context = appContext ?: return
        runCatching { Thread.currentThread().priority = QueuePolicy.threadPriority(speed) }
        while (true) {
            if (isCancelled(id)) throw CancellationException("Canceled")
            val why = reason(context)
            update(id) { if (it.waitReason == why) it else it.copy(waitReason = why) }
            if (why == null) return
            pushNotification(force = false)
            try { Thread.sleep(400) } catch (e: InterruptedException) { throw CancellationException("Canceled") }
        }
    }

    private fun update(id: Long, change: (QueueItem) -> QueueItem) {
        while (true) {
            val before = _items.value
            val after = before.map { if (it.id == id) change(it) else it }
            if (_items.compareAndSet(before, after)) return
        }
    }

    private var wakeLock: PowerManager.WakeLock? = null

    /** Keeps the processor awake while shots are merged, so the work goes on with the screen off or the app closed. */
    @Synchronized
    private fun holdAwake(context: Context, on: Boolean) {
        runCatching {
            if (on) {
                if (wakeLock == null) {
                    val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                    wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lumenlab:queue")
                }
                // Refreshed on every new shot; the timeout is only a safety net in case something goes wrong.
                wakeLock?.acquire(30 * 60 * 1000L)
            } else {
                wakeLock?.let { if (it.isHeld) it.release() }
            }
        }
    }

    private fun startService(context: Context) {
        try {
            ContextCompat.startForegroundService(context, Intent(context, QueueService::class.java))
        } catch (e: Exception) {
            CrashLog.record(context, e)
        }
    }

    private fun pushNotification(force: Boolean) {
        val context = appContext ?: return
        val now = SystemClock.elapsedRealtime()
        val running = _items.value.firstOrNull { it.state == QueueState.Running }
        val percent = QueuePolicy.percent(running?.progress ?: 0f)
        if (!force && (now - lastNotifyMs < 800L || percent == lastNotifyPercent)) return
        lastNotifyMs = now
        lastNotifyPercent = percent
        QueueNotifier.update(context, _items.value)
    }

    private fun finishIfIdle() {
        val context = appContext ?: return
        if (pendingCount() > 0) return
        val (done, failed) = synchronized(this) {
            val counts = Pair(doneSinceIdle, failedSinceIdle)
            doneSinceIdle = 0
            failedSinceIdle = 0
            counts
        }
        holdAwake(context, false)
        context.stopService(Intent(context, QueueService::class.java))
        QueueNotifier.clear(context)
        // With the app closed there is nobody watching, so the notification no longer depends on the setting.
        if (done + failed > 0 && (notifyDone || !AppState.foreground)) QueueNotifier.finished(context, QueuePolicy.finishedText(done, failed))
    }
}
