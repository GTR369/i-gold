package com.igold.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 一套完整的配色（浅色 / 深色各一份）。
 * 所有界面都只从 GoldColors 取值，切换主题时整棵树重新组合，避免出现深色下看不清的字。
 */
data class GoldPalette(
    val creamTop: Color,
    val creamMid: Color,
    val creamBottom: Color,
    val amber: Color,
    val amberDeep: Color,
    val honey: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val card: Color,
    val cardTint: Color,
    val hairLine: Color,
    val up: Color,
    val down: Color,
    val shadow: Color,
    val tintPeach: Color,
    val tintRose: Color,
    val tintMint: Color,
    val tintSky: Color,
    val tintButter: Color,
    val segBg: Color,
    val thumb: Color,
    val border: Color,
    val axis: Color,
    val axisText: Color,
    val grid: Color,
    val glow: List<Color>
)

val LightPalette = GoldPalette(
    creamTop = Color(0xFFFFFBF6),
    creamMid = Color(0xFFFFF3E7),
    creamBottom = Color(0xFFFFE6D4),
    amber = Color(0xFFF4A44A),
    amberDeep = Color(0xFFE17C22),
    honey = Color(0xFFEBBE5C),
    ink = Color(0xFF2B2018),
    inkSoft = Color(0xFF7C6A59),
    inkFaint = Color(0xFFA89684),
    card = Color(0xFFFFFFFF),
    cardTint = Color(0xFFFFF8F0),
    hairLine = Color(0x1A000000),
    up = Color(0xFFDC4531),
    down = Color(0xFF0E9153),
    shadow = Color(0x2EFF9B58),
    tintPeach = Color(0xFFFFF0E2),
    tintRose = Color(0xFFFFECE9),
    tintMint = Color(0xFFEAF8EF),
    tintSky = Color(0xFFEDF4FF),
    tintButter = Color(0xFFFFF7DF),
    segBg = Color(0xFFF6EADB),
    thumb = Color(0xFFFFFFFF),
    border = Color(0xFFEEDFCC),
    axis = Color(0xFFC3AD97),
    axisText = Color(0xFF6F5B49),
    grid = Color(0xFFE4D3BE),
    glow = listOf(Color(0xFFFFC690), Color(0xFFFFD9A8), Color(0xFFFFB792))
)

val DarkPalette = GoldPalette(
    creamTop = Color(0xFF1C1712),
    creamMid = Color(0xFF181410),
    creamBottom = Color(0xFF120F0C),
    amber = Color(0xFFF7B36C),
    amberDeep = Color(0xFFFFA757),
    honey = Color(0xFFE8C177),
    ink = Color(0xFFF8F0E7),
    inkSoft = Color(0xFFC6B4A4),
    inkFaint = Color(0xFF9B8877),
    card = Color(0xFF241E18),
    cardTint = Color(0xFF2B241D),
    hairLine = Color(0x26FFFFFF),
    up = Color(0xFFFF7A63),
    down = Color(0xFF3FD69B),
    shadow = Color(0x66000000),
    tintPeach = Color(0xFF33261B),
    tintRose = Color(0xFF3A2622),
    tintMint = Color(0xFF1E2E27),
    tintSky = Color(0xFF202833),
    tintButter = Color(0xFF33291B),
    segBg = Color(0xFF2E2620),
    thumb = Color(0xFF3E342B),
    border = Color(0xFF3A3129),
    axis = Color(0xFF8B7867),
    axisText = Color(0xFFD3C2B1),
    grid = Color(0xFF3A312A),
    glow = listOf(Color(0xFF4A2E12), Color(0xFF3A2A16), Color(0xFF43231A))
)

/** 全局配色出口：IGoldTheme 里切换，界面只读这里 */
object GoldColors {
    private var p: GoldPalette = LightPalette

    fun use(palette: GoldPalette) {
        p = palette
    }

    val CreamTop: Color get() = p.creamTop
    val CreamMid: Color get() = p.creamMid
    val CreamBottom: Color get() = p.creamBottom
    val Amber: Color get() = p.amber
    val AmberDeep: Color get() = p.amberDeep
    val Honey: Color get() = p.honey
    val Ink: Color get() = p.ink
    val InkSoft: Color get() = p.inkSoft
    val InkFaint: Color get() = p.inkFaint
    val Card: Color get() = p.card
    val CardTint: Color get() = p.cardTint
    val HairLine: Color get() = p.hairLine
    val Up: Color get() = p.up
    val Down: Color get() = p.down
    val Shadow: Color get() = p.shadow
    val TintPeach: Color get() = p.tintPeach
    val TintRose: Color get() = p.tintRose
    val TintMint: Color get() = p.tintMint
    val TintSky: Color get() = p.tintSky
    val TintButter: Color get() = p.tintButter
    val SegBg: Color get() = p.segBg
    val Thumb: Color get() = p.thumb
    val Border: Color get() = p.border
    val Axis: Color get() = p.axis
    val AxisText: Color get() = p.axisText
    val Grid: Color get() = p.grid
    val Glow: List<Color> get() = p.glow
}

val NumFeature = "tnum"

fun numStyle(size: Int, weight: FontWeight = FontWeight.Bold, color: Color = GoldColors.Ink): TextStyle =
    TextStyle(
        fontSize = size.sp,
        fontWeight = weight,
        color = color,
        fontFamily = FontFamily.Default,
        fontFeatureSettings = NumFeature,
        letterSpacing = (-0.5).sp
    )

@Composable
fun IGoldTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    GoldColors.use(if (dark) DarkPalette else LightPalette)
    val scheme = if (dark) {
        darkColorScheme(
            primary = DarkPalette.amber,
            onPrimary = Color(0xFF2A1A0C),
            secondary = DarkPalette.honey,
            background = DarkPalette.creamMid,
            onBackground = DarkPalette.ink,
            surface = DarkPalette.card,
            onSurface = DarkPalette.ink
        )
    } else {
        lightColorScheme(
            primary = LightPalette.amber,
            onPrimary = Color.White,
            secondary = LightPalette.honey,
            background = LightPalette.creamMid,
            onBackground = LightPalette.ink,
            surface = LightPalette.card,
            onSurface = LightPalette.ink
        )
    }
    key(dark) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}