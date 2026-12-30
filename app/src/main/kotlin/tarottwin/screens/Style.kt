@file:OptIn(InternalComposeUiApi::class)

package tarottwin.screens

import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.ResourceFont
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import tarottwin.core.Format
import tarottwin.core.Ink
import tarottwin.core.LetterSize
import tarottwin.core.ParagraphKind

// The visual style's values (issue #18). The screens name colors, shadows, grains and type by their role
// and never hold such a value of their own, so a theme only has to replace what is in this file.

object Colors {
    val sky = Color(0xFF17120F)
    val onSky = Color(0xFFF1E9D8)
    val onSkySecondary = Color(0xFFB8AC95)
    val onSkyRule = Color(0x4DD9CDB4)
    val star = Color(0xFFFFEED2)
    val skyCorners = Color.Black.copy(alpha = 0.55f)
    /** Dims what an empty Position lies over, so that its own number and name can be read. */
    val emptyPosition = Color(0xD917120F)

    val paper = Color(0xFFECE2CB)
    val paperEdge = Color(0xFFB9AB8C)
    val paperRule = Color(0xFFCDBF9F)
    val paperHover = Color(0xFFE0D4B8)
    /** A button on paper that is switched on. */
    val paperPressed = Color(0xFFD3C39E)
    /** The sheet that shows underneath ruled paper. */
    val paperUnder = Color(0xFFD6C9A9)
    val writingRule = Color(0x4D5F4828)
    val writingSelection = Color(0x66B08A4A)
    val ink = Color(0xFF2A2019)
    val inkSecondary = Color(0xFF6B5A42)
    val inkKeywords = Color(0xFF6B3F12)
    /** What leads to the page of a Correspondence. */
    val link = Color(0xFF8A5A1C)
    /** What the person can write in. The contrast of each is at least 6 to 1 on paper, and 4.5 to 1 where it is chosen. */
    fun of(ink: Ink) = when (ink) {
        Ink.BLACK_BROWN -> this.ink
        Ink.OXBLOOD -> Color(0xFF7E1A22)
        Ink.FOREST_GREEN -> Color(0xFF22562D)
        Ink.NAVY -> Color(0xFF1D3B7A)
        Ink.PLUM -> Color(0xFF6A2566)
        Ink.RUST -> Color(0xFF82360B)
        Ink.TEAL -> Color(0xFF0A565D)
        Ink.PENCIL_GREY -> Color(0xFF4F4E4D)
    }

    val card = Color(0xFFEFE6D2)
    val cardPicture = Color(0xFFD6C9A9)
    val gold = Color(0xFFC9A24B)
    val goldHover = Color(0xFFD9B667)
}

val paperScrollbar = ScrollbarStyle(
    minimalHeight = 32.dp,
    thickness = 6.dp,
    shape = RoundedCornerShape(3.dp),
    hoverDurationMillis = 0,
    unhoverColor = Colors.paperEdge,
    hoverColor = Colors.inkSecondary,
)

val skyScrollbar = paperScrollbar.copy(unhoverColor = Colors.onSkyRule, hoverColor = Colors.onSkySecondary)

object Shadows {
    val card = Shadow(30.dp, Color.Black, offset = DpOffset(0.dp, 12.dp), alpha = 0.6f)
    val paper = Shadow(60.dp, Color.Black, offset = DpOffset(0.dp, 24.dp), alpha = 0.7f)
    val paperEdge = Shadow(0.dp, Colors.paperEdge, offset = DpOffset(0.dp, 2.dp))
    val paperUnder = Shadow(30.dp, Color.Black, offset = DpOffset(0.dp, 10.dp), alpha = 0.5f)
    val button = Shadow(20.dp, Color.Black, offset = DpOffset(0.dp, 8.dp), alpha = 0.3f)
    val paperInside = Shadow(70.dp, Color(0xFF7D5F2D), alpha = 0.18f)
    /** The soft light around a hovered or open Card, and the thin line of it along the edge. */
    val glow = Shadow(28.dp, Colors.gold, alpha = 0.42f)
    val glowEdge = Shadow(0.dp, Colors.gold, spread = 1.dp, alpha = 0.7f)
}

