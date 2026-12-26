package tarottwin.core

import java.awt.Image
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Path
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.readBytes

internal const val THUMBNAIL_WIDTH = 150

/** Where the Cards' pictures come from. Each is a JPEG file, or null for a Card that has none yet. */
internal interface Artwork {
    fun large(cardId: String): ByteArray?
    fun thumbnail(cardId: String): ByteArray?
}

/** The pictures as they are authored, one file for each Card, with the thumbnails made from them. */
internal class AuthoredArtwork(contentFolder: Path) : Artwork {
    private val pictures = contentFolder.resolve("artwork").takeIf { it.exists() }?.listDirectoryEntries("*.jpg").orEmpty()
        .associate { it.nameWithoutExtension to it.readBytes() }
        .onEach { (id, _) -> require(id in deck) { "${artworkFile(id)}: is not named after a Card" } }
    private val thumbnails = pictures.mapValues { (cardId, jpeg) -> makeThumbnail(jpeg, artworkFile(cardId)) }

    /** Every file to bundle, by its path within the content folder. */
    val files get() = pictures.mapKeys { artworkFile(it.key) } + thumbnails.mapKeys { thumbnailFile(it.key) }

    override fun large(cardId: String) = pictures[cardId]
    override fun thumbnail(cardId: String) = thumbnails[cardId]
}

internal fun artworkFile(cardId: String) = "artwork/$cardId.jpg"

internal fun thumbnailFile(cardId: String) = "thumbnails/$cardId.jpg"

private fun makeThumbnail(jpeg: ByteArray, file: String): ByteArray {
    val large = try {
        ImageIO.read(jpeg.inputStream())
    } catch (_: IOException) {
        null
    }
    requireNotNull(large) { "$file: is not a picture" }
    val height = large.height * THUMBNAIL_WIDTH / large.width
    val small = BufferedImage(THUMBNAIL_WIDTH, height, BufferedImage.TYPE_INT_RGB)
    // Averages the pixels that become one, which keeps the thin black lines whole.
    small.createGraphics().drawImage(large.getScaledInstance(THUMBNAIL_WIDTH, height, Image.SCALE_AREA_AVERAGING), 0, 0, null)

    val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
    val settings = writer.defaultWriteParam.apply {
        compressionMode = ImageWriteParam.MODE_EXPLICIT
        compressionQuality = 0.9f
    }
    val thumbnail = ByteArrayOutputStream()
    ImageIO.createImageOutputStream(thumbnail).use {
        writer.output = it
        writer.write(null, IIOImage(small, null, null), settings)
    }
    writer.dispose()
    return thumbnail.toByteArray()
}
