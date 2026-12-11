package com.voxdrive.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val NightBlue = Color(0xFF0A1428)
val DeepBlack = Color(0xFF050B16)
val ElectricBlue = Color(0xFF2E7BFF)
val Turquoise = Color(0xFF22D3EE)
val OffWhite = Color(0xFFE8EEF9)

private val DarkColors = darkColorScheme(
    primary = ElectricBlue,
    secondary = Turquoise,
    background = NightBlue,
    surface = NightBlue,
    onPrimary = Color.White,
    onSecondary = DeepBlack,
    onBackground = OffWhite,
    onSurface = OffWhite,
    error = Color(0xFFFF5C5C),
)

private val LightColors = lightColorScheme(
    primary = ElectricBlue,
    secondary = Turquoise,
    background = Color(0xFFF5F8FF),
    surface = Color(0xFFF5F8FF),
    onPrimary = Color.White,
    onBackground = DeepBlack,
    onSurface = DeepBlack,
)

val VoxTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp),
)

@Composable
fun VoxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = VoxTypography,
        content = content,
    )
}
