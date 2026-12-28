package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.example.data.model.SessionType
import com.example.ui.scenery.Place
import com.example.ui.scenery.lightOver
import com.example.ui.scenery.placeColors
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.buildDarkColorScheme
import com.example.ui.theme.buildLightColorScheme
import com.example.ui.theme.contrast
import com.example.ui.theme.softColors
import org.junit.Assert.assertTrue
import org.junit.Test

/** Text on glass and directly in the light has to reach WCAG AA (4.5:1) in every palette, mode, phase and landscape. */
class ThemeContrastTest {
    @Test
    fun textIsReadableEverywhere() {
        val problems = mutableListOf<String>()
        for (palette in AppThemePalette.entries) for (dark in listOf(false, true)) for (phase in SessionType.entries) for (place in Place.entries) {
            val soft = softColors(palette, dark)
            val scheme = if (dark) buildDarkColorScheme(palette) else buildLightColorScheme(palette)
            val top = lerp(soft.base, soft.lightOver(place, phase), soft.wash)
            val bottom = lerp(soft.base, soft.shade, soft.shadow)
            val backgrounds = mapOf(
                "in the light" to top,
                "on lit glass" to soft.glassTop.compositeOver(top),
                "in the shade" to bottom,
                "on shaded glass" to soft.glassTop.compositeOver(bottom)
            ) + soft.placeColors(place).all.flatMapIndexed { i, land ->
                listOf("on land $i" to land, "on glass over land $i" to soft.glassTop.compositeOver(land))
            }
            val texts: Map<String, Color> = mapOf(
                "onSurface" to scheme.onSurface,
                "onSurfaceVariant" to scheme.onSurfaceVariant,
                "primary" to scheme.primary,
                "secondary" to scheme.secondary,
                "tertiary" to scheme.tertiary
            )
            for ((where, background) in backgrounds) for ((name, text) in texts) {
                val ratio = contrast(text, background)
                if (ratio < 4.5f) problems += "$palette dark=$dark $phase $place: $name $where is $ratio"
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
