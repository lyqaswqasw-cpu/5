package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LoopColorScheme =
  darkColorScheme(
    primary = PrimaryPurple,
    secondary = SoftPurple,
    tertiary = Lavender,
    background = DeepBlack,
    surface = SurfaceCard,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = DeepBlack,
    onBackground = TextPrimary,
    onSurface = TextPrimary
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force purple dark mode for Loop experience
  dynamicColor: Boolean = false, // Disable dynamic colors to keep original look
  content: @Composable () -> Unit,
) {
  val colorScheme = LoopColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
