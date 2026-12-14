package app.nasagallery.domain.usecase

import app.nasagallery.domain.MediaRepository

class LoadNextPage(private val repository: MediaRepository) {
    suspend operator fun invoke(): Result<Unit> = repository.loadNextPage()
}
