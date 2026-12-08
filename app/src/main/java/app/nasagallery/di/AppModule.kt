package app.nasagallery.di

import app.nasagallery.data.DefaultMediaRepository
import app.nasagallery.data.MediaDtoMapper
import app.nasagallery.data.NasaMediaService
import app.nasagallery.data.di.DataModule
import app.nasagallery.domain.MediaRepository
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module(includes = [DataModule::class])
@ComponentScan("app.nasagallery")
class AppModule {
    @Single
    fun mediaRepository(
        service: NasaMediaService,
        mapper: MediaDtoMapper,
        dispatcher: CoroutineDispatcher,
        clock: Clock,
    ): MediaRepository = DefaultMediaRepository(service, mapper, dispatcher, clock)
}
