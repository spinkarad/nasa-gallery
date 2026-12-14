package app.nasagallery.domain

import app.nasagallery.domain.entity.Media
import app.nasagallery.domain.entity.MediaId
import kotlin.time.Instant
import kotlinx.coroutines.flow.StateFlow

interface MediaRepository {
    val feed: StateFlow<MediaFeed>
    val lastSuccessfulRefresh: Instant?
    suspend fun refresh(): Result<Unit>
    suspend fun loadNextPage(): Result<Unit>
    suspend fun getMedia(id: MediaId): Result<Media>
}
