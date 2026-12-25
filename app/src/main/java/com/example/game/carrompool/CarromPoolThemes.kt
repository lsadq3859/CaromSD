package com.example.game.carrompool

import androidx.compose.ui.graphics.Color

/**
 * Five original visual themes inspired by the 5 attached reference images
 * (Purple, Crimson Red, Royal Blue, Emerald Teal) plus the requested Imperial Gold theme.
 * All graphics and color palettes are procedurally rendered in Compose without copying
 * any copyrighted logos or proprietary raster artwork.
 */
data class CarromPoolTheme(
    val id: CpThemeId,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val woodLight: Color,
    val woodMid: Color,
    val woodDark: Color,
    val woodGrain: Color,
    val frameOuter: Color,
    val frameAccent: Color,
    val frameCornerCap: Color,
    val frameInnerShadow: Color,
    val lineInk: Color,
    val baselineCircleFill: Color,
    val baselineCircleStroke: Color,
    val sliderWoodStart: Color,
    val sliderWoodEnd: Color,
    val sliderTrim: Color,
    val hudBadgeAccent: Color,
    val pocketRingColor: Color,
    val strikerDesign: CpStrikerDesign,
    val centerOrnament: CpCenterOrnament,
    val frameStyle: CpFrameStyle,
    val arrowStyle: CpArrowStyle
)

object CarromPoolThemes {

    val purple = CarromPoolTheme(
        id = CpThemeId.PURPLE,
        bgTop = Color(0xFF430A52),
        bgMid = Color(0xFF5F1172),
        bgBottom = Color(0xFF33063E),
        woodLight = Color(0xFFDFBC87),
        woodMid = Color(0xFFC99D62),
        woodDark = Color(0xFFA97B44),
        woodGrain = Color(0xFF7D5325),
        frameOuter = Color(0xFF4D1A5B),
        frameAccent = Color(0xFF83339C),
        frameCornerCap = Color(0xFFFFC107),
        frameInnerShadow = Color(0xFF280B30),
        lineInk = Color(0xFFB57C3F),
        baselineCircleFill = Color(0xFFE0A538),
        baselineCircleStroke = Color(0xFFAA712C),
        sliderWoodStart = Color(0xFFCE9D64),
        sliderWoodEnd = Color(0xFF9F6E39),
        sliderTrim = Color(0xFF4F1A5F),
        hudBadgeAccent = Color(0xFFFFD54F),
        pocketRingColor = Color(0xFF2D1433),
        strikerDesign = CpStrikerDesign.WHITE_RED_STAR,
        centerOrnament = CpCenterOrnament.TRIANGLE_RING,
        frameStyle = CpFrameStyle.GOLD_CAPS_DARK_RAIL,
        arrowStyle = CpArrowStyle.NONE
    )

    val red = CarromPoolTheme(
        id = CpThemeId.RED,
        bgTop = Color(0xFF5E0B10),
        bgMid = Color(0xFF8B1419),
        bgBottom = Color(0xFF490609),
        woodLight = Color(0xFFE8C9A1),
        woodMid = Color(0xFFD6AE7F),
        woodDark = Color(0xFFB88856),
        woodGrain = Color(0xFF8C5A2C),
        frameOuter = Color(0xFF4E0E10),
        frameAccent = Color(0xFF26A9E0),
        frameCornerCap = Color(0xFF4FC3F7),
        frameInnerShadow = Color(0xFF2A0809),
        lineInk = Color(0xFFC85F32),
        baselineCircleFill = Color(0xFFE56031),
        baselineCircleStroke = Color(0xFFA93C1A),
        sliderWoodStart = Color(0xFFD9AE7E),
        sliderWoodEnd = Color(0xFFAB7849),
        sliderTrim = Color(0xFF6B1115),
        hudBadgeAccent = Color(0xFFFFD54F),
        pocketRingColor = Color(0xFF2A0E0E),
        strikerDesign = CpStrikerDesign.MANDALA_CRIMSON,
        centerOrnament = CpCenterOrnament.LATTICE_WEB,
        frameStyle = CpFrameStyle.TRICOLOR_SPORT,
        arrowStyle = CpArrowStyle.OUTWARD_THIN
    )

