package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = SleekLightBlue,
    primaryContainer = SleekBlue,
    onPrimary = SleekDarkNavy,
    secondary = SleekLightBlue,
    onSecondary = SleekDarkNavy,
    tertiary = SleekAlertRed,
    background = Color(0xFF0F172A), // Premium Slate Dark
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF8FAFC)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = SleekBlue, // Sleek deep blue
    primaryContainer = SleekLightBlue, // Light accent background
    onPrimary = Color.White,
    onPrimaryContainer = SleekDarkNavy,
    secondary = SleekCharcoal, // Slate dark titles
    onSecondary = Color.White,
    tertiary = SleekAlertRed, // Live Crimson Red
    background = SleekBackground, // Soft elegant blue-tint background
    onBackground = SleekCharcoal,
    surface = SleekCardBg,
    onSurface = SleekCharcoal
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Set false to preserve the customized Sleek interface design style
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
