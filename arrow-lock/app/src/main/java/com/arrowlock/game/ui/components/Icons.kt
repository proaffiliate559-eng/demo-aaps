package com.arrowlock.game.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Original line icons, drawn from SVG path data (24 x 24 viewport). Tinted by `Icon`. */
object AlIcons {
    private fun stroked(name: String, width: Float, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for (d in paths) {
            b.addPath(
                pathData = addPathNodes(d),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return b.build()
    }

    private fun filled(name: String, vararg paths: String): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for (d in paths) b.addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black))
        return b.build()
    }

    val Home = stroked("home", 2.2f, "M4 11l8-7 8 7v9a1 1 0 0 1-1 1h-4.5v-6h-5v6H5a1 1 0 0 1-1-1z")
    val Calendar = stroked("calendar", 2.2f, "M6.5 5h11a3 3 0 0 1 3 3v9.5a3 3 0 0 1-3 3h-11a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3z", "M3.5 10h17M8 3v4M16 3v4")
    val User = stroked("user", 2.2f, "M16 8.5a4 4 0 1 1-8 0a4 4 0 1 1 8 0z", "M4.5 20.5c1-4 4-6 7.5-6s6.5 2 7.5 6")
    val Back = stroked("back", 2.4f, "M20 12H5m6-7l-7 7 7 7")
    val ChevronLeft = stroked("chevronLeft", 2.6f, "M15 5l-7 7 7 7")
    val ChevronRight = stroked("chevronRight", 2.6f, "M9 5l7 7-7 7")
    val Gear = stroked(
        "gear", 2f,
        "M10.3 2.8h3.4l.5 2.6 1.8.8 2.2-1.5 2.4 2.4-1.5 2.2.8 1.8 2.6.5v3.4l-2.6.5-.8 1.8 1.5 2.2-2.4 2.4-2.2-1.5-1.8.8-.5 2.6h-3.4l-.5-2.6-1.8-.8-2.2 1.5-2.4-2.4 1.5-2.2-.8-1.8-2.6-.5v-3.4l2.6-.5.8-1.8L4.1 7.1l2.4-2.4 2.2 1.5 1.8-.8z",
        "M15.2 12a3.2 3.2 0 1 1-6.4 0a3.2 3.2 0 1 1 6.4 0z",
    )
    val Bulb = stroked("bulb", 2.1f, "M9 17.5h6M10 21h4M12 3a6 6 0 0 0-3.6 10.8c.6.5 1 1.2 1 2V17h5.2v-1.2c0-.8.4-1.5 1-2A6 6 0 0 0 12 3z")
    val Grid = stroked("grid", 2.3f, "M9 3.5L7.5 20.5M16.5 3.5L15 20.5M4 8.5h17M3 15.5h17")
    val Shield = stroked("shield", 2f, "M12 3l7 3v5c0 4.5-3 8.3-7 10-4-1.7-7-5.5-7-10V6z")
    val ArrowChip = stroked("arrows", 2.4f, "M4 18V9h12", "M13 5l5 4-5 4")
    val Person = filled("person", "M16.2 8.5a4.2 4.2 0 1 1-8.4 0a4.2 4.2 0 1 1 8.4 0z", "M3.8 20.5c.9-4.2 4.2-6.6 8.2-6.6s7.3 2.4 8.2 6.6z")
}

/** Parses SVG path data into a Compose Path. */
fun svgPath(d: String): Path = PathParser().parsePathString(d).toPath()
