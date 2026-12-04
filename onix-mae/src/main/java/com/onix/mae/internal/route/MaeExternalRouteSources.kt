package com.onix.mae.internal.route

/**
 * Host-owned route integrations consumed by the original MAE engine.
 *
 * These sources deliberately have no fabricated defaults: each callback must be backed by the
 * corresponding real host engine/account/session. A missing integration contributes no routes,
 * exactly as the upstream engine's guarded optional providers do.
 */
interface MaeExternalRouteSources {
    fun workerExit(): RouteProvider?
    fun savedUserConfigs(networkKey: String): List<RouteProvider>
    fun cloudPanelConfigs(networkKey: String): List<RouteProvider>
    fun flux(networkKey: String): List<RouteProvider>
    fun fenix(): List<RouteProvider>
    fun outline(networkKey: String): List<RouteProvider>
    fun amnezia(): List<RouteProvider>
    fun lantern(): RouteProvider?
    fun urnetwork(): RouteProvider?
}

/**
 * Preserves upstream MaeEngine.providers() ordering. Core routes are supplied separately so the
 * caller can insert its network-specific WARP identity between Fragment and Worker, and retain
 * the exact provider ordering used by policy selection and config compilation.
 */
object MaeProviderOrder {
    fun compose(
        direct: RouteProvider,
        serverless: RouteProvider,
        fragment: RouteProvider,
        warp: RouteProvider?,
        external: MaeExternalRouteSources,
        networkKey: String,
    ): List<RouteProvider> = buildList {
        add(direct)
        add(serverless)
        add(fragment)
        warp?.let(::add)
        external.workerExit()?.let(::add)
        addAll(external.savedUserConfigs(networkKey))
        addAll(external.cloudPanelConfigs(networkKey))
        addAll(external.flux(networkKey))
        addAll(external.fenix())
        addAll(external.outline(networkKey))
        addAll(external.amnezia())
        external.lantern()?.let(::add)
        external.urnetwork()?.let(::add)
    }.distinctBy { it.id }
}
