package com.winlator.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class WinPalette(
    val dark: Boolean,
    val accent: Color,
    val text: Color,
    val textSecondary: Color,
    val mica: Color,
    val card: Color,
    val stroke: Color,
    val hover: Color,
    val danger: Color,
    val onAccent: Color,
    val desktopText: Color,
)

val LocalPalette = staticCompositionLocalOf {
    WinPalette(
        dark = false,
        accent = Color(0xFF0067C0),
        text = Color(0xFF1A1A1A),
        textSecondary = Color(0xFF5C5C5C),
        mica = Color(0xF2F3F3F3),
        card = Color(0xFFFFFFFF),
        stroke = Color(0x14000000),
        hover = Color(0x0F000000),
        danger = Color(0xFFC42B1C),
        onAccent = Color.White,
        desktopText = Color.White,
    )
}

fun winPalette(dark: Boolean, accent: Color, highContrast: Boolean): WinPalette {
    return if (!dark) {
        WinPalette(
            dark = false,
            accent = accent,
            text = if (highContrast) Color.Black else Color(0xFF1A1A1A),
            textSecondary = if (highContrast) Color(0xFF1A1A1A) else Color(0xFF5C5C5C),
            mica = Color(0xF7F3F3F3),
            card = if (highContrast) Color.White else Color(0xFFFBFBFB),
            stroke = if (highContrast) Color.Black else Color(0x1A000000),
            hover = Color(0x14000000),
            danger = Color(0xFFC42B1C),
            onAccent = Color.White,
            desktopText = Color.White,
        )
    } else {
        WinPalette(
            dark = true,
            accent = accent,
            text = Color.White,
            textSecondary = Color.White.copy(alpha = if (highContrast) 0.92f else 0.72f),
            mica = Color(0xF02C2C2C),
            card = Color(0xFF2C2C2C),
            stroke = if (highContrast) Color.White else Color(0x1FFFFFFF),
            hover = Color(0x14FFFFFF),
            danger = Color(0xFFFF6B63),
            onAccent = Color.White,
            desktopText = Color.White,
        )
    }
}

@Composable
fun WinlatorTheme(
    dark: Boolean,
    accent: Color,
    highContrast: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = winPalette(dark, accent, highContrast)
    val scheme = if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            surface = palette.card,
            background = palette.mica,
            onSurface = palette.text,
            onBackground = palette.text,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            surface = palette.card,
            background = palette.mica,
            onSurface = palette.text,
            onBackground = palette.text,
        )
    }
    val type = Typography(
        bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, color = palette.text),
        bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, color = palette.text),
        titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 22.sp, color = palette.text),
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = type, content = content)
    }
}

@Composable
fun Wallpaper(id: Int, modifier: Modifier = Modifier) {
    val variant = ((id % 6) + 6) % 6
    Canvas(modifier) {
        val palettes = listOf(
            listOf(Color(0xFF0B3A86), Color(0xFF5B2A86), Color(0xFFE56BAA), Color(0xFF7EC8F0)),
            listOf(Color(0xFF3A1D6E), Color(0xFFE36B4A), Color(0xFFF2C14E), Color(0xFF7A3E9D)),
            listOf(Color(0xFF070B16), Color(0xFF13284A), Color(0xFF1E4D8C), Color(0xFF0E1A33)),
            listOf(Color(0xFF04241C), Color(0xFF0E6B5C), Color(0xFF1FA2A0), Color(0xFF08324A)),
            listOf(Color(0xFF123A5F), Color(0xFF1F6F8B), Color(0xFF8FCBD6), Color(0xFFE7F2F5)),
            listOf(Color(0xFF2A1048), Color(0xFF6A2BD6), Color(0xFF2E8CFF), Color(0xFF101426)),
        )
        val c = palettes[variant]
        drawRect(Brush.linearGradient(c, start = Offset.Zero, end = Offset(size.width, size.height)))
        drawCircle(c[2].copy(alpha = 0.45f), size.minDimension * 0.42f, Offset(size.width * 0.18f, size.height * 0.28f))
        drawCircle(c[3].copy(alpha = 0.35f), size.minDimension * 0.5f, Offset(size.width * 0.82f, size.height * 0.72f))
        drawCircle(Color.White.copy(alpha = 0.08f), size.minDimension * 0.28f, Offset(size.width * 0.55f, size.height * 0.22f))
    }
}

@Composable
fun WinMark(modifier: Modifier = Modifier, tint: Color = Color.White) {
    Canvas(modifier) {
        val gap = size.minDimension * 0.08f
        val cell = (size.minDimension - gap) / 2f
        val r = CornerRadius(cell * 0.18f, cell * 0.18f)
        val origins = listOf(
            Offset(0f, 0f),
            Offset(cell + gap, 0f),
            Offset(0f, cell + gap),
            Offset(cell + gap, cell + gap),
        )
        origins.forEach { drawRoundRect(tint, it, Size(cell, cell), r) }
    }
}

@Composable
fun WinMarkBox(sizeDp: Int = 28, tint: Color = Color.White) {
    Box(Modifier.size(sizeDp.dp)) { WinMark(Modifier.matchParentSize(), tint) }
}

fun Color.Companion.fromAccent(argb: Int) = Color(argb)

@Composable
fun SelectionFrame(selected: Boolean, accent: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier) { content() }
    if (selected) {
        Canvas(Modifier.size(0.dp)) {
            drawRoundRect(accent, style = Stroke(2f))
        }
    }
}
