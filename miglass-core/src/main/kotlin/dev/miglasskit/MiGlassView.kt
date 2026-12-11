package dev.miglasskit

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewTreeObserver
import android.widget.FrameLayout

/** A same-window material under ordinary foreground children. Configure on the UI thread. */
class MiGlassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {
    sealed interface Status {
        data object Plain : Status
        data object Pending : Status
        /** Native calls completed for the current carrier. */
        data object Applied : Status
        data class Unavailable(val reason: String) : Status
    }

    var material: MiGlassMaterial? = null
        set(value) {
            if (field == value) return
            field = value
            refresh()
            setStatus(Status.Pending)
        }

    var cornerRadiusDp: Float = 24f
        set(value) {
            require(value.isFinite() && value >= 0f)
            if (field == value) return
            field = value
            refresh()
        }

    var fallbackColor: Int = 0xFF20242C.toInt()
        set(value) {
            if (field == value) return
            field = value
            refresh()
        }

    var status: Status = Status.Plain
        private set
    var onStatusChanged: ((Status) -> Unit)? = null

    private var layer: View? = null
    private var configDirty = true
    private var appliedWidth = 0
    private var appliedHeight = 0
    private var pendingMaterial: MiGlassMaterial? = null
    private var observer: ViewTreeObserver? = null
    private val preDraw = ViewTreeObserver.OnPreDrawListener(::render)

    private fun refresh() {
        configDirty = true
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        observer = viewTreeObserver.also { it.addOnPreDrawListener(preDraw) }
        refresh()
    }

    override fun onDetachedFromWindow() {
        observer?.takeIf { it.isAlive }?.removeOnPreDrawListener(preDraw)
        observer = null
        layer?.let(::removeView)
        layer = null
        pendingMaterial = null
        setStatus(if (material == null) Status.Plain else Status.Pending)
        super.onDetachedFromWindow()
    }

    private fun render(): Boolean {
        if (!isAttachedToWindow || width == 0 || height == 0) return true
        val carrier = layer
        if (carrier == null || carrier.parent !== this || configDirty ||
            width != appliedWidth || height != appliedHeight
        ) {
            configDirty = false
            appliedWidth = width
            appliedHeight = height
            val selected = material
            val failure = selected?.let(::unavailableReason)
            pendingMaterial = selected.takeIf { failure == null }
            replaceLayer(plain = pendingMaterial == null)
            setStatus(
                when {
                    failure != null -> Status.Unavailable(failure)
                    selected != null -> Status.Pending
                    else -> Status.Plain
                },
            )
            // Wait for the fresh carrier to be laid out before accessing native geometry.
            return false
        }

        val selected = pendingMaterial ?: return true
        if (!carrier.isAttachedToWindow || carrier.width <= 0 || carrier.height <= 0) return true
        pendingMaterial = null
        val failure = NativeGlass.apply(carrier, selected)
        if (failure != null) {
            replaceLayer(plain = true)
            setStatus(Status.Unavailable(failure))
            return false
        }
        setStatus(Status.Applied)
        return true
    }

    private fun unavailableReason(selected: MiGlassMaterial): String? {
        if (!isHardwareAccelerated) return "Window is not hardware accelerated"
        val missing = NativeGlass.missingMethods(selected)
        return if (missing.isEmpty()) null else "Unavailable methods: ${missing.joinToString()}"
    }

    private fun setStatus(value: Status) {
        if (status == value) return
        status = value
        onStatusChanged?.invoke(value)
    }

    private fun replaceLayer(plain: Boolean) {
        layer?.let(::removeView)
        val radius = cornerRadiusDp * resources.displayMetrics.density
        val carrier = View(context).apply {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            background = GradientDrawable().apply {
                cornerRadius = radius
                setColor(if (plain) fallbackColor else Color.TRANSPARENT)
            }
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    val bounded = minOf(radius, minOf(view.width, view.height) / 2f)
                    outline.setRoundRect(0, 0, view.width, view.height, bounded)
                }
            }
            clipToOutline = true
        }
        layer = carrier
        addView(carrier, 0, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }
}
