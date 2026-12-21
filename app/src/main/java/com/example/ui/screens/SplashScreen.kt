package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldEdge
import com.example.ui.theme.EmeraldGlow
import kotlinx.coroutines.delay

private enum class SplashStage {
  ROYAL_GAMES_LOGO,
  LOADING_BAR,
}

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
        fadeIn(tween(420)) togetherWith fadeOut(tween(420))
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
  val scale = remember { Animatable(0.92f) }

  LaunchedEffect(Unit) {
    alpha.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
  }
  LaunchedEffect(Unit) {
    scale.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_royal_games_logo),
      contentDescription = "Royal Games Logo",
      contentScale = ContentScale.Fit,
      modifier = Modifier
        .fillMaxWidth(0.76f)
        .scale(scale.value)
        .alpha(alpha.value),
    )
  }
}

@Composable
private fun EmeraldLoadingStage(
  onComplete: () -> Unit,
) {
  val progress = remember { Animatable(0.06f) }

  LaunchedEffect(Unit) {
    // Staged pacing feels like a real game asset loader
    progress.animateTo(0.38f, tween(durationMillis = 550, easing = FastOutSlowInEasing))
    progress.animateTo(0.76f, tween(durationMillis = 720, easing = LinearEasing))
    progress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
    delay(180L)
    onComplete()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            EmeraldEdge,
            EmeraldDeep,
            EmeraldEdge,
          ),
        ),
      ),
  ) {
    // Ambient emerald spotlight glow matching the hero artwork
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          brush = Brush.radialGradient(
            colors = listOf(
              EmeraldGlow.copy(alpha = 0.65f),
              EmeraldDeep.copy(alpha = 0.25f),
              Color.Transparent,
            ),
            center = Offset(540f, 1050f),
            radius = 900f,
          ),
        ),
    )

    // Cropped King & Queen hero art blended seamlessly at the bottom seam
    Image(
      painter = painterResource(id = R.drawable.img_loading_hero),
      contentDescription = "King and Queen pieces",
      contentScale = ContentScale.Crop,
      alignment = Alignment.TopCenter,
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight(0.68f)
        .align(Alignment.TopCenter)
        .drawWithContent {
          drawContent()
          // Smooth bottom fade into emerald background so there's zero hard edge
          drawRect(
            brush = Brush.verticalGradient(
              colors = listOf(
                Color.Transparent,
                Color.Transparent,
                EmeraldDeep.copy(alpha = 0.7f),
                EmeraldEdge,
              ),
              startY = size.height * 0.68f,
              endY = size.height,
            ),
          )
        },
    )

    // LOADING... text & glossy beveled green progress bar
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .fillMaxWidth()
        .widthIn(max = 420.dp)
        .padding(horizontal = 36.dp)
        .padding(bottom = 110.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = "LOADING...",
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        letterSpacing = 1.6.sp,
        color = Color.White,
      )

      GlossyWoodProgressBar(
        progress = progress.value,
        modifier = Modifier
          .fillMaxWidth()
          .height(22.dp),
      )

      Spacer(modifier = Modifier.height(4.dp))
    }
  }
}

@Composable
private fun GlossyWoodProgressBar(
  progress: Float,
  modifier: Modifier = Modifier,
) {
  val clamped = progress.coerceIn(0f, 1f)
  val outerShape = RoundedCornerShape(50)
  val innerShape = RoundedCornerShape(50)

  Box(
    modifier = modifier
      .clip(outerShape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            Color(0xFF3A1604),
            Color(0xFF5A2609),
            Color(0xFF2D1002),
          ),
        ),
      )
      .border(
        width = 2.dp,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color(0xFF8C451A),
            Color(0xFF3D1905),
          ),
        ),
        shape = outerShape,
      )
      .padding(3.dp),
  ) {
    if (clamped > 0f) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .fillMaxWidth(clamped)
          .clip(innerShape)
          .background(
            brush = Brush.verticalGradient(
              colors = listOf(
                Color(0xFF86FF4D),
                Color(0xFF31D618),
                Color(0xFF15940A),
              ),
            ),
          ),
      ) {
        // Glossy top highlight strip
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.42f)
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .clip(innerShape)
            .background(Color.White.copy(alpha = 0.34f)),
        )
      }
    }
  }
}
