# ONIX MAE

This is the Android library module for the ONIX MAE extraction.

## Status

The current commit contains the module boundary and a small public facade:

- `Mae.initialize(context, runtime)`
- `Mae.connect()`
- `Mae.disconnect()`
- `Mae.connectionState`

**Important:** this is only the first scaffold. It does not yet include or execute the original MAE engine, start a VPN, or provide a working Xray data plane. The original engine and its verified dependencies are being extracted in stages. Do not ship this scaffold as a functioning VPN.

See [the extraction plan](../docs/ONIX_MAE_EXTRACTION.md) for verified dependencies, licensing, and progress.

The upstream-derived implementation remains subject to GPLv3 and the upstream attribution requirement documented in the repository README.
