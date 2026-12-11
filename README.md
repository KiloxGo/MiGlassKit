# MiGlassKit

Android View and Jetpack Compose libraries for Xiaomi HyperOS native Soft Light Glass inside an app's own window. The libraries use Xiaomi's installed renderer. An ordinary solid background remains available when glass is disabled or the device cannot apply the native material.

## Build and package

JDK 17 or 21, Android SDK Platform 36 and Build Tools 36.1.0. Set `ANDROID_HOME` or the untracked `sdk.dir` in `local.properties`.

```sh
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew bundleLocalRelease :playground:assembleDebugAndroidTest \
  :miglass-core:lintDebug :miglass-compose:lintDebug :playground:lintDebug
```

The package is written to `build/distributions/MiGlassKit-0.3.0-rc01.zip`. It includes the local Maven repository, the playground APK, and validation notes. Standalone AARs are under the two modules' `build/outputs/aar` directories. The Maven repository also supplies Kotlin and Compose dependency metadata.

## Add the dependency

For a separate app, extract the bundle and add its `maven` directory as a Gradle repository in `dependencyResolutionManagement.repositories`. Keep Google's Maven repository and Maven Central for AndroidX and Kotlin dependencies.

```kotlin
maven {
    url = uri("/absolute/path/to/extracted/maven")
    content { includeGroup("dev.miglasskit") }
}
```

Add the View library with `implementation("dev.miglasskit:miglass-core:0.3.0-rc01")`. For Compose, use `implementation("dev.miglasskit:miglass-compose:0.3.0-rc01")` in a Compose-enabled app. The Compose module brings in the core transitively and was built using Compose 1.9.5. For same-build use, depend on `project(":miglass-core")` or `project(":miglass-compose")`.

## View and Compose samples

```kotlin
val toolbar = MiGlassView(context).apply {
    cornerRadiusDp = 24f
    fallbackColor = 0xFF20242C.toInt()
    material = MiGlassMaterial.Soft
    addView(navigationControls)
}
```

Size the `MiGlassView` in the app layout and apply changes on the UI thread. It rebuilds the native layer after material or measured geometry changes and discards it on detach. Set `material = null` to retain the solid fallback. `Reference` and `Soft` are editable through `MiGlassMaterial.Glass.copy()`. The library keeps native units and internal field mapping separate from the public material model.

```kotlin
MiGlassSurface(
    modifier = Modifier.fillMaxWidth().height(64.dp),
    material = MiGlassMaterial.Soft,
    cornerRadius = 24.dp,
) {
    NavigationControls()
}
```

Place the surface over the content it should sample, in the same window. The AndroidView-backed material sits under the composable controls. The surface takes its size from its modifier or foreground content. In either UI toolkit, `onStatusChanged` reports pending, plain, applied, and unavailable states. `Applied` means native calls completed for the current layer. Visual validation establishes rendering on a particular ROM.

## Playground and tests

Install on an authorized device, using its explicit ADB serial.

```sh
adb="$ANDROID_HOME/platform-tools/adb"
serial='YOUR_TEST_DEVICE_SERIAL'
"$adb" -s "$serial" install -r playground/build/outputs/apk/debug/playground-debug.apk
"$adb" -s "$serial" shell am start -W -n dev.miglasskit.playground/.ProbeActivity
```

- In the View lab, pause the pattern to compare Plain, Native blur and Native glass. Switch tone presets or edit IOR, saturation, brightness and darkening. The blur control switches between two tested pairs of physical pixel radii.
- Open **Compose sample** to try a floating toolbar over scrollable content. Use **Previous**, **Next** and **Turn glass off** to compare behavior and appearance.

Install the test APK alongside the playground to repeat the lifecycle and Compose checks. Choose `expectNative=true` on the validated Xiaomi ROM and `expectNative=false` on AOSP.

```sh
"$adb" -s "$serial" install -r playground/build/outputs/apk/androidTest/debug/playground-debug-androidTest.apk
"$adb" -s "$serial" shell am instrument -w -e expectNative false \
  dev.miglasskit.playground.test/androidx.test.runner.AndroidJUnitRunner
```

See [release verification](research/RELEASE.md), [compatibility](research/COMPATIBILITY.md), [upstream sources](research/UPSTREAM.md), and the Phase 0 and Phase 1 evidence ([Phase 0](research/GATE-0.md), [Phase 1](research/PHASE-1.md)).
