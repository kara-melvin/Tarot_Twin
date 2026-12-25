package tarottwin.screens

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/** Whether everything that moves must stand still. */
val LocalReduceMotion = compositionLocalOf { false }

/** [animation], or an immediate change when motion is reduced. For every animation that ends; the stars, which never do, simply stop. */
@Composable
fun <T> motion(animation: AnimationSpec<T>): AnimationSpec<T> = if (LocalReduceMotion.current) snap() else animation
