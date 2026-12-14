package app.nasagallery.di

import app.nasagallery.domain.MediaRepository
import app.nasagallery.domain.usecase.GetMedia
import app.nasagallery.domain.usecase.LoadNextPage
import app.nasagallery.domain.usecase.ObserveMediaFeed
import app.nasagallery.domain.usecase.RefreshGallery
import kotlin.time.Clock
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Module

@Module
class UseCaseModule {
    @Factory
    fun observeMediaFeed(repository: MediaRepository): ObserveMediaFeed = ObserveMediaFeed(repository)

    @Factory
    fun refreshGallery(repository: MediaRepository, clock: Clock): RefreshGallery = RefreshGallery(repository, clock)

    @Factory
    fun loadNextPage(repository: MediaRepository): LoadNextPage = LoadNextPage(repository)

    @Factory
    fun getMedia(repository: MediaRepository, clock: Clock): GetMedia = GetMedia(repository, clock)
}
