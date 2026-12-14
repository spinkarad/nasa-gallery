package app.nasagallery.ui.detail

import app.nasagallery.domain.entity.MediaExplanation
import app.nasagallery.domain.entity.MediaTitle
import app.nasagallery.domain.entity.MediaUrl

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
