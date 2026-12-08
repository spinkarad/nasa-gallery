package app.nasagallery.domain.entity

import app.nasagallery.common.entity.MediaExplanation
import app.nasagallery.common.entity.MediaId
import app.nasagallery.common.entity.MediaTitle
import app.nasagallery.common.entity.MediaUrl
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
}
