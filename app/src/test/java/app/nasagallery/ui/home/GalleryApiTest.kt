package app.nasagallery.ui.home

import androidx.lifecycle.ViewModelStore
import app.nasagallery.data.DefaultMediaRepository
import app.nasagallery.data.MediaDtoMapper
import app.nasagallery.data.NasaMediaService
import app.nasagallery.data.VideoHtmlParser
import app.nasagallery.domain.MediaRepository
import app.nasagallery.domain.entity.Media
import app.nasagallery.domain.entity.MediaId
import app.nasagallery.domain.entity.VideoSource
import app.nasagallery.domain.usecase.GetMedia
import app.nasagallery.domain.usecase.LoadNextPage
import app.nasagallery.domain.usecase.ObserveMediaFeed
import app.nasagallery.domain.usecase.RefreshGallery
import app.nasagallery.ui.R
import app.nasagallery.ui.common.StringHolder
import app.nasagallery.ui.detail.DetailContent
import app.nasagallery.ui.detail.DetailUIState
import app.nasagallery.ui.detail.DetailViewModel
import com.skydoves.sandwich.retrofit.adapters.ApiResponseCallAdapterFactory
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@OptIn(ExperimentalCoroutinesApi::class)
class GalleryApiTest {
    private val server = MockWebServer()
    private val store = ViewModelStore()
    private val collectionScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val clock = object : Clock {
        override fun now() = Instant.parse("2026-12-06T12:00:00Z")
    }

    @Before
    fun setUp() {
        server.start()
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        collectionScope.cancel()
        store.clear()
        Dispatchers.resetMain()
        server.shutdown()
    }

    @Test
    fun detailWithoutGalleryCache_loadsTheRequestedEntry() = runTest {
        server.enqueue(json(feed("image", "2026-11-06")))
        val repository = repository()
        val detail = awaitDetail(detailViewModel(repository, "2026-11-06")) as DetailUIState.Content
        assertEquals("APOD 2026-11-06", detail.title.value)
        assertEquals("https://images.example.com/2026-11-06.jpg", (detail.media as DetailContent.Image).url.value)
        val request = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        assertEquals("261106", request.queryParameter("date_from"))
        assertEquals("261106", request.queryParameter("date_to"))
        assertTrue("Detail must not insert an entry into the paginated feed", repository.feed.value.items.isEmpty())
    }

    @Test
    fun feedObservation_afterCollectorGap_doesNotRequestAnotherPage() = runTest {
        server.enqueue(json(feed("image")))
        server.enqueue(json("[]"))
        val viewModel = homeViewModel(repository())
        store.put("gap", viewModel)
        val observer = collectionScope.launch { viewModel.uiState.collect() }
        awaitState(viewModel) { it is HomeUIState.Success }
        server.takeRequest(5, TimeUnit.SECONDS)
        observer.cancel()
        withContext(Dispatchers.Default) { delay(5_200) }
        val replacement = collectionScope.launch { viewModel.uiState.collect() }
        try {
            awaitState(viewModel) { it is HomeUIState.Success }
            assertNull("Resubscribing must only observe existing state", server.takeRequest(1, TimeUnit.SECONDS))
        } finally {
            replacement.cancel()
        }
    }

