package tarottwin.core

/** An author may wrap a paragraph over several lines. */
internal fun joinLines(text: String) = text.trim().replace(Regex("\\s+"), " ")

/** Where one sentence ends and another starts. An initial, as in "A. E. Waite", does not end one. */
private val betweenSentences = Regex("(?<!\\b\\p{Lu})[.!?…]+[\"'”’)]*\\s+(?=\\P{Ll})")

private fun countSentences(text: String) = betweenSentences.findAll(text).count() + 1

/** Authors may put quotation marks around a name or keyword; they are not part of it. */
private fun unquoted(words: String) = words.trim().removeSurrounding("\"").trim()

/** One authored text file: a header between "---" lines, then prose. [path] is how messages name it. */
internal class AuthoredFile(private val path: String, source: String) {
    val id = path.removeSuffix(".md")
    private val header: String
    val body: String

    init {
        val parts = Regex("^---\n(.*?)\n---\n(.*)$", RegexOption.DOT_MATCHES_ALL).find(source.replace("\r\n", "\n"))
        header = required(parts?.groupValues?.get(1), "the header between \"---\" lines")
        body = "\n" + parts?.groupValues?.get(2)
    }

    /** The prose under each "## " heading. */
    val sections: Map<String, String> by lazy {
        val written = body.split("\n## ").drop(1).map { it.substringBefore("\n").trim() to it.substringAfter("\n", "") }
        if (body.substringBefore("\n## ").isNotBlank()) refuse("there is writing before the first \"## \" heading")
        for ((title, text) in written) {
            if (written.count { it.first == title } > 1) refuse("\"## $title\" is there twice")
            if (text.isBlank()) refuse("\"## $title\" is empty")
        }
        written.toMap()
    }

    val name get() = required(header("name"), "\"name\"")

    /** What the header gives for [key], if anything. */
    fun header(key: String) = headerLine("$key: *(.*)")?.let(::unquoted)?.ifEmpty { null }

    fun number(allowed: IntRange): Int = required(header("number"), "\"number\"").toIntOrNull()?.takeIf { it in allowed }
        ?: refuse("\"number\" should be from ${allowed.first} to ${allowed.last}")

    fun keywords(orientation: String): List<String> {
        val written = headerLine(" +$orientation: *\\[(.*)] *").orEmpty()
        return written.split(",").map(::unquoted).filter { it.isNotEmpty() }
            .ifEmpty { refuse("\"keywords.$orientation\" is missing") }
    }

    /** The prose under the heading [title]. */
    fun requiredSection(title: String) = required(sections[title], "\"## $title\"")

    /** The list items under the heading [title], each on one line. */
    fun items(title: String): List<String> {
        val (before, items) = "\n${sections[title].orEmpty()}".split("\n- ").let { it.first() to it.drop(1) }
        if (before.isNotBlank()) refuse("\"## $title\" should be a list, each item starting with \"- \"")
        return items.map(::joinLines)
    }

    fun required(text: String?, part: String): String =
        if (text.isNullOrBlank()) refuse("$part is missing") else text

    /** Gives [text] back if it has at most [most] sentences. */
    fun short(text: String, part: String, most: Int): String {
        val count = countSentences(text)
        return if (count <= most) text else refuse("$part has $count sentences; the most is $most")
    }

    fun refuse(problem: String): Nothing = throw IllegalArgumentException("$path: $problem")

    private fun headerLine(pattern: String) =
        Regex("^$pattern$", RegexOption.MULTILINE).find(header)?.groupValues?.get(1)
}
