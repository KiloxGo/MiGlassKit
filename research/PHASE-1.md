# Phase 1 native View and presets

2026-12-11. The playground now uses `MiGlassView` from `miglass-core`. The AAR and APK were built with SDK 36. The APK was tested on the Xiaomi 14 Ultra with HyperOS `OS4.0.2.0.XNACNXM` (OS API 37, APK target API 36).

## Tuning comparison

The system notification reference has a diffuse background and a shallower rounded panel. Both the choice of material values and differences in backdrop, geometry, and how the system composes the notification shade can affect the appearance. The playground tests material values under fixed rendering conditions.

| Preset | Saturation | Brightness | Darkening |
| --- | ---: | ---: | ---: |
| Reference | 1.40 | -0.02 | 0.30 |
| Soft | 1.00 | 0.04 | 0.15 |

The A/B captures use an identical frozen pattern, geometry, IOR 4.0, and 110/110 px native glass blur. Soft's average screenshot luma in the interior crop (x 380–1079, y 1140–1379) rises from 87.1 to 96.3 on an 8-bit scale. The mean per-pixel RGB channel spread falls from 14.1 to 12.1 in that same area. The background above and below the carrier is pixel-identical. This establishes that the tone controls change the native rendering under matched conditions. [A/B comparison](evidence/phase1-xiaomi14ultra/presets.png), [Reference capture](evidence/phase1-xiaomi14ultra/reference.png), [Soft capture](evidence/phase1-xiaomi14ultra/soft.png).

## Validation

- The phone applied Reference, Soft, Plain, native blur, and then Soft again within the same Activity. The stage after returning to Soft matched its initial capture pixel-for-pixel. [Native calls](evidence/phase1-xiaomi14ultra/probe.log), [Plain](evidence/phase1-xiaomi14ultra/reset.png), [native blur](evidence/phase1-xiaomi14ultra/blur.png), [restored Soft](evidence/phase1-xiaomi14ultra/restored.png).
- A separate copy of the playground built against the standalone release AAR as its only MiGlassKit dependency. On the AOSP API 36 emulator it displayed the unavailable status and solid background, then accepted the Plain control. [AOSP fallback](evidence/phase1-aosp-api36/fallback.png), [AOSP log](evidence/phase1-aosp-api36/probe.log).
- Build and lint succeeded for both modules. Lint reported 0 errors, one library warning for tool version and 11 playground warnings for configuration or test UI. The AAR contains the View implementation, the Kotlin material API and the upstream notice. The APK requests no permissions.
- Compatibility with other HyperOS ROMs, target SDK 37, live changes to system blur settings, and reader integration remain open.
