# ONIX MAE Core

This branch is a clean, MAE-only extraction workspace. The former application UI and unrelated VPN engines are intentionally excluded from this branch; the original `main` branch and the prior `onix-mae-work` history remain preserved.

## Scope

The target is a faithful GPLv3-derived port of MLM VPN's original MAE control plane, including its route providers, discovery and probing, per-network learning, policy/scoring, automatic repair, Xray config compilation, live switching, canary/statistics, and host VPN lifecycle adapters.

## Current status — NOT COMPLETE

The current library contains the extracted MAE domain, policy, probe, route, store, compiler, and Xray live-control components. It does **not** yet contain the complete upstream `MaeEngine` orchestration, all real host adapters, every provider implementation, or a verified Xray data plane. It is not yet a working VPN and must not be represented as one.

The dependency inventory and completion gate are in [ONIX_MAE_UPSTREAM_DEPENDENCY_MAP.md](docs/ONIX_MAE_UPSTREAM_DEPENDENCY_MAP.md). Continue transferring the original upstream code and its real dependencies without changing algorithms or thresholds. Do not add new product features until parity is established.

## Build

GitHub Actions builds the isolated Android library module. A successful library compilation is not proof of end-to-end VPN functionality.

## License and attribution

This derivative remains subject to GPLv3. Preserve upstream notices and visibly credit **mlmvpn** with https://github.com/mlmvpn in user-facing distributions, as required by the upstream attribution condition. See [LICENSE](LICENSE) and [onix-mae/NOTICE.md](onix-mae/NOTICE.md).