    val blue = CarromPoolTheme(
        id = CpThemeId.BLUE,
        bgTop = Color(0xFF0E2C75),
        bgMid = Color(0xFF1951B8),
        bgBottom = Color(0xFF0C235E),
        woodLight = Color(0xFFD4BA84),
        woodMid = Color(0xFFBE9F63),
        woodDark = Color(0xFF9E7F47),
        woodGrain = Color(0xFF6E5326),
        frameOuter = Color(0xFF164A9E),
        frameAccent = Color(0xFF64B5F6),
        frameCornerCap = Color(0xFFF3DFAF),
        frameInnerShadow = Color(0xFF0B2552),
        lineInk = Color(0xFF8E6334),
        baselineCircleFill = Color(0xFFCF7626),
        baselineCircleStroke = Color(0xFF854918),
        sliderWoodStart = Color(0xFFCDB179),
        sliderWoodEnd = Color(0xFF9E7F47),
        sliderTrim = Color(0xFF2979D9),
        hudBadgeAccent = Color(0xFFFFD54F),
        pocketRingColor = Color(0xFF10203F),
        strikerDesign = CpStrikerDesign.LOTUS_GOLD_INDIGO,
        centerOrnament = CpCenterOrnament.FLORAL_MANDALA,
        frameStyle = CpFrameStyle.BEVELED_SKY_GOLD,
        arrowStyle = CpArrowStyle.INWARD_SPEARHEAD
    )

    val emerald = CarromPoolTheme(
        id = CpThemeId.EMERALD,
        bgTop = Color(0xFF014D4A),
        bgMid = Color(0xFF027D76),
        bgBottom = Color(0xFF013B38),
        woodLight = Color(0xFFEBCCA0),
        woodMid = Color(0xFFD8B480),
        woodDark = Color(0xFFB89158),
        woodGrain = Color(0xFF8A6838),
        frameOuter = Color(0xFF04665E),
        frameAccent = Color(0xFF0D9D92),
        frameCornerCap = Color(0xFFFFC107),
        frameInnerShadow = Color(0xFF023430),
        lineInk = Color(0xFF3E9B84),
        baselineCircleFill = Color(0xFF4BA678),
        baselineCircleStroke = Color(0xFF27704B),
        sliderWoodStart = Color(0xFFE0B87F),
        sliderWoodEnd = Color(0xFFB0844E),
        sliderTrim = Color(0xFF03524C),
        hudBadgeAccent = Color(0xFFFFD54F),
        pocketRingColor = Color(0xFF062C29),
        strikerDesign = CpStrikerDesign.WHITE_SKY_STAR,
        centerOrnament = CpCenterOrnament.CLEAN_COMPASS,
        frameStyle = CpFrameStyle.GOLD_CAPS_TEAL_RAIL,
        arrowStyle = CpArrowStyle.DOT_GUIDE
    )

    val gold = CarromPoolTheme(
        id = CpThemeId.GOLD,
        bgTop = Color(0xFF2F1E06),
        bgMid = Color(0xFF5A3B0D),
        bgBottom = Color(0xFF1F1404),
        woodLight = Color(0xFFF0D29A),
        woodMid = Color(0xFFD4AC68),
        woodDark = Color(0xFFAA7F3D),
        woodGrain = Color(0xFF74511E),
        frameOuter = Color(0xFF3D2508),
        frameAccent = Color(0xFFC89B3C),
        frameCornerCap = Color(0xFFFFDF73),
        frameInnerShadow = Color(0xFF1C1003),
        lineInk = Color(0xFF9C6E21),
        baselineCircleFill = Color(0xFFDCA631),
        baselineCircleStroke = Color(0xFF7A530B),
        sliderWoodStart = Color(0xFFE2BE7B),
        sliderWoodEnd = Color(0xFFA97B35),
        sliderTrim = Color(0xFFD4A23A),
        hudBadgeAccent = Color(0xFFFFE57F),
        pocketRingColor = Color(0xFF211505),
        strikerDesign = CpStrikerDesign.IMPERIAL_SUNBURST,
        centerOrnament = CpCenterOrnament.ROYAL_SUNBURST,
        frameStyle = CpFrameStyle.IMPERIAL_BRONZE_GOLD,
        arrowStyle = CpArrowStyle.ROYAL_DIAMOND
    )

    val all: List<CarromPoolTheme> = listOf(purple, red, blue, emerald, gold)

    fun byId(id: CpThemeId): CarromPoolTheme = when (id) {
        CpThemeId.PURPLE -> purple
        CpThemeId.RED -> red
        CpThemeId.BLUE -> blue
        CpThemeId.EMERALD -> emerald
        CpThemeId.GOLD -> gold
    }
}
