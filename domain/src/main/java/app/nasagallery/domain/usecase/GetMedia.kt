package app.nasagallery.domain.usecase

import app.nasagallery.domain.ApodArchive
import app.nasagallery.domain.MediaFailure
import app.nasagallery.domain.MediaRepository
import app.nasagallery.domain.entity.Media
import app.nasagallery.domain.entity.MediaId
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

class GetMedia(private val repository: MediaRepository, private val clock: Clock) {
    suspend operator fun invoke(id: MediaId): Result<Media> {
        val date = try {
            LocalDate.parse(id.value)
        } catch (_: IllegalArgumentException) {
            return Result.failure(MediaFailure.NotFound())
        }
        if (date < ApodArchive.firstDate || date > clock.todayIn(TimeZone.UTC)) {
            return Result.failure(MediaFailure.NotFound())
        }
        return repository.getMedia(id)
    }
}
