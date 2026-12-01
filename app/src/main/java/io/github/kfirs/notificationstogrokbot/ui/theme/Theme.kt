package io.github.kfirs.notificationstogrokbot.ui.theme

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

private val Ink = Color(0xFF1C1915)
private val InkSoft = Color(0xFF5E574C)
private val Paper = Color(0xFFF3EEE4)
private val PaperCard = Color(0xFFFFFBF5)
private val Copper = Color(0xFFB85C38)
private val CopperDark = Color(0xFF6E3018)
private val Moss = Color(0xFF1E6A45)
private val MossSoft = Color(0xFFD7E8DC)

private val LightColors = lightColorScheme(
    primary = Copper,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6D7C8),
    onPrimaryContainer = CopperDark,
    secondary = Moss,
    onSecondary = Color.White,
    secondaryContainer = MossSoft,
    onSecondaryContainer = Color(0xFF123D28),
    background = Paper,
    onBackground = Ink,
    surface = PaperCard,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEBE3D4),
    onSurfaceVariant = InkSoft,
    outline = Color(0xFFD5CCBC),
    error = Color(0xFF9C2F2F),
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE3A07A),
    onPrimary = Color(0xFF2C140C),
    primaryContainer = Color(0xFF5C2E1C),
    onPrimaryContainer = Color(0xFFFFE6D6),
    secondary = Color(0xFF8FBF9F),
    onSecondary = Color(0xFF0E2A1C),
    secondaryContainer = Color(0xFF1C3D2C),
    onSecondaryContainer = Color(0xFFD7E8DC),
    background = Color(0xFF12110F),
    onBackground = Color(0xFFF3EEE4),
    surface = Color(0xFF1C1A17),
    onSurface = Color(0xFFF3EEE4),
    surfaceVariant = Color(0xFF2A2622),
    onSurfaceVariant = Color(0xFFC9C0B2),
    outline = Color(0xFF6E675C),
    error = Color(0xFFE07A6A),
    onError = Color(0xFF2C0B08),
)

private val AppType = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp),
)

@Composable
fun NotificationsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppType,
        content = content,
    )
}
