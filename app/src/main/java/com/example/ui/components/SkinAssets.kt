package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.model.CardSkinOption
import com.example.model.TableFeltTheme

@DrawableRes
fun CardSkinOption.drawableRes(): Int = when (this) {
    CardSkinOption.RED_BERET -> R.drawable.skin_bobi_beret
    CardSkinOption.PEARL_FLAG -> R.drawable.skin_bobi_flag
    CardSkinOption.KANZU_MIC -> R.drawable.skin_bobi_rally
    CardSkinOption.GOLDEN_SMILE -> R.drawable.skin_bobi_smile
    CardSkinOption.VICTORY -> R.drawable.skin_bobi_victory
    CardSkinOption.OFFICIAL -> R.drawable.skin_bobi_poster
    CardSkinOption.CLASSIC_GOLD,
    CardSkinOption.UGANDA_CREST,
    CardSkinOption.ROYAL_BRASS -> R.drawable.img_card_back
}

data class TableThemeColors(
    val base: Color,
    val feltInner: Color,
    val centerGlow: Color,
    val edgeVignette: Color,
    val railColor: Color,
    val railHighlight: Color,
    val feltTintAlpha: Float
)

fun TableFeltTheme.colors(): TableThemeColors = when (this) {
    TableFeltTheme.EMERALD -> TableThemeColors(
        base = Color(0xFF062119),
        feltInner = Color(0xFF0C4835),
        centerGlow = Color(0x2A1A7A59),
        edgeVignette = Color(0x88041611),
        railColor = Color(0xFF422714),
        railHighlight = Color(0xFFE6B84C),
        feltTintAlpha = 0.9f
    )
    TableFeltTheme.CRIMSON -> TableThemeColors(
        base = Color(0xFF23080C),
        feltInner = Color(0xFF6B141D),
        centerGlow = Color(0x66A11F2D),
        edgeVignette = Color(0xAA170407),
        railColor = Color(0xFF2C130C),
        railHighlight = Color(0xFFF0C45C),
        feltTintAlpha = 0.25f
    )
    TableFeltTheme.MIDNIGHT -> TableThemeColors(
        base = Color(0xFF0B0E14),
        feltInner = Color(0xFF1A222E),
        centerGlow = Color(0x55303F54),
        edgeVignette = Color(0xBB05070A),
        railColor = Color(0xFF21262F),
        railHighlight = Color(0xFFD8B568),
        feltTintAlpha = 0.2f
    )
    TableFeltTheme.ROYAL_BLUE -> TableThemeColors(
        base = Color(0xFF07162E),
        feltInner = Color(0xFF103366),
        centerGlow = Color(0x661C519C),
        edgeVignette = Color(0xAA040D1C),
        railColor = Color(0xFF1B2436),
        railHighlight = Color(0xFFE8C97A),
        feltTintAlpha = 0.25f
    )
    TableFeltTheme.SAVANNAH_GOLD -> TableThemeColors(
        base = Color(0xFF24160A),
        feltInner = Color(0xFF5D3A1A),
        centerGlow = Color(0x66965E24),
        edgeVignette = Color(0xAA180E06),
        railColor = Color(0xFF3E2210),
        railHighlight = Color(0xFFF6D57E),
        feltTintAlpha = 0.22f
    )
    TableFeltTheme.KAMPALA_SUNSET -> TableThemeColors(
        base = Color(0xFF220E24),
        feltInner = Color(0xFF5C2141),
        centerGlow = Color(0x66943652),
        edgeVignette = Color(0xAA160818),
        railColor = Color(0xFF341825),
        railHighlight = Color(0xFFF2BE99),
        feltTintAlpha = 0.2f
    )
    TableFeltTheme.NILE_TEAL -> TableThemeColors(
        base = Color(0xFF051F24),
        feltInner = Color(0xFF0D4C54),
        centerGlow = Color(0x66177A85),
        edgeVignette = Color(0xAA031417),
        railColor = Color(0xFF203030),
        railHighlight = Color(0xFFE6C573),
        feltTintAlpha = 0.3f
    )
    TableFeltTheme.MAHOGANY -> TableThemeColors(
        base = Color(0xFF1E0F09),
        feltInner = Color(0xFF472518),
        centerGlow = Color(0x666E3924),
        edgeVignette = Color(0xB3120905),
        railColor = Color(0xFF2D160C),
        railHighlight = Color(0xFFE7B85A),
        feltTintAlpha = 0.18f
    )
}
