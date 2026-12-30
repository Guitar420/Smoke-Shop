package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand Core: Deep Forest Teal & Warm Ivory Ledger
val ForestTeal = Color(0xFF0F3D3E)
val ForestTealDark = Color(0xFF092A2B)
val ForestPine = Color(0xFF1E605B)
val MintBright = Color(0xFF6EE7B7)
val MintSoft = Color(0xFFD5ECE6)
val SageSurface = Color(0xFFE5F0EC)

// Holiday 1.5x Accent: Burnished Amber Gold
val HolidayAmber = Color(0xFFB4690E)
val HolidayAmberBright = Color(0xFFFBBF24)
val HolidayCream = Color(0xFFFEF3C7)
val HolidayOnCream = Color(0xFF4A2800)

// Neutrals (Light)
val PorcelainBg = Color(0xFFF4F6F4)
val SurfaceCard = Color(0xFFFFFFFF)
val SurfaceSubtle = Color(0xFFECF0EC)
val InkPrimary = Color(0xFF102020)
val InkSecondary = Color(0xFF485A59)
val HairlineOutline = Color(0xFFD6DFDA)
val HairlineVariant = Color(0xFFE5ECE8)

// Neutrals (Dark)
val NightBg = Color(0xFF0B1313)
val NightCard = Color(0xFF132020)
val NightSurfaceHigh = Color(0xFF1B2B2B)
val NightInk = Color(0xFFECF3F1)
val NightInkMuted = Color(0xFF9EB3AE)
val NightOutline = Color(0xFF283C3B)

// Semantic
val SuccessGreen = Color(0xFF127A4E)
val SuccessContainer = Color(0xFFD6F2E4)
val ErrorCrimson = Color(0xFFB42318)
val ErrorContainer = Color(0xFFFEE4E2)
val ErrorDark = Color(0xFFF97066)
val ErrorDarkContainer = Color(0xFF4D1815)

// Store Slot Accent Trio
val Store1Accent = Color(0xFF0F3D3E)
val Store1Container = Color(0xFFD5ECE6)
val Store2Accent = Color(0xFF234E70)
val Store2Container = Color(0xFFDCE9F5)
val Store3Accent = Color(0xFF8C4A27)
val Store3Container = Color(0xFFF6E2D5)

fun storeAccentColor(slotIndex: Int, isDark: Boolean): Color = when (slotIndex) {
    1 -> if (isDark) Color(0xFF93C5FD) else Store2Accent
    2 -> if (isDark) Color(0xFFFDBA74) else Store3Accent
    else -> if (isDark) MintBright else Store1Accent
}

fun storeContainerColor(slotIndex: Int, isDark: Boolean): Color = when (slotIndex) {
    1 -> if (isDark) Color(0xFF162C42) else Store2Container
    2 -> if (isDark) Color(0xFF3A2215) else Store3Container
    else -> if (isDark) Color(0xFF123434) else Store1Container
}
