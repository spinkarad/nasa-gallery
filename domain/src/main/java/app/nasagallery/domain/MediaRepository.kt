package app.nasagallery.domain

import app.nasagallery.common.entity.MediaId
import app.nasagallery.domain.entity.Media
import kotlinx.coroutines.flow.StateFlow

interface MediaRepository {
    val feed: StateFlow<MediaFeed>
    suspend fun refresh(): Result<Unit>
    suspend fun loadNextPage(): Result<Unit>
    suspend fun getMedia(id: MediaId): Result<Media>
}

data class MediaFeed(val items: List<Media> = emptyList(), val hasMore: Boolean = true)
