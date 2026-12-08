package app.nasagallery.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NasaMediaDto(
    val date: String,
    val explanation: String,
    @SerialName("hdurl")
    val hdUrl: String? = null,
    @SerialName("media_type")
    val mediaType: String,
    val title: String,
    val url: String? = null,
    @SerialName("basic_html")
    val basicHtml: String? = null,
)
