# ONIX MAE

Reusable Android library extraction of the adaptive routing engine from MLM VPN.

## Current status

The module now contains the first upstream-derived source batch:

- MAE domain models: diagnosis, service requirements, route metrics, route policy and egress proof.
- Service registry parser, domain normalization and related-host discovery.
- Route provider contracts and the original Direct, Serverless, Fragment and WARP route definitions.
- Probe observation model and the multi-axis diagnosis classifier.
- Route scoring and the repair ladder.
- Bundled MAE service registry data at `src/main/assets/mae/services.json`.

The source was relocated into `com.onix.mae.internal`; the original algorithms were preserved in this batch apart from package relocation. Remaining discovery, persistence, probing, compiler, Xray and tunnel lifecycle pieces still need extraction and adapter work.

## Public API scaffold

- `Mae.initialize(context, runtime)`
- `Mae.connect()`
- `Mae.disconnect()`
- `Mae.connectionState`

**This is not yet a functioning VPN.** The public facade is not yet wired to the extracted engine, and the module does not yet include a complete Xray data plane or a host tunnel adapter. Do not ship it as a working VPN until integration, tests and a real-device tunnel verification pass.

## Architecture goal

ONIX MAE is intended to be a reusable engine shared by ONIX MAE and ONIX VPN. App-specific capabilities (VPN lifecycle, Xray runtime, secure storage, network/device signals and optional route integrations) will be provided through explicit adapters. Unsupported integrations must be reported internally as unavailable; they must never be silently advertised as operational.

The ordinary UI should expose only connection state and essential user-facing errors. Diagnostics remain available to developers/support without exposing internal route complexity to everyday users.

## Licensing and attribution

See [NOTICE.md](NOTICE.md). Upstream-derived code remains subject to GPLv3 and the upstream attribution condition. Derivative distributions must visibly credit **mlmvpn** and link to https://github.com/mlmvpn, including in the app's About screen and distribution materials.
