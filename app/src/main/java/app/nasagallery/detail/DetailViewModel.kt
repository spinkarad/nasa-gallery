package app.nasagallery.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nasagallery.common.entity.MediaId
import app.nasagallery.domain.MediaFailure
import app.nasagallery.domain.MediaRepository
import app.nasagallery.domain.entity.Media
import app.nasagallery.domain.entity.VideoSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.InjectedParam

@KoinViewModel
class DetailViewModel(
    @InjectedParam private val id: MediaId,
    private val repository: MediaRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<DetailUIState>(DetailUIState.Loading)
    val uiState = mutableUiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        retry()
    }

    fun retry() {
        if (loadJob?.isActive == true) return
        mutableUiState.value = DetailUIState.Loading
        loadJob = viewModelScope.launch {
            mutableUiState.value = repository.getMedia(id).fold(
                onSuccess = { DetailUIState.Content(it.title, toContent(it), it.explanation) },
                onFailure = { DetailUIState.Error((it as? MediaFailure)?.canRetry == true) },
            )
        }
    }

    private fun toContent(media: Media): DetailContent = when (media) {
        is Media.Image -> DetailContent.Image(media.url)
        is Media.Other -> DetailContent.Other
        is Media.Video -> when (val source = media.source) {
            is VideoSource.Direct -> DetailContent.Video(source.url)
            is VideoSource.External -> DetailContent.ExternalVideo(media.thumbnailUrl, source.url)
            VideoSource.Unavailable -> DetailContent.UnavailableVideo(media.thumbnailUrl)
        }
    }
}
