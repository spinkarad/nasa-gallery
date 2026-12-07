package app.nasagallery.domain

import app.nasagallery.data.MediaRepository
import app.nasagallery.data.NasaMedia
import app.nasagallery.domain.entity.Day
import app.nasagallery.domain.entity.NasaMediaDomain
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.todayIn
import org.koin.core.annotation.Factory

@Factory
class GetMediaUseCase(
    private val repository: MediaRepository,
    private val clock: Clock,
) {

    suspend operator fun invoke(): Result<List<NasaMediaDomain>> =
        repository.getMedia().mapCatching { list ->
            list.map(::getDomainMedia)
        }

    private fun getDomainMedia(from: NasaMedia): NasaMediaDomain {
        val todayDate = clock.todayIn(TimeZone.UTC)
        val dayDiff = from.date.daysUntil(todayDate)
        val day = when (dayDiff) {
            0 -> Day.Today
            1 -> Day.Yesterday
            else -> Day.Other("${from.date}")
        }
        val imgUrl = when (from) {
            is NasaMedia.Image -> from.url
            is NasaMedia.Video -> from.thumbnailUrl
            is NasaMedia.Other -> null
        }
        return NasaMediaDomain(from.id, day, imgUrl, from.title, from is NasaMedia.Video)
    }
}
