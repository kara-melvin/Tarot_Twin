package tarottwin.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** The background of every screen: a dark sky with a faint grain, stars rising slowly while they are [drifting], and a dim light in the middle. */
@Composable
fun Sky(drifting: Boolean) {
    var seconds by remember { mutableDoubleStateOf(0.0) }
    if (drifting) {
        LaunchedEffect(Unit) {
            var last = withFrameNanos { it }
            while (true) withFrameNanos { now ->
                // After a pause, such as a minimised window, the stars go on from where they were.
                seconds += ((now - last) / 1e9).coerceAtMost(0.1)
                last = now
            }
        }
    }

    val grain = remember {
        val image = grain(1024, 1024, Grains.sky)
        ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated))
    }
    Spacer(
        Modifier.fillMaxSize().drawWithCache {
            val area = size.width * size.height / (density * density)
            val random = Random(3)
            val stars = List((area / AREA_PER_STAR).toInt()) { Star(random) }
            onDrawBehind {
                drawRect(Colors.sky)
                drawRect(grain, alpha = Grains.sky.opacity)
                for (star in stars) draw(star, seconds)
                darkenCorners()
            }
        },
    )
}

private const val AREA_PER_STAR = 11_000

private class Star(random: Random) {
    /** Where it is across the sky, and where it starts on its way up, as a fraction of the whole. */
    val across = random.nextFloat()
    val start = random.nextFloat()
    val radius = random.nextFloat().let { if (it < 0.6f) 0.8f else if (it < 0.9f) 1.1f else 1.45f }
    val brightness = random.between(0.25f, 0.8f)
    val secondsToCross = random.between(70f, 150f)
    val twinkles = random.nextFloat() < 0.2f
    val secondsToTwinkle = random.between(4f, 9f)
}

private fun Random.between(low: Float, high: Float) = low + nextFloat() * (high - low)

private fun DrawScope.draw(star: Star, seconds: Double) {
    val journey = star.start + seconds / star.secondsToCross
    val risen = (journey - floor(journey)).toFloat()
    val fade = if (star.twinkles) 0.55f + 0.45f * sin(2 * PI * (seconds / star.secondsToTwinkle + star.across)).toFloat() else 1f
    drawCircle(
        Colors.star,
        radius = star.radius * density,
        // It sets out from just below the sky and leaves just above it.
        center = Offset(star.across * size.width, (1.01f - 1.02f * risen) * size.height),
        alpha = star.brightness * fade,
    )
}

/** An oval light a little above the middle, dark where it reaches the farthest corner. */
private fun DrawScope.darkenCorners() {
    val light = Brush.radialGradient(0.45f to Color.Transparent, 1f to Colors.skyCorners, center = Offset.Zero, radius = 1f)
    withTransform({
        translate(size.width * 0.5f, size.height * 0.4f)
        scale(size.width * 0.5f * sqrt(2f), size.height * 0.6f * sqrt(2f), Offset.Zero)
    }) {
        drawRect(light, Offset(-1f, -1f), Size(2f, 2f))
    }
}
