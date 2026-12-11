# MiGlassKit

![Xiaomi 14 Ultra running the Compose sample at the same scroll position, with native glass on the left and the solid toolbar on the right](research/evidence/release-xiaomi-target36/compose-comparison.png)

## Verified compatibility

| Test device | ROM / Android API | App target SDK | Observed result |
| --- | --- | --- | --- |
| Xiaomi 14 Ultra | HyperOS `OS4.0.2.0.XNACNXM` / API 37 | 36 | Native glass rendered in the View lab and Compose sample. |
| Xiaomi 14 Ultra | Same ROM / API 37 | 37 | An app built from the packaged Maven artifacts rendered native Compose glass. |
| AOSP ARM64 emulator | API 36 | 36 and 37 | Solid fallback rendered. View lifecycle and Compose interaction tests passed. |

MiGlassKit uses Xiaomi's installed renderer to apply Soft Light Glass inside an Android app's own window. The libraries declare `minSdk 30`. The table lists the tested configurations. When native glass is unavailable or disabled, the toolbar uses a solid background. [Compatibility details](research/COMPATIBILITY.md) · [Release verification](research/RELEASE.md)

## Quick start

Add the [local Maven repository](#local-maven-setup) from the `0.3.0-rc01` bundle. Place the glass surface over the content it should sample in the same window.

### Android View

```kotlin
implementation("dev.miglasskit:miglass-core:0.3.0-rc01")
```

In an existing `FrameLayout` named `overlay`, add the glass toolbar after the backdrop. `toolbarContent` is your foreground View.

```kotlin
val heightPx = (64 * overlay.resources.displayMetrics.density).roundToInt()
val glass = MiGlassView(overlay.context).apply {
    material = MiGlassMaterial.Soft
    addView(toolbarContent)
}
overlay.addView(
    glass,
    FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, heightPx, Gravity.BOTTOM),
)
```

### Jetpack Compose

```kotlin
implementation("dev.miglasskit:miglass-compose:0.3.0-rc01")
```

Inside your Compose overlay, wrap your existing controls in `MiGlassSurface`. It uses the `Soft` preset by default.

```kotlin
MiGlassSurface(modifier = Modifier.fillMaxWidth().height(64.dp)) {
    ToolbarContent()
}
```

The Compose artifact includes `miglass-core` transitively and was built with Compose 1.9.5. Set `material` to `null` to display the solid background. `onStatusChanged` reports pending, plain, applied and unavailable states. `Applied` means the native calls completed for the current surface. [Runnable View lab](playground/src/main/kotlin/dev/miglasskit/playground/ProbeActivity.kt) · [Runnable Compose sample](playground/src/main/kotlin/dev/miglasskit/playground/GlassDemoActivity.kt)

## Local Maven setup

Extract `MiGlassKit-0.3.0-rc01.zip`. In the consuming app's `settings.gradle.kts`, add the extracted `maven/` directory to `dependencyResolutionManagement.repositories`. Keep `google()` and `mavenCentral()` for AndroidX and Kotlin dependencies.

```kotlin
maven {
    url = uri("/absolute/path/to/extracted/maven")
    content { includeGroup("dev.miglasskit") }
}
```

Within this Gradle build, use `implementation(project(":miglass-core"))` or `implementation(project(":miglass-compose"))`.

## Build from source

Use JDK 17 or 21, Android SDK Platform 36 and Build Tools 36.1.0. Set `ANDROID_HOME` or set `sdk.dir` in the untracked `local.properties`.

```sh
./gradlew bundleLocalRelease :playground:assembleDebugAndroidTest \
  :miglass-core:lintDebug :miglass-compose:lintDebug :playground:lintDebug
```

The bundle at `build/distributions/MiGlassKit-0.3.0-rc01.zip` contains the Maven repository, playground APK and validation notes. Standalone AARs are available under each library module's `build/outputs/aar/`.

## Run the playground

With Android Platform-Tools on your path, install the APK on an authorized device.

```sh
serial='YOUR_TEST_DEVICE_SERIAL'
adb -s "$serial" install -r playground/build/outputs/apk/debug/playground-debug.apk
adb -s "$serial" shell am start -W -n dev.miglasskit.playground/.ProbeActivity
```

- In the View lab, pause the pattern to compare native glass, native blur and a solid background. Switch presets or edit refraction, saturation, brightness and darkening.
- Open **Compose sample** to see the floating toolbar over scrolling content. Use **Turn glass off** to compare the same scroll position with a solid toolbar.

## Run instrumented tests

Install the test APK alongside the playground. The example checks the fallback path on AOSP. Set `expectNative=true` to exercise the native path on a verified ROM that allows installation of the test APK.

```sh
adb -s "$serial" install -r playground/build/outputs/apk/androidTest/debug/playground-debug-androidTest.apk
adb -s "$serial" shell am instrument -w -e expectNative false \
  dev.miglasskit.playground.test/androidx.test.runner.AndroidJUnitRunner
```

The AOSP runs passed both instrumented tests. On the Xiaomi 14 Ultra, verification used screenshots and direct interaction with the playground after the phone's installer declined the separate test APK. [Phase 0 native rendering](research/GATE-0.md) · [Phase 1 presets](research/PHASE-1.md) · [Upstream research and attribution](research/UPSTREAM.md)
