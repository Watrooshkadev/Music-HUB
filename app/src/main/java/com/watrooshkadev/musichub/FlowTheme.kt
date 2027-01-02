package com.watrooshkadev.musichub

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal enum class HubAppearance(val label: String) {
    GLASS("Glass — Стеклянная"),
    OBSIDIAN("Obsidian — Тёмная"),
    PEARL("Pearl — Светлая"),
    CHAMELEON("Chameleon — Динамическая"),
    FLOW("Flow — Волна");

    val classic get() = this != GLASS && this != FLOW

    companion object {
        fun fromPreference(name: String?) = entries.firstOrNull { it.name == name } ?: GLASS
    }
}

internal val LocalHubAppearance = compositionLocalOf { HubAppearance.GLASS }

internal val FlowAqua = Color(0xFFB5FAFF)
internal val FlowLilac = Color(0xFFDABFFF)
internal val FlowInk = Color(0xFF202054)
private val FlowViolet = Color(0xFF6327AB)
private val FlowOcean = Color(0xFF135474)
internal val flowGradient = Brush.linearGradient(listOf(FlowInk, FlowViolet, FlowOcean))
internal val flowPalette = darkColorScheme(
    primary = FlowAqua, onPrimary = FlowInk,
    primaryContainer = FlowOcean, onPrimaryContainer = Color.White,
    secondary = FlowLilac, onSecondary = FlowInk,
    secondaryContainer = Color(0xFF513482), onSecondaryContainer = Color.White,
    tertiary = Color(0xFF91CEFF), onTertiary = FlowInk,
    background = Color(0xFF100E2C), onBackground = Color.White,
    surface = Color(0xFF211B46), onSurface = Color.White,
    surfaceVariant = Color(0xFF392F60), onSurfaceVariant = Color(0xFFE0DBF6),
    surfaceContainerLowest = Color(0xFF100E2C), surfaceContainerLow = Color(0xFF1E183D),
    surfaceContainer = Color(0xFF28204E), surfaceContainerHigh = Color(0xFF30265B),
    surfaceContainerHighest = Color(0xFF392F60), outline = Color(0xFFABA1D2),
    outlineVariant = Color(0xFF675C8C)
)

@Composable
internal fun FlowWave(
    modifier: Modifier = Modifier.fillMaxWidth().height(46.dp),
    bars: Int = 60,
    color: Color = FlowAqua,
    animate: Boolean = true
) {
    val phase = if (animate) {
        rememberInfiniteTransition(label = "flow").animateFloat(0f, 2f * PI.toFloat(),
            infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "wave")
    } else null
    Canvas(modifier) {
        val angle = phase?.value ?: 0.6f
        val step = size.width / bars
        for (i in 0 until bars) {
            val x = step * (i + 0.5f)
            val h = size.height * (0.05f + 0.39f * abs(sin(i * 0.18f + angle) * cos(i * 0.09f - angle)))
            drawLine(color, Offset(x, center.y - h), Offset(x, center.y + h), step * 0.57f, StrokeCap.Round)
        }
    }
}

@Composable
internal fun FlowBackdrop(player: Boolean = false, playing: Boolean = false) {
    Box(Modifier.fillMaxSize().background(flowGradient).background(
        Brush.verticalGradient(listOf(
            flowPalette.background.copy(alpha = 0.14f),
            flowPalette.background.copy(alpha = if (player) 0.22f else 0.58f),
            flowPalette.background.copy(alpha = 0.80f)
        ))
    )) {
        FlowWave(
            modifier = Modifier.align(if (player) Alignment.Center else Alignment.TopEnd)
                .fillMaxWidth(if (player) 1f else 0.54f)
                .padding(top = if (player) 0.dp else 24.dp)
                .height(if (player) 240.dp else 110.dp),
            bars = if (player) 88 else 48,
            color = FlowAqua.copy(alpha = if (player) 0.14f else 0.065f),
            animate = player && playing
        )
    }
}
