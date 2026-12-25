package tarottwin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.unit.dp

private val shape = RoundedCornerShape(3.dp)

/** A warm sheet with faint fibres and slightly darkened edges, for anything read at length. */
fun Modifier.paper(): Modifier = this
    .dropShadow(shape, Shadows.paper)
    .dropShadow(shape, Shadows.paperEdge)
    .background(Colors.paper, shape)
    .innerShadow(shape, Shadows.paperInside)
    .clip(shape)
    .drawWithCache {
        val fibres = grain(
            size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1),
            Colors.paperGrain, strength = 0.55f, across = 0.035f / density, down = 0.6f / density, octaves = 3,
        )
        onDrawBehind { drawImage(fibres, alpha = 0.5f, blendMode = BlendMode.Multiply) }
    }