    @Test
    fun requestsWordPressDateWindowWithoutApiKey() = runTest {
        server.enqueue(json(feed("image")))
        repository().refresh().getOrThrow()
        val request = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS)).requestUrl!!
        assertEquals("/wp-json/wp/v2/apod-basic", request.encodedPath)
        assertEquals("261116", request.queryParameter("date_from"))
        assertEquals("261206", request.queryParameter("date_to"))
        assertEquals("25", request.queryParameter("per_page"))
        assertFalse(request.queryParameterNames.contains("api_key"))
    }

    @Test
    fun usesFeaturedImageInsteadOfArticleUrl() = runTest {
        server.enqueue(json(feed("image")))
        val media = firstPage(repository()).single() as Media.Image
        assertEquals("https://images.example.com/2026-12-06.jpg", media.url.value)
    }

    @Test
    fun acceptsIframeAndUnknownMediaWithoutLosingThePage() = runTest {
        server.enqueue(json("[${entry("iframe")},${entry("interactive", "2026-12-05")}]"))
        val media = firstPage(repository())
        assertEquals(2, media.size)
        assertTrue(media.first() is Media.Video)
        assertTrue(media.last() is Media.Other)
        assertEquals("https://images.example.com/2026-12-06.jpg", (media.first() as Media.Video).thumbnailUrl?.value)
    }

    @Test
    fun videoHtmlSource_exposesPlayableMediaUrl() = runTest {
        val html = "<video src=\"http://media.example.com/insecure.mp4\" controls>" +
            "<source src=\"https://media.example.com/movie.mp4?a=1&amp;b=2\" type=\"video/mp4\"></video>"
        server.enqueue(json(feed("video").replace("<html></html>", html.replace("\"", "\\\""))))
        val repository = repository()
        val media = firstPage(repository).single() as Media.Video
        assertEquals("https://media.example.com/movie.mp4?a=1&b=2", (media.source as VideoSource.Direct).url.value)
        val detail = awaitDetail(detailViewModel(repository)) as DetailUIState.Content
        assertTrue("Direct sources must use native playback", detail.media is DetailContent.Video)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun embeddedVideo_detailOffersOriginalPageInsteadOfNativePlayback() = runTest {
        server.enqueue(json(feed("iframe")))
        val repository = repository()
        firstPage(repository)
        val detail = awaitDetail(detailViewModel(repository)) as DetailUIState.Content
        assertEquals("https://science.nasa.gov/article/2026-12-06/", (detail.media as DetailContent.ExternalVideo).url.value)
    }

    @Test
    fun embeddedVideo_nonWebUrlIsNotOfferedForRedirect() = runTest {
        server.enqueue(json(feed("iframe").replace("https://science.nasa.gov/article/2026-12-06/", "javascript:alert(1)")))
        val repository = repository()
        firstPage(repository)
        val detail = awaitDetail(detailViewModel(repository)) as DetailUIState.Content
        assertTrue("Unsafe external sources must be unavailable", detail.media is DetailContent.UnavailableVideo)
    }

    @Test
    fun imageWithoutFeaturedImageKeepsItsText() = runTest {
        server.enqueue(json(feed("image").replace("\"https://images.example.com/2026-12-06.jpg\"", "null")))
        val media = firstPage(repository()).single()
        assertTrue(media is Media.Other)
        assertEquals("APOD 2026-12-06", media.title.value)
    }

    @Test
    fun relativeDateLabels_monthAndYearBoundaries_keepOlderEntriesDated() = runTest {
        server.enqueue(json("[${entry("image")},${entry("image", "2026-12-05")},${entry("image", "2026-11-06")},${entry("image", "2025-12-06")}]"))
        val state = awaitState(viewModel()) { it is HomeUIState.Success } as HomeUIState.Success
        assertEquals(R.string.today, (state.items[0].date as StringHolder.Resource).resId)
        assertEquals(R.string.yesterday, (state.items[1].date as StringHolder.Resource).resId)
        assertTrue(state.items[2].date is StringHolder.Date)
        assertTrue(state.items[3].date is StringHolder.Date)
        assertEquals(listOf(true, false, false, false), state.items.map { it.isToday })
    }

    @Test
    fun serverFailureShowsRetryAndRetryLoadsGallery() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(json(feed("image")))
        val viewModel = viewModel()
        val error = awaitState(viewModel) { it is HomeUIState.Error.Initial } as HomeUIState.Error.Initial
        assertTrue("A temporary server failure must offer retry", error.canTryAgain)
        viewModel.requestData()
        val success = awaitState(viewModel) { it is HomeUIState.Success } as HomeUIState.Success
        assertEquals(1, success.items.size)
        val failedRequest = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        val retryRequest = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        assertEquals(failedRequest, retryRequest)
    }

    @Test
    fun paginationFailurePreservesEntriesAndRetriesTheSameWindow() = runTest {
        server.enqueue(json(feed("image")))
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(json(feed("video", "2026-12-05")))
        val viewModel = viewModel()
        awaitState(viewModel) { it is HomeUIState.Success }
        viewModel.onScrollPositionChange(0)
        val error = awaitState(viewModel) { it is HomeUIState.Error.Sequential } as HomeUIState.Error.Sequential
        assertEquals(1, error.items.filterIsInstance<GalleryItem.Media>().size)
        assertTrue(error.items.filterIsInstance<GalleryItem.Error>().single().canTryAgain)
        viewModel.requestData()
        val success = awaitState(viewModel) { it is HomeUIState.Success } as HomeUIState.Success
        assertEquals(2, success.items.size)
        server.takeRequest(5, TimeUnit.SECONDS)
        val failedRequest = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        val retryRequest = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        assertEquals("261205", failedRequest.queryParameter("date_to"))
        assertEquals(failedRequest, retryRequest)
    }

    @Test
    fun rateLimitOffersRetryButPermanentClientErrorDoesNot() = runTest {
        server.enqueue(MockResponse().setResponseCode(429))
        val limited = awaitState(viewModel()) { it is HomeUIState.Error.Initial } as HomeUIState.Error.Initial
        assertTrue(limited.canTryAgain)
        server.enqueue(MockResponse().setResponseCode(404))
        val missing = awaitState(viewModel()) { it is HomeUIState.Error.Initial } as HomeUIState.Error.Initial
        assertFalse(missing.canTryAgain)
    }

    @Test
    fun detailFailure_retryLoadsContentWithoutGallery() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(json(feed("image")))
        val detail = detailViewModel(repository())
        val failure = awaitDetail(detail) as DetailUIState.Error
        assertTrue(failure.canRetry)
        detail.retry()
        val content = awaitDetail(detail) as DetailUIState.Content
        assertEquals("APOD 2026-12-06", content.title.value)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun detailMissing_showsNonRetryableError() = runTest {
        server.enqueue(json("[]"))
        val state = awaitDetail(detailViewModel(repository())) as DetailUIState.Error
        assertFalse(state.canRetry)
    }

    @Test
    fun detailLookup_doesNotAdvancePagination() = runTest {
        server.enqueue(json(feed("image", "2026-11-06")))
        server.enqueue(json(feed("image")))
        server.enqueue(json(feed("image", "2026-12-05")))
        val repository = repository()
        repository.getMedia(MediaId("2026-11-06")).getOrThrow()
        repository.refresh().getOrThrow()
        repository.loadNextPage().getOrThrow()
        server.takeRequest(5, TimeUnit.SECONDS)
        val initial = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        val next = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        assertEquals("261206", initial.queryParameter("date_to"))
        assertEquals("261205", next.queryParameter("date_to"))
        assertEquals(2, repository.feed.value.items.size)
    }

    @Test
    fun emptyWindow_continuesToOlderEntries() = runTest {
        server.enqueue(json(feed("image")))
        server.enqueue(json("[]"))
        server.enqueue(json(feed("image", "2026-11-14")))
        val repository = repository()
        repository.refresh().getOrThrow()
        repository.loadNextPage().getOrThrow()
        assertEquals(listOf("2026-12-06", "2026-11-14"), repository.feed.value.items.map { it.id.value })
        assertEquals(3, server.requestCount)
    }

    @Test
    fun emptyInitialWindow_loadsOlderContentWithoutScrollEvents() = runTest {
        server.enqueue(json("[]"))
        server.enqueue(json(feed("image", "2026-11-14")))
        val state = awaitState(viewModel()) { it is HomeUIState.Success } as HomeUIState.Success
        assertEquals(1, state.items.size)
        assertEquals("APOD 2026-11-14", state.items.single().title.value)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun archiveStart_stopsWithoutRequestingEarlierDates() = runTest {
        server.enqueue(json(feed("image", "1995-06-16")))
        val archiveClock = object : Clock {
            override fun now() = Instant.parse("1995-06-16T12:00:00Z")
        }
        val repository = repository(archiveClock)
        repository.refresh().getOrThrow()
        repository.loadNextPage().getOrThrow()
        assertFalse(repository.feed.value.hasMore)
        assertEquals(1, server.requestCount)
        val request = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        assertEquals("950616", request.queryParameter("date_from"))
    }

    @Test
    fun refreshAfterArchiveExhaustion_replacesOldEntriesAndResumesPagination() = runTest {
        var now = Instant.parse("1995-06-16T12:00:00Z")
        val advancingClock = object : Clock {
            override fun now() = now
        }
        server.enqueue(json(feed("image", "1995-06-16")))
        server.enqueue(json(feed("image")))
        server.enqueue(json(feed("image", "2026-12-05")))
        val repository = repository(advancingClock)
        repository.refresh().getOrThrow()
        assertFalse(repository.feed.value.hasMore)

        now = Instant.parse("2026-12-06T12:00:00Z")
        repository.refresh().getOrThrow()
        assertEquals(listOf("2026-12-06"), repository.feed.value.items.map { it.id.value })
        assertTrue(repository.feed.value.hasMore)

        repository.loadNextPage().getOrThrow()
        assertEquals(listOf("2026-12-06", "2026-12-05"), repository.feed.value.items.map { it.id.value })
        assertEquals(3, server.requestCount)
        server.takeRequest(5, TimeUnit.SECONDS)
        server.takeRequest(5, TimeUnit.SECONDS)
        val next = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        assertEquals("261205", next.queryParameter("date_to"))
    }

    @Test
    fun refreshPolicy_reusesFreshCacheAcrossInstancesAndForceFetchesNewContent() = runTest {
        server.enqueue(json(feed("image")))
        server.enqueue(json(feed("image").replace("APOD 2026-12-06", "Updated astronomy entry")))
        val repository = repository()
        RefreshGallery(repository, clock)().getOrThrow()
        assertEquals(clock.now(), repository.lastSuccessfulRefresh)

        val recreated = RefreshGallery(repository, clock)
        recreated().getOrThrow()
        assertEquals(1, server.requestCount)

        recreated(force = true).getOrThrow()
        assertEquals(2, server.requestCount)
        assertEquals("Updated astronomy entry", repository.feed.value.items.single().title.value)
    }

    @Test
    fun paginationDoesNotExtendFreshness_andFailedRefreshCanBeRetried() = runTest {
        var now = clock.now()
        val advancingClock = object : Clock {
            override fun now() = now
        }
        server.enqueue(json(feed("image")))
        server.enqueue(json(feed("image", "2026-12-05")))
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(json(feed("image").replace("APOD 2026-12-06", "Updated astronomy entry")))
        val repository = repository(advancingClock)
        val refresh = RefreshGallery(repository, advancingClock)
        refresh().getOrThrow()
        val refreshedAt = repository.lastSuccessfulRefresh

        now += 4.minutes
        repository.loadNextPage().getOrThrow()
        assertEquals(refreshedAt, repository.lastSuccessfulRefresh)
        now += 1.minutes

        assertTrue(refresh().isFailure)
        assertEquals(refreshedAt, repository.lastSuccessfulRefresh)
        assertEquals(2, repository.feed.value.items.size)
        refresh().getOrThrow()
        assertEquals(now, repository.lastSuccessfulRefresh)
        assertEquals("Updated astronomy entry", repository.feed.value.items.single().title.value)
        assertEquals(4, server.requestCount)
    }

    @Test
    fun invalidDetailDate_showsNonRetryableErrorWithoutRequestingNetwork() = runTest {
        for (id in listOf("not-a-date", "1995-06-15", "2026-12-07")) {
            val state = awaitDetail(detailViewModel(repository(), id)) as DetailUIState.Error
            assertFalse(state.canRetry)
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun emptyArchive_showsAnExplicitEmptyState() = runTest {
        server.enqueue(json("[]"))
        val archiveClock = object : Clock {
            override fun now() = Instant.parse("1995-06-16T12:00:00Z")
        }
        val viewModel = homeViewModel(repository(archiveClock), archiveClock)
        store.put("empty", viewModel)
        collectionScope.launch { viewModel.uiState.collect() }
        awaitState(viewModel) { it is HomeUIState.Empty }
        assertEquals(1, server.requestCount)
    }

    private suspend fun firstPage(repository: MediaRepository): List<Media> {
        repository.refresh().getOrThrow()
        return repository.feed.value.items
    }

    private fun repository(testClock: Clock = clock): MediaRepository {
        val service = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .addCallAdapterFactory(ApiResponseCallAdapterFactory.create())
            .build().create(NasaMediaService::class.java)
        return DefaultMediaRepository(service, MediaDtoMapper(VideoHtmlParser()), testClock)
    }

    private fun homeViewModel(repository: MediaRepository, testClock: Clock = clock) = HomeViewModel(
        observeMediaFeed = ObserveMediaFeed(repository),
        refreshGallery = RefreshGallery(repository, testClock),
        loadNextPage = LoadNextPage(repository),
        clock = testClock,
    )

    private fun viewModel() = homeViewModel(repository()).also {
        store.put("gallery-${System.identityHashCode(it)}", it)
        collectionScope.launch { it.uiState.collect() }
    }

    private fun detailViewModel(repository: MediaRepository, id: String = "2026-12-06") =
        DetailViewModel(MediaId(id), GetMedia(repository, clock)).also { store.put("detail-${System.identityHashCode(it)}", it) }

    private suspend fun awaitState(viewModel: HomeViewModel, predicate: (HomeUIState) -> Boolean) =
        withContext(Dispatchers.Default) { withTimeout(10_000) { viewModel.uiState.first(predicate) } }

    private suspend fun awaitDetail(viewModel: DetailViewModel) = withContext(Dispatchers.Default) {
        withTimeout(10_000) { viewModel.uiState.first { it !is DetailUIState.Loading } }
    }

    private fun json(body: String) = MockResponse().setHeader("Content-Type", "application/json").setBody(body)
    private fun feed(type: String, date: String = "2026-12-06") = "[${entry(type, date)}]"
    private fun entry(type: String, date: String = "2026-12-06") = """
        {"date":"$date","post_id":123,"title":"APOD $date","permalink":"https://science.nasa.gov/article/$date/",
         "media_type":"$type","explanation":"An astronomy description.","credit":"NASA","copyright":"NASA",
         "alt":"Astronomy image","url":"https://science.nasa.gov/article/$date/",
         "hdurl":"https://images.example.com/$date.jpg","basic_html":"<html></html>",
         "basic_html_url":"https://science.nasa.gov/wp-json/wp/v2/apod-basic/261206/html"}
    """.trimIndent()
}
