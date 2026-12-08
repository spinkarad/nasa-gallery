package app.nasagallery.detail

import app.nasagallery.common.entity.MediaExplanation
import app.nasagallery.common.entity.MediaTitle
import app.nasagallery.common.entity.MediaUrl

sealed interface DetailUIState {
    data object Loading : DetailUIState
    data class Error(val canRetry: Boolean) : DetailUIState
    data class Content(
        val title: MediaTitle,
        val media: DetailContent,
        val explanation: MediaExplanation,
    ) : DetailUIState
}

sealed interface DetailContent {
    data class Image(val url: MediaUrl) : DetailContent
    data class Video(val url: MediaUrl) : DetailContent
    data class ExternalVideo(val thumbnailUrl: MediaUrl?, val url: MediaUrl) : DetailContent
    data class UnavailableVideo(val thumbnailUrl: MediaUrl?) : DetailContent
    data object Other : DetailContent
}
