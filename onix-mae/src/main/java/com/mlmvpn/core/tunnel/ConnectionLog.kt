package com.mlmvpn.core.tunnel

import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Process-local bounded tunnel log with optional durable backing.
 * The file is capped on append and all operations are synchronized so service and
 * provider threads cannot interleave or corrupt records.
 */
object ConnectionLog {
    private const val TAG = "MLMVPN-Tunnel"
    private const val MAX_LINES = 2_000
    private const val MAX_BYTES = 512 * 1024L
    private val lock = Any()
    private val timeFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    }
    private val lines = ArrayDeque<String>()
    private var backingFile: File? = null

    fun bind(file: File) = synchronized(lock) {
        backingFile = file
        lines.clear()
        if (file.isFile) {
            runCatching { file.readLines().takeLast(MAX_LINES) }
                .getOrDefault(emptyList())
                .forEach(lines::addLast)
        }
    }

    fun record(message: String) {
        val line = "${timeFormat.get()?.format(Date()) ?: System.currentTimeMillis()} $message"
        synchronized(lock) {
            lines.addLast(line)
            while (lines.size > MAX_LINES) lines.removeFirst()
            backingFile?.let { file ->
                runCatching {
                    file.parentFile?.mkdirs()
                    if (file.exists() && file.length() > MAX_BYTES) {
                        val retained = file.readLines().takeLast(MAX_LINES / 2)
                        file.writeText(retained.joinToString("\n", postfix = if (retained.isEmpty()) "" else "\n"))
                    }
                    file.appendText(line + "\n")
                }.onFailure { Log.w(TAG, "Could not persist tunnel log", it) }
            }
        }
        Log.d(TAG, message)
    }

    fun snapshot(): List<String> = synchronized(lock) { lines.toList() }

    fun clear() = synchronized(lock) {
        lines.clear()
        backingFile?.let { file -> runCatching { file.writeText("") } }
    }
}
