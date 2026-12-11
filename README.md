# MiGlassKit Phase 0

A Kotlin Android View playground for testing whether an ordinary APK can render Xiaomi HyperOS 4 native Soft Light Glass against its own app window. It also exposes an OEM blur control and a plain, solid fallback.

## Build

Use JDK 17 or 21, Android SDK Platform 36 and Build Tools 36.1.0. Provide the Android SDK path via `ANDROID_HOME` or an untracked `local.properties` with `sdk.dir`. The pinned Gradle Wrapper resolves dependencies from Google's Maven repository and Maven Central.

```sh
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :playground:assembleDebug :playground:lintDebug
```

APK: `playground/build/outputs/apk/debug/playground-debug.apk`. The package is `dev.miglasskit.playground` and requests no permissions.

## Run on a test device

Unlock the authorized USB-debugging device before starting. Use its ADB serial in the commands below.

```sh
adb="$ANDROID_HOME/platform-tools/adb"
"$adb" devices -l
serial='YOUR_TEST_DEVICE_SERIAL'
"$adb" -s "$serial" install -r playground/build/outputs/apk/debug/playground-debug.apk
"$adb" -s "$serial" shell am start -W -n dev.miglasskit.playground/.ProbeActivity
```

1. Pause the pattern for screenshots at a fixed position. Capture the **Plain**, **Native blur**, and **Native glass** modes with the same orientation and background placement.
2. Resume the pattern and observe whether stripes bend or shift as they cross the rounded perimeter and whether edge lighting follows the material. Use the blur mode to check whether both effects can be explained by ordinary blur. The status text reports call outcomes. It leaves the appearance for visual verification.
3. Tap **Plain** to replace the native carrier with a fresh solid View. Tap either native mode again to test reapplication. Rotation recreates the playground in Plain mode.
4. Once the test app is in front, collect a screenshot and a short recording. Scope logcat to the test PID. On AOSP, try both native modes and verify the plain background and unavailable status remain functional.

```sh
pid=$("$adb" -s "$serial" shell pidof dev.miglasskit.playground)
"$adb" -s "$serial" logcat --pid="$pid" -d -v brief MiGlassKitProbe:I AndroidRuntime:E art:W '*:S'
"$adb" -s "$serial" exec-out screencap -p > screenshot.png
"$adb" -s "$serial" exec-out screenrecord --time-limit 6 --output-format=h264 - > motion.h264
```

For a controlled comparison, pause the pattern in Native glass mode, tap **Blur 110/110 px** to select **8/24 px**, and capture the same scene at **IOR 4.0** and **IOR 1.25**. This changes only slot 32 of the 42-float preset between the IOR captures. See [upstream evidence](research/UPSTREAM.md) and [Gate 0](research/GATE-0.md).
