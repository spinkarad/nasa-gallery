package app.nasagallery.domain

import app.nasagallery.domain.entity.Media

data class MediaFeed(val items: List<Media> = emptyList(), val hasMore: Boolean = true) {
    fun append(page: List<Media>, hasMore: Boolean): MediaFeed = MediaFeed(
        items = (items + page).distinctBy { it.id }.sortedByDescending { it.date },
        hasMore = hasMore,
    )
}
