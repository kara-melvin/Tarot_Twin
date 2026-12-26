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

internal val paperShape = RoundedCornerShape(3.dp)

/** A warm sheet with faint fibres and slightly darkened edges, for anything read at length. */
fun Modifier.paper(): Modifier = this
    .dropShadow(paperShape, Shadows.paper)
    .dropShadow(paperShape, Shadows.paperEdge)
    .background(Colors.paper, paperShape)
    .innerShadow(paperShape, Shadows.paperInside)
    .clip(paperShape)
    .drawWithCache {
        val fibres = grain(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1), Grains.paper, density)
        onDrawBehind { drawImage(fibres, alpha = Grains.paper.opacity, blendMode = BlendMode.Multiply) }
    }
