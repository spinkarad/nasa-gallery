package app.nasagallery.domain.usecase

import app.nasagallery.domain.MediaRepository
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class RefreshGallery(private val repository: MediaRepository, private val clock: Clock) {
    suspend operator fun invoke(force: Boolean = false): Result<Unit> {
        val refreshedAt = repository.lastSuccessfulRefresh
        if (!force && refreshedAt != null) {
            val age = clock.now() - refreshedAt
            if (age >= Duration.ZERO && age < MAX_CACHE_AGE) return Result.success(Unit)
        }
        return repository.refresh()
    }

    private companion object {
        val MAX_CACHE_AGE = 5.minutes
    }
}
