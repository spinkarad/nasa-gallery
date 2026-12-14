package app.nasagallery.di

import app.nasagallery.data.di.DataModule
import app.nasagallery.ui.di.UiModule
import org.koin.core.annotation.Module

@Module(includes = [DataModule::class, UseCaseModule::class, UiModule::class])
class AppModule
