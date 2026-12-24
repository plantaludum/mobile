package org.plantaludum.mobileapp.core.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Copy of the Lucide icon `globe-x`, which `com.composables:icons-lucide` 1.1.0 does not ship.
 * The paths are those of the official SVG file. Replace it by the one of the library once the
 * library has it.
 */
val GlobeX: ImageVector by lazy {
    lucideIcon(
        name = "GlobeX",
        "m16 3 5 5",
        "M2 12h20A10 10 0 1 1 12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 4-10",
        "m21 3-5 5",
    )
}
