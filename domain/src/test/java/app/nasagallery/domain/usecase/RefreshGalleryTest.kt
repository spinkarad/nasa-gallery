package app.nasagallery.domain.usecase

import app.nasagallery.domain.MediaFailure
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class RefreshGalleryTest {
    private val clock = MutableClock()
    private val repository = FakeMediaRepository(clock)
    private val refresh = RefreshGallery(repository, clock)

    @Test
    fun firstCallLoadsAndRecreatedUseCasesReuseFreshEmptyFeed() = runTest {
        refresh().getOrThrow()
        RefreshGallery(repository, clock)().getOrThrow()

        assertEquals(1, repository.refreshCalls)
        assertTrue(repository.feed.value.items.isEmpty())
    }

    @Test
    fun freshnessExpiresAtExactlyFiveMinutes() = runTest {
        refresh().getOrThrow()
        clock.instant += 5.minutes - 1.milliseconds
        refresh().getOrThrow()
        assertEquals(1, repository.refreshCalls)

        clock.instant += 1.milliseconds
        refresh().getOrThrow()
        assertEquals(2, repository.refreshCalls)
    }

    @Test
    fun forceBypassesFreshCache() = runTest {
        refresh().getOrThrow()
        refresh(force = true).getOrThrow()
        assertEquals(2, repository.refreshCalls)
    }

    @Test
    fun failedStaleRefresh_canBeRetriedImmediately() = runTest {
        refresh().getOrThrow()
        val refreshedAt = repository.lastSuccessfulRefresh
        clock.instant += 5.minutes
        val failure = MediaFailure.Unavailable()
        repository.refreshAction = { Result.failure(failure) }

        assertSame(failure, refresh().exceptionOrNull())
        assertEquals(refreshedAt, repository.lastSuccessfulRefresh)
        repository.refreshAction = { Result.success(Unit) }
        refresh().getOrThrow()
        assertEquals(3, repository.refreshCalls)
        assertEquals(clock.now(), repository.lastSuccessfulRefresh)
    }

    @Test
    fun clockMovingBackwards_doesNotMakeCacheFreshIndefinitely() = runTest {
        refresh().getOrThrow()
        clock.instant -= 1.minutes
        refresh().getOrThrow()
        assertEquals(2, repository.refreshCalls)
    }

    @Test
    fun cancellationPropagatesWithoutMakingCacheFresh() = runTest {
        val cancellation = CancellationException("Cancelled refresh")
        repository.refreshAction = { throw cancellation }
        try {
            refresh()
            fail("Expected refresh cancellation")
        } catch (error: CancellationException) {
            assertSame(cancellation, error)
        }
        assertNull(repository.lastSuccessfulRefresh)

        repository.refreshAction = { Result.success(Unit) }
        refresh().getOrThrow()
        assertEquals(2, repository.refreshCalls)
    }
}
