package com.cynocor.cynobot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.cynocor.cynobot.data.ThemeMode

data class CynoPalette(
    val accent: Color,
    val accentSoft: Color,
    val text: Color,
    val muted: Color,
    val bg1: Color,
    val bg2: Color,
    val bg3: Color,
    val panel: Color,
    val glass: Color,
    val glassEdge: Color,
    val p1: Color,
    val p2: Color,
    val p3: Color
)

// Exact palette from cyno/web/shared/theme.css
val RedCynoPalette = CynoPalette(
    accent = Color(0xFFFF2A3C),
    accentSoft = Color(0xFFFF6B78),
    text = Color(0xFFFCECEF),
    muted = Color(0x99FCECEF),
    bg1 = Color(0xFF260508),
    bg2 = Color(0xFF120204),
    bg3 = Color(0xFF060102),
    panel = Color(0xCC1C080B),
    glass = Color(0x14FF2A3C),
    glassEdge = Color(0x40FF2A3C),
    p1 = Color(0xFFFF293D),
    p2 = Color(0xFFB8081A),
    p3 = Color(0xFFFFBDC2)
)

val BlueCynoPalette = CynoPalette(
    accent = Color(0xFF00E5FF),
    accentSoft = Color(0xFF70F1FF),
    text = Color(0xFFECEEF2),
    muted = Color(0x99ECEEF2),
    bg1 = Color(0xFF061427),
    bg2 = Color(0xFF030814),
    bg3 = Color(0xFF010308),
    panel = Color(0xCC060F1C),
    glass = Color(0x1400E5FF),
    glassEdge = Color(0x4000E5FF),
    p1 = Color(0xFF00E6FF),
    p2 = Color(0xFF006BD9),
    p3 = Color(0xFFC7F7FF)
)

val LocalCynoPalette = staticCompositionLocalOf { RedCynoPalette }

@Composable
fun CynobotTheme(
    mode: ThemeMode,
    content: @Composable () -> Unit
) {
    val palette = if (mode == ThemeMode.BLUE) BlueCynoPalette else RedCynoPalette
    val colorScheme = darkColorScheme(
        primary = palette.accent,
        secondary = palette.accentSoft,
        background = palette.bg3,
        surface = palette.bg2,
        surfaceVariant = palette.panel,
        onPrimary = Color.White,
        onBackground = palette.text,
        onSurface = palette.text,
        onSurfaceVariant = palette.muted
    )

    CompositionLocalProvider(LocalCynoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
