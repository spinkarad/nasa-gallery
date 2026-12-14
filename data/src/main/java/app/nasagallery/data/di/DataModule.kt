package app.nasagallery.data.di

import app.nasagallery.data.DefaultMediaRepository
import app.nasagallery.data.MediaDtoMapper
import app.nasagallery.data.NasaMediaService
import app.nasagallery.domain.MediaRepository
import kotlin.time.Clock
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module(includes = [NetworkModule::class])
@ComponentScan("app.nasagallery.data")
class DataModule {
    @Single
    fun clock(): Clock = Clock.System

    @Single
    fun mediaRepository(
        service: NasaMediaService,
        mapper: MediaDtoMapper,
        clock: Clock,
    ): MediaRepository = DefaultMediaRepository(service, mapper, clock)
}
