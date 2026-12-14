package app.nasagallery.domain.entity

import kotlinx.datetime.LocalDate

sealed interface Media {
    val id: MediaId
    val date: LocalDate
    val title: MediaTitle
    val explanation: MediaExplanation

    data class Image(
        override val id: MediaId,
        override val date: LocalDate,
        val url: MediaUrl,
        override val title: MediaTitle,
        override val explanation: MediaExplanation,
    ) : Media

    data class Video(
        override val id: MediaId,
        override val date: LocalDate,
        val source: VideoSource,
        override val title: MediaTitle,
        override val explanation: MediaExplanation,
        val thumbnailUrl: MediaUrl?,
    ) : Media

    data class Other(
        override val id: MediaId,
        override val date: LocalDate,
        override val title: MediaTitle,
        override val explanation: MediaExplanation,
    ) : Media
}

sealed interface VideoSource {
    data class Direct(val url: MediaUrl) : VideoSource
    data class External(val url: MediaUrl) : VideoSource
    data object Unavailable : VideoSource

    companion object {
        fun select(directUrls: List<MediaUrl>, externalUrl: MediaUrl?): VideoSource {
            val directUrl = directUrls.firstOrNull { it.value.startsWith("https://") }
            return when {
                directUrl != null -> Direct(directUrl)
                externalUrl?.value?.startsWith("https://") == true -> External(externalUrl)
                else -> Unavailable
            }
        }
    }
}
