package dev.miglasskit.playground

import android.util.Log
import android.view.View
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method

internal class NativeGlassProbe {
    enum class Mode(val label: String) {
        PLAIN("Plain"),
        BLUR("Native blur"),
        GLASS("Native glass"),
    }

    data class Result(val keepCarrier: Boolean, val message: String)
    data class GlassSettings(val ior: Float = 4f, val sharp: Boolean = false) {
        val smallRadius: Int get() = if (sharp) 8 else 110
        val largeRadius: Int get() = if (sharp) 24 else 110
    }

    private val methods = mutableMapOf<String, Method>()

    init {
        for ((name, parameters) in candidates) {
            val signature = parameters.joinToString(", ") { it.simpleName }
            try {
                val method = View::class.java.getMethod(name, *parameters)
                methods[name] = method
                Log.i(TAG, "probe $name($signature) -> ${method.returnType.simpleName}")
            } catch (error: NoSuchMethodException) {
                Log.i(TAG, "probe $name($signature) -> NoSuchMethodException (absent or filtered)")
            } catch (error: SecurityException) {
                Log.i(TAG, "probe $name($signature) -> SecurityException", error)
            } catch (error: LinkageError) {
                Log.w(TAG, "probe $name($signature) -> linkage failure", error)
            }
        }
    }

    fun canAttempt(mode: Mode): Boolean = missingFor(mode).isEmpty()

    fun apply(view: View, mode: Mode, settings: GlassSettings): Result {
        check(mode != Mode.PLAIN)
        val missing = missingFor(mode)
        if (missing.isNotEmpty()) {
            return unavailable(mode, "unresolved methods: ${missing.joinToString()}")
        }
        if (!view.isAttachedToWindow || !view.isHardwareAccelerated ||
            view.width <= 0 || view.height <= 0
        ) {
            return unavailable(mode, "an attached, measured, hardware-accelerated View is required")
        }

        var currentCall = ""
        val falseReturns = mutableListOf<String>()

        fun call(name: String, vararg args: Any) {
            currentCall = name
            val method = methods.getValue(name)
            val result = method.invoke(view, *args)
            val display = if (method.returnType == Void.TYPE) "void" else result?.toString() ?: "null"
            Log.i(TAG, "apply ${mode.name} $name -> $display")
            if (result == false) falseReturns += name
        }

        try {
            if (mode == Mode.GLASS) {
                check(notificationPreset.size == 42 && notificationPreset.all { it.isFinite() })
                check(settings.ior.isFinite() && settings.ior in 1f..4f)
                Log.i(TAG, "glass settings ior=${settings.ior} radii=${settings.smallRadius}/${settings.largeRadius}px")
            }
            call("setMiBackgroundBlurMode", 1)
            call("setMiViewBlurMode", 1)
            call("setMiBackgroundBlurRadius", 90)

            if (mode == Mode.GLASS) {
                val width = view.width.toFloat()
                val height = view.height.toFloat()
                if ("setMiGlassClip" in methods) {
                    call("setMiGlassClip", 0f, 0f, width, height)
                }
                if ("setMiGlassSdfMaxSize" in methods) {
                    call("setMiGlassSdfMaxSize", width, height)
                }
                call("setMiGlassBlurRadius", settings.smallRadius, settings.largeRadius)
                val parameters = notificationPreset.copyOf()
                parameters[IOR_SLOT] = settings.ior
                call("setMiGlass", parameters)
            }
            call("setMiViewMaterialType", if (mode == Mode.GLASS) 1 else 0)
        } catch (error: InvocationTargetException) {
            val cause = error.targetException
            Log.w(TAG, "apply ${mode.name} $currentCall threw", cause)
            return unavailable(mode, "$currentCall threw ${cause.javaClass.simpleName}")
        } catch (error: Exception) {
            Log.w(TAG, "apply ${mode.name} failed at $currentCall", error)
            return unavailable(mode, "$currentCall: ${error.javaClass.simpleName}")
        } catch (error: LinkageError) {
            Log.w(TAG, "apply ${mode.name} failed at $currentCall", error)
            return unavailable(mode, "$currentCall: ${error.javaClass.simpleName}")
        }

        // The type-zero control may already be in blur mode on a fresh View.
        val rejected = falseReturns.filterNot {
            mode == Mode.BLUR && it == "setMiViewMaterialType"
        }
        if (rejected.isNotEmpty()) {
            return unavailable(mode, "false returned by ${rejected.joinToString()}")
        }

        view.invalidate()
        val detail = if (falseReturns.isEmpty()) "" else " Type 0 returned false."
        val message = "${mode.label} calls completed.$detail Visual result pending."
        Log.i(TAG, message)
        return Result(true, message)
    }

    private fun missingFor(mode: Mode): List<String> {
        val required = when (mode) {
            Mode.PLAIN -> emptyList()
            Mode.BLUR -> blurMethods
            Mode.GLASS -> blurMethods + glassMethods
        }
        return required.filterNot { it in methods }
    }

    private fun unavailable(mode: Mode, reason: String): Result {
        val message = "${mode.label} unavailable. $reason"
        Log.i(TAG, message)
        return Result(false, message)
    }

    companion object {
        const val TAG = "MiGlassKitProbe"
        private const val IOR_SLOT = 32

        private val integer = Int::class.javaPrimitiveType!!
        private val decimal = Float::class.javaPrimitiveType!!
        private val bool = Boolean::class.javaPrimitiveType!!
        private val floats = FloatArray::class.java

        private val candidates = listOf(
            "setMiGlass" to arrayOf(floats),
            "setMiViewMaterialType" to arrayOf(integer),
            "setMiGlassBlurRadius" to arrayOf(integer, integer),
            "setGlassBloom" to arrayOf(floats),
            "setMiGlassSdfMaxSize" to arrayOf(decimal, decimal),
            "setMiGlassClip" to arrayOf(decimal, decimal, decimal, decimal),
            "setMiBackgroundBlurEnhanceFlag" to arrayOf(integer, integer),
            "setMiBackgroundBlurMode" to arrayOf(integer),
            "setMiBackgroundBlurRadius" to arrayOf(integer),
            "setMiViewBlurMode" to arrayOf(integer),
            "setMiBackgroundBlurType" to arrayOf(integer),
            "setMixEffectEnabled" to arrayOf(bool),
            "setMiBackgroundBlendColors" to arrayOf(ArrayList::class.java),
            "clearMiBackgroundBlendColor" to emptyArray(),
            "setMiBlurWinType" to arrayOf(integer),
            "setPassWindowBlurEnabled" to arrayOf(bool),
        )
        private val blurMethods = listOf(
            "setMiBackgroundBlurMode",
            "setMiViewBlurMode",
            "setMiBackgroundBlurRadius",
            "setMiViewMaterialType",
        )
        private val glassMethods = listOf("setMiGlass", "setMiGlassBlurRadius")

        // Stock notification test values from lyugo0306/hyperos4-glass-blur.
        // Source and MIT notice are recorded in research/UPSTREAM.md and NOTICE.
        private val notificationPreset = floatArrayOf(
            0.67f, 0.16f, 0.09f, 0f, 0.24f, 1.4f, -0.02f, 0.30f,
            0.6f, 1f, 0.03f, 1f, 1f, 1f, 0.10f, 0.2f,
            0.3f, 1f, 1f, 72f, 3.8f, 80f, 800f, 1.2f,
            1f, -0.4f, 0.6f, -0.8f, 1.4f, 0.7f, 0.8f, 1.15f,
            4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f,
        )
    }
}
