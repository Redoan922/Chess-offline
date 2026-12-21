package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldEdge
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class GoldMote(
  val xFraction: Float,
  val yStart: Float,
  val speed: Float,
  val radius: Float,
  val alpha: Float,
  val swayAmp: Float,
  val phase: Float,
)

@Composable
fun RoyalEmeraldBackdrop(
  modifier: Modifier = Modifier,
  showParticles: Boolean = true,
  spotlightYFraction: Float = 0.40f,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(EmeraldEdge, EmeraldDeep, EmeraldEdge),
        ),
      ),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(
            EmeraldGlow.copy(alpha = 0.65f),
            EmeraldDeep.copy(alpha = 0.35f),
            Color.Transparent,
          ),
          center = Offset(size.width * 0.5f, size.height * spotlightYFraction),
          radius = size.maxDimension * 0.62f,
        ),
      )
    }

    if (showParticles) {
      FloatingGoldMotes(modifier = Modifier.fillMaxSize())
    }

    content()
  }
}

@Composable
fun FloatingGoldMotes(
  modifier: Modifier = Modifier,
  count: Int = 22,
) {
  val motes = remember(count) {
    val rng = Random(42)
    List(count) {
      GoldMote(
        xFraction = rng.nextFloat(),
        yStart = rng.nextFloat(),
        speed = 0.4f + rng.nextFloat() * 0.9f,
        radius = 1.6f + rng.nextFloat() * 2.8f,
        alpha = 0.16f + rng.nextFloat() * 0.36f,
        swayAmp = 0.01f + rng.nextFloat() * 0.025f,
        phase = rng.nextFloat() * 2f * PI.toFloat(),
      )
    }
  }
  val transition = rememberInfiniteTransition(label = "gold_motes")
  val t by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 12_000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "mote_phase",
  )

  Canvas(modifier = modifier) {
    for (m in motes) {
      val progress = (m.yStart - t * m.speed) % 1f
      val yFrac = if (progress < 0f) progress + 1f else progress
      val xFrac = m.xFraction + sin(t * 2f * PI.toFloat() + m.phase) * m.swayAmp
      val fadeEdge = sin(yFrac * PI.toFloat()).coerceIn(0f, 1f)
      val c = Offset(xFrac * size.width, yFrac * size.height)
      val r = m.radius * density
      drawCircle(
        color = GoldBright.copy(alpha = m.alpha * fadeEdge),
        radius = r,
        center = c,
      )
      drawCircle(
        color = GoldRich.copy(alpha = m.alpha * fadeEdge * 0.35f),
        radius = r * 2.5f,
        center = c,
      )
    }
  }
}

@Composable
fun VictorySparkleBurst(
  modifier: Modifier = Modifier,
  progress: Float,
) {
  val particles = remember {
    val rng = Random(99)
    List(28) {
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val speed = 0.32f + rng.nextFloat() * 0.68f
      val isGold = rng.nextBoolean()
      Triple(angle, speed, isGold)
    }
  }
  Canvas(modifier = modifier) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val maxR = size.minDimension * 0.48f
    val alpha = (1f - progress).coerceIn(0f, 1f)
    for ((angle, speed, isGold) in particles) {
      val dist = maxR * speed * progress
      val x = center.x + cos(angle) * dist
      val y = center.y + sin(angle) * dist + progress * progress * 36f
      drawCircle(
        color = (if (isGold) GoldBright else Color(0xFF4FF5B0)).copy(alpha = alpha),
        radius = (4.5f - progress * 2.5f).coerceAtLeast(1.5f) * density,
        center = Offset(x, y),
      )
    }
  }
}
