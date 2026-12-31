package app.toi.data

import android.content.Context
import app.toi.model.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Sessions are kept in a single JSON file in the app's private storage.
 * A file (instead of SharedPreferences) keeps large lean traces out of the
 * preferences process-wide cache.
 */
class SessionStore(context: Context) {

    private val file = File(context.applicationContext.filesDir, "sessions.json")
    private val mutex = Mutex()

    suspend fun load(): List<Session> = withContext(Dispatchers.IO) {
        mutex.withLock { read() }
    }

    /**
     * Writes [sessions] and returns what was actually stored (trimmed).
     *
     * A finished ride always wins over a mid-ride autosave of the same id, so a
     * slow autosave job can never resurrect an "interrupted" copy of a ride the
     * user already stopped.
     */
    suspend fun save(sessions: List<Session>): List<Session> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val stored = read().associateBy { it.id }
            val merged = LinkedHashMap<Long, Session>()
            sessions.forEach { incoming ->
                val previous = stored[incoming.id]
                val chosen =
                    if (previous != null && previous.complete && !incoming.complete) previous
                    else incoming
                merged[incoming.id] = chosen
            }
            val trimmed = merged.values
                .sortedByDescending { it.startedAt }
                .take(MAX_SESSIONS)
            write(trimmed)
            trimmed
        }
    }

    private fun read(): List<Session> {
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(obj.toSession())
                }
            }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    private fun write(sessions: List<Session>) {
        try {
            val array = JSONArray()
            sessions.forEach { array.put(it.toJson()) }
            file.writeText(array.toString())
        } catch (t: Throwable) {
            // Storage problems must never crash a ride.
        }
    }

    private fun Session.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("startedAt", startedAt)
        put("durationMs", durationMs)
        put("maxLeft", maxLeft.toDouble())
        put("maxRight", maxRight.toDouble())
        put("avgAbs", avgAbs.toDouble())
        put("complete", complete)
        put("trace", JSONArray(trace.map { it.toDouble() }))
    }

    private fun JSONObject.toSession(): Session {
        val traceArray = optJSONArray("trace")
        val trace = ArrayList<Float>()
        if (traceArray != null) {
            for (i in 0 until traceArray.length()) {
                trace.add(traceArray.optDouble(i, 0.0).toFloat())
            }
        }
        return Session(
            id = optLong("id"),
            startedAt = optLong("startedAt"),
            durationMs = optLong("durationMs"),
            maxLeft = optDouble("maxLeft", 0.0).toFloat(),
            maxRight = optDouble("maxRight", 0.0).toFloat(),
            avgAbs = optDouble("avgAbs", 0.0).toFloat(),
            trace = trace,
            complete = optBoolean("complete", true)
        )
    }

    private companion object {
        const val MAX_SESSIONS = 200
    }
}
