package com.example.game.ceramic

import androidx.compose.ui.graphics.Color

/**
 * 4 authentic glossy Ceramic Tile Carrom palettes.
 * Default TEAL_PURPLE faithfully captures the dark teal-green ceramic board,
 * crisp white painted markings, heavy teak wooden rails, and giant purple hollow ring striker.
 */
object CeramicThemes {
    val all: List<CeramicTheme> = listOf(
        CeramicTheme(
            id = CeramicThemeId.TEAL_PURPLE,
            bgTop = Color(0xFF0A2429),
            bgMid = Color(0xFF0E3439),
            bgBottom = Color(0xFF061619),
            tileLight = Color(0xFF21868A),
            tileMid = Color(0xFF136266),
            tileDark = Color(0xFF093A3F),
            railHighlight = Color(0xFFA66134),
            railMid = Color(0xFF7B4121),
            railDark = Color(0xFF421F0D),
            bracketColor = Color(0xFFD9A94F),
            lineColor = Color(0xFFEAF6F5),
            ringHighlight = Color(0xFFD18CFF),
            ringBody = Color(0xFF8E24AA),
            ringShadow = Color(0xFF450E58),
            sliderTrackTop = Color(0xFF2E1408),
            sliderTrackBottom = Color(0xFF5A2F17),
            hudAccent = Color(0xFFD18CFF)
        ),
        CeramicTheme(
            id = CeramicThemeId.EMERALD_BLUE,
            bgTop = Color(0xFF08241C),
            bgMid = Color(0xFF0C3629),
            bgBottom = Color(0xFF051510),
            tileLight = Color(0xFF1B8A6B),
            tileMid = Color(0xFF10644D),
            tileDark = Color(0xFF083A2C),
            railHighlight = Color(0xFF8C5A3B),
            railMid = Color(0xFF5E3923),
            railDark = Color(0xFF331C0F),
            bracketColor = Color(0xFFC8D3DF),
            lineColor = Color(0xFFF0FAF6),
            ringHighlight = Color(0xFF7AD7FF),
            ringBody = Color(0xFF1565C0),
            ringShadow = Color(0xFF0A2E66),
            sliderTrackTop = Color(0xFF21120A),
            sliderTrackBottom = Color(0xFF4B2B18),
            hudAccent = Color(0xFF64B5F6)
        ),
        CeramicTheme(
            id = CeramicThemeId.SLATE_RUBY,
            bgTop = Color(0xFF141B22),
            bgMid = Color(0xFF1E2933),
            bgBottom = Color(0xFF0B1015),
            tileLight = Color(0xFF4B6275),
            tileMid = Color(0xFF334656),
            tileDark = Color(0xFF1E2B36),
            railHighlight = Color(0xFF9C5331),
            railMid = Color(0xFF6D361D),
            railDark = Color(0xFF3A1A0C),
            bracketColor = Color(0xFFE0B45B),
            lineColor = Color(0xFFF2F6FA),
            ringHighlight = Color(0xFFFF7A8A),
            ringBody = Color(0xFFC62828),
            ringShadow = Color(0xFF640D11),
            sliderTrackTop = Color(0xFF2A140B),
            sliderTrackBottom = Color(0xFF552A16),
            hudAccent = Color(0xFFFF6E7E)
        ),
        CeramicTheme(
            id = CeramicThemeId.INDIGO_GOLD,
            bgTop = Color(0xFF0B1330),
            bgMid = Color(0xFF12214E),
            bgBottom = Color(0xFF060A1B),
            tileLight = Color(0xFF2F4E94),
            tileMid = Color(0xFF1D356B),
            tileDark = Color(0xFF101F42),
            railHighlight = Color(0xFF8A4435),
            railMid = Color(0xFF5F2B20),
            railDark = Color(0xFF33140E),
            bracketColor = Color(0xFFFFD54F),
            lineColor = Color(0xFFEBF2FF),
            ringHighlight = Color(0xFFFFF08A),
            ringBody = Color(0xFFE59B12),
            ringShadow = Color(0xFF7D4A00),
            sliderTrackTop = Color(0xFF29110B),
            sliderTrackBottom = Color(0xFF52231A),
            hudAccent = Color(0xFFFFD54F)
        )
    )

    fun byId(id: CeramicThemeId): CeramicTheme =
        all.firstOrNull { it.id == id } ?: all.first()
}
