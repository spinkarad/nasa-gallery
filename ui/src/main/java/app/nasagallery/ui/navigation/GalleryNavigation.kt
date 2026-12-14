package app.nasagallery.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import app.nasagallery.domain.entity.MediaId
import app.nasagallery.ui.detail.DetailScreen
import app.nasagallery.ui.home.HomeScreen
import kotlinx.serialization.Serializable

@Serializable
private data object Home : NavKey

@Serializable
private data class Detail(val mediaId: String) : NavKey

@Composable
fun GalleryNavigation() {
    val backStack = rememberNavBackStack(Home)
    val onBack: () -> Unit = {
        if (backStack.size > 1) backStack.removeLastOrNull()
    }

    NavDisplay(
        modifier = Modifier.fillMaxSize(),
        backStack = backStack,
        onBack = onBack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Home> {
                HomeScreen(onItemClick = { id -> backStack.add(Detail(id.value)) })
            }
            entry<Detail> { key ->
                DetailScreen(
                    id = MediaId(key.mediaId),
                    onBackClick = dropUnlessResumed(block = onBack),
                )
            }
        },
    )
}
