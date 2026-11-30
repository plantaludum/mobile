package org.plantaludum.mobileapp.features.explore

import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The seeded feed serves iNaturalist open-data photos as multi-megabyte
 * `original.jpg` files; the card must request the display-sized rendition.
 */
class QuizImageUrlTest {

    @Test
    fun iNaturalistOriginalIsRequestedAsTheLargeRendition() {
        assertEquals(
            "https://inaturalist-open-data.s3.amazonaws.com/photos/605345288/large.jpg",
            displayImageUrl("https://inaturalist-open-data.s3.amazonaws.com/photos/605345288/original.jpg"),
        )
    }

    @Test
    fun anAlreadyDisplaySizedUrlIsLeftAlone() {
        assertEquals(
            "https://inaturalist-open-data.s3.amazonaws.com/photos/605345288/large.jpg",
            displayImageUrl("https://inaturalist-open-data.s3.amazonaws.com/photos/605345288/large.jpg"),
        )
    }

    @Test
    fun otherSourcesAreLeftAlone() {
        assertEquals(
            "https://example.org/photos/1/original.jpg",
            displayImageUrl("https://example.org/photos/1/original.jpg"),
        )
    }
}
