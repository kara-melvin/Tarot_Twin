package tarottwin

import java.awt.Color
import java.awt.Point
import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertTrue

class ArtworkOnScreenTest {
    @Test
    fun `a Card shows its artwork, small on the sky and large on its sheet`() = withRunningApp { app ->
        app.openCardLibrary()
        val onSky = app.button("The Star")!!
        assertTrue(app.colorAt(bigStar(onSky)).isYellow(), "the big star on the Card")

        app.openCard("The Star")
        app.settle()

        val onSheet = eventually("the artwork is on the sheet") { app.artwork("The Star") }
        assertTrue(onSheet.width > onSky.width * 3 / 2, "it is ${onSheet.width} wide, on a Card ${onSky.width} wide")
        assertTrue(onSheet.height in onSheet.width * 17 / 10..onSheet.width * 18 / 10, "the whole picture is shown: $onSheet")
        assertTrue(app.colorAt(bigStar(onSheet)).isYellow(), "the big star on the sheet")
    }

    /** The middle of the yellow star at the top of The Star, which is as good as the same place on the Card and the picture. */
    private fun bigStar(place: Rectangle) = Point(place.x + place.width / 2, place.y + place.height * 15 / 100)

    private fun Color.isYellow() = red > 200 && green > 200 && blue < 130
}
