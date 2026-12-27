package tarottwin.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import tarottwin.core.Core
import org.jetbrains.skia.Image as SkiaImage

/**
 * A Card's artwork, [width] wide. If the [modifier] leaves it less height than it needs, its top and bottom
 * are cut off alike. A Card without artwork, which only a development build can have, shows nothing.
 * A [gray] one has no colors.
 */
@Composable
fun Artwork(core: Core, cardId: String, width: Dp, modifier: Modifier = Modifier, description: String? = null, gray: Boolean = false) {
    val pixels = with(LocalDensity.current) { width.roundToPx() }
    val picture = remember(cardId, pixels) {
        core.getArtwork(cardId, pixels)?.let { SkiaImage.makeFromEncoded(it).toComposeImageBitmap() }
    } ?: return
    Image(
        picture,
        description,
        // Without its height, a picture with more pixels than it needs would be laid out as high as it has pixels.
        modifier.width(width).height(width * picture.height / picture.width),
        contentScale = ContentScale.Crop,
        colorFilter = if (gray) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null,
        // High is only better for making a picture larger; making one smaller, it drops thin lines.
        filterQuality = if (picture.width < pixels) FilterQuality.High else FilterQuality.Medium,
    )
}
