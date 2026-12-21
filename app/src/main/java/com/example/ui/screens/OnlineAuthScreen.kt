package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.chess.Piece
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.online.attemptAutoSignIn
import com.example.online.onGoogleSignInClicked
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.RoyalEmeraldBackdrop
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldRich
import com.example.ui.theme.LossRed

@Composable
fun OnlineAuthScreen(
  onAuthSuccess: () -> Unit,
  onPlayOffline: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
  }

  RoyalEmeraldBackdrop(
    modifier = modifier,
    showParticles = true,
    spotlightYFraction = 0.28f,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 22.dp, vertical = 20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF07242B).copy(alpha = 0.94f),
        border = BorderStroke(
          width = 1.5.dp,
          brush = Brush.verticalGradient(listOf(GoldBright.copy(alpha = 0.8f), Color(0xFF214E53), GoldDeep)),
        ),
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 460.dp),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Box(
            modifier = Modifier
              .size(78.dp)
              .clip(CircleShape)
              .background(Color(0xFF0C343C))
              .border(
                width = 2.dp,
                brush = Brush.verticalGradient(listOf(GoldBright, GoldDeep)),
                shape = CircleShape,
              ),
            contentAlignment = Alignment.Center,
          ) {
            ChessPieceIcon(
              piece = Piece(PieceType.KING, PieceColor.WHITE),
              size = 52.dp,
            )
          }

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Online Multiplayer",
              style = MaterialTheme.typography.headlineMedium,
              color = GoldBright,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Challenge friends live with a room code or join open matches in the Royal lobby.",
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFFC2DCDA),
              textAlign = TextAlign.Center,
            )
          }

          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AuthFeatureRow(
              icon = { Icon(Icons.Filled.Public, null, tint = GoldBright, modifier = Modifier.size(18.dp)) },
              text = "Real-time moves & synchronized clocks",
            )
            AuthFeatureRow(
              icon = { Icon(Icons.Filled.Lock, null, tint = GoldBright, modifier = Modifier.size(18.dp)) },
              text = "Google Sign-In keeps every match secure",
            )
            AuthFeatureRow(
              icon = { Icon(Icons.Filled.WifiOff, null, tint = Color(0xFF8CC5BE), modifier = Modifier.size(18.dp)) },
              text = "Offline vs Computer & Pass & Play stay free of sign-in",
            )
          }

          errorText?.let { msg ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = LossRed.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, LossRed.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFFD3D3),
                modifier = Modifier.padding(12.dp),
                textAlign = TextAlign.Center,
              )
            }
          }

          Button(
            onClick = {
              isLoading = true
              errorText = null
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                  isLoading = false
                  onAuthSuccess()
                },
                onAuthError = { msg ->
                  isLoading = false
                  errorText = msg
                },
                scope = scope,
                onAuthCancelled = { reason ->
                  isLoading = false
                  if (!reason.isNullOrBlank()) {
                    errorText = "Sign-in cancelled: $reason"
                  }
                },
              )
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldRich,
              contentColor = Color(0xFF211403),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("google_sign_in_button"),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color(0xFF211403),
                strokeWidth = 2.dp,
              )
            } else {
              Text(
                text = "SIGN IN WITH GOOGLE",
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.9.sp,
              )
            }
          }

          OutlinedButton(
            onClick = onPlayOffline,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFF3A6A6E)),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("back_to_offline_button"),
          ) {
            Text(
              text = "Play Offline Instead",
              color = Color(0xFFBCE0DD),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: @Composable () -> Unit,
  text: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(Color(0xFF0E333B)),
      contentAlignment = Alignment.Center,
    ) {
      icon()
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = Color(0xFFD5E8E6),
    )
  }
}
