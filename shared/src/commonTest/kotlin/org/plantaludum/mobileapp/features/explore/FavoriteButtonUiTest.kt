package org.plantaludum.mobileapp.features.explore

import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Lucide
import org.plantaludum.mobileapp.core.ui.icons.HeartFilled
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.favoriteButtonUi
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_cd_favorite
import plantaludum.shared.generated.resources.feed_cd_favorite_remove
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class FavoriteButtonUiTest {

    @Test
    fun aQuizThatIsNotAFavoriteShowsTheOutlineAndOffersToAddIt() {
        val ui = favoriteButtonUi(isFavorite = false)
        assertSame(Lucide.Heart, ui.icon)
        assertEquals(Res.string.feed_cd_favorite, ui.label)
        assertFalse(ui.isFilled)
    }

    @Test
    fun aFavoriteShowsTheFilledHeartAndOffersToRemoveIt() {
        val ui = favoriteButtonUi(isFavorite = true)
        assertSame(HeartFilled, ui.icon)
        assertEquals(Res.string.feed_cd_favorite_remove, ui.label)
        assertTrue(ui.isFilled)
    }

    @Test
    fun theFilledHeartHasTheSameShapeAsTheOutline() {
        assertEquals(Lucide.Heart.viewportWidth, HeartFilled.viewportWidth)
        assertEquals(Lucide.Heart.defaultWidth, HeartFilled.defaultWidth)
        assertTrue(HeartFilled.root.iterator().hasNext())
    }
}
