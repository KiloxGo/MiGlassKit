# MiGlassKit

- Keep the reusable View implementation in `miglass-core`, Compose interop in `miglass-compose`, and runtime verification in the standalone `playground` APK. Use Xiaomi's installed framework/HWUI for the native effect on a View in the app's own window. Keep a normal, solid UI fallback.
- Use ordinary public Java reflection for the read-only method probe. Require stock device policies and ordinary APK permissions. Keep proprietary binaries and shaders out of the repository and APK.
- Build with `./gradlew bundleLocalRelease :playground:assembleDebugAndroidTest :miglass-core:lintDebug :miglass-compose:lintDebug :playground:lintDebug`. Follow [README.md](README.md) for deployment and evidence collection. Use an explicit ADB serial and interact only with the playground on an authorized phone.
- Record Gate 0 as PASS, FAIL, or BLOCKED with ROM/API details, logs, and visual evidence in [research/GATE-0.md](research/GATE-0.md). A build, method lookup, successful invocation, or AOSP run alone does not establish native rendering.
- Keep identifiers, credentials, unrelated screenshots and personal data out of committed evidence. Hold library API design until Gate 0 and obtain the user's authorization before editing the separate manga reader or publishing.
- When operating the Mac UI through Computer Use, use Codex's background window mirror only. Tell the user first if it is unavailable.
