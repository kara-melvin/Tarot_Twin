import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val SKY_PER_STAR = 11_000

private class Twinkle(val seconds: Float, val phase: Float)

/** A star's place is a fraction of the sky's width and height. */
private class Star(random: Random) {
    var x = random.nextFloat()
    var y = random.nextFloat()
    val size = random.nextFloat().let { if (it < 0.6f) 1f else if (it < 0.9f) 1.6f else 2.3f }
    val brightness = random.between(0.25f, 0.8f)
    val crossing = random.between(70f, 150f)
    val twinkle = if (random.nextFloat() < 0.2f) Twinkle(random.between(4f, 9f), random.between(0f, 2 * PI.toFloat())) else null
}

private fun Random.between(low: Float, high: Float) = low + nextFloat() * (high - low)

/** The dark sky behind every screen: grain, slowly rising stars, and corners darkened like lamplight. */
@Composable
fun Sky() {
    val random = remember { Random(3) }
    val stars = remember { mutableListOf<Star>() }
    var now by remember { mutableLongStateOf(0L) }
    val grain = remember { ShaderBrush(ImageShader(skyGrain, TileMode.Repeated, TileMode.Repeated)) }

    if (!reduceMotion) {
        LaunchedEffect(Unit) {
            while (true) {
                withFrameNanos { frame ->
                    val seconds = if (now == 0L) 0f else ((frame - now) / 1e9f).coerceAtMost(0.1f)
                    for (star in stars) {
                        star.y -= seconds / star.crossing
                        if (star.y < -0.01f) {
                            star.y = 1.01f
                            star.x = random.nextFloat()
                        }
                    }
                    now = frame
                }
            }
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        val wanted = (size.width * size.height / (density * density) / SKY_PER_STAR).toInt()
        while (stars.size < wanted) stars += Star(random)
        while (stars.size > wanted) stars.removeLast()

        drawRect(Colors.sky)
        drawRect(grain, alpha = 0.08f)
        val seconds = now / 1e9
        for (star in stars) {
            val fade = star.twinkle?.takeIf { now != 0L }
                ?.let { 0.55f + 0.45f * sin(seconds / it.seconds * 2 * PI + it.phase).toFloat() } ?: 1f
            drawCircle(
                Colors.star,
                radius = (star.size / 2 + 0.3f) * density,
                center = Offset(star.x * size.width, star.y * size.height),
                alpha = star.brightness * fade,
            )
        }
        darkenCorners()
    }
}

/** CSS's `radial-gradient(ellipse at 50% 40%, ...)`: an ellipse that reaches the farthest corner. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.darkenCorners() {
    val center = Offset(size.width / 2, size.height * 0.4f)
    val radius = size.width / 2 * sqrt(2f)
    val squash = (size.height * 0.6f) / (size.width / 2)
    val corners = Brush.radialGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f), center = center, radius = radius)
    scale(1f, squash, pivot = center) {
        drawRect(corners, topLeft = Offset(0f, center.y - size.height / squash), size = Size(size.width, 2 * size.height / squash))
    }
}
