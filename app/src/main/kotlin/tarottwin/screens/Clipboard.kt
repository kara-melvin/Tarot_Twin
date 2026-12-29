package tarottwin.screens

import tarottwin.core.FormattedText
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.IOException

/** What is on the clipboard, if it can be pasted. */
sealed interface Copied {
    /** Something the person wrote in this app. */
    class Formatted(val text: FormattedText) : Copied

    class Plain(val text: String) : Copied
}

private val clipboard get() = Toolkit.getDefaultToolkit().systemClipboard

private val formattedFlavor = DataFlavor("application/x-tarot-twin-writing;class=java.lang.String", "Tarot Twin")

/** The app's own text for pasting it back, and plain text for every other program. */
private class FormattedSelection(text: FormattedText) : Transferable {
    private val formatted = text.encode()
    private val plain = StringSelection(text.plain)

    override fun getTransferDataFlavors() = arrayOf(formattedFlavor) + plain.transferDataFlavors
    override fun isDataFlavorSupported(flavor: DataFlavor) = flavor in transferDataFlavors
    override fun getTransferData(flavor: DataFlavor): Any = if (flavor == formattedFlavor) formatted else plain.getTransferData(flavor)
}

/** False if another program is using the clipboard just now, which happens on Windows. */
fun copyToClipboard(text: FormattedText): Boolean = try {
    clipboard.setContents(FormattedSelection(text), null)
    true
} catch (_: IllegalStateException) {
    false
}

/** Null if there is nothing that can be pasted, or another program is using the clipboard just now. */
fun copiedText(): Copied? = formatted() ?: copied(DataFlavor.stringFlavor)?.let(Copied::Plain)

private fun formatted(): Copied.Formatted? = try {
    copied(formattedFlavor)?.let { Copied.Formatted(FormattedText.decode(it)) }
} catch (_: IllegalArgumentException) {
    // From another version of the app, perhaps. It has plain text too.
    null
}

private fun copied(flavor: DataFlavor): String? = try {
    clipboard.getData(flavor) as? String
} catch (_: UnsupportedFlavorException) {
    null
} catch (_: IOException) {
    null
} catch (_: IllegalStateException) {
    null
}
