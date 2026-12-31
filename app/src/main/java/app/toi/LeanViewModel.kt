package app.toi

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.toi.data.Prefs
import app.toi.data.SessionStore
import app.toi.model.AppSettings
import app.toi.model.Session
import app.toi.sensor.LeanMath
import app.toi.sensor.LeanSensor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

data class UiState(
    val sensorSupported: Boolean = true,
    val sensorFused: Boolean = false,
    val lean: Float = 0f,
    val zeroed: Boolean = false,
    val recording: Boolean = false,
    val elapsedMs: Long = 0L,
    val maxLeft: Float = 0f,
    val maxRight: Float = 0f,
    val history: List<Session> = emptyList(),
    val settings: AppSettings = AppSettings()
)

class LeanViewModel(app: Application) : AndroidViewModel(app) {

    private val sensor = LeanSensor(app)
    private val store = SessionStore(app)
    private val prefs = Prefs(app)

    private val _state = MutableStateFlow(
        UiState(
            sensorSupported = sensor.isSupported,
            sensorFused = sensor.usesFusion,
            settings = prefs.load()
        )
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    // --- sensor filtering -------------------------------------------------
    private var smoothedAngle = 0f
    private var hasSample = false
    private var lastUiEmit = 0L

    // --- calibration ------------------------------------------------------
    private var zeroAngle: Float? = null

    // --- recording --------------------------------------------------------
    private var recording = false
    private var sessionId = 0L
    private var sessionStartedWall = 0L
    private var elapsedAccumMs = 0L
    private var segmentStartElapsed = 0L
    private var maxLeft = 0f
    private var maxRight = 0f
    private var sumAbs = 0.0
    private var sampleCount = 0L
    private val trace = ArrayList<Float>()
    private var traceIntervalMs = TRACE_INTERVAL_MS
    private var lastTraceAt = 0L
    private var lastPersistAt = 0L

    private var sensorsRunning = false

    init {
        viewModelScope.launch {
            val loaded = store.load()
            _state.update { it.copy(history = loaded) }
            // A session left open by a crash or a task-kill is closed here so the
            // list never shows a ride that can never finish.
            if (loaded.any { !it.complete }) {
                val closed = loaded.map { if (it.complete) it else it.copy(complete = true) }
                val saved = store.save(closed)
                _state.update { it.copy(history = saved) }
            }
        }
    }

    // --- lifecycle --------------------------------------------------------

    fun onScreenActive() {
        if (sensorsRunning) return
        sensorsRunning = true
        segmentStartElapsed = SystemClock.elapsedRealtime()

        if (!recording) {
            // Fresh start: re-zero so a different mount angle is picked up.
            zeroAngle = null
            hasSample = false
        }

        val started = sensor.start { gravity -> onGravity(gravity) }
        if (!started) {
            _state.update { it.copy(sensorSupported = false) }
        }
    }

    fun onScreenInactive() {
        if (!sensorsRunning) return
        if (recording) {
            elapsedAccumMs = currentElapsedMs()
            persistProgress(elapsedAccumMs)
        }
        sensorsRunning = false
        sensor.stop()
        _state.update { it.copy(elapsedMs = elapsedAccumMs) }
    }

    // --- sensor pipeline --------------------------------------------------

    private fun onGravity(gravity: FloatArray) {
        val settings = _state.value.settings
        val raw = LeanMath.rawAngleDeg(gravity, settings.plane)
        if (raw.isNaN() || raw.isInfinite()) return

        if (!hasSample) {
            smoothedAngle = raw
            hasSample = true
        } else {
            smoothedAngle = LeanMath.stepped(
                smoothedAngle,
                raw,
                LeanMath.smoothFactor(settings.smoothing)
            )
        }

        if (zeroAngle == null && settings.autoZero) {
            zeroAngle = smoothedAngle
        }

        val zero = zeroAngle
        val relative = if (zero == null) 0f else LeanMath.signedDelta(smoothedAngle, zero)
        val lean = if (settings.invertSign) -relative else relative

        val now = SystemClock.elapsedRealtime()

        if (recording) {
            val absLean = abs(lean)
            if (lean < 0f) {
                maxLeft = max(maxLeft, absLean)
            } else {
                maxRight = max(maxRight, absLean)
            }
            sumAbs += absLean.toDouble()
            sampleCount++

            if (now - lastTraceAt >= traceIntervalMs) {
                trace.add(lean)
                lastTraceAt = now
                decimateIfNeeded()
            }
            if (now - lastPersistAt >= PERSIST_INTERVAL_MS) {
                lastPersistAt = now
                persistProgress(currentElapsedMs())
            }
        }

        // 30 Hz is plenty for the UI and keeps battery/recomposition cost sane.
        if (now - lastUiEmit < UI_INTERVAL_MS) return
        lastUiEmit = now

        val elapsed = if (recording) currentElapsedMs() else 0L
        val left = maxLeft
        val right = maxRight
        _state.update {
            it.copy(
                lean = lean,
                zeroed = zero != null,
                recording = recording,
                elapsedMs = elapsed,
                maxLeft = left,
                maxRight = right
            )
        }
    }

    private fun currentElapsedMs(): Long =
        elapsedAccumMs + if (sensorsRunning) {
            (SystemClock.elapsedRealtime() - segmentStartElapsed).coerceAtLeast(0L)
        } else {
            0L
        }

    private fun decimateIfNeeded() {
        if (trace.size <= TRACE_MAX_POINTS) return
        val reduced = trace.filterIndexed { index, _ -> index % 2 == 0 }
        trace.clear()
        trace.addAll(reduced)
        traceIntervalMs *= 2
    }

    // --- calibration ------------------------------------------------------

    fun setZero() {
        if (!hasSample) return
        zeroAngle = smoothedAngle
        _state.update { it.copy(lean = 0f, zeroed = true) }
    }

    // --- recording --------------------------------------------------------

    fun startRecording() {
        if (recording) return
        recording = true
        sessionId = System.currentTimeMillis()
        sessionStartedWall = sessionId
        elapsedAccumMs = 0L
        segmentStartElapsed = SystemClock.elapsedRealtime()
        maxLeft = 0f
        maxRight = 0f
        sumAbs = 0.0
        sampleCount = 0L
        trace.clear()
        traceIntervalMs = TRACE_INTERVAL_MS
        lastTraceAt = segmentStartElapsed
        lastPersistAt = segmentStartElapsed

        if (_state.value.settings.autoZero && hasSample) {
            zeroAngle = smoothedAngle
        }

        _state.update {
            it.copy(
                recording = true,
                elapsedMs = 0L,
                maxLeft = 0f,
                maxRight = 0f,
                lean = 0f,
                zeroed = zeroAngle != null
            )
        }
    }

    fun stopRecording() {
        if (!recording) return
        val elapsed = currentElapsedMs()
        recording = false
        elapsedAccumMs = elapsed

        val session = buildSession(elapsed, complete = true)
        val merged = listOf(session) + _state.value.history.filter { it.id != session.id }
        _state.update { it.copy(recording = false, elapsedMs = elapsed, history = merged) }

        viewModelScope.launch {
            val saved = store.save(merged)
            _state.update { it.copy(history = saved) }
        }
    }

    private fun persistProgress(elapsedMs: Long) {
        val session = buildSession(elapsedMs, complete = false)
        val merged = listOf(session) + _state.value.history.filter { it.id != session.id }
        _state.update { it.copy(history = merged) }
        viewModelScope.launch {
            val saved = store.save(merged)
            _state.update { it.copy(history = saved) }
        }
    }

    private fun buildSession(elapsedMs: Long, complete: Boolean): Session = Session(
        id = sessionId,
        startedAt = sessionStartedWall,
        durationMs = elapsedMs,
        maxLeft = maxLeft,
        maxRight = maxRight,
        avgAbs = if (sampleCount > 0L) (sumAbs / sampleCount).toFloat() else 0f,
        trace = trace.toList(),
        complete = complete
    )

    // --- history ----------------------------------------------------------

    fun deleteSession(id: Long) {
        val remaining = _state.value.history.filterNot { it.id == id }
        _state.update { it.copy(history = remaining) }
        viewModelScope.launch {
            val saved = store.save(remaining)
            _state.update { it.copy(history = saved) }
        }
    }

    fun clearHistory() {
        if (recording) return
        _state.update { it.copy(history = emptyList()) }
        viewModelScope.launch {
            store.save(emptyList())
        }
    }

    fun sessionsCsv(): String {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)
        val builder = StringBuilder()
        builder.append("started_at,duration_s,max_left_deg,max_right_deg,avg_abs_deg\n")
        _state.value.history
            .sortedBy { it.startedAt }
            .forEach { session ->
                val started = Instant.ofEpochMilli(session.startedAt)
                    .atZone(ZoneId.systemDefault())
                    .format(formatter)
                builder.append(started).append(',')
                    .append(String.format(Locale.US, "%.1f", session.durationMs / 1000.0)).append(',')
                    .append(String.format(Locale.US, "%.1f", session.maxLeft)).append(',')
                    .append(String.format(Locale.US, "%.1f", session.maxRight)).append(',')
                    .append(String.format(Locale.US, "%.1f", session.avgAbs)).append('\n')
            }
        return builder.toString()
    }

    // --- settings ---------------------------------------------------------

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value.settings)
        prefs.save(next)
        _state.update { it.copy(settings = next) }
    }

    override fun onCleared() {
        // viewModelScope may already be cancelled here, so anything that must be
        // written relies on the 5 second autosave instead of a last-second job.
        sensor.stop()
        super.onCleared()
    }

    private companion object {
        const val TRACE_INTERVAL_MS = 250L
        const val TRACE_MAX_POINTS = 600
        const val PERSIST_INTERVAL_MS = 5_000L
        const val UI_INTERVAL_MS = 33L
    }
}
