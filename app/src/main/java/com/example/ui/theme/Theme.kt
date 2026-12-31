package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.ui.components.NoirHankoSeal
import com.example.ui.components.NoirKanjiWatermark

// Exact [data-theme=soraix-dark] Japanese Dark · 黒 palette from soraix.vercel.app
private val SoraiXJapaneseDarkColorScheme = darkColorScheme(
    primary = JapaneseHanko,
    onPrimary = JapaneseInk,
    primaryContainer = Color(0xFF2B1016),
    onPrimaryContainer = Color(0xFFFFD8DE),
    secondary = JapaneseInk,
    onSecondary = JapaneseBg,
    secondaryContainer = Color(0xFF1B1B24),
    onSecondaryContainer = JapaneseInkDim,
    tertiary = JapaneseHankoBright,
    onTertiary = JapaneseInk,
    background = JapaneseBg,
    onBackground = JapaneseInk,
    surface = JapaneseSurface,
    onSurface = JapaneseInk,
    surfaceVariant = JapaneseRaised,
    onSurfaceVariant = JapaneseMuted,
    surfaceContainerLowest = JapaneseBgDeep,
    surfaceContainerLow = JapaneseSurface,
    surfaceContainer = JapaneseSurfaceSoft,
    surfaceContainerHigh = JapaneseRaised,
    surfaceContainerHighest = JapaneseHighest,
    outline = JapaneseOutline,
    outlineVariant = JapaneseLine,
    error = JapaneseHankoBright,
    onError = JapaneseInk,
)

// Exact :root dark palette from soraix.vercel.app
private val SoraiXDarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkOnAccent,
    primaryContainer = Color(0xFF282140),
    onPrimaryContainer = DarkAccentBright,
    secondary = DarkPink,
    onSecondary = DarkOnAccent,
    secondaryContainer = Color(0xFF312030),
    onSecondaryContainer = DarkPink,
    tertiary = DarkAccentBright,
    onTertiary = DarkOnAccent,
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkRaised,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = DarkBg,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkRaised,
    surfaceContainerHighest = DarkHighest,
    outline = DarkOutline,
    outlineVariant = DarkLine,
    error = Color(0xFFFB7185),
    onError = DarkBg,
)

// Exact [data-theme=dim] palette from soraix.vercel.app
private val SoraiXDimColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkOnAccent,
    primaryContainer = Color(0xFF2E2747),
    onPrimaryContainer = DarkAccentBright,
    secondary = DarkPink,
    onSecondary = DarkOnAccent,
    secondaryContainer = Color(0xFF38263A),
    onSecondaryContainer = DarkPink,
    tertiary = DarkAccentBright,
    onTertiary = DarkOnAccent,
    background = DimBg,
    onBackground = DarkText,
    surface = DimSurface,
    onSurface = DarkText,
    surfaceVariant = DimRaised,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = DimBg,
    surfaceContainerLow = DimSurface,
    surfaceContainer = DimSurface,
    surfaceContainerHigh = DimRaised,
    surfaceContainerHighest = DimHighest,
    outline = Color(0x28FFFFFF),
    outlineVariant = Color(0x14FFFFFF),
    error = Color(0xFFFB7185),
    onError = DimBg,
)

// Exact [data-theme=glass] palette from soraix.vercel.app
private val SoraiXGlassColorScheme = darkColorScheme(
    primary = GlassAccent,
    onPrimary = GlassOnAccent,
    primaryContainer = Color(0xFF1F304D),
    onPrimaryContainer = GlassAccentBright,
    secondary = GlassPink,
    onSecondary = GlassOnAccent,
    secondaryContainer = Color(0xFF282240),
    onSecondaryContainer = GlassPink,
    tertiary = GlassAccentBright,
    onTertiary = GlassOnAccent,
    background = GlassBg,
    onBackground = GlassText,
    surface = GlassSurface,
    onSurface = GlassText,
    surfaceVariant = GlassRaised,
    onSurfaceVariant = GlassMuted,
    surfaceContainerLowest = GlassBg,
    surfaceContainerLow = Color(0xFF0E141F),
    surfaceContainer = GlassSurface,
    surfaceContainerHigh = GlassRaised,
    surfaceContainerHighest = GlassHighest,
    outline = GlassOutline,
    outlineVariant = GlassLine,
    error = Color(0xFFFB7185),
    onError = GlassBg,
)

// Exact [data-theme=pearl] palette from soraix.vercel.app
private val SoraiXPearlColorScheme = darkColorScheme(
    primary = PearlAccent,
    onPrimary = GlassOnAccent,
    primaryContainer = Color(0xFF20334F),
    onPrimaryContainer = PearlAccentBright,
    secondary = PearlPink,
    onSecondary = GlassOnAccent,
    secondaryContainer = Color(0xFF2D2542),
    onSecondaryContainer = PearlPink,
    tertiary = PearlAccentBright,
    onTertiary = GlassOnAccent,
    background = PearlBg,
    onBackground = PearlInk,
    surface = PearlSurface,
    onSurface = PearlInk,
    surfaceVariant = PearlRaised,
    onSurfaceVariant = PearlMuted,
    surfaceContainerLowest = PearlBg,
    surfaceContainerLow = Color(0xFF101824),
    surfaceContainer = PearlSurface,
    surfaceContainerHigh = PearlRaised,
    surfaceContainerHighest = PearlHighest,
    outline = PearlOutline,
    outlineVariant = PearlLine,
    error = Color(0xFFFB7185),
    onError = PearlBg,
)

