# ONIX MAE extraction plan

This document tracks the extraction of MLM VPN's MAE engine into a reusable Android library for ONIX MAE and ONIX VPN.

## Current verified architecture

- `MaeEngine` is the MAE control plane, not a complete VPN data plane.
- It compiles Xray configurations, discovers and scores routes, persists per-network decisions, performs live health checks, and asks the host VPN service to start or stop the tunnel.
- The current data plane is the existing Xray core, started through `VlessXrayInjector`.
- Tunnel ownership and lifecycle currently depend on `MyVpnService` and its connection-state flows.
- Probe cores also use `VlessXrayInjector`, with a separate Xray host.
- Platform and app integrations include Android network signals, `GameNetwork`, `NetworkKey`, Cloudflare account storage and panel integrations, Worker deployment, WARP identity registration, and app-specific route providers.
- MAE's service registry is data in `app/src/main/assets/mae/services.json`; the engine also references other app assets such as the Serverless base profile and Worker scripts.

## Target architecture

Expose a small stable public API to applications:

```kotlin
Mae.initialize(context, runtime)
Mae.connect()
Mae.disconnect()
Mae.connectionState
```

The public API should expose only connection state and essential user-facing errors. Diagnostics, route discovery, probing, cloud integrations, storage, and Xray details remain internal.

The library must not own a particular Activity or Compose UI. The host app supplies platform/runtime capabilities through internal adapter interfaces. ONIX MAE and ONIX VPN should use the same library and the same implementation.

## Extraction boundaries

1. **MAE policy/control core** — preserve the existing classifier, compiler, policy, scoring, repair, route, registry, probe, and state logic.
2. **Tunnel runtime adapter** — replace direct coupling to `MyVpnService` with an interface for starting/stopping a VPN tunnel, reporting tunnel state, and querying outbound statistics.
3. **Xray adapter** — preserve the existing Xray configuration and API behavior, but isolate core startup, probe-core lifecycle, and traffic stats behind an adapter.
4. **Device/network adapter** — isolate Android connectivity, network identity, screen/power signals, and app/package information.
5. **Cloud/egress adapters** — isolate Cloudflare account access, Worker deployment, clean-IP/panel integrations, secure secret storage, and WARP registration. These may be optional capabilities; the engine must report unavailable capabilities internally rather than silently pretending they exist.
6. **Persistence/assets** — move MAE state and its required data assets into the library, with explicit versioning and migration tests.
7. **Public facade** — provide a small API and a minimal state model; do not expose internal route/provider types to ordinary app UI.

## Expanded dependency inventory (verified against upstream source)

The first source pass found that the MAE engine has a wider host-app surface than the initial high-level list. The extraction must account for all of the following, not only the VPN service and Xray injector:

- **Tunnel lifecycle:** `MyVpnService` start/stop intents, connected-node and phase flows, reconnect behavior, MTU profile, local port, and SafeStart foreground-service launch.
- **Xray runtime:** `VlessXrayInjector` for the probe core, `XrayHosts.MAE` process isolation, tunnel outbound statistics, Xray API socket, and the host's base config / JSON generator.
- **Network and device:** `NetworkKey`, `GameNetwork`, Android connectivity capabilities, DNS race helpers, `ScreenState`, SIM/device signals, and local port selection.
- **Account and secrets:** `CloudManager`, `CloudAccount`, `SecureStore`, Android Keystore encryption, Cloudflare account data.
- **Cloudflare / egress:** `CfWorkers`, `EdgeGateway`, `MaeCloudConfigs`, `MaeEgressDeployer`, and related clean-IP/panel helpers (`ArenaPanels`, `ArenaCleanIp`, `CfFamily`, `CfEdgeHeal`, `GtCleanIp`).
- **Additional route integrations found in current `MaeEngine.providers()`:** FLUX, FENIX, Outline, Amnezia-based Proton/Windscribe routes, Lantern, URnetwork, and EdgeGateway. These are real MAE route sources in the current code, not merely unrelated engines. Each needs an explicit adapter/capability decision; do not silently omit them from the extracted engine.
- **User-owned configuration:** saved VLESS/Trojan nodes and Cloudflare panel links, including the host app's NodeManager and protected-node/group filtering.

The route list in the extraction target therefore needs to be driven by the current source, not by the older abbreviated route list in earlier planning notes.

## Build-toolchain note

The upstream repository currently uses Gradle 8.13, AGP 8.13.2, Kotlin 2.1.0, compileSdk 36, and Java 17. The new module intentionally uses the conventional Android library plugin to match the existing Android application build; it is not a Kotlin Multiplatform module.

## Non-negotiable constraints

