package tarottwin.screens

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/** For a sheet over a canvas. In a low window, the page scrolls until the whole sheet is in sight, when it opens and whenever [visibleHeight] changes. */
@Composable
fun Modifier.keptInSight(visibleHeight: Dp): Modifier {
    val sheet = remember { BringIntoViewRequester() }
    LaunchedEffect(visibleHeight) { sheet.bringIntoView() }
    return bringIntoViewRequester(sheet)
}
