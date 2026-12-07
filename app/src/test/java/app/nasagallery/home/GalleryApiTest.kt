package app.nasagallery.home

import androidx.lifecycle.ViewModelStore
import app.nasagallery.detail.DetailViewModel
import app.nasagallery.data.MediaRepository
import app.nasagallery.data.NasaMedia
import app.nasagallery.data.NasaMediaDtoToNasaMedia
import app.nasagallery.data.NasaMediaService
import app.nasagallery.data.VideoSourceResolver
import app.nasagallery.domain.GetMediaUseCase
import app.nasagallery.domain.entity.Day
import com.skydoves.sandwich.retrofit.adapters.ApiResponseCallAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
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
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Instant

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
    fun requestsWordPressDateWindowWithoutApiKey() = runTest {
        server.enqueue(json("[]"))
        repository().getMedia().getOrThrow()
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
        val media = repository().getMedia().getOrThrow().single() as NasaMedia.Image
        assertEquals("https://images.example.com/2026-12-06.jpg", media.url.value)
    }

    @Test
    fun acceptsIframeAndUnknownMediaWithoutLosingThePage() = runTest {
        server.enqueue(json("[${entry("iframe")},${entry("interactive", "2026-12-05")}]"))
        val media = repository().getMedia().getOrThrow()
        assertEquals(2, media.size)
        assertTrue(media.first() is NasaMedia.Video)
        assertTrue(media.last() is NasaMedia.Other)
        assertEquals("https://images.example.com/2026-12-06.jpg", (media.first() as NasaMedia.Video).thumbnailUrl?.value)
    }

    @Test
    fun videoHtmlSource_exposesPlayableMediaUrl() = runTest {
        val html = "<video controls><source src=\"https://media.example.com/movie.mp4?a=1&amp;b=2\" type=\"video/mp4\"></video>"
        server.enqueue(json(feed("video").replace("<html></html>", html.replace("\"", "\\\""))))
        val repository = repository()
        val media = repository.getMedia().getOrThrow().single() as NasaMedia.Video
        assertEquals("https://media.example.com/movie.mp4?a=1&b=2", media.url?.value)
        assertNull(requireNotNull(DetailViewModel(media.id, repository).media).externalVideoUrl)
    }

    @Test
    fun embeddedVideo_detailOffersOriginalPageInsteadOfNativePlayback() = runTest {
        server.enqueue(json(feed("iframe")))
        val repository = repository()
        val media = repository.getMedia().getOrThrow().single()
        val detail = requireNotNull(DetailViewModel(media.id, repository).media)
        assertNull(detail.videoUrl)
        assertEquals("https://science.nasa.gov/article/2026-12-06/", detail.externalVideoUrl?.value)
    }

    @Test
    fun embeddedVideo_nonWebUrlIsNotOfferedForRedirect() = runTest {
        server.enqueue(json(feed("iframe").replace("https://science.nasa.gov/article/2026-12-06/", "javascript:alert(1)")))
        val repository = repository()
        val media = repository.getMedia().getOrThrow().single()
        val detail = requireNotNull(DetailViewModel(media.id, repository).media)
        assertNull(detail.externalVideoUrl)
    }

    @Test
    fun imageWithoutFeaturedImageKeepsItsText() = runTest {
        server.enqueue(json(feed("image").replace("\"https://images.example.com/2026-12-06.jpg\"", "null")))
        val media = repository().getMedia().getOrThrow().single()
        assertTrue(media is NasaMedia.Other)
        assertEquals("APOD 2026-12-06", media.title.value)
    }

    @Test
    fun relativeDateLabels_monthAndYearBoundaries_keepOlderEntriesDated() = runTest {
        server.enqueue(json("[${entry("image")},${entry("image", "2026-12-05")},${entry("image", "2026-11-06")},${entry("image", "2025-12-06")}]"))
        val media = GetMediaUseCase(repository(), clock)().getOrThrow()
        assertEquals(
            listOf(Day.Today, Day.Yesterday, Day.Other("2026-11-06"), Day.Other("2025-12-06")),
            media.map { it.day },
        )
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
        assertEquals(1, success.items.filterIsInstance<GalleryItem.Media>().size)
        val failedRequest = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        val retryRequest = server.takeRequest(5, TimeUnit.SECONDS)!!.requestUrl!!
        assertEquals(failedRequest.queryParameter("date_from"), retryRequest.queryParameter("date_from"))
        assertEquals(failedRequest.queryParameter("date_to"), retryRequest.queryParameter("date_to"))
    }

    @Test
    fun paginationFailurePreservesEntriesAndRetriesTheSameWindow() = runTest {
        server.enqueue(json(feed("image")))
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(json(feed("video", "2026-12-05")))
        val viewModel = viewModel()
        awaitState(viewModel) { it is HomeUIState.Success }
        viewModel.requestData()
        val error = awaitState(viewModel) { it is HomeUIState.Error.Sequential } as HomeUIState.Error.Sequential
        assertEquals(1, error.items.filterIsInstance<GalleryItem.Media>().size)
        assertTrue(error.items.filterIsInstance<GalleryItem.Error>().single().canTryAgain)
        viewModel.requestData()
        val success = awaitState(viewModel) { it is HomeUIState.Success } as HomeUIState.Success
        assertEquals(2, success.items.filterIsInstance<GalleryItem.Media>().size)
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

    private fun repository(): MediaRepository {
        val service = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(Json { ignoreUnknownKeys = true }.asConverterFactory("application/json".toMediaType()))
            .addCallAdapterFactory(ApiResponseCallAdapterFactory.create())
            .build().create(NasaMediaService::class.java)
        return MediaRepository(service, NasaMediaDtoToNasaMedia(VideoSourceResolver()), Dispatchers.IO, clock)
    }

    private fun viewModel() = HomeViewModel(GetMediaUseCase(repository(), clock)).also {
        store.put("gallery-${System.identityHashCode(it)}", it)
        collectionScope.launch { it.viewState.collect() }
    }

    private suspend fun awaitState(viewModel: HomeViewModel, predicate: (HomeUIState) -> Boolean) =
        withContext(Dispatchers.Default) { withTimeout(10_000) { viewModel.viewState.first(predicate) } }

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
