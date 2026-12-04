package com.onix.mae.internal.control

import org.json.JSONObject

/**
 * Extracted decision gate for upstream MAE's live balancer update.
 *
 * It only changes a running target when the running config can serve the new target.
 * A caller must reconnect/recompile when this returns RECONNECT_REQUIRED. A repair that
 * explicitly requests flush must never be treated as a live-only switch.
 */
class LiveRouteSwitcher(private val api: XrayApiClient) {
    data class Snapshot(
        val config: String,
        val structure: String,
        val targets: Map<String, String>,
    )

    sealed class Outcome {
        data class Applied(val snapshot: Snapshot) : Outcome()
        object Unchanged : Outcome()
        object ReconnectRequired : Outcome()
        data class Failed(val balancer: String, val result: XrayApiClient.Result) : Outcome()
    }

    suspend fun apply(previous: Snapshot?, next: Snapshot, liveApiProven: Boolean, flush: Boolean = false): Outcome {
        if (previous != null && previous.structure == next.structure && previous.targets == next.targets) {
            return Outcome.Unchanged
        }
        val sameStructure = previous != null && previous.structure == next.structure
        val servable = previous != null && !sameStructure &&
            rulesOf(previous.structure) == rulesOf(next.structure) &&
            run {
                val running = outboundsOf(previous.config)
                val fresh = outboundsOf(next.config)
                next.targets.values.all { tag -> running[tag] != null && running[tag] == fresh[tag] }
            }

        if (!flush && previous != null && (sameStructure || servable) && liveApiProven) {
            for ((balancer, target) in next.targets) {
                if (previous.targets[balancer] == target) continue
                val first = api.overrideBalancerTarget(balancer, target)
                val result = if (first is XrayApiClient.Result.Ok) first
                    else api.overrideBalancerTarget(balancer, target)
                if (result !is XrayApiClient.Result.Ok) return Outcome.Failed(balancer, result)
            }
            return Outcome.Applied(previous.copy(targets = next.targets))
        }
        return Outcome.ReconnectRequired
    }

    private fun outboundsOf(config: String): Map<String, String> = runCatching {
        val arr = JSONObject(config).optJSONArray("outbounds") ?: return@runCatching emptyMap()
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
            .associate { it.optString("tag") to it.toString() }
    }.getOrDefault(emptyMap())

    private fun rulesOf(structure: String): String = structure.substringAfter('#', "")
}
