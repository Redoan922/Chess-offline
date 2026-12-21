package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.FloatingGoldMotes
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldEdge
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldRich
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.MahoganyLight
import com.example.ui.theme.MahoganyMid
import kotlinx.coroutines.delay

private enum class SplashStage {
  ROYAL_GAMES_LOGO,
  LOADING_BAR,
}

private val CHESS_TIPS = listOf(
  "Control the center squares early.",
  "Castle soon to shield your king.",
  "Knights thrive on protected outposts.",
  "Every move should improve a piece.",
  "Look for checks, captures, and threats.",
)

@Composable
fun SplashScreen(
  onFinished: () -> Unit,
) {
  var stage by remember { mutableStateOf(SplashStage.ROYAL_GAMES_LOGO) }
  var skipped by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    delay(1500L)
    if (!skipped) {
      stage = SplashStage.LOADING_BAR
    }
  }

  val interactionSource = remember { MutableInteractionSource() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .clickable(
        interactionSource = interactionSource,
        indication = null,
      ) {
        if (!skipped) {
          skipped = true
          onFinished()
        }
      }
      .testTag("splash_screen"),
  ) {
    AnimatedContent(
      targetState = stage,
      transitionSpec = {
        fadeIn(tween(450)) togetherWith fadeOut(tween(450))
      },
      label = "splash_stage",
    ) { current ->
      when (current) {
        SplashStage.ROYAL_GAMES_LOGO -> RoyalGamesLogoStage()
        SplashStage.LOADING_BAR -> EmeraldLoadingStage(
          onComplete = {
            if (!skipped) {
              skipped = true
              onFinished()
            }
          },
        )
      }
    }
  }
}

@Composable
private fun RoyalGamesLogoStage() {
  val alpha = remember { Animatable(0f) }
  val scale = remember { Animatable(0.90f) }
  val shimmer = remember { Animatable(-0.4f) }

  LaunchedEffect(Unit) {
    alpha.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
  }
  LaunchedEffect(Unit) {
    scale.animateTo(1f, tween(durationMillis = 1000, easing = FastOutSlowInEasing))
  }
  LaunchedEffect(Unit) {
    delay(280L)
    shimmer.animateTo(1.4f, tween(durationMillis = 850, easing = FastOutSlowInEasing))
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
    contentAlignment = Alignment.Center,
  ) {
    // Subtle deep emerald aura behind the silver RG crest
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          brush = Brush.radialGradient(
            colors = listOf(
              EmeraldGlow.copy(alpha = 0.16f),
              Color.Transparent,
            ),
            radius = 520f,
          ),
        ),
    )

    // Royal Games crest sized cleanly over seamless full-bleed black backdrop
    Image(
      painter = painterResource(id = R.drawable.img_royal_games_logo),
      contentDescription = "Royal Games Logo",
      contentScale = ContentScale.Fit,
      modifier = Modifier
        .fillMaxWidth(0.76f)
        .scale(scale.value)
        .alpha(alpha.value),
    )

    // Full-screen diagonal golden shimmer sweep (no rectangular black sidebars)
    Box(
      modifier = Modifier
        .fillMaxSize()
        .alpha(alpha.value)
        .drawWithContent {
          drawContent()
          val x = shimmer.value * size.width
          drawRect(
            brush = Brush.linearGradient(
              colors = listOf(
                Color.Transparent,
                GoldBright.copy(alpha = 0.22f),
                Color.Transparent,
              ),
              start = Offset(x - size.width * 0.24f, 0f),
              end = Offset(x + size.width * 0.24f, size.height),
            ),
          )
        },
    )
  }
}

