package tarottwin.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** What the person wrote, with the formatting the app supports and no other. It has no [paragraphs] if nothing is written. */
data class FormattedText(val paragraphs: List<Paragraph> = emptyList()) {
    /** What is left of it where formatting is unknown: a line for each paragraph, and a dot before each bullet. */
    val plain: String
        get() = paragraphs.joinToString("\n") { if (it.kind == ParagraphKind.BULLET) PLAIN_BULLET + it.text else it.text }

    /** Whether there are no letters in it, although there may be empty lines and bullets. */
    val isBlank: Boolean get() = paragraphs.all { it.runs.isEmpty() }

    /** All of it as one text, for [decode]. */
    fun encode(): String = toJson().toString()

    companion object {
        /** Reads what [encode] made, and refuses anything else with an [IllegalArgumentException]. A kind of formatting that only a newer version of the app has is left out, but an ink or a size that this one does not know is refused. */
        fun decode(text: String): FormattedText = Json.parseToJsonElement(text).jsonArray.formattedText()
    }
}

data class Paragraph(val kind: ParagraphKind, val runs: List<Run> = emptyList()) {
    /** Its letters, without their formatting. */
    val text: String get() = runs.joinToString("") { it.text }
}

enum class ParagraphKind { BODY, HEADING, BULLET }

/** A part of a paragraph that has the same [format] throughout. */
data class Run(val text: String, val format: Format = Format()) {
    init {
        require(text.none { it == '\n' || it.isMarker() }) { "Its text has a line break or a marker in it" }
    }
}

/** How letters are written. */
data class Format(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val ink: Ink = Ink.BLACK_BROWN,
    val size: LetterSize = LetterSize.NORMAL,
)

/** The colors in which the person can write. */
enum class Ink { BLACK_BROWN, OXBLOOD, FOREST_GREEN, NAVY, PLUM, RUST, TEAL, PENCIL_GREY }

/** How large letters are compared with the rest of the line they are in. In a heading, every size but the largest is larger than elsewhere. */
enum class LetterSize { SMALL, NORMAL, LARGE, VERY_LARGE }

internal const val PLAIN_BULLET = "• "

/** A change to what is saved here is a new format of Readings. */
internal fun FormattedText.toJson(): JsonArray = buildJsonArray {
    for (paragraph in paragraphs) add(
        buildJsonObject {
            put("kind", paragraph.kind.saved)
            putJsonArray("runs") {
                for (run in paragraph.runs) add(
                    buildJsonObject {
                        put("text", run.text)
                        val format = run.format
                        if (format.bold) put("bold", true)
                        if (format.italic) put("italic", true)
                        if (format.underline) put("underline", true)
                        if (format.ink != Format().ink) put("ink", format.ink.saved)
                        if (format.size != Format().size) put("size", format.size.saved)
                    },
                )
            }
        },
    )
}

internal fun JsonArray.formattedText() = FormattedText(map { it.jsonObject.paragraph() })

private fun JsonObject.paragraph(): Paragraph {
    val runs = array("runs").map { it.jsonObject }
    return Paragraph(oneOf<ParagraphKind>("kind"), runs.map { Run(it.text("text"), it.letterFormat()) })
}

/** A part that is not there is as it is in ordinary writing. */
private fun JsonObject.letterFormat() = Format(
    isTrue("bold"),
    isTrue("italic"),
    isTrue("underline"),
    if ("ink" in this) oneOf<Ink>("ink") else Format().ink,
    if ("size" in this) oneOf<LetterSize>("size") else Format().size,
)

private inline fun <reified T : Enum<T>> JsonObject.oneOf(part: String): T {
    val saved = text(part)
    return requireNotNull(enumValues<T>().find { it.saved == saved }) { "There is no $part \"$saved\"" }
}

private fun JsonObject.isTrue(part: String): Boolean {
    val saved = this[part] ?: return false
    return requireNotNull((saved as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull) { "Its $part is neither true nor false" }
}

private val Enum<*>.saved get() = name.lowercase()
