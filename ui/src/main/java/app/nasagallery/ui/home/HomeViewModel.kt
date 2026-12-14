package app.nasagallery.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.nasagallery.domain.MediaFailure
import app.nasagallery.domain.MediaFeed
import app.nasagallery.domain.entity.Media
import app.nasagallery.domain.usecase.LoadNextPage
import app.nasagallery.domain.usecase.ObserveMediaFeed
import app.nasagallery.domain.usecase.RefreshGallery
import app.nasagallery.ui.R
import app.nasagallery.ui.common.ImageResource
import app.nasagallery.ui.common.StringHolder
import kotlin.time.Clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.todayIn
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class HomeViewModel(
    observeMediaFeed: ObserveMediaFeed,
    private val refreshGallery: RefreshGallery,
    private val loadNextPage: LoadNextPage,
    private val clock: Clock,
) : ViewModel() {
    private sealed interface RequestState {
        data object Loading : RequestState
        data object Idle : RequestState
        data class Failed(val canRetry: Boolean) : RequestState
    }

    private val requestState = MutableStateFlow<RequestState>(RequestState.Loading)
    private var loadJob: Job? = null
    private var lastRequestWasRefresh = true

    val uiState = combine(observeMediaFeed(), requestState, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUIState.Loading.Initial)

    init {
        load(refresh = true)
    }

    fun onScrollPositionChange(lastVisible: Int?) {
        val state = uiState.value as? HomeUIState.Success ?: return
        if (state.hasMore && (lastVisible ?: 0) + ITEMS_TO_END_FETCH_THRESHOLD >= state.items.lastIndex) {
            load(refresh = false)
        }
    }

    fun requestData() = load(refresh = lastRequestWasRefresh)

    private fun load(refresh: Boolean) {
        if (loadJob?.isActive == true) return
        lastRequestWasRefresh = refresh
        requestState.value = RequestState.Loading
        loadJob = viewModelScope.launch {
            val result = if (refresh) refreshGallery() else loadNextPage()
            requestState.value = result.fold(
                onSuccess = { RequestState.Idle },
                onFailure = { RequestState.Failed((it as? MediaFailure)?.canRetry == true) },
            )
        }
    }

    private fun toUiState(feed: MediaFeed, request: RequestState): HomeUIState {
        val items = feed.items.map(::toGalleryItem)
        return when (request) {
            RequestState.Loading -> if (items.isEmpty()) HomeUIState.Loading.Initial
                else HomeUIState.Loading.Sequential(items + GalleryItem.Skeleton())
            RequestState.Idle -> if (items.isEmpty()) HomeUIState.Empty else HomeUIState.Success(items, feed.hasMore)
            is RequestState.Failed -> {
                val message = StringHolder.Resource(R.string.unknown_error)
                if (items.isEmpty()) HomeUIState.Error.Initial(message, request.canRetry)
                else HomeUIState.Error.Sequential(items + GalleryItem.Error(message, request.canRetry))
            }
        }
    }

    private fun toGalleryItem(media: Media): GalleryItem.Media {
        val dayDifference = media.date.daysUntil(clock.todayIn(TimeZone.UTC))
        val date = when (dayDifference) {
            0 -> StringHolder.Resource(R.string.today)
            1 -> StringHolder.Resource(R.string.yesterday)
            else -> StringHolder.Date(media.date)
        }
        val imageUrl = when (media) {
            is Media.Image -> media.url
            is Media.Video -> media.thumbnailUrl
            is Media.Other -> null
        }
        return GalleryItem.Media(
            id = media.id,
            isToday = dayDifference == 0,
            date = date,
            title = media.title,
            imageResource = imageUrl?.value?.let(ImageResource::Url) ?: ImageResource.Drawable(R.drawable.ic_planet),
            isVideo = media is Media.Video,
        )
    }

    private companion object {
        const val ITEMS_TO_END_FETCH_THRESHOLD = 5
    }
}
