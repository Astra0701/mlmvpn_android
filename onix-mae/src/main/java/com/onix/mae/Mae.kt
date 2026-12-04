package com.onix.mae

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Small public facade for apps embedding ONIX MAE.
 *
 * This facade is the stable app-facing API. Route discovery, scoring, repair, probes, Xray
 * configuration, cloud providers, and diagnostics remain implementation details of the library.
 */
object Mae {
    enum class ConnectionState {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        DISCONNECTING,
        FAILED
    }

    private val lock = Mutex()
    private val mutableState = MutableStateFlow(ConnectionState.DISCONNECTED)
    private var appContext: Context? = null
    private var runtime: MaeRuntime? = null

    val connectionState: StateFlow<ConnectionState> = mutableState.asStateFlow()

    /** Install the runtime adapter once, using the application context. */
    fun initialize(context: Context, runtime: MaeRuntime) {
        appContext = context.applicationContext
        this.runtime = runtime
    }

    /** Connect through the configured host runtime. */
    suspend fun connect(): Boolean = lock.withLock {
        val ctx = checkNotNull(appContext) { "Call Mae.initialize(context, runtime) first." }
        val host = checkNotNull(runtime) { "Call Mae.initialize(context, runtime) first." }
        if (mutableState.value == ConnectionState.CONNECTED) return@withLock true

        mutableState.value = ConnectionState.CONNECTING
        val connected = runCatching { host.connect(ctx) }.getOrDefault(false)
        mutableState.value = if (connected) ConnectionState.CONNECTED else ConnectionState.FAILED
        connected
    }

    /** Disconnect through the configured host runtime. */
    suspend fun disconnect() = lock.withLock {
        val host = runtime ?: return@withLock
        if (mutableState.value == ConnectionState.DISCONNECTED) return@withLock

        mutableState.value = ConnectionState.DISCONNECTING
        runCatching { host.disconnect() }
        mutableState.value = ConnectionState.DISCONNECTED
    }
}
