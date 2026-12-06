package app.nasagallery.data

import com.skydoves.sandwich.ApiResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface NasaMediaService {
    @GET("wp-json/wp/v2/apod-basic")
    suspend fun getMedia(
        @Query("date_from") startDate: String,
        @Query("date_to") endDate: String,
        @Query("per_page") perPage: Int = 25,
    ): ApiResponse<List<NasaMediaDto>>
}
