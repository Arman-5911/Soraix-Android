package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ─── Exact soraix.vercel.app Japanese Dark ([data-theme=soraix-dark] · 黒) ────
val JapaneseBg = Color(0xFF07070A)
val JapaneseBgDeep = Color(0xFF040406)
val JapaneseSurface = Color(0xFF0E0E13)
val JapaneseSurfaceSoft = Color(0xFF121219)
val JapaneseRaised = Color(0xFF171720)
val JapaneseHighest = Color(0xFF1E1E29)
val JapaneseLine = Color(0x21F4F2EE)      // rgba(244, 242, 238, 0.13)
val JapaneseLineSoft = Color(0x14F4F2EE)  // rgba(244, 242, 238, 0.08)
val JapaneseOutline = Color(0x4DF4F2EE)   // rgba(244, 242, 238, 0.30)
val JapaneseInk = Color(0xFFF4F2EE)
val JapaneseInkDim = Color(0xFFD2D0D8)
val JapaneseMuted = Color(0xFFA6A4AE)
val JapaneseHanko = Color(0xFFD92638)
val JapaneseHankoBright = Color(0xFFEF3447)
val JapaneseHankoSoft = Color(0x26D92638) // rgba(217, 38, 56, 0.15)
val JapaneseHankoLine = Color(0x7AD92638) // rgba(217, 38, 56, 0.48)
val JapaneseCrimsonGlow = Color(0x22D92638)

// ─── Exact soraix.vercel.app Dark (:root) Theme ───────────────────────────────
val DarkBg = Color(0xFF0B0B10)
val DarkSurface = Color(0xFF13131B)
val DarkRaised = Color(0xFF1B1A25)
val DarkHighest = Color(0xFF242233)
val DarkLine = Color(0x14FFFFFF)
val DarkOutline = Color(0x28FFFFFF)
val DarkText = Color(0xFFEEEDF4)
val DarkMuted = Color(0xFF898895)
val DarkAccent = Color(0xFFB69AF5)
val DarkAccentBright = Color(0xFFC5ABFF)
val DarkOnAccent = Color(0xFF161020)
val DarkPink = Color(0xFFE9ABCB)

// ─── Exact soraix.vercel.app Dim ([data-theme=dim]) Theme ─────────────────────
val DimBg = Color(0xFF14141C)
val DimSurface = Color(0xFF1B1B26)
val DimRaised = Color(0xFF242331)
val DimHighest = Color(0xFF2D2C3D)

// ─── Exact soraix.vercel.app Glass ([data-theme=glass]) Theme ─────────────────
val GlassBg = Color(0xFF080B12)
val GlassSurface = Color(0xFF121823)
val GlassRaised = Color(0xFF1B2533)
val GlassHighest = Color(0xFF243245)
val GlassLine = Color(0x1FD9EAFF)
val GlassOutline = Color(0x2FD9EAFF)
val GlassText = Color(0xFFE5EDFF)
val GlassMuted = Color(0xFF9AA9BD)
val GlassAccent = Color(0xFF9EBCFF)
val GlassAccentBright = Color(0xFFD0DFFF)
val GlassOnAccent = Color(0xFF0C172B)
val GlassPink = Color(0xFFDAC0FF)
val GlassGlowTopLeft = Color(0x2B334B71)
val GlassGlowRight = Color(0x1C594279)

// ─── Exact soraix.vercel.app Pearl ([data-theme=pearl]) Theme ─────────────────
val PearlBg = Color(0xFF090D16)
val PearlSurface = Color(0xFF171E2B)
val PearlRaised = Color(0xFF222D3C)
val PearlHighest = Color(0xFF2C3A4E)
val PearlLine = Color(0x30A1C7ED)
val PearlOutline = Color(0x4DA1C7ED)
val PearlInk = Color(0xFFF2F6FF)
val PearlMuted = Color(0xFFC0D0E3)
val PearlAccent = Color(0xFF91B8FF)
val PearlAccentBright = Color(0xFFC2D7FF)
val PearlPink = Color(0xFFF1A9CF)
val PearlGlowA = Color(0x35618AC5)
val PearlGlowB = Color(0x2D765EAB)

// ─── Semantic accents shared across themes ────────────────────────────────────
val RatingAmber = Color(0xFFFBBF24)
val StatusEmerald = Color(0xFF34D399)
val StatusRose = Color(0xFFE9ABCB)
val SplashBg = Color(0xFF050507)

// Convenience aliases for existing components (theme-aware accents should prefer MaterialTheme.colorScheme)
val ElectricBlue = GlassAccent
val LuminousViolet = DarkAccent
