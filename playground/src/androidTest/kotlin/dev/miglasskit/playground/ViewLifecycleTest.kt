package dev.miglasskit.playground

import android.os.SystemClock
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.miglasskit.MiGlassMaterial
import dev.miglasskit.MiGlassView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ViewLifecycleTest {
    @Test
    fun keepsForegroundThroughGeometryChangesDetachAndPlainReset() {
        val expectNative = InstrumentationRegistry.getArguments().getString("expectNative")
        ActivityScenario.launch(ProbeActivity::class.java).use { scenario ->
            lateinit var host: FrameLayout
            lateinit var surface: MiGlassView
            lateinit var foreground: TextView
            val statuses = mutableListOf<MiGlassView.Status>()

            scenario.onActivity { activity ->
                host = FrameLayout(activity)
                foreground = TextView(activity).apply { text = "Foreground child" }
                surface = MiGlassView(activity).apply {
                    addView(foreground)
                    onStatusChanged = { statuses += it }
                    material = MiGlassMaterial.Soft
                }
                host.addView(surface, FrameLayout.LayoutParams(-1, 240))
                activity.addContentView(host, FrameLayout.LayoutParams(-1, 350))
            }
            val initial = awaitStatus(scenario, surface, ::isSettled)
            when (expectNative) {
                "true" -> assertEquals(MiGlassView.Status.Applied, initial)
                "false" -> assertTrue(initial is MiGlassView.Status.Unavailable)
            }

            scenario.onActivity {
                assertSame(surface, foreground.parent)
                statuses.clear()
                surface.setPadding(20, 0, 20, 0)
                surface.layoutParams = FrameLayout.LayoutParams(-1, 180)
            }
            if (initial == MiGlassView.Status.Applied) {
                awaitStatus(scenario, surface) {
                    it == MiGlassView.Status.Applied && MiGlassView.Status.Pending in statuses
                }
            }

            scenario.onActivity {
                host.removeView(surface)
                assertEquals(MiGlassView.Status.Pending, surface.status)
                assertSame(surface, foreground.parent)
                host.addView(surface)
            }
            awaitStatus(scenario, surface) { it == initial }

            scenario.onActivity { surface.material = null }
            awaitStatus(scenario, surface) { it == MiGlassView.Status.Plain }
            scenario.onActivity { assertSame(surface, foreground.parent) }
        }
    }

    private fun isSettled(status: MiGlassView.Status): Boolean =
        status == MiGlassView.Status.Applied || status is MiGlassView.Status.Unavailable

    private fun awaitStatus(
        scenario: ActivityScenario<ProbeActivity>,
        surface: MiGlassView,
        predicate: (MiGlassView.Status) -> Boolean,
    ): MiGlassView.Status {
        lateinit var last: MiGlassView.Status
        val deadline = SystemClock.uptimeMillis() + 8_000
        do {
            var matched = false
            scenario.onActivity {
                last = surface.status
                matched = predicate(last)
            }
            if (matched) return last
            SystemClock.sleep(50)
        } while (SystemClock.uptimeMillis() < deadline)
        throw AssertionError("Material did not reach the expected state. Last state: $last")
    }
}
