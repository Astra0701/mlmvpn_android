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
- [ ] Complete dependency, asset, native-binary, and license inventory.
- [x] Add the initial `:onix-mae` Android library module, public facade, and host runtime boundary (scaffold only; not yet connected to the extracted engine).
- [ ] Move the verified MAE implementation and required assets into `:onix-mae`.
- [ ] Build, test, and verify in the host app.
