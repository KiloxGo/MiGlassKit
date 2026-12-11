package dev.miglasskit.playground

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.miglasskit.MiGlassMaterial
import dev.miglasskit.MiGlassView
import dev.miglasskit.compose.MiGlassSurface
import kotlinx.coroutines.launch

class GlassDemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GlassToolbarDemo() }
    }
}

private val ink = Color(0xFF141820)
private val paper = Color(0xFFF3F1EB)
private val palettes = listOf(
    Color(0xFF315EA4) to Color(0xFFE6B35F),
    Color(0xFF305954) to Color(0xFFA8CFAD),
    Color(0xFF814535) to Color(0xFFF0A680),
    Color(0xFF4F467C) to Color(0xFFC5B8EC),
)
private val cardHeight = 196.dp
private val gap = 12.dp

@Composable
private fun GlassToolbarDemo() {
    var useGlass by rememberSaveable { mutableStateOf(true) }
    var item by rememberSaveable { mutableIntStateOf(0) }
    var glassStatus by remember { mutableStateOf<MiGlassView.Status>(MiGlassView.Status.Pending) }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { (cardHeight + gap).roundToPx() }

    fun goTo(index: Int) {
        item = index.coerceIn(0, 7)
        scope.launch { scroll.animateScrollTo((item * step).coerceAtMost(scroll.maxValue)) }
    }

    Column(
        Modifier.fillMaxSize().background(paper).windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                BasicText("Glass toolbar", style = TextStyle(color = ink, fontSize = 22.sp, fontWeight = FontWeight.Bold))
                val label = when (glassStatus) {
                    MiGlassView.Status.Applied -> "Native glass applied"
                    MiGlassView.Status.Pending -> "Preparing glass"
                    MiGlassView.Status.Plain -> "Plain background"
                    is MiGlassView.Status.Unavailable -> "Solid fallback"
                }
                BasicText(label, style = TextStyle(color = ink, fontSize = 13.sp))
            }
            ToolbarAction(if (useGlass) "Turn glass off" else "Turn glass on", ink) { useGlass = !useGlass }
        }
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll)
                    .padding(start = 16.dp, end = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                repeat(8) { index ->
                    val (base, accent) = palettes[index % palettes.size]
                    ArtCard(index, base, accent)
                }
            }
            MiGlassSurface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 18.dp).height(62.dp),
                material = MiGlassMaterial.Soft.takeIf { useGlass },
                cornerRadius = 26.dp,
                onStatusChanged = { glassStatus = it },
            ) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ToolbarAction("Previous", Color.White) { goTo(item - 1) }
                    BasicText("Item ${item + 1}", style = TextStyle(color = Color.White, fontWeight = FontWeight.SemiBold))
                    ToolbarAction("Next", Color.White) { goTo(item + 1) }
                }
            }
        }
    }
}

@Composable
private fun ToolbarAction(label: String, color: Color, action: () -> Unit) {
    BasicText(
        label,
        modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = action)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        style = TextStyle(color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    )
}

@Composable
private fun ArtCard(index: Int, base: Color, accent: Color) {
    Box(Modifier.fillMaxWidth().height(cardHeight).clip(RoundedCornerShape(22.dp)).background(base)) {
        Canvas(Modifier.fillMaxSize()) {
            val stripe = size.width / 7
            repeat(4) { band ->
                drawRect(
                    color = accent.copy(alpha = 0.75f),
                    topLeft = Offset(stripe * (band * 2 + 1), 0f),
                    size = Size(stripe * 0.5f, size.height),
                )
            }
            drawCircle(accent, radius = size.height * 0.37f, center = Offset(size.width * 0.65f, size.height * 0.55f))
            drawCircle(base, radius = size.height * 0.19f, center = Offset(size.width * 0.67f, size.height * 0.55f))
        }
        BasicText(
            "Panel ${index + 1}",
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
                .clip(RoundedCornerShape(8.dp)).background(ink).padding(horizontal = 10.dp, vertical = 6.dp),
            style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium),
        )
    }
}
