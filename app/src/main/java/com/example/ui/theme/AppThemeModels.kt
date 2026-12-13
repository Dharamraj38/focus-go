package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppThemeMode(
    val displayName: String,
    val description: String,
    val icon: ImageVector
) {
    SYSTEM("System", "Follows device mode", Icons.Default.BrightnessAuto),
    LIGHT("Pure Light", "Crisp, airy & bright", Icons.Default.LightMode),
    DARK("Deep Dark", "Minimal glare & OLED", Icons.Default.DarkMode)
}

enum class AppThemePalette(
    val displayName: String,
    val subtitle: String,
    val primaryColor: Color,
    val primaryLight: Color,
    val primaryDark: Color,
    val secondaryColor: Color, // Break color
    val secondaryLight: Color,
    val tertiaryColor: Color,  // Long break color
    val tertiaryLight: Color,
    val lightBg: Color,
    val lightSurface: Color,
    val darkBg: Color,
    val darkSurface: Color,
    val previewColors: List<Color>
) {
    CRIMSON_FOCUS(
        displayName = "Soft Peach",
        subtitle = "Warm peach with mint, butter, sky & lilac",
        primaryColor = Color(0xFFB93A14),
        primaryLight = Color(0xFFFF8F66),
        primaryDark = Color(0xFFBF360C),
        secondaryColor = Color(0xFF1B6B45),
        secondaryLight = Color(0xFF7FDDB0),
        tertiaryColor = Color(0xFF245E96),
        tertiaryLight = Color(0xFF8CC8F5),
        lightBg = Color(0xFFFDFBF7),
        lightSurface = Color(0xFFFFFFFF),
        darkBg = Color(0xFF16141F),
        darkSurface = Color(0xFF211E2C),
        previewColors = listOf(Color(0xFFE64A19), Color(0xFFFF7043), Color(0xFF00796B))
    ),
    NORDIC_FOREST(
        displayName = "Nordic Forest",
        subtitle = "Calm grounding pine, sage green & natural moss",
        primaryColor = Color(0xFF2E7D32),
        primaryLight = Color(0xFF4CAF50),
        primaryDark = Color(0xFF1B5E20),
        secondaryColor = Color(0xFF00838F),
        secondaryLight = Color(0xFF26C6DA),
        tertiaryColor = Color(0xFF558B2F),
        tertiaryLight = Color(0xFF8BC34A),
        lightBg = Color(0xFFF6FAF6),
        lightSurface = Color(0xFFFFFFFF),
        darkBg = Color(0xFF101511),
        darkSurface = Color(0xFF18201A),
        previewColors = listOf(Color(0xFF2E7D32), Color(0xFF4CAF50), Color(0xFF00838F))
    ),
    MIDNIGHT_INDIGO(
        displayName = "Midnight Indigo",
        subtitle = "Electric violet, deep indigo & cyber lavender",
        primaryColor = Color(0xFF6200EE),
        primaryLight = Color(0xFF7C4DFF),
        primaryDark = Color(0xFF3700B3),
        secondaryColor = Color(0xFF00B0FF),
        secondaryLight = Color(0xFF40C4FF),
        tertiaryColor = Color(0xFF00BFA5),
        tertiaryLight = Color(0xFF1DE9B6),
        lightBg = Color(0xFFF8F7FC),
        lightSurface = Color(0xFFFFFFFF),
        darkBg = Color(0xFF121019),
        darkSurface = Color(0xFF1A1826),
        previewColors = listOf(Color(0xFF6200EE), Color(0xFF7C4DFF), Color(0xFF00B0FF))
    ),
    OCEAN_BREEZE(
        displayName = "Ocean Breeze",
        subtitle = "Crisp deep azure, aquamarine & coastal surf",
        primaryColor = Color(0xFF0277BD),
        primaryLight = Color(0xFF03A9F4),
        primaryDark = Color(0xFF01579B),
        secondaryColor = Color(0xFF00897B),
        secondaryLight = Color(0xFF4DB6AC),
        tertiaryColor = Color(0xFF7B1FA2),
        tertiaryLight = Color(0xFFAB47BC),
        lightBg = Color(0xFFF5FAFC),
        lightSurface = Color(0xFFFFFFFF),
        darkBg = Color(0xFF0E151A),
        darkSurface = Color(0xFF152028),
        previewColors = listOf(Color(0xFF0277BD), Color(0xFF03A9F4), Color(0xFF00897B))
    ),
    SUNSET_AMBER(
        displayName = "Sunset Amber",
        subtitle = "Cozy honey amber, coffeehouse cinnamon & cream",
        primaryColor = Color(0xFFD84315),
        primaryLight = Color(0xFFFF9800),
        primaryDark = Color(0xFFBF360C),
        secondaryColor = Color(0xFF6D4C41),
        secondaryLight = Color(0xFF8D6E63),
        tertiaryColor = Color(0xFFF57C00),
        tertiaryLight = Color(0xFFFFB74D),
        lightBg = Color(0xFFFCF8F2),
        lightSurface = Color(0xFFFFFFFF),
        darkBg = Color(0xFF17130F),
        darkSurface = Color(0xFF221C16),
        previewColors = listOf(Color(0xFFD84315), Color(0xFFFF9800), Color(0xFF6D4C41))
    ),
    ZEN_SLATE(
        displayName = "Zen Minimal",
        subtitle = "Hyper-clean slate, high-contrast monochrome & paper",
        primaryColor = Color(0xFF37474F),
        primaryLight = Color(0xFF607D8B),
        primaryDark = Color(0xFF212121),
        secondaryColor = Color(0xFF455A64),
        secondaryLight = Color(0xFF78909C),
        tertiaryColor = Color(0xFF546E7A),
        tertiaryLight = Color(0xFF90A4AE),
        lightBg = Color(0xFFF8F9FA),
        lightSurface = Color(0xFFFFFFFF),
        darkBg = Color(0xFF101214),
        darkSurface = Color(0xFF1A1D20),
        previewColors = listOf(Color(0xFF263238), Color(0xFF546E7A), Color(0xFF90A4AE))
    )
}
