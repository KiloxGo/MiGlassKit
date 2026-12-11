# MiGlassKit

A Kotlin Android View library and playground for Xiaomi HyperOS native Soft Light Glass in an app's own window. The library uses the mobile OS renderer and supplies a solid background when the native methods are unavailable.

## Build

Use JDK 17 or 21, Android SDK Platform 36 and Build Tools 36.1.0. Provide the SDK path via `ANDROID_HOME` or an untracked `local.properties` with `sdk.dir`.

```sh
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :miglass-core:assembleRelease :playground:assembleDebug :miglass-core:lintDebug :playground:lintDebug
```

- Library AAR at `miglass-core/build/outputs/aar/miglass-core-release.aar`.
- Test APK at `playground/build/outputs/apk/debug/playground-debug.apk`. The package is `dev.miglasskit.playground` and requests no permissions.

## Use in an Android View layout

Add `implementation(project(":miglass-core"))` to an app in the same Gradle build. The library supports API 30 and up for fallback behavior and uses Kotlin's standard library. An app using the standalone AAR must also resolve the standard library.

```kotlin
val glass = MiGlassView(context).apply {
    cornerRadiusDp = 24f
    fallbackColor = 0xFF20242C.toInt()
    material = MiGlassMaterial.Soft
    addView(navigationControls)
}
```

Size the `MiGlassView` in the app's existing layout and add regular content above its material layer. Set `material = null` for the plain background. Change material or radius on the UI thread. The component creates a fresh native layer on material or size changes and discards it on detach or when a call fails. Use `status` or `onStatusChanged` for diagnostics. `Applied` indicates that the native calls completed for the current layer. Device-level visual verification determines whether the calls render the intended effect.

`MiGlassMaterial.Reference` holds the Phase 0 test settings. `Soft` adjusts saturation, brightness, and darkening independently of the blur radii. The raw tuple and private method mappings remain internal.

## Run the playground

```sh
adb="$ANDROID_HOME/platform-tools/adb"
"$adb" devices -l
serial='YOUR_TEST_DEVICE_SERIAL'
"$adb" -s "$serial" install -r playground/build/outputs/apk/debug/playground-debug.apk
"$adb" -s "$serial" shell am start -W -n dev.miglasskit.playground/.ProbeActivity
```

1. Tap **Pause pattern** and choose **Native glass**. Tap **Preset: Reference** to switch between Reference and Soft with the same background, geometry, and blur radii.
2. Use **Blur 110/110 px** to switch to **8/24 px** and **IOR 4.0** to switch to **1.25** for an isolated refraction comparison.
3. Use **Native blur** and **Plain** as controls. On an unsupported device, choose **Native glass** and check for the unavailable message and solid fallback.

See [Phase 1 validation](research/PHASE-1.md), [Gate 0 evidence](research/GATE-0.md), and [upstream sources](research/UPSTREAM.md). The standalone Phase 0 probe can be reproduced from commit `4de5300`.
