# ONIX MAE — upstream reconstruction dependency map

## Scope lock

Milestone 1 is a faithful reconstruction of the MAE implementation in
`mlmvpn/mlmvpn_android` on the source branch being extracted. Do not add new
features, alter thresholds, weights, probe budgets, retry counts, delays,
route order, route capabilities, or user-visible behavior. Any unavoidable
host-app boundary must preserve the upstream contract and be covered by parity
tests. The upstream project and this extraction remain separate; only the
`onix-mae-work` branch is modified.

## Upstream engine inventory

The orchestration entry point is
`app/src/main/java/com/mlmvpn/scanner/engines/mae/MaeEngine.kt` (about 106 KB).
It is not yet ported into the standalone module. It owns, among other things:

- service selection, installed-app adoption, package/UID discovery and learned
  site-host management;
- network-keyed decision memory and network-change re-evaluation;
- provider assembly and provider-window ordering;
- cloud config refresh, WARP identity setup, Worker exit synchronization;
- discovery queue, probe-core lifecycle, DNS path selection and route probing;
- incident feedback, symptom prompts, repair ladder execution and notes;
- Xray config compilation, tunnel lifecycle and session observers;
- live API capability probing, no-drop target switching and reconnect batching;
- live canary checks, passive traffic statistics and egress deployment lifecycle.

Copying model/policy/probe classes without this orchestrator does not provide
operational parity.

## Host-owned dependencies used directly by the upstream engine

These are integration boundaries, not algorithms to replace with stubs:

| Upstream dependency | Purpose | Standalone integration required |
|---|---|---|
| `VlessXrayInjector`, `XrayHosts.MAE` | independent MAE probe core and its lifecycle | Xray runtime adapter with the same start/stop/config semantics |
| `MyVpnService` | actual tunnel lifecycle, connection phase and active node | VPN host adapter; preserve service ownership and reconnect semantics |
| `CloudManager`, `SecureStore` | user's Cloudflare accounts and sealed secrets | account and keystore adapters |
| `NodeManager`, `VpnConfig`, `XrayJsonGenerator` | saved VLESS/Trojan nodes and outbound generation | saved-config adapter with identical eligibility and outbound JSON |
| `NetworkKey`, `GameNetwork`, Android connectivity APIs | network identity and physical network selection | Android network adapter; GameNetwork and DNS fallback are now extracted |
| `EdgeGateway` | central Worker exit and synchronization | gateway adapter |
| `FluxRoute`, `FenixEngine`, `AmzMae`, `OutlineMae`, `LanternMae`, `UrnetworkMae` | upstream MAE route integrations | optional provider adapters preserving upstream availability and filtering |
| `LanternSettings`, `UrnetworkSettings` | whether those cores participate in MAE | settings adapter |
| `SafeStart`, `LocalPort`, `ScreenState` | service start, canary port and screen-aware scheduling | Android platform adapter |

The separate app engines (Psiphon, Tor, Geph, OpenVPN, MASQUE, etc.) are not
automatically MAE dependencies. Only integrations actually called by
`MaeEngine.providers()` and its lifecycle methods belong in the MAE adapter
set.

## Exact upstream MAE-owned source files

The upstream `route/RouteProvider.kt` contains the concrete Direct,
Serverless, Fragment, WARP, Worker and user-config provider definitions in one
file. Its package-relocated copy already exists in
`onix-mae/internal/route/RouteProvider.kt`.

The config compiler is now copied to
`onix-mae/internal/compile/MaeConfigCompiler.kt`; only the MAE package prefix
was relocated. The upstream Serverless base profile is copied verbatim to
`onix-mae/src/main/assets/serverless_v48_low_delay.json`. Its embedded
credits are retained.

The upstream egress files are not yet fully integrated. In particular,
`MaeCloudConfigs`, `MaeEgressDeployer` and `MaeWarp` depend on host-owned
Cloudflare account, secure-storage, panel and WARP registration APIs. Do not
pretend these work until those adapters are implemented and tested.

## Current milestone status

- Core models, registry, classification, policy, discovery, probes, route
  provider contracts, circuit breaker and persistent state: copied previously.