object Grains {
    val sky = Grain(linearColor(0.9f, 0.82f, 0.68f), across = 0.9f, down = 0.9f, octaves = 2, strength = 0.9f, opacity = 0.08f)
    val paper = Grain(linearColor(0.62f, 0.5f, 0.32f), across = 0.035f, down = 0.6f, octaves = 3, strength = 0.55f, opacity = 0.5f)
}

/** How far apart the lines on ruled paper are. All writing on it has this line height. */
val ruledLine = 30.dp

object Type {
    val menu = TextStyle(
        color = Colors.onSkySecondary,
        fontSize = 14.sp,
        fontFamily = FontFamily(ResourceFont("fonts/PixelifySans.ttf")),
        letterSpacing = 0.02.em,
    ).withLineHeight(14 * 1.6)
    /** The app's name on the opening screen. In the menu it is pixel type, as only the menu is. */
    val appName = literata(64, lineHeight = 1.15).copy(color = Colors.onSky)
    val menuItem = menu.copy(color = Colors.onSky)
    val activeMenuItem = menu.copy(color = Colors.gold)

    val body = literata(18)
    val keywords = body.copy(color = Colors.inkKeywords, fontStyle = FontStyle.Italic)
    val lensName = literata(17).copy(fontWeight = FontWeight.SemiBold).smallCapitals()
    val lensToggle = literata(17).copy(color = Colors.inkSecondary, fontWeight = FontWeight.SemiBold)
    /** The name of a part of what is on paper: an Orientation, a kind of Correspondence, a part of the deck. */
    val lensPart = body.copy(color = Colors.inkSecondary).smallCapitals()
    /** The name of a Correspondence where it leads to its page: in a Lens, and in a list. */
    val lensLink = lensPart.copy(color = Colors.link)
    val link = body.copy(color = Colors.link)
    /** One of those while it is pointed at. */
    fun pointedAt(link: TextStyle) = link.copy(textDecoration = TextDecoration.Underline)
    val sheetTitle = literata(32, lineHeight = 1.2)
    /** After a Card's name on its sheet: the Orientation it was pulled in. */
    val sheetOrientation = literata(20).copy(color = Colors.inkSecondary, fontStyle = FontStyle.Italic).toSpanStyle()
    val bodySecondary = body.copy(color = Colors.inkSecondary)
    /** Above what lies on the sky: a Reading by its day, and what it is called. */
    val dayOnSky = literata(18).copy(color = Colors.onSkySecondary).smallCapitals()
    val titleOnSky = literata(38, lineHeight = 1.3).copy(color = Colors.onSky)
    /** Stands in place of a Reading's name while the person has given it none and is about to. */
    val titleHint = titleOnSky.copy(color = Colors.onSkySecondary)
    /** The Reading Question, and what stands there until it is written. */
    val questionOnSky = literata(20).copy(color = Colors.onSky, fontStyle = FontStyle.Italic)
    val questionHint = questionOnSky.copy(color = Colors.onSkySecondary)
    /** Above the Cards of one part of the deck. */
    val deckPartOnSky = dayOnSky
    val button = literata(17)
    val boldButton = button.copy(fontWeight = FontWeight.Bold)
    val italicButton = button.copy(fontStyle = FontStyle.Italic)
    val underlineButton = button.copy(textDecoration = TextDecoration.Underline)
    /** The letters on the buttons for sizes, which are smaller than what they stand for. */
    val sizeButtons = mapOf(LetterSize.SMALL to 11, LetterSize.NORMAL to 14, LetterSize.LARGE to 18, LetterSize.VERY_LARGE to 23)
        .mapValues { (_, size) -> literata(size, lineHeight = 1.0) }
    val paperButton = literata(15)
    val paperButtonDisabled = paperButton.copy(color = Colors.inkSecondary)
    val hintOnSky = literata(15).copy(color = Colors.onSkySecondary)
    val fieldName = bodySecondary.smallCapitals()
    val writing = literata(18).onRules()
    val writingLarge = literata(24).onRules()
    /** What is different about a heading in the person's writing. */
    val writingHeading = literata(24).copy(fontWeight = FontWeight.SemiBold).toSpanStyle()
    // Larger than 28, letters would not fit between the ruled lines.
    private val writingSizes = letterSizes(small = 14, large = 22, veryLarge = 28)
    private val headingSizes = letterSizes(small = 18, large = 26, veryLarge = 28)

