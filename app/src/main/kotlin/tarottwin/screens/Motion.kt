@file:OptIn(ExperimentalFoundationApi::class)

package tarottwin.screens

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/** Whether everything that moves must stand still. */
val LocalReduceMotion = compositionLocalOf { false }

/** [animation], or an immediate change when motion is reduced. For every animation that ends; the stars, which never do, simply stop. */
@Composable
fun <T> motion(animation: AnimationSpec<T>): AnimationSpec<T> = if (LocalReduceMotion.current) snap() else animation

private val gliding = object : BringIntoViewSpec {}
private val jumping = object : BringIntoViewSpec {
    override val scrollAnimationSpec: AnimationSpec<Float> = snap()
}

/** How a page scrolls by itself to bring something into sight. Compose has an animation of its own for that, which does not go through [motion]. */
fun scrollingIntoSight(reduceMotion: Boolean) = LocalBringIntoViewSpec provides if (reduceMotion) jumping else gliding