- DNS/physical-network helpers used by NetProber: extracted into the module;
  NetProber no longer imports the original app's GameNetwork/DnsRaceTester.
- Xray gRPC control transport and live-switch decision helper: copied, but the
  full MaeEngine orchestration does not yet invoke them.
- Config compiler and Serverless base asset: copied in this milestone.
- Full MaeEngine orchestration, real host adapters, complete egress wiring,
  every upstream route integration and parity tests: NOT COMPLETE.

## Completion gate

Do not claim “same as original MAE” until:
1. the full orchestration and all actually-used dependencies are wired;
2. every upstream provider is present or has an explicitly verified equivalent;
3. config output and route decisions match upstream for identical fixtures;
4. tests cover network-keyed memory, discovery, repair progression, live switch
   safety/retry/flush, reconnect scheduling, canary and session lifecycle;
5. the isolated Android library builds and an integration run against the real
   Xray/VPN host succeeds.

## License and attribution

The upstream source is GPL-3.0. Preserve its license and notices. The upstream
README additionally requires visible attribution to the original `mlmvpn`
creator and a link to https://github.com/mlmvpn in user-visible product
locations. Distribute corresponding source under GPLv3 when distributing a
derived build.

## CI verification update — 2026-12-04

- Isolated ONIX MAE library workflow run: `47284688889`.
- Job `build-library` completed with conclusion `success`; the `Build ONIX MAE library` step also completed successfully.
- This verifies compilation of the currently included standalone library sources only. It does **not** verify the full upstream `MaeEngine` orchestration, host adapters, Xray runtime, provider parity, or live VPN behavior.
- The full upstream `MaeEngine.kt` remains in the host application's original package and imports app-owned services. It has not yet been ported into the standalone module because those dependencies must be extracted or connected through behavior-preserving adapters, not replaced with stubs.

## Provider integration contract — 2026-12-04

Added `onix-mae/.../route/MaeExternalRouteSources.kt` in commit `82114268030535d034b2aa27312e00bb0119c57b`.

- Defines explicit host callbacks for the original optional route families: Worker exit, saved user configs, Cloudflare panel configs, FLUX, FENIX, Outline, Amnezia, Lantern, and URnetwork.
- `MaeProviderOrder.compose` preserves the order used by upstream `MaeEngine.providers()`: Direct, Serverless, Fragment, WARP, Worker, saved configs, cloud configs, FLUX, FENIX, Outline, Amnezia, Lantern, URnetwork.
- Missing host integrations return no route; no fake route or placeholder is created.
- This is an integration boundary, not a claim that those host engines are already connected. Registration/adapters and full MaeEngine orchestration remain outstanding.


## Exact engine source preserved for porting — 2026-12-04

The complete upstream `MaeEngine.kt` (106,302 UTF-8 bytes at the audited upstream revision) is now preserved verbatim at:

`onix-mae/upstream-reference/MaeEngine.kt`

This path is deliberately outside Gradle's `src/main` source set. It is a porting reference, not an executable engine and not a substitute for the host adapters. The production library still does not claim engine parity.

The audited direct host touchpoints in that source include: `VlessXrayInjector` / `XrayHosts.MAE`; `MyVpnService` and `SafeStart`; `CloudManager` / `SecureStore`; `NetworkKey` / `GameNetwork`; `NodeManager`; `EdgeGateway`; `FluxRoute`, `FenixEngine`, `OutlineMae`, `AmzMae`, `LanternMae`, `UrnetworkMae`; `LanternSettings`; `VpnConfig` / `XrayJsonGenerator`; `LocalPort`; and `ScreenState`. Egress operations additionally require `MaeCloudConfigs`, `MaeEgressDeployer`, and `MaeWarp` with their real account, key-storage, Worker, and WARP dependencies.

Next implementation work must port this source into the executable module while replacing only app-owned boundaries with behavior-preserving adapters. The public `Mae` facade must then initialize and control that engine, not merely delegate connect/disconnect to an arbitrary host callback. Do not remove this reference until parity tests pass.
