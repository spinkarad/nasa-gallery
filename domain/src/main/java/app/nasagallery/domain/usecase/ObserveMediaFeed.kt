package app.nasagallery.domain.usecase

import app.nasagallery.domain.MediaFeed
import app.nasagallery.domain.MediaRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveMediaFeed(private val repository: MediaRepository) {
    operator fun invoke(): StateFlow<MediaFeed> = repository.feed
}
