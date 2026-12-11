package dev.miglasskit.playground

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import dev.miglasskit.MiGlassMaterial
import dev.miglasskit.MiGlassView
import kotlin.math.roundToInt

class ProbeActivity : Activity() {
    private enum class Mode(val label: String) {
        PLAIN("Plain"),
        BLUR("Native blur"),
        GLASS("Native glass"),
    }

    private lateinit var surface: MiGlassView
    private lateinit var status: TextView
    private lateinit var iorButton: Button
    private lateinit var radiiButton: Button
    private lateinit var presetButton: Button
    private lateinit var editorButton: Button
    private var mode = Mode.PLAIN
    private var glass = MiGlassMaterial.Reference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(
            "MiGlassKitPlayground",
            "device=${Build.MANUFACTURER} ${Build.MODEL} build=${Build.VERSION.INCREMENTAL} " +
                "api=${Build.VERSION.SDK_INT} target=${applicationInfo.targetSdkVersion}",
        )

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

        root.addView(LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(this@ProbeActivity).apply {
                text = "MiGlassKit"
                textSize = 20f
                setTextColor(Color.BLACK)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(Button(this@ProbeActivity).apply {
                text = "Compose sample"
                isAllCaps = false
                setOnClickListener {
                    startActivity(Intent(this@ProbeActivity, GlassDemoActivity::class.java))
                }
            })
        })
        status = TextView(this).apply {
            textSize = 14f
            minLines = 3
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            setTextColor(Color.DKGRAY)
        }
        root.addView(status)

        val backdrop = BackdropView(this)
        surface = MiGlassView(this).apply {
            onStatusChanged = { updateStatus(it) }
        }
        val stage = FrameLayout(this).apply {
            addView(backdrop, FrameLayout.LayoutParams(-1, -1))
            addView(surface, FrameLayout.LayoutParams(-1, dp(112), Gravity.CENTER).apply {
                marginStart = dp(32)
                marginEnd = dp(32)
            })
        }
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
                glass = glass.copy(ior = if (glass.ior == 4f) 1.25f else 4f)
                select(Mode.GLASS)
            }
        }
        radiiButton = Button(this).apply {
            isAllCaps = false
            setOnClickListener {
                glass = if (glass.smallBlurPx == 110) {
                    glass.copy(smallBlurPx = 8, largeBlurPx = 24)
                } else {
                    glass.copy(smallBlurPx = 110, largeBlurPx = 110)
                }
                select(Mode.GLASS)
            }
        }
        root.addView(LinearLayout(this).apply {
            addView(iorButton, LinearLayout.LayoutParams(0, -2, 1f))
            addView(radiiButton, LinearLayout.LayoutParams(0, -2, 1f))
        })
        presetButton = Button(this).apply {
            isAllCaps = false
            setOnClickListener {
                val preset = if (isTone(MiGlassMaterial.Reference)) MiGlassMaterial.Soft else MiGlassMaterial.Reference
                glass = glass.copy(
                    saturation = preset.saturation,
                    brightness = preset.brightness,
                    darkening = preset.darkening,
                )
                select(Mode.GLASS)
            }
        }
        editorButton = Button(this).apply {
            text = "Edit material"
            isAllCaps = false
            setOnClickListener {
                showMaterialEditor(this@ProbeActivity, glass) { edited ->
                    glass = edited
                    select(Mode.GLASS)
                }
            }
        }
        root.addView(LinearLayout(this).apply {
            addView(presetButton, LinearLayout.LayoutParams(0, -2, 1f))
            addView(editorButton, LinearLayout.LayoutParams(0, -2, 1f))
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

    private fun select(selected: Mode) {
        mode = selected
        val newMaterial = when (mode) {
            Mode.PLAIN -> null
            Mode.BLUR -> MiGlassMaterial.Blur
            Mode.GLASS -> glass
        }
        iorButton.text = "IOR ${glass.ior}"
        radiiButton.text = "Blur ${glass.smallBlurPx}/${glass.largeBlurPx} px"
        presetButton.text = when {
            isTone(MiGlassMaterial.Soft) -> "Preset: Soft"
            isTone(MiGlassMaterial.Reference) -> "Preset: Reference"
            else -> "Preset: Custom"
        }
        surface.material = newMaterial
        updateStatus(surface.status)
    }

    private fun updateStatus(current: MiGlassView.Status) {
        val showGlassControls = current == MiGlassView.Status.Applied && mode == Mode.GLASS
        iorButton.isEnabled = showGlassControls
        radiiButton.isEnabled = showGlassControls
        presetButton.isEnabled = showGlassControls
        editorButton.isEnabled = showGlassControls
        status.text = when (current) {
            MiGlassView.Status.Plain -> "Plain background"
            MiGlassView.Status.Pending -> "Preparing ${mode.label.lowercase()}"
            MiGlassView.Status.Applied -> "${mode.label} applied"
            is MiGlassView.Status.Unavailable -> "${mode.label} unavailable. Plain background restored.\n${current.reason}"
        }
    }

    private fun isTone(preset: MiGlassMaterial.Glass): Boolean =
        glass.saturation == preset.saturation && glass.brightness == preset.brightness &&
            glass.darkening == preset.darkening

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
