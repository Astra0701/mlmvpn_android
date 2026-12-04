package com.onix.mae

import android.content.Context

/**
 * Host capabilities required by ONIX MAE.
 *
 * The first extraction step deliberately keeps the VPN/Xray implementation behind this boundary.
 * The MLM-specific implementation will be moved behind this contract after its lifecycle,
 * process-hosting, and native-library requirements have been audited.
 */
interface MaeRuntime {
    /** Starts the host VPN/Xray runtime and reports whether it was started successfully. */
    suspend fun connect(context: Context): Boolean

    /** Stops the host VPN/Xray runtime. Must be safe to call more than once. */
    suspend fun disconnect()
}
