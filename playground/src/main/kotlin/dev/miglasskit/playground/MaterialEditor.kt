package dev.miglasskit.playground

import android.app.AlertDialog
import android.content.Context
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import dev.miglasskit.MiGlassMaterial
import java.util.Locale
import kotlin.math.roundToInt

internal fun showMaterialEditor(
    context: Context,
    material: MiGlassMaterial.Glass,
    onApply: (MiGlassMaterial.Glass) -> Unit,
) {
    val form = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val inset = (20f * resources.displayMetrics.density).roundToInt()
        setPadding(inset, inset / 2, inset, inset / 2)
    }

    fun slider(title: String, min: Int, max: Int, current: Int, scale: Int): SeekBar {
        val label = TextView(context)
        val bar = SeekBar(context).apply {
            this.min = min
            this.max = max
            progress = current
        }
        fun updateLabel(value: Int) {
            val shown = if (scale == 1) "$value px" else String.format(Locale.ROOT, "%.2f", value.toFloat() / scale)
            label.text = "$title  $shown"
            bar.contentDescription = label.text
        }
        updateLabel(current)
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                updateLabel(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })
        form.addView(label)
        form.addView(bar)
        return bar
    }

    val ior = slider("Index of refraction", 100, 400, (material.ior * 100).roundToInt(), 100)
    val saturation = slider("Saturation", 0, 200, (material.saturation * 100).roundToInt(), 100)
    val brightness = slider("Brightness", -20, 20, (material.brightness * 100).roundToInt(), 100)
    val darkening = slider("Darkening", 0, 100, (material.darkening * 100).roundToInt(), 100)

    AlertDialog.Builder(context)
        .setTitle("Edit native material")
        .setView(ScrollView(context).apply { addView(form) })
        .setNegativeButton("Cancel", null)
        .setPositiveButton("Apply") { _, _ ->
            onApply(
                material.copy(
                    ior = ior.progress / 100f,
                    saturation = saturation.progress / 100f,
                    brightness = brightness.progress / 100f,
                    darkening = darkening.progress / 100f,
                ),
            )
        }
        .show()
}
