# Compatibility

The library requests no runtime permissions. Native same-window rendering uses ordinary reflection on Xiaomi's installed framework. Device and ROM support must be demonstrated with rendered output.

| Device | Device API | App target SDK | Result |
| --- | --- | --- | --- |
| Xiaomi 14 Ultra, HyperOS `OS4.0.2.0.XNACNXM` | 37 | 36 | [Native optics](GATE-0.md), [View presets](PHASE-1.md), and [Compose samples](RELEASE.md). |
| Xiaomi 14 Ultra, same ROM | 37 | 37 | Standalone consumer of the [local Maven artifacts](RELEASE.md) rendered native Compose glass and switched to solid at the same position. |
| AOSP ARM64 emulator | 36 | 36 | [Solid fallback](evidence/release-aosp/compose-fallback.png) when the OEM methods are missing. View lifecycle and Compose tests passed. |
| AOSP ARM64 emulator | 36 | 37 | Standalone Maven consumer passed both [instrumented tests](evidence/release-aosp-target37/instrumentation.txt) and displayed solid fallback. |

The View and Compose APIs support installation on API 30 and newer. On a device where the native methods are unavailable, or the window cannot render them, the component draws its normal solid fallback. If the ROM exposes the read-only background blur switch, an explicit disabled state also selects fallback.

Other Xiaomi hardware, other ROM builds and performance under different workloads require separate validation.
