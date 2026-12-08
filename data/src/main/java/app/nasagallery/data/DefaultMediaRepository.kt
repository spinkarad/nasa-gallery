package app.nasagallery.data

import app.nasagallery.common.entity.MediaId
import app.nasagallery.domain.MediaFailure
import app.nasagallery.domain.MediaFeed
import app.nasagallery.domain.MediaRepository
import app.nasagallery.domain.entity.Media
import com.skydoves.sandwich.ApiResponse
import com.skydoves.sandwich.retrofit.raw
import java.io.IOException
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn

class DefaultMediaRepository(
    private val networkService: NasaMediaService,
    private val mapper: MediaDtoMapper,
    private val ioDispatcher: CoroutineDispatcher,
    private val clock: Clock,
) : MediaRepository {
    private val mutableFeed = MutableStateFlow(MediaFeed())
    override val feed = mutableFeed.asStateFlow()
    private val knownMedia = MutableStateFlow<Map<MediaId, Media>>(emptyMap())
    private val pageMutex = Mutex()
    private var nextPageEnd: LocalDate? = null

    override suspend fun refresh(): Result<Unit> = loadPage(reset = true)

    override suspend fun loadNextPage(): Result<Unit> = loadPage(reset = false)

    private suspend fun loadPage(reset: Boolean): Result<Unit> = pageMutex.withLock {
        if (!reset && !feed.value.hasMore) return@withLock Result.success(Unit)
        var end = if (reset) clock.todayIn(TimeZone.UTC) else nextPageEnd ?: clock.todayIn(TimeZone.UTC)
        while (end >= FIRST_APOD_DATE) {
            val start = maxOf(end.minus(PAGE_WINDOW_DAYS, DateTimeUnit.DAY), FIRST_APOD_DATE)
            val entries = fetch(start, end).getOrElse { return@withLock Result.failure(it) }
            val nextEnd = (entries.minOfOrNull { it.date } ?: start).minus(1, DateTimeUnit.DAY)
            nextPageEnd = nextEnd
            if (entries.isNotEmpty()) {
                val items = if (reset) entries else feed.value.items + entries
                val sorted = items.distinctBy { it.id }.sortedByDescending { it.date }
                knownMedia.update { it + entries.associateBy(Media::id) }
                mutableFeed.value = MediaFeed(sorted, hasMore = nextEnd >= FIRST_APOD_DATE)
                return@withLock Result.success(Unit)
            }
            end = nextEnd
        }
        mutableFeed.value = MediaFeed(if (reset) emptyList() else feed.value.items, hasMore = false)
        Result.success(Unit)
    }

    override suspend fun getMedia(id: MediaId): Result<Media> {
        knownMedia.value[id]?.let { return Result.success(it) }
        val date = try {
            LocalDate.parse(id.value)
        } catch (_: IllegalArgumentException) {
            return Result.failure(MediaFailure.NotFound())
        }
        return fetch(date, date).mapCatching { entries ->
            val media = entries.firstOrNull { it.id == id } ?: throw MediaFailure.NotFound()
            knownMedia.update { it + (id to media) }
            media
        }
    }

    private suspend fun fetch(start: LocalDate, end: LocalDate): Result<List<Media>> = try {
        withContext(ioDispatcher) {
            when (val response = networkService.getMedia(dateCode(start), dateCode(end))) {
                is ApiResponse.Success -> mapper.map(response.data).fold(
                    onSuccess = { Result.success(it) },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        Result.failure(MediaFailure.InvalidContent(error))
                    },
                )
                is ApiResponse.Failure.Error -> {
                    val status = response.raw.code
                    val failure = when {
                        status == 404 -> MediaFailure.NotFound()
                        status == 408 || status == 429 || status in 500..599 -> MediaFailure.Unavailable()
                        else -> MediaFailure.Rejected()
                    }
                    Result.failure(failure)
                }
                is ApiResponse.Failure.Exception -> throw response.throwable
            }
        }
    } catch (error: CancellationException) {
        throw error
    } catch (error: IOException) {
        Result.failure(MediaFailure.Unavailable(error))
    } catch (error: Exception) {
        Result.failure(MediaFailure.InvalidContent(error))
    }

    private fun dateCode(date: LocalDate) = date.toString().replace("-", "").takeLast(6)

    private companion object {
        const val PAGE_WINDOW_DAYS = 20
        // https://science.nasa.gov/image-article/apod-2013-june-16-apod-turns-eighteen/
        val FIRST_APOD_DATE = LocalDate(1995, 6, 16)
    }
}
