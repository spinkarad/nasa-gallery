package app.nasagallery.ui.detail.video

import androidx.compose.runtime.Immutable

@Immutable
data class VideoPlaybackUiState(
    val isPlaying: Boolean = false,
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
)
