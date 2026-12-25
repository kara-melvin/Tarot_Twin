@file:OptIn(InternalComposeUiApi::class)

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.ResourceFont
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** The visual style's values (issue #18), carried over from the Electron version's tokens.css. */
object Colors {
    val sky = Color(0xFF17120F)
    val onSky = Color(0xFFF1E9D8)
    val onSkySecondary = Color(0xFFB8AC95)
    val onSkyRule = Color(0x4DD9CDB4)
    val star = Color(0xFFFFEED2)

    val paper = Color(0xFFECE2CB)
    val paperUnder = Color(0xFFD6C9A9)
    val paperEdge = Color(0xFFB9AB8C)
    val ink = Color(0xFF2A2019)
    val inkSecondary = Color(0xFF6B5A42)
    val inkKeywords = Color(0xFF6B3F12)
    val inkOxblood = Color(0xFF8A2A22)
    val paperRule = Color(0xFFCDBF9F)
    val writingRule = Color(0x4D5F4828)
    val writingTopRule = Color(0x735F4828)

    val card = Color(0xFFEFE6D2)
    val cardPicture = Color(0xFFD6C9A9)
    val gold = Color(0xFFC9A24B)
}

object Shadows {
    val paper = listOf(
        Shadow(60.dp, Color.Black, offset = DpOffset(0.dp, 24.dp), alpha = 0.7f),
        Shadow(0.dp, Colors.paperEdge, offset = DpOffset(0.dp, 2.dp)),
    )
    val paperInside = Shadow(70.dp, Color(0xFF7D5F2D), alpha = 0.18f)
    val notes = Shadow(44.dp, Color.Black, offset = DpOffset(0.dp, 18.dp), alpha = 0.6f)
    val notesUnder = Shadow(30.dp, Color.Black, offset = DpOffset(0.dp, 10.dp), alpha = 0.5f)
    val notesInside = Shadow(70.dp, Color(0xFF7D5F2D), alpha = 0.22f)
    val card = Shadow(30.dp, Color.Black, offset = DpOffset(0.dp, 12.dp), alpha = 0.6f)

    val glowRadius = 28.dp
}

/** Literata is drawn differently at each size, which a browser does by itself and Compose does not. */
fun literata(size: Float): FontFamily = literataSizes.getOrPut(size) {
    fun font(file: String, weight: FontWeight, style: FontStyle): Font = ResourceFont(
        "fonts/$file.ttf", weight, style,
        FontVariation.Settings(FontVariation.weight(weight.weight), FontVariation.Setting("opsz", size)),
    )
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.SemiBold, FontWeight.Bold).flatMap {
            listOf(font("Literata", it, FontStyle.Normal), font("Literata-Italic", it, FontStyle.Italic))
        },
    )
}

private val literataSizes = mutableMapOf<Float, FontFamily>()

val pixelify = FontFamily(ResourceFont("fonts/PixelifySans.ttf"))

fun reading(size: Float = 18f, line: Float = size * 1.6f, color: Color = Colors.ink) = TextStyle(
    color = color,
    fontFamily = literata(size),
    fontSize = size.sp,
    lineHeight = line.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

fun TextStyle.smallCaps(spacing: TextUnit = 0.08.em) = copy(fontFeatureSettings = "smcp", letterSpacing = spacing)

/** Stops the stars and every animation. Compose does not report the computer's reduce-motion setting. */
val reduceMotion = System.getProperty("tarot.motion") == "off"