    /** What is different about letters in this [format] from the rest of their line, which is of this [kind]. */
    fun lettersIn(format: Format, kind: ParagraphKind) = ((if (kind == ParagraphKind.HEADING) headingSizes else writingSizes)[format.size] ?: SpanStyle()).copy(
        color = if (format.ink == Format().ink) Color.Unspecified else Colors.of(format.ink),
        fontWeight = if (format.bold) FontWeight.Bold else null,
        fontStyle = if (format.italic) FontStyle.Italic else null,
        textDecoration = if (format.underline) TextDecoration.Underline else null,
    )
    val cardName = literata(13).copy(letterSpacing = 0.06.em, textAlign = TextAlign.Center)
    val positionNumber = literata(20).copy(color = Colors.onSkySecondary)
    val positionName = literata(13, lineHeight = 1.35).copy(color = Colors.onSky, textAlign = TextAlign.Center)
    val pickerTitle = literata(24, lineHeight = 1.2)
    /** Under a Card's small picture in the card picker. */
    val thumbnailName = positionName.copy(color = Colors.ink)
    val thumbnailNamePlaced = positionName.copy(color = Colors.inkSecondary)
    /** Above the days in the calendar: the month, and the days of the week. */
    val calendarMonth = body.copy(textAlign = TextAlign.Center)
    val calendarWeekday = literata(13).copy(color = Colors.inkSecondary)
    val close = literata(28, lineHeight = 1.0)
}

/** The normal size is not among them: it is that of the line. */
private fun letterSizes(small: Int, large: Int, veryLarge: Int) =
    mapOf(LetterSize.SMALL to small, LetterSize.LARGE to large, LetterSize.VERY_LARGE to veryLarge)
        .mapValues { (_, size) -> literata(size).run { SpanStyle(fontSize = fontSize, fontFamily = fontFamily) } }

private fun literata(size: Int, lineHeight: Double = 1.6): TextStyle {
    // Literata's letters are drawn differently at each size. A browser asks for that by itself; Compose
    // has to be told, and only this constructor, which it marks as internal, can pass it on.
    fun font(file: String, weight: FontWeight, style: FontStyle) = ResourceFont(
        "fonts/$file.ttf", weight, style,
        FontVariation.Settings(FontVariation.weight(weight.weight), FontVariation.Setting("opsz", size.toFloat())),
    )
    return TextStyle(
        color = Colors.ink,
        fontSize = size.sp,
        fontFamily = FontFamily(
            font("Literata", FontWeight.Normal, FontStyle.Normal),
            font("Literata", FontWeight.SemiBold, FontStyle.Normal),
            font("Literata", FontWeight.Bold, FontStyle.Normal),
            font("Literata-Italic", FontWeight.Normal, FontStyle.Italic),
            font("Literata-Italic", FontWeight.SemiBold, FontStyle.Italic),
            font("Literata-Italic", FontWeight.Bold, FontStyle.Italic),
        ),
    ).withLineHeight(size * lineHeight)
}

/** The space of a line is shared evenly above and below the letters, as a browser does. */
private fun TextStyle.withLineHeight(height: Double) = copy(
    lineHeight = height.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** Only this alignment keeps the letters at the same height above the ruled lines at every size. */
private fun TextStyle.onRules() = copy(
    lineHeight = ruledLine.value.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Proportional, LineHeightStyle.Trim.None),
)

private fun TextStyle.smallCapitals() = copy(fontFeatureSettings = "smcp", letterSpacing = 0.08.em)
