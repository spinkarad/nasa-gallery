package app.nasagallery.domain

import app.nasagallery.domain.entity.Media
import app.nasagallery.domain.entity.MediaExplanation
import app.nasagallery.domain.entity.MediaId
import app.nasagallery.domain.entity.MediaTitle
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MediaFeedTest {
    @Test
    fun overlappingPages_keepOriginalEntriesInNewestFirstOrder() {
        val original = MediaFeed().append(
            listOf(media("2026-12-05"), media("2026-12-06")),
            hasMore = true,
        )

        val updated = original.append(
            listOf(
                media("2026-12-04"),
                media("2026-12-05", title = "Duplicate entry"),
                media("2026-12-03"),
                media("2026-12-04", title = "Another duplicate"),
            ),
            hasMore = false,
        )

        assertEquals(
            listOf("2026-12-06", "2026-12-05", "2026-12-04", "2026-12-03"),
            updated.items.map { it.id.value },
        )
        assertEquals("APOD 2026-12-05", updated.items[1].title.value)
        assertEquals("APOD 2026-12-04", updated.items[2].title.value)
        assertFalse(updated.hasMore)
        assertEquals(listOf("2026-12-06", "2026-12-05"), original.items.map { it.id.value })
    }

    private fun media(date: String, title: String = "APOD $date") = Media.Other(
        id = MediaId(date),
        date = LocalDate.parse(date),
        title = MediaTitle(title),
        explanation = MediaExplanation("An astronomy description."),
    )
}
