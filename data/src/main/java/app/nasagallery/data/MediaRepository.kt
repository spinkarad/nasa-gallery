package app.nasagallery.data


import app.nasagallery.common.ConnectionError
import app.nasagallery.common.HttpError
import app.nasagallery.common.entity.MediaId
import com.skydoves.sandwich.ApiResponse
import com.skydoves.sandwich.retrofit.raw
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import org.koin.core.annotation.Singleton
import java.io.IOException

@Singleton
class MediaRepository(
    private val networkService: NasaMediaService,
    private val mapper: NasaMediaDtoToNasaMedia,
    private val ioDispatcher: CoroutineDispatcher,
    private val clock: Clock,
) {

    private var cache: List<NasaMedia> = emptyList()

    suspend fun getMedia(): Result<List<NasaMedia>> =
        runCatching { fetch() }
            .mapCatching { dtoList ->
                (cache + mapper.map(dtoList)
                    .getOrThrow()
                    .sortedByDescending { it.date }).distinct()
                    .also { cache = it }
            }
            .onFailure { if (it is CancellationException) throw it }

    private suspend fun fetch(): List<NasaMediaDto> {
        val (startDate, endDate) = getDateRange().getOrThrow()
        return withContext(ioDispatcher) {
            when (val response = networkService.getMedia(startDate, endDate)) {
                is ApiResponse.Failure.Error -> throw HttpError(response.raw.code)
                is ApiResponse.Failure.Exception -> when (val error = response.throwable) {
                    is IOException -> throw ConnectionError(error)
                    else -> throw error
                }
                is ApiResponse.Success -> response.data
            }
        }
    }


    private fun getDateRange() = runCatching {
        val lastDate = if (cache.isEmpty()) {
            clock.todayIn(TimeZone.UTC)
        } else {
            cache.last().date.minusDays(1)
        }
        val startDate = lastDate
            .minusDays(PAGE_SIZE)
            .toDateCode()
        val endDate = lastDate.toDateCode()
        startDate to endDate
    }

    private fun LocalDate.toDateCode() = toString().replace("-", "").takeLast(6)

    private fun LocalDate.minusDays(count: Int) = this.minus(count, DateTimeUnit.DAY)

    fun getMedia(id: MediaId): NasaMedia? =
        cache.find { it.id == id }

    companion object {
        private const val PAGE_SIZE = 20
    }

}
