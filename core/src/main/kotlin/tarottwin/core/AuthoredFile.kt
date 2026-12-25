package tarottwin.core

/** How messages name a heading. */
internal fun heading(title: String) = "\"## $title\""

/** An author may wrap a paragraph over several lines. */
private fun joinLines(text: String) = text.trim().replace(Regex("\\s+"), " ")

/** Authors may put quotation marks around a name or keyword; they are not part of it. */
private fun unquoted(words: String) = words.trim().removeSurrounding("\"").trim()

/** Where one sentence ends and another starts. An initial or title, as in "Mr. A. E. Waite", does not end one. */
private val betweenSentences = Regex("(?<!\\b(?:\\p{Lu}|Mr|Mrs|Ms|Dr|St))[.!?…]+[\"'”’)]*\\s+(?=\\P{Ll})")

private fun countSentences(text: String) = betweenSentences.findAll(text).count() + 1

/** What an author may have meant as a list item. Only "- " starts one. */
private val bullet = Regex("\\s*[-*+•].*")

/** One authored text file: a header between "---" lines, then prose. [path] is how messages name it. */
internal class AuthoredFile(private val path: String, source: String) {
    val id = path.removeSuffix(".md")
    private val header: String
    private val body: String

    init {
        val parts = Regex("^---\n(.*?)\n---\n(.*)$", RegexOption.DOT_MATCHES_ALL).find(source.replace("\r\n", "\n"))
        header = required(parts?.groupValues?.get(1), "the header between \"---\" lines")
        body = "\n" + parts?.groupValues?.get(2)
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

    /** The prose under each "## " heading. */
    val sections: Map<String, String> by lazy {
        body.lines().find { it.trimStart().startsWith("#") && !it.startsWith("## ") }
            ?.let { refuse("\"${it.trim()}\" should be a heading of its own, starting with \"## \"") }
        val written = body.split("\n## ").drop(1).map { it.substringBefore("\n").trim() to it.substringAfter("\n", "") }
        if (body.substringBefore("\n## ").isNotBlank()) refuse("there is writing before the first \"## \" heading")
        for ((title, text) in written) {
            if (written.count { it.first == title } > 1) refuse("${heading(title)} is there twice")
            if (text.isBlank()) refuse("${heading(title)} is empty")
        }
        written.toMap()
    }

    /** The prose under the heading [title], which must be there. */
    fun section(title: String) = required(sections[title], heading(title))

    /** The one paragraph under the heading [title], on one line. */
    fun paragraph(title: String, mostSentences: Int): String {
        val paragraphs = section(title).trim().split(Regex("\n\\s*\n"))
        if (paragraphs.size > 1) refuse("${heading(title)} has ${paragraphs.size} paragraphs; it should be one")
        return refuseLong(joinLines(paragraphs.single()), heading(title), mostSentences)
    }

    /** The list items under the heading [title], each on one line. None if the heading is not there. */
    fun items(title: String): List<String> {
        val text = sections[title] ?: return emptyList()
        text.lines().find { bullet.matches(it) && !it.startsWith("- ") }
            ?.let { refuse("\"${joinLines(it)}\" under ${heading(title)} should start with \"- \"") }
        val written = "\n$text".split("\n- ")
        if (written.first().isNotBlank()) refuse("${heading(title)} should be a list, each item starting with \"- \"")
        return written.drop(1).map(::joinLines)
            .onEach { if (it.isEmpty()) refuse("${heading(title)} has an empty item") }
    }

    /** Everything after the header, on one line, for a file that is all one [part]. */
    fun withoutHeadings(part: String, mostSentences: Int): String {
        body.lines().find { it.trimStart().startsWith("#") }
            ?.let { refuse("a Correspondence has no headings, but \"${it.trim()}\" is there") }
        return refuseLong(joinLines(required(body, part)), part, mostSentences)
    }

    fun required(text: String?, part: String): String =
        if (text.isNullOrBlank()) refuse("$part is missing") else text

    /** Gives [text] back unless it has more than [mostSentences]. */
    fun refuseLong(text: String, part: String, mostSentences: Int): String {
        val count = countSentences(text)
        return if (count <= mostSentences) text else refuse("$part has $count sentences; the most is $mostSentences")
    }

    fun refuse(problem: String): Nothing = throw IllegalArgumentException("$path: $problem")

    private fun headerLine(pattern: String) =
        Regex("^$pattern$", RegexOption.MULTILINE).find(header)?.groupValues?.get(1)
}
