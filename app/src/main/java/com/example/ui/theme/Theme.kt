package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
  primary = PrimaryDark,
  secondary = SecondaryDark,
  tertiary = TertiaryDark,
  background = BackgroundDark,
  surface = SurfaceDark,
  onPrimary = PureWhite,
  onSecondary = PureWhite,
  onBackground = OffWhiteText,
  onSurface = OffWhiteText,
  surfaceVariant = DeepBrownSurface,
  onSurfaceVariant = OffWhiteText
)

private val LightColorScheme = lightColorScheme(
  primary = PrimaryLight,
  secondary = SecondaryLight,
  tertiary = TertiaryLight,
  background = BackgroundLight,
  surface = SurfaceLight,
  onPrimary = PureWhite,
  onSecondary = PureWhite,
  onBackground = OnBackgroundLight,
  onSurface = OnSurfaceLight,
  surfaceVariant = LightGreyBorder,
  onSurfaceVariant = DarkCharcoalText
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Force Savora Warm Kitchen theme by default (dynamic color false)
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
