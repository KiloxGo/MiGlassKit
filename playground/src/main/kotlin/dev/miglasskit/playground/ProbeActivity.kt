package dev.miglasskit.playground

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import dev.miglasskit.playground.NativeGlassProbe.GlassSettings
import dev.miglasskit.playground.NativeGlassProbe.Mode
import kotlin.math.roundToInt

class ProbeActivity : Activity() {
    private lateinit var probe: NativeGlassProbe
    private lateinit var status: TextView
    private lateinit var stage: FrameLayout
    private lateinit var iorButton: Button
    private lateinit var radiiButton: Button
    private var carrier: View? = null
    private var settings = GlassSettings()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(
            NativeGlassProbe.TAG,
            "device=${Build.MANUFACTURER} ${Build.MODEL} build=${Build.VERSION.INCREMENTAL} " +
                "api=${Build.VERSION.SDK_INT} target=${applicationInfo.targetSdkVersion}",
        )
        probe = NativeGlassProbe()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setOnApplyWindowInsetsListener { view, insets ->
                val safe = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
                )
                view.setPadding(
                    safe.left + dp(12), safe.top + dp(8),
                    safe.right + dp(12), safe.bottom + dp(8),
                )
                insets
            }
        }

        root.addView(TextView(this).apply {
            text = "MiGlassKit Phase 0"
            textSize = 20f
            setTextColor(Color.BLACK)
        })
        status = TextView(this).apply {
            textSize = 14f
            minLines = 3
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            setTextColor(Color.DKGRAY)
        }
        root.addView(status)

        val backdrop = BackdropView(this)
        stage = FrameLayout(this).apply { addView(backdrop, FrameLayout.LayoutParams(-1, -1)) }
        root.addView(stage, LinearLayout.LayoutParams(-1, 0, 1f))

        val modes = LinearLayout(this)
        for (mode in Mode.entries) {
            modes.addView(Button(this).apply {
                text = mode.label
                isAllCaps = false
                setOnClickListener { select(mode) }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(modes)
        iorButton = Button(this).apply {
            isAllCaps = false
            setOnClickListener {
                settings = settings.copy(ior = if (settings.ior == 4f) 1.25f else 4f)
                select(Mode.GLASS)
            }
        }
        radiiButton = Button(this).apply {
            isAllCaps = false
            setOnClickListener {
                settings = settings.copy(sharp = !settings.sharp)
                select(Mode.GLASS)
            }
        }
        root.addView(LinearLayout(this).apply {
            addView(iorButton, LinearLayout.LayoutParams(0, -2, 1f))
            addView(radiiButton, LinearLayout.LayoutParams(0, -2, 1f))
        })
        root.addView(Button(this).apply {
            text = "Pause pattern"
            isAllCaps = false
            setOnClickListener {
                backdrop.moving = !backdrop.moving
                text = if (backdrop.moving) "Pause pattern" else "Resume pattern"
            }
        })
        setContentView(root)
        select(Mode.PLAIN)
    }

    private fun select(mode: Mode) {
        iorButton.text = "IOR ${settings.ior}"
        radiiButton.text = "Blur ${settings.smallRadius}/${settings.largeRadius} px"
        iorButton.isEnabled = false
        radiiButton.isEnabled = false
        val candidate = replaceCarrier(plain = mode == Mode.PLAIN)
        if (mode == Mode.PLAIN) {
            status.text = if (probe.canAttempt(Mode.GLASS)) {
                "Plain background. Select a native test."
            } else {
                "Plain background. Native glass unavailable in this app process."
            }
            return
        }

        status.text = "Checking ${mode.label.lowercase()}…"
        val observer = stage.viewTreeObserver
        observer.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (observer.isAlive) observer.removeOnPreDrawListener(this)
                if (carrier !== candidate || !candidate.isAttachedToWindow) return true

                val result = probe.apply(candidate, mode, settings)
                iorButton.isEnabled = result.keepCarrier && mode == Mode.GLASS
                radiiButton.isEnabled = iorButton.isEnabled
                status.text = if (result.keepCarrier) {
                    result.message
                } else {
                    // Remove the possibly partially configured render node before drawing.
                    replaceCarrier(plain = true)
                    "${result.message}\nPlain background restored."
                }
                // The status or carrier changed during pre-draw and needs a fresh layout.
                return false
            }
        })
    }

    private fun replaceCarrier(plain: Boolean): View {
        carrier?.let(stage::removeView)
        val corner = dp(24).toFloat()
        val surface = View(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = corner
                setColor(if (plain) 0xFF20242C.toInt() else Color.TRANSPARENT)
            }
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, corner)
                }
            }
            clipToOutline = true
        }
        val params = FrameLayout.LayoutParams(-1, dp(112), Gravity.CENTER).apply {
            marginStart = dp(32)
            marginEnd = dp(32)
        }
        stage.addView(surface, params)
        carrier = surface
        return surface
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()
}

private class BackdropView(context: Context) : View(context) {
    private val paint = Paint()
    private val tile = (24f * resources.displayMetrics.density).roundToInt().coerceAtLeast(1)
    private var stripeOffset = 0
    private var lastFrameTime = 0L
    private var remainder = 0L

    var moving = true
        set(value) {
            field = value
            lastFrameTime = 0L
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val period = tile * 4
        if (moving) {
            val now = android.os.SystemClock.uptimeMillis()
            if (lastFrameTime != 0L) {
                val elapsed = (now - lastFrameTime).coerceAtMost(50L) + remainder
                stripeOffset = (stripeOffset + (elapsed / 8L).toInt()) % period
                remainder = elapsed % 8L
            }
            lastFrameTime = now
        }

        canvas.drawColor(0xFF10151E.toInt())
        for (x in -period until width step period) {
            paint.color = Color.WHITE
            canvas.drawRect((x + stripeOffset).toFloat(), 0f, (x + stripeOffset + tile).toFloat(), height.toFloat(), paint)
            paint.color = 0xFF00BAFF.toInt()
            val narrow = x + stripeOffset + 2 * tile
            canvas.drawRect(narrow.toFloat(), 0f, (narrow + tile / 3f), height.toFloat(), paint)
        }
        paint.color = 0xFFFFB000.toInt()
        paint.strokeWidth = tile / 8f
        for (y in -tile until height step tile * 2) {
            canvas.drawLine(0f, y.toFloat(), width.toFloat(), y + tile * 1.5f, paint)
        }

        if (moving && windowVisibility == VISIBLE) postInvalidateOnAnimation()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        lastFrameTime = 0L
        if (visibility == VISIBLE && moving) invalidate()
    }
}
