package tarottwin.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.ColorFilter
import org.jetbrains.skia.ColorMatrix
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Shader
import org.jetbrains.skia.Surface

/** A color given the way the mockup's grain filter gives them, in linear light. */
internal fun linearColor(red: Float, green: Float, blue: Float): Color =
    Color(red, green, blue, colorSpace = ColorSpaces.LinearSrgb).convert(ColorSpaces.Srgb)

/**
 * An image of random specks of one color, up to [strength] opaque. Larger frequencies make smaller
 * specks, across and down. It is slow to make, so make it once and draw the image.
 */
internal fun grain(width: Int, height: Int, color: Color, strength: Float, across: Float, down: Float, octaves: Int): ImageBitmap {
    val oneColor = ColorMatrix(
        0f, 0f, 0f, 0f, color.red,
        0f, 0f, 0f, 0f, color.green,
        0f, 0f, 0f, 0f, color.blue,
        0f, 0f, 0f, strength, 0f,
    )
    val surface = Surface.makeRasterN32Premul(width, height)
    surface.canvas.drawRect(
        Rect.makeWH(width.toFloat(), height.toFloat()),
        Paint().apply {
            shader = Shader.makeFractalNoise(across, down, octaves, seed = 7f)
            colorFilter = ColorFilter.makeMatrix(oneColor)
        },
    )
    return surface.makeImageSnapshot().toComposeImageBitmap()
}
