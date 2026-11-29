package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class VolleyPulseExtendedColors(
  val cardBackground: Color,
  val cardElevated: Color,
  val borderSubtle: Color,
  val success: Color,
  val successSoft: Color,
  val info: Color,
  val infoSoft: Color,
  val warning: Color,
  val warningSoft: Color,
  val danger: Color,
  val dangerSoft: Color,
  val textSecondary: Color,
  val textMuted: Color,
)

val LocalVolleyPulseColors = staticCompositionLocalOf {
  VolleyPulseExtendedColors(
    cardBackground = PulseCardDark,
    cardElevated = PulseCardElevatedDark,
    borderSubtle = PulseBorderDark,
    success = PulseGreen,
    successSoft = PulseGreenSoft,
    info = PulseBlue,
    infoSoft = PulseBlueSoft,
    warning = PulseAmber,
    warningSoft = PulseAmberSoft,
    danger = PulseRed,
    dangerSoft = PulseRedSoft,
    textSecondary = PulseTextSecondaryDark,
    textMuted = PulseTextMutedDark,
  )
}

private val VolleyDarkColorScheme = darkColorScheme(
  primary = PulseGreen,
  onPrimary = PulseBackgroundDark,
  primaryContainer = PulseGreenSoft,
  onPrimaryContainer = PulseGreen,
  secondary = PulseBlue,
  onSecondary = Color.White,
  secondaryContainer = PulseBlueSoft,
  onSecondaryContainer = PulseBlue,
  tertiary = PulseAmber,
  onTertiary = PulseBackgroundDark,
  tertiaryContainer = PulseAmberSoft,
  onTertiaryContainer = PulseAmber,
  background = PulseBackgroundDark,
  onBackground = PulseTextPrimaryDark,
  surface = PulseSurfaceDark,
  onSurface = PulseTextPrimaryDark,
  surfaceVariant = PulseCardDark,
  onSurfaceVariant = PulseTextSecondaryDark,
  outline = PulseBorderDark,
  error = PulseRed,
  onError = Color.White,
  errorContainer = PulseRedSoft,
  onErrorContainer = PulseRed,
)

private val VolleyLightColorScheme = lightColorScheme(
  primary = PulseGreenDark,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFD1FAE5),
  onPrimaryContainer = Color(0xFF065F46),
  secondary = PulseBlueDark,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFDBEAFE),
  onSecondaryContainer = Color(0xFF1E40AF),
  tertiary = Color(0xFFD97706),
  onTertiary = Color.White,
  tertiaryContainer = Color(0xFFFEF3C7),
  onTertiaryContainer = Color(0xFF92400E),
  background = PulseBackgroundLight,
  onBackground = PulseTextPrimaryLight,
  surface = PulseSurfaceLight,
  onSurface = PulseTextPrimaryLight,
  surfaceVariant = PulseCardLight,
  onSurfaceVariant = PulseTextSecondaryLight,
  outline = PulseBorderLight,
  error = PulseRed,
  onError = Color.White,
  errorContainer = Color(0xFFFEE2E2),
  onErrorContainer = Color(0xFF991B1B),
)

private val VolleyPulseShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VolleyPulseTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) VolleyDarkColorScheme else VolleyLightColorScheme
  val extendedColors = if (darkTheme) {
    VolleyPulseExtendedColors(
      cardBackground = PulseCardDark,
      cardElevated = PulseCardElevatedDark,
      borderSubtle = PulseBorderDark,
      success = PulseGreen,
      successSoft = PulseGreenSoft,
      info = PulseBlue,
      infoSoft = PulseBlueSoft,
      warning = PulseAmber,
      warningSoft = PulseAmberSoft,
      danger = PulseRed,
      dangerSoft = PulseRedSoft,
      textSecondary = PulseTextSecondaryDark,
      textMuted = PulseTextMutedDark,
    )
  } else {
    VolleyPulseExtendedColors(
      cardBackground = Color.White,
      cardElevated = PulseCardLight,
      borderSubtle = PulseBorderLight,
      success = PulseGreenDark,
      successSoft = Color(0xFFD1FAE5),
      info = PulseBlueDark,
      infoSoft = Color(0xFFDBEAFE),
      warning = Color(0xFFD97706),
      warningSoft = Color(0xFFFEF3C7),
      danger = PulseRed,
      dangerSoft = Color(0xFFFEE2E2),
      textSecondary = PulseTextSecondaryLight,
      textMuted = PulseTextMutedLight,
    )
  }

  CompositionLocalProvider(LocalVolleyPulseColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = VolleyPulseTypography,
      shapes = VolleyPulseShapes,
      content = content,
    )
  }
}

object VolleyTheme {
  val colors: VolleyPulseExtendedColors
    @Composable get() = LocalVolleyPulseColors.current
}
