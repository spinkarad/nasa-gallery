package app.nasagallery

import android.app.Application
import app.nasagallery.di.AppModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.plugin.module.dsl.startKoin
import org.koin.core.annotation.KoinApplication
import timber.log.Timber


@KoinApplication(modules = [AppModule::class])
class NasaGalleryApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin()
        initTimber()
    }

    private fun initKoin() = startKoin<NasaGalleryApplication> {
        androidLogger()
        androidContext(this@NasaGalleryApplication)
    }

    private fun initTimber(){
        if(BuildConfig.DEBUG){
            Timber.plant(Timber.DebugTree())
        }
    }
}
