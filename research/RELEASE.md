# MiGlassKit 0.3.0-rc01 validation

Local release candidate, validated on 2026-12-11. The tested Xiaomi 14 Ultra had HyperOS `OS4.0.2.0.XNACNXM`, Android API 37, a locked bootloader and stock hidden-API policy. The library and demo run using normal APK privileges. This demo's AndroidX dependencies add the standard app-scoped signature permission for non-exported receivers. The libraries require no privileged permissions.

## Native and fallback rendering

The Compose sample draws a scrolling list behind a same-window floating toolbar. On the Xiaomi, the toolbar sampled both the purple initial panel and the blue/yellow panel after scrolling. With the scroll position fixed, the native-to-solid screen difference below the header is limited to the toolbar bounds. The foreground controls remained visible and handled taps. [Initial](evidence/release-xiaomi-target36/glass-initial.png), [native versus solid](evidence/release-xiaomi-target36/compose-comparison.png), [Xiaomi app log](evidence/release-xiaomi-target36/probe.log).

On the AOSP API 36 emulator, the View lifecycle and Compose interaction instrumented tests both passed. Native method lookup was unavailable and the toolbar maintained a solid background while scrolling. In that disposable emulator, a temporary background blur setting change produced the explicit disabled status and restored the prior unavailable status when reverted. [Instrumentation](evidence/release-aosp/instrumentation.txt), [AOSP screenshot](evidence/release-aosp/compose-fallback-scrolled.png), [settings evidence](evidence/release-aosp/settings.txt).

## Frame timing sample

A short debug-build `gfxinfo` sample on the Xiaomi used six alternating Next/Previous scrolls for each material at the same starting position.

| Mode | Rendered frames | Janky frames | p50 frame time | p95 frame time |
| --- | ---: | ---: | ---: | ---: |
| Native glass | 218 | 6 (2.75%) | 14 ms | 17 ms |
| Solid | 194 | 2 (1.03%) | 11 ms | 15 ms |

These are single-run samples on one phone and do not set a performance threshold. [Native statistics](evidence/release-xiaomi-target36/glass-frames.txt), [solid statistics](evidence/release-xiaomi-target36/plain-frames.txt).

## Standalone Maven consumer and material editor

An independent consumer resolved only `dev.miglasskit:miglass-compose:0.3.0-rc01` from the local repository and obtained the core transitively. It compiled with Android SDK 37 and targeted API 37. It rendered native glass on the Xiaomi and passed both instrumented tests on AOSP API 36. Phone validation used visual and interactive checks. The Xiaomi installer declined installation of the separate instrumentation APK. [Xiaomi native glass](evidence/release-xiaomi-target37/glass-scrolled.png), [Xiaomi solid control](evidence/release-xiaomi-target37/plain-scrolled.png), [AOSP test output](evidence/release-aosp-target37/instrumentation.txt).

In the View lab on the Xiaomi, changing brightness to 0.13 in the editor selected the custom preset and applied it through the native pipeline. [Editor log](evidence/release-xiaomi-target36/editor.txt).

## Packaging

The release includes a View AAR and a Compose AAR with source JARs, POMs and Gradle module metadata. The Compose artifact resolves the View core transitively. The original upstream material preset notice is inside the core artifact and included in the bundle. Lint completed with zero errors for both libraries and the sample app.