// Crisp architectural ink corners for soraix-dark
private val JapaneseShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(9.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

private val StandardShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val GlassShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

enum class ThemeMode(val label: String, val description: String) {
    JAPANESE_DARK("Japanese Dark · 黒", "Sumi obsidian ink with crimson hanko seal"),
    DARK("Midnight", "Obsidian black with lavender accent"),
    DIM("Dim", "Soft midnight slate with lavender accent"),
    GLASS("Glass", "Frosted navy glass with ice-blue glow"),
    PEARL("Pearl", "Pearl glass with sapphire & rose sheen"),
}

val LocalThemeMode = compositionLocalOf { ThemeMode.JAPANESE_DARK }
val LocalIsInPipMode = compositionLocalOf { false }

@Composable
fun SoraiXTheme(
    themeMode: ThemeMode = ThemeMode.JAPANESE_DARK,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (themeMode) {
        ThemeMode.JAPANESE_DARK -> SoraiXJapaneseDarkColorScheme
        ThemeMode.DARK -> SoraiXDarkColorScheme
        ThemeMode.DIM -> SoraiXDimColorScheme
        ThemeMode.GLASS -> SoraiXGlassColorScheme
        ThemeMode.PEARL -> SoraiXPearlColorScheme
    }
    val shapes = when (themeMode) {
        ThemeMode.JAPANESE_DARK -> JapaneseShapes
        ThemeMode.GLASS, ThemeMode.PEARL -> GlassShapes
        ThemeMode.DARK, ThemeMode.DIM -> StandardShapes
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    CompositionLocalProvider(LocalThemeMode provides themeMode) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SoraiXTypography,
            shapes = shapes,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorScheme.background),
            ) {
                when (themeMode) {
                    ThemeMode.JAPANESE_DARK -> {
                        // Subtle sumi-ink crimson vignette + washi dot grain + kanji seal watermark
                        Spacer(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithCache {
                                    val crimsonGlow = Brush.radialGradient(
                                        colors = listOf(JapaneseCrimsonGlow, Color.Transparent),
                                        center = Offset(size.width * 0.88f, size.height * 0.08f),
                                        radius = (size.maxDimension * 0.55f).coerceAtLeast(1f),
                                    )
                                    val vignetteBrush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x140E0E13),
                                            Color.Transparent,
                                            Color(0x40040406),
                                        ),
                                    )
                                    onDrawBehind {
                                        drawRect(brush = crimsonGlow)
                                        drawRect(brush = vignetteBrush)
                                    }
                                },
                        )
                        NoirKanjiWatermark(
                            alpha = 0.055f,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 10.dp)
                                .width(72.dp)
                                .height(252.dp),
                        )
                        NoirHankoSeal(
                            alpha = 0.075f,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 14.dp, bottom = 78.dp)
                                .size(64.dp),
                        )
                    }
                    ThemeMode.GLASS -> {
                        Spacer(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithCache {
                                    val glowA = Brush.radialGradient(
                                        colors = listOf(GlassGlowTopLeft, Color.Transparent),
                                        center = Offset(size.width * 0.12f, 0f),
                                        radius = (size.maxDimension * 0.65f).coerceAtLeast(1f),
                                    )
                                    val glowB = Brush.radialGradient(
                                        colors = listOf(GlassGlowRight, Color.Transparent),
                                        center = Offset(size.width * 1.0f, size.height * 0.30f),
                                        radius = (size.maxDimension * 0.62f).coerceAtLeast(1f),
                                    )
                                    onDrawBehind {
                                        drawRect(brush = glowA)
                                        drawRect(brush = glowB)
                                    }
                                },
                        )
                    }
                    ThemeMode.PEARL -> {
                        Spacer(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawWithCache {
                                    val glowA = Brush.radialGradient(
                                        colors = listOf(PearlGlowA, Color.Transparent),
                                        center = Offset(size.width * 0.15f, size.height * 0.05f),
                                        radius = (size.maxDimension * 0.62f).coerceAtLeast(1f),
                                    )
                                    val glowB = Brush.radialGradient(
                                        colors = listOf(PearlGlowB, Color.Transparent),
                                        center = Offset(size.width * 0.92f, size.height * 0.25f),
                                        radius = (size.maxDimension * 0.58f).coerceAtLeast(1f),
                                    )
                                    onDrawBehind {
                                        drawRect(brush = glowA)
                                        drawRect(brush = glowB)
                                    }
                                },
                        )
                    }
                    ThemeMode.DARK, ThemeMode.DIM -> Unit
                }
                content()
            }
        }
    }
}