@Composable
private fun EmeraldLoadingStage(
  onComplete: () -> Unit,
) {
  val progress = remember { Animatable(0.05f) }
  val tip = remember { CHESS_TIPS.random() }
  val pulse = rememberInfiniteTransition(label = "loading_pulse")
  val glowAlpha by pulse.animateFloat(
    initialValue = 0.45f,
    targetValue = 0.78f,
    animationSpec = infiniteRepeatable(
      animation = tween(1600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "glow_alpha",
  )

  LaunchedEffect(Unit) {
    progress.animateTo(0.36f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
    progress.animateTo(0.78f, tween(durationMillis = 760, easing = LinearEasing))
    progress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
    delay(200L)
    onComplete()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(EmeraldEdge, EmeraldDeep, EmeraldEdge),
        ),
      ),
  ) {
    // Breathing emerald spotlight sized to screen bounds
    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(
            EmeraldGlow.copy(alpha = glowAlpha),
            EmeraldDeep.copy(alpha = 0.30f),
            Color.Transparent,
          ),
          center = Offset(size.width * 0.5f, size.height * 0.46f),
          radius = size.maxDimension * 0.55f,
        ),
      )
    }

    // Hero King & Queen artwork with true alpha feather below piece bases so no seam appears
    Image(
      painter = painterResource(id = R.drawable.img_loading_hero),
      contentDescription = "King and Queen pieces",
      contentScale = ContentScale.Crop,
      alignment = Alignment.TopCenter,
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.78f)
        .align(Alignment.TopCenter)
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
          drawContent()
          drawRect(
            brush = Brush.verticalGradient(
              colorStops = arrayOf(
                0.0f to Color.Black,
                0.80f to Color.Black,
                0.91f to Color.Black.copy(alpha = 0.42f),
                1.0f to Color.Transparent,
              ),
            ),
            blendMode = BlendMode.DstIn,
          )
        },
    )

    // Drifting golden dust motes
    FloatingGoldMotes(modifier = Modifier.fillMaxSize(), count = 24)

    // Bottom loading block
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .fillMaxWidth()
        .widthIn(max = 420.dp)
        .padding(horizontal = 34.dp)
        .padding(bottom = 92.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      val percent = (progress.value * 100).toInt().coerceIn(0, 100)
      Text(
        text = "LOADING… $percent%",
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        letterSpacing = 1.8.sp,
        color = GoldBright,
      )

      BeveledGoldProgressBar(
        progress = progress.value,
        modifier = Modifier
          .fillMaxWidth()
          .height(22.dp),
      )

      Text(
        text = "“$tip”",
        fontFamily = BodyFontFamily,
        fontStyle = FontStyle.Italic,
        fontSize = 13.sp,
        color = Color(0xFFBBDAD6),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 6.dp),
      )
    }
  }
}

@Composable
private fun BeveledGoldProgressBar(
  progress: Float,
  modifier: Modifier = Modifier,
) {
  val clamped = progress.coerceIn(0f, 1f)
  val pill = RoundedCornerShape(50)
  val shimmerTransition = rememberInfiniteTransition(label = "bar_shimmer")
  val sheenOffset by shimmerTransition.animateFloat(
    initialValue = -0.3f,
    targetValue = 1.3f,
    animationSpec = infiniteRepeatable(
      animation = tween(1300, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "bar_sheen",
  )

  Box(
    modifier = modifier
      .clip(pill)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(MahoganyDark, MahoganyMid, MahoganyDark),
        ),
      )
      .border(
        width = 2.dp,
        brush = Brush.verticalGradient(
          colors = listOf(GoldRich.copy(alpha = 0.85f), MahoganyLight, MahoganyDark),
        ),
        shape = pill,
      )
      .padding(3.dp),
  ) {
    if (clamped > 0f) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .fillMaxWidth(clamped)
          .clip(pill)
          .background(
            brush = Brush.verticalGradient(
              colors = listOf(GoldBright, GoldRich, GoldDeep),
            ),
          )
          .drawWithContent {
            drawContent()
            val x = sheenOffset * size.width
            drawRect(
              brush = Brush.linearGradient(
                colors = listOf(
                  Color.Transparent,
                  Color.White.copy(alpha = 0.55f),
                  Color.Transparent,
                ),
                start = Offset(x - 36f, 0f),
                end = Offset(x + 36f, size.height),
              ),
            )
          },
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.38f)
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .clip(pill)
            .background(Color.White.copy(alpha = 0.36f)),
        )
      }
    }
  }
}
