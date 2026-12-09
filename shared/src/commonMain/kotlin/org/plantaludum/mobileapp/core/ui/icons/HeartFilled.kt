package org.plantaludum.mobileapp.core.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Lucide

/**
 * Filled heart for a favorite quiz. The Lucide set only ships the outline, so this copies the
 * outline's own paths and fills them: both states keep exactly the same shape. The fill colour is
 * a placeholder, because `Icon` applies its tint to the whole vector.
 */
val HeartFilled: ImageVector by lazy {
    val outline = Lucide.Heart
    ImageVector.Builder(
        name = "HeartFilled",
        defaultWidth = outline.defaultWidth,
        defaultHeight = outline.defaultHeight,
        viewportWidth = outline.viewportWidth,
        viewportHeight = outline.viewportHeight,
    ).apply { outline.root.paths().forEach { addFilled(it) } }.build()
}

private fun VectorGroup.paths(): List<VectorPath> = flatMap { node: VectorNode ->
    when (node) {
        is VectorPath -> listOf(node)
        is VectorGroup -> node.paths()
    }
}

private fun ImageVector.Builder.addFilled(path: VectorPath) {
    addPath(
        pathData = path.pathData,
        fill = SolidColor(Color.Black),
        stroke = path.stroke,
        strokeLineWidth = path.strokeLineWidth,
        strokeLineCap = path.strokeLineCap,
        strokeLineJoin = path.strokeLineJoin,
    )
}
