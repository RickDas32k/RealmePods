package app.realmepods.companion.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.realmepods.companion.data.AccentTheme

object RealmeColors {
    val Background = Color(0xFF000000)
    val SurfaceCard = Color(0xFF151519)
    val SurfaceElevated = Color(0xFF1E1E24)
    val SurfaceGlass = Color(0xD916161B)
    val RimBorder = Color(0x1EFFFFFF)
    val RimHighlight = Color(0x33FFFFFF)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF9898A1)
    val TextTertiary = Color(0xFF6B6B74)
    val Divider = Color(0x14FFFFFF)
    val ChargingAmber = Color(0xFFFFD60A)
    val DangerRed = Color(0xFFFF453A)
    val SuccessGreen = Color(0xFF30D158)
}

val LocalAccentColor = staticCompositionLocalOf { Color(0xFF1469ED) }

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp,
        color = RealmeColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
        color = RealmeColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        color = RealmeColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = RealmeColors.TextSecondary,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = RealmeColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = RealmeColors.TextTertiary
    )
)

@Composable
fun RealmePodsTheme(
    accentTheme: AccentTheme = AccentTheme.ONEPODS_BLUE,
    content: @Composable () -> Unit
) {
    val accent = Color(accentTheme.colorHex)
    val onAccent = if (accentTheme == AccentTheme.REALME_GOLD) Color(0xFF111111) else Color.White
    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        background = RealmeColors.Background,
        surface = RealmeColors.SurfaceCard,
        surfaceVariant = RealmeColors.SurfaceElevated,
        onBackground = RealmeColors.TextPrimary,
        onSurface = RealmeColors.TextPrimary,
        onSurfaceVariant = RealmeColors.TextSecondary,
        error = RealmeColors.DangerRed
    )
    CompositionLocalProvider(LocalAccentColor provides accent) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