- Keep the original `main` branch untouched; all work is performed on `onix-mae-work`.
- Preserve the original MAE algorithms and behavior unless a change is required to remove an app-specific dependency. Record every such change.
- Do not copy the whole MLM VPN application or its unrelated engines/chat/UI into ONIX.
- Do not claim the library is standalone until it builds and runs with a host-provided VPN/Xray runtime.
- Keep internal diagnostics available for development and support, but do not expose technical route details in the normal user interface.
- Retain the original GPLv3 license and the repository's additional attribution requirement. The upstream README states that derivatives must credit **mlmvpn** (https://github.com/mlmvpn) in user-facing places. Preserve notices and mark modified files with dates.
- Audit licenses of every separately reused dependency and native binary before redistribution.

## Current blockers to resolve before the first code move

- Locate and verify the actual Xray core/native artifacts and their source/license provenance. The repository README and Gradle comments describe packaged native artifacts differently, so do not infer availability from an empty local `jniLibs` listing.
- Map every app-specific class called by MAE and decide whether it becomes a library implementation or a host adapter.
- Identify all required assets, including the Serverless base profile, MAE Worker script, service registry, and geo data.
- Confirm the complete route-provider set and the native/runtime requirements of each provider.
- Add a clean Android library build and tests before switching the existing MLM app to consume the extracted module.

## Scope lock: reproduce the original first three capabilities

The current milestone is intentionally a faithful extraction, not an enhancement pass. The first three requested capabilities are being brought over with the upstream algorithms and thresholds intact:

1. **Network diagnosis:** original staged DNS/TCP/TLS/HTTP probing, service signatures, route observations and classifier for filtering / geo refusal / transport failure.
2. **Per-service route selection:** original requirements, candidate filtering, family-specific decisions, route scoring and hysteresis.
3. **Route quality measurement:** original RTT sampling, throughput measurement, egress verification, route-health verdicts and per-network circuit-breaker behavior.

Do not tune thresholds, scoring weights, probe budgets, hysteresis or backoff in this milestone. Keep the upstream behavior as the baseline; compare any future improvements in a separate change after parity tests pass.

The extracted source batch now includes `Discovery`, `PolicyEngine`, `Prober`, `NetProber`, `LiveCanary`, `CircuitBreaker`, `DeviceSignals`, `MaeState` and `MaeStore`, in addition to the earlier model/classifier/registry files. Package relocation to `com.onix.mae.internal` is the intended mechanical change. Host-specific integrations still need adapter work before this is a complete executable engine.

## Extracted source checkpoint (2026-12-04)

The first upstream-derived implementation batch is now present under `onix-mae/src/main`, with package names relocated to `com.onix.mae.internal` and algorithm bodies otherwise preserved:

- [x] Core models: `Diagnosis`, `Route`, and `Service`.
- [x] Service registry parser and domain normalization.
- [x] Related-host discovery logic.
- [x] Route provider contracts and built-in Direct, Serverless, Fragment, and WARP route definitions.
- [x] Probe observation model.
- [x] Multi-axis classifier.
- [x] Bundled `mae/services.json` registry data.

These are extracted components, not yet a running engine. The remaining policy/discovery/store/compiler/prober/engine classes and their host adapters still need to be moved and wired. The route providers that depend on app-specific cores must remain explicitly unavailable until their corresponding adapters are implemented; they must not be silently represented as working.

The initial CI run exposed a deprecated Android SDK package request (`tools`) in the workflow setup. The workflow was changed to use the runner's installed SDK and install only the required Android platform/build-tools. A successful build has not yet been confirmed.

## First implementation checkpoint

- Added `:onix-mae` to `settings.gradle`.
- Added `Mae.initialize(context, runtime)`, `Mae.connect()`, `Mae.disconnect()`, and `Mae.connectionState`.
- Added the `MaeRuntime` host boundary so the library facade does not directly own `MyVpnService` or Xray.
- This is an API/module scaffold only. It does not yet start a VPN or execute MAE routing; the real adapter and engine extraction are the next implementation steps.

## Progress

- [x] Fork access verified: `Astra0701/mlmvpn_android`.
- [x] Dedicated work branch created: `onix-mae-work`.
- [x] Confirmed MAE is tightly coupled to the Xray data plane and `MyVpnService`.
- [x] Confirmed GPLv3 and the upstream attribution term documented in README.
- [ ] Complete dependency, asset, native-binary, and license inventory (expanded source-level dependency map added; binary provenance and remaining integrations still open).
- [x] Add the initial `:onix-mae` Android library module, public facade, and host runtime boundary (scaffold only; not yet connected to the extracted engine).
- [ ] Move the remaining verified MAE implementation and required assets into `:onix-mae`.
- [ ] Build, test, and verify in the host app.
