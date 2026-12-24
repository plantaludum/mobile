package org.plantaludum.mobileapp.core.ui.icons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Lucide
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme

/**
 * Builds an icon from the `d` attributes of a Lucide SVG file, with the attributes every Lucide
 * icon has: a 24 by 24 viewport, a stroke of 2, round caps and joins, and no fill. The stroke
 * colour is a placeholder, because `Icon` applies its tint to the whole vector.
 */
internal fun lucideIcon(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        paths.forEach { path ->
            addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

/** Next to an icon of the library, to compare the stroke and the proportions. */
@Composable
private fun CopiedIcons(darkTheme: Boolean) {
    PlantaludumTheme(darkTheme = darkTheme) {
        Surface {
            Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Lucide.Globe, contentDescription = null, modifier = Modifier.size(24.dp))
                Icon(GlobeOff, contentDescription = null, modifier = Modifier.size(24.dp))
                Icon(GlobeX, contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Preview
@Composable
private fun CopiedIconsPreview() = CopiedIcons(darkTheme = false)

@Preview
@Composable
private fun CopiedIconsDarkPreview() = CopiedIcons(darkTheme = true)
