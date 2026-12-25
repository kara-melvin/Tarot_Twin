import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import org.jetbrains.skia.ColorFilter
import org.jetbrains.skia.ColorMatrix
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Shader
import org.jetbrains.skia.Surface

val paperShape = RoundedCornerShape(3.dp)

/**
 * Skia's fractal noise is the same algorithm as the feTurbulence filter in the mockup. Colors are
 * the filter's linear values converted to sRGB. It is slow to draw, so it is drawn once to an image.
 */
private fun noise(width: Int, height: Int, x: Float, y: Float, octaves: Int, seed: Float, color: Color, strength: Float): ImageBitmap {
    val surface = Surface.makeRasterN32Premul(width, height)
    val matrix = ColorMatrix(
        0f, 0f, 0f, 0f, color.red,
        0f, 0f, 0f, 0f, color.green,
        0f, 0f, 0f, 0f, color.blue,
        0f, 0f, 0f, strength, 0f,
    )
    val paint = Paint().apply {
        shader = Shader.makeFractalNoise(x, y, octaves, seed)
        colorFilter = ColorFilter.makeMatrix(matrix)
    }
    surface.canvas.drawRect(Rect.makeWH(width.toFloat(), height.toFloat()), paint)
    return surface.makeImageSnapshot().toComposeImageBitmap()
}

private fun linear(red: Float, green: Float, blue: Float) =
    Color(red, green, blue, 1f, androidx.compose.ui.graphics.colorspace.ColorSpaces.LinearSrgb)
        .convert(androidx.compose.ui.graphics.colorspace.ColorSpaces.Srgb)

val skyGrain by lazy { noise(1024, 1024, 0.9f, 0.9f, 2, 0f, linear(0.9f, 0.82f, 0.68f), 0.9f) }

/** The faint fibres in a sheet of paper. */
fun Modifier.paperGrain(): Modifier = clip(paperShape).drawWithCache {
    val fibres = noise(
        size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1),
        0.035f / density, 0.6f / density, 3, 7f, linear(0.62f, 0.5f, 0.32f), 0.55f,
    )
    onDrawBehind { drawImage(fibres, alpha = 0.5f, blendMode = BlendMode.Multiply) }
}
