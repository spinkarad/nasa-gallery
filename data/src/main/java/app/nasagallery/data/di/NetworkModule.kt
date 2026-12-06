package app.nasagallery.data.di

import app.nasagallery.data.NasaMediaService
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.skydoves.sandwich.retrofit.adapters.ApiResponseCallAdapterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import retrofit2.Retrofit

@Module
@ComponentScan
class NetworkModule {

    @Single
    fun networkService(): NasaMediaService {
        val interceptor = HttpLoggingInterceptor()
        interceptor.setLevel(HttpLoggingInterceptor.Level.BASIC)
        val okHttp = OkHttpClient.Builder().addInterceptor(interceptor).build()
        val json = Json { ignoreUnknownKeys = true }
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl("https://science.nasa.gov/")
            .addConverterFactory(json.asConverterFactory(contentType))
            .client(okHttp)
            .addCallAdapterFactory(ApiResponseCallAdapterFactory.create())
            .build()
            .create(NasaMediaService::class.java)
    }
}
