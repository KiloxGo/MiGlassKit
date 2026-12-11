# Gate 0 — PASS

Tested on 2026-12-11. An ordinary third-party debug APK rendered Xiaomi's native same-window Soft Light Glass on the tested Xiaomi 14 Ultra, model `24031PN0DC`, with ROM `OS4.0.2.0.XNACNXM` and OS API 37. The APK targets API 36. The phone reported a green verified boot state, a locked bootloader, enabled background blur, advanced visual release 6, and Bionic material support. All three global hidden-API policy queries returned `null`. The test used USB debugging for APK deployment, app interaction, and evidence capture. [Read-only ROM settings](evidence/xiaomi14ultra/rom.txt).

| Check | Evidence |
| --- | --- |
| Ordinary app process | ADB installation and Activity start succeeded. The APK declares no permissions. Ordinary reflection resolved all 16 candidate signatures. The two window-related methods return booleans and were resolved only. All invoked material methods on this ROM returned void. [Scoped Xiaomi logs](evidence/xiaomi14ultra/probe.log). |
| Same-window optics | Frozen captures show an opaque Plain surface, an OEM blur control, and an OEM glass surface with a visible perimeter highlight absent in the blur control. Background stripes stayed fixed outside the surface. [Comparison](evidence/xiaomi14ultra/comparison.png). |
| Controlled refraction | With the glass radii fixed at 8/24 px, changing IOR from 1.25 to 4.0 shifts the striped pattern along the edge. In the full app crops, at x=1274 the amber stripe's peak red-minus-blue value within y=1325–1352 moves from y=1341 to y=1337. The outside pattern is pixel-identical in rows 850–1149 and 1585–1879. This pixel check is illustrative. It does not establish a calibrated IOR mapping. [IOR comparison](evidence/xiaomi14ultra/refraction.png), [IOR 1.25 frame](evidence/xiaomi14ultra/sharp-ior-1-25.png), [IOR 4.0 frame](evidence/xiaomi14ultra/sharp-ior-4.png), [moving pattern](evidence/xiaomi14ultra/glass-motion.gif). |
| Plain fallback and reset | Repeated glass application and switching back to the solid View worked on the phone. On an unmodified AOSP API 36 emulator, all 16 probes were unresolved. Both native selections reported unavailability, preserved the solid app UI, and kept the controls responsive. [Xiaomi reset](evidence/xiaomi14ultra/reset.png), [AOSP screenshot](evidence/aosp-api36/glass.png), [AOSP log](evidence/aosp-api36/probe.log). |
| APK contents | The APK had no native libraries, shader assets or extracted OEM renderer. The pattern is drawn with Android Canvas rectangles and lines. The rounded carrier has a transparent fill and outline with no app-drawn rim. |

App screenshots have the system bars trimmed. The comparison panels use matched crops at the same scale. The GIF is assembled from eight app-screen captures while the background moved and is not a frame timing record.

## Local build

Apple Silicon Mac with 16 GiB RAM, macOS 27.0, Zulu JDK 21.0.11, Android platform 36, Build Tools 36.1.0, and Platform Tools 36.0.0. Used the existing local SDK and a project-local SDK path. Gradle Wrapper 9.4.0 and AGP 9.1.1 were pinned to work with the existing toolchain. Wrapper JAR matched the published SHA-256. A disposable headless AOSP emulator and SDK image were obtained from Google's SDK repository and verified against repo archive checksums.

- `./gradlew :playground:assembleDebug :playground:lintDebug` succeeded. Lint found 0 errors and 13 warnings covering hard-coded test UI labels, backup policy, icon, and tool versions.
- `aapt dump badging` confirmed package `dev.miglasskit.playground`, minSdk 30, targetSdk 36 and no declared permissions. `apksigner verify --verbose` verified the APK v2 signature.
- Tested APK SHA-256 `46c8aa8e339b2eb29f63e674f09dd741b3bc64a0d8e06903366590196a297ddc`.

Gate 0 covers this Xiaomi ROM and target-SDK combination. Other ROMs, hardware variants, target SDK 37, and performance across representative reader screens remain untested.
