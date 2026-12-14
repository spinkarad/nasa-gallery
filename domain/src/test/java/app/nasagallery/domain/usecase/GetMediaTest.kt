package app.nasagallery.domain.usecase

import app.nasagallery.domain.MediaFailure
import app.nasagallery.domain.entity.MediaId
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GetMediaTest {
    private val clock = MutableClock()
    private val repository = FakeMediaRepository(clock)
    private val getMedia = GetMedia(repository, clock)

    @Test
    fun malformedAndImpossibleDates_doNotConsultRepository() = runTest {
        for (id in listOf("", "not-a-date", "2026-02-29", "2026-13-01")) {
            assertTrue(getMedia(MediaId(id)).exceptionOrNull() is MediaFailure.NotFound)
        }
        assertTrue(repository.requestedIds.isEmpty())
    }

    @Test
    fun datesOutsideArchive_doNotConsultRepository() = runTest {
        for (id in listOf("1995-06-15", "2026-12-07")) {
            assertTrue(getMedia(MediaId(id)).exceptionOrNull() is MediaFailure.NotFound)
        }
        assertTrue(repository.requestedIds.isEmpty())
    }

    @Test
    fun archiveStartTodayAndLeapDay_canLoadContent() = runTest {
        val entries = listOf(media("1995-06-16"), media("2026-12-06"), media("2024-02-29"))
        repository.media.putAll(entries.associateBy { it.id })

        for (entry in entries) {
            assertSame(entry, getMedia(entry.id).getOrThrow())
        }
        assertEquals(entries.map { it.id }, repository.requestedIds)
    }

    @Test
    fun utcMidnight_makesTheNextDayAvailable() = runTest {
        clock.instant = Instant.parse("2026-12-06T23:59:59Z")
        val entry = media("2026-12-07")
        repository.media[entry.id] = entry
        assertTrue(getMedia(entry.id).exceptionOrNull() is MediaFailure.NotFound)

        clock.instant = Instant.parse("2026-12-07T00:00:00Z")
        assertSame(entry, getMedia(entry.id).getOrThrow())
        assertEquals(listOf(entry.id), repository.requestedIds)
    }

    @Test
    fun validDate_preservesRepositoryFailure() = runTest {
        val failure = MediaFailure.Unavailable()
        repository.mediaFailure = failure
        assertSame(failure, getMedia(MediaId("2026-12-06")).exceptionOrNull())
    }
}
