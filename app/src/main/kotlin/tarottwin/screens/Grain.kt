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
 * Random specks or fibres. More [across] and [down] makes them smaller in that direction, [strength]
 * is how solid the densest is, and [opacity] how strongly the whole is laid over its surface.
 */
class Grain(val color: Color, val across: Float, val down: Float, val octaves: Int, val strength: Float, val opacity: Float)

/** An image of [grain]. It is slow to make, so make it once and draw the image. */
internal fun grain(width: Int, height: Int, grain: Grain, density: Float = 1f): ImageBitmap {
    val oneColor = ColorMatrix(
        0f, 0f, 0f, 0f, grain.color.red,
        0f, 0f, 0f, 0f, grain.color.green,
        0f, 0f, 0f, 0f, grain.color.blue,
        0f, 0f, 0f, grain.strength, 0f,
    )
    val surface = Surface.makeRasterN32Premul(width, height)
    surface.canvas.drawRect(
        Rect.makeWH(width.toFloat(), height.toFloat()),
        Paint().apply {
            shader = Shader.makeFractalNoise(grain.across / density, grain.down / density, grain.octaves, seed = 7f)
            colorFilter = ColorFilter.makeMatrix(oneColor)
        },
    )
    return surface.makeImageSnapshot().toComposeImageBitmap()
}
