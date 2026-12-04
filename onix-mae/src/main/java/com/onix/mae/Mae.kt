package com.onix.mae

import android.content.Context
import com.mlmvpn.scanner.engines.mae.MaeEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Public ONIX facade over the original MLM MAE engine.
 *
 * The engine remains the owner of discovery, provider ordering, route policy, probes,
 * repair, Xray configuration and tunnel lifecycle. This facade only exposes that engine
 * to an embedding host; it does not replace the engine with a second implementation.
 */
object Mae {
    enum class ConnectionState {
        DISCONNECTED, CONNECTING, CONNECTED, DISCONNECTING, FAILED
    }

    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutableState = MutableStateFlow(ConnectionState.DISCONNECTED)
    private var appContext: Context? = null
    private var monitor: kotlinx.coroutines.Job? = null

    val connectionState: StateFlow<ConnectionState> = mutableState.asStateFlow()
    val ready: StateFlow<Boolean> get() = MaeEngine.ready
    val services get() = MaeEngine.viewsFlow

    /** Initializes the actual upstream MAE engine and its persistent state. */
    fun initialize(context: Context) {
        val app = context.applicationContext
        appContext = app
        MaeEngine.init(app)
        monitor?.cancel()
        monitor = scope.launch {
            while (isActive) {
                mutableState.value = when {
                    MaeEngine.isConnected() -> ConnectionState.CONNECTED
                    mutableState.value == ConnectionState.CONNECTING ||
                        mutableState.value == ConnectionState.CONNECTED -> ConnectionState.DISCONNECTED
                    else -> mutableState.value
                }
                delay(500)
            }
        }
    }

    /**
     * Requests the original engine to build and start its MAE tunnel.
     * Returns false when the required Cloudflare account is not configured.
     */
    suspend fun connect(): Boolean = lock.withLock {
        val app = checkNotNull(appContext) { "Call Mae.initialize(context) first." }
        if (MaeEngine.isConnected()) {
            mutableState.value = ConnectionState.CONNECTED
            return@withLock true
        }
        if (!MaeEngine.hasCloudAccount()) {
            mutableState.value = ConnectionState.FAILED
            return@withLock false
        }
        mutableState.value = ConnectionState.CONNECTING
        MaeEngine.startTunnelAsync(app)
        val connected = withTimeoutOrNull(90_000) {
            while (!MaeEngine.isConnected()) delay(300)
            true
        } ?: false
        mutableState.value = if (connected) ConnectionState.CONNECTED else ConnectionState.FAILED
        connected
    }

    /** Stops the original MAE tunnel and cancels its pending reconnect. */
    suspend fun disconnect() = lock.withLock {
        val app = appContext ?: return@withLock
        if (!MaeEngine.isConnected() && mutableState.value == ConnectionState.DISCONNECTED) return@withLock
        mutableState.value = ConnectionState.DISCONNECTING
        MaeEngine.stopTunnelAsync(app)
        withTimeoutOrNull(15_000) {
            while (MaeEngine.isConnected()) delay(200)
        }
        mutableState.value = ConnectionState.DISCONNECTED
    }

    fun recheck(serviceId: String) = MaeEngine.recheck(serviceId)
    fun recheckAll() = MaeEngine.recheckAll()
    fun setSelection(serviceIds: List<String>) = MaeEngine.setSelection(serviceIds)
    fun setPaused(serviceId: String, paused: Boolean) = MaeEngine.setPaused(serviceId, paused)
    fun feedbackOk(serviceId: String) = MaeEngine.feedbackOk(serviceId)
    fun feedbackFailed(serviceId: String) = MaeEngine.feedbackFailed(serviceId)
    fun cancelAsk() = MaeEngine.cancelAsk()
}
