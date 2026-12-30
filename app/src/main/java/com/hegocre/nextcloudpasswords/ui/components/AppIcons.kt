package com.hegocre.nextcloudpasswords.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Thin line icons with round ends, for the bar at the bottom of the lists and its menus. */
object AppIcons {
    val Sort = lineIcon("Sort", 2f, "M6 21V3M1.1 7.9 6 3l4.9 4.9M18 3v18M13.1 16.1 18 21l4.9-4.9")

    val Search = lineIcon("Search", 2.1f, "M16.4 10.7a5.7 5.7 0 1 1-11.4 0a5.7 5.7 0 1 1 11.4 0zM15 15l4.4 4.4")

    val Add = lineIcon("Add", 2f, "M12 4.5v15M4.5 12h15")

    val Folder = lineIcon(
        "Folder", 1.6f,
        "M3.2 17V6.6A1.8 1.8 0 0 1 5 4.8h3.5a1.9 1.9 0 0 1 1.3.5l1 .9a1.9 1.9 0 0 0 1.3.5H19" +
                "a1.8 1.8 0 0 1 1.8 1.8V17a1.8 1.8 0 0 1-1.8 1.8H5A1.8 1.8 0 0 1 3.2 17zM6.2 10h11.6"
    )

    val Key = lineIcon(
        "Key", 1.6f,
        "M10 11.4a4.9 4.9 0 1 1 3.2.3l2 2.2-2 2 1.7 1.8-2.9 3.3-2-2z",
        dot = "M10.9 5.5a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0-2.2 0z"
    )

    val Tag = lineIcon(
        "Tag", 1.6f,
        "M12.3 3.4h5.6l2.7 2.7v5.6L12.3 20a1.9 1.9 0 0 1-2.7 0L4 14.4a1.9 1.9 0 0 1 0-2.7z",
        dot = "M15.1 7.8a1.1 1.1 0 1 0 2.2 0a1.1 1.1 0 1 0-2.2 0z"
    )

    private fun lineIcon(name: String, width: Float, lines: String, dot: String? = null): ImageVector {
        val color = SolidColor(Color.Black)
        return ImageVector.Builder(name, 24.dp, 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            addPath(
                pathData = addPathNodes(lines),
                stroke = color,
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
            if (dot != null) addPath(pathData = addPathNodes(dot), fill = color)
        }.build()
    }
}
