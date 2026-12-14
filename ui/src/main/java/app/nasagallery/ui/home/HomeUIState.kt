package app.nasagallery.ui.home

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp
import app.nasagallery.domain.entity.MediaId
import app.nasagallery.domain.entity.MediaTitle
import app.nasagallery.ui.common.ImageResource
import app.nasagallery.ui.common.StringHolder


sealed class HomeUIState(open val items: List<GalleryItem>) {

    data object Empty : HomeUIState(emptyList())

    val isNotLoading get() = this !is Loading
    sealed class Loading(items: List<GalleryItem>) : HomeUIState(items) {
        object Initial : Loading(skeletonItems)
        class Sequential(items: List<GalleryItem>) : Loading(items)
    }

    class Success(override val items: List<GalleryItem.Media>, val hasMore: Boolean = true) : HomeUIState(items)
    sealed class Error(items: List<GalleryItem>) : HomeUIState(items) {
        class Initial(val text: StringHolder, val canTryAgain: Boolean) : Error(emptyList())
        class Sequential(items: List<GalleryItem>) : Error(items)
    }
}

private val skeletonItems = listOf(
    GalleryItem.Skeleton(true),
    GalleryItem.Skeleton(),
    GalleryItem.Skeleton(),
    GalleryItem.Skeleton(),
)

sealed class GalleryItem(open val isToday: Boolean) {

    @Immutable
    data class Media(
        val id: MediaId,
        override val isToday: Boolean,
        val date: StringHolder,
        val title: MediaTitle,
        val imageResource: ImageResource,
        val isVideo: Boolean,
    ) : GalleryItem(isToday)

    class Skeleton(isToday: Boolean = false) : GalleryItem(isToday)
    class Error(val text: StringHolder, val canTryAgain: Boolean) : GalleryItem(false)

    val height
        get() = if (isToday) TODAY_ITEM_HEIGHT else COMMON_ITEM_HEIGHT

    companion object {
        val TODAY_ITEM_HEIGHT = 220.dp
        val COMMON_ITEM_HEIGHT = 150.dp
    }
}


