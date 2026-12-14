package app.nasagallery.domain.usecase

import app.nasagallery.domain.MediaFailure
import app.nasagallery.domain.MediaFeed
import app.nasagallery.domain.MediaRepository
import app.nasagallery.domain.entity.Media
import app.nasagallery.domain.entity.MediaExplanation
import app.nasagallery.domain.entity.MediaId
import app.nasagallery.domain.entity.MediaTitle
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate

internal class MutableClock(var instant: Instant = Instant.parse("2026-12-06T12:00:00Z")) : Clock {
    override fun now(): Instant = instant
}

internal class FakeMediaRepository(private val clock: Clock) : MediaRepository {
    private val mutableFeed = MutableStateFlow(MediaFeed())
    override val feed = mutableFeed.asStateFlow()
    override var lastSuccessfulRefresh: Instant? = null
    val requestedIds = mutableListOf<MediaId>()
    val media = mutableMapOf<MediaId, Media>()
    var refreshCalls = 0
    var refreshAction: suspend () -> Result<Unit> = { Result.success(Unit) }
    var mediaFailure: MediaFailure? = null

    override suspend fun refresh(): Result<Unit> {
        refreshCalls++
        return refreshAction().onSuccess { lastSuccessfulRefresh = clock.now() }
    }

    override suspend fun loadNextPage(): Result<Unit> = error("Unexpected pagination request")

    override suspend fun getMedia(id: MediaId): Result<Media> {
        requestedIds += id
        mediaFailure?.let { return Result.failure(it) }
        return media[id]?.let { Result.success(it) } ?: Result.failure(MediaFailure.NotFound())
    }
}

internal fun media(date: String) = Media.Other(
    id = MediaId(date),
    date = LocalDate.parse(date),
    title = MediaTitle("APOD $date"),
    explanation = MediaExplanation("An astronomy description."),
)
