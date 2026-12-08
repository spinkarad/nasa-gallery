package app.nasagallery.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.nasagallery.NasaGalleryTheme
import app.nasagallery.R
import app.nasagallery.common.CommonAsyncImage
import app.nasagallery.common.CommonIcon
import app.nasagallery.common.entity.MediaExplanation
import app.nasagallery.common.entity.MediaId
import app.nasagallery.common.entity.MediaTitle
import app.nasagallery.common.entity.MediaUrl
import app.nasagallery.detail.video.DetailVideoPlayer
import app.nasagallery.detail.video.ExternalVideoPreview
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

interface DetailScreenActions {
    fun retry()
    fun openExternalVideo(url: String)
}

data class DetailScreen(val id: MediaId) : Screen {
    @Composable
    override fun Content() {
        val viewModel: DetailViewModel = koinViewModel(parameters = { parametersOf(id) })
        val uriHandler = LocalUriHandler.current
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val actions = remember(viewModel, uriHandler) {
            object : DetailScreenActions {
                override fun retry() = viewModel.retry()
                override fun openExternalVideo(url: String) = uriHandler.openUri(url)
            }
        }
        DetailScreenContent(state, actions)
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun DetailScreenContent(state: DetailUIState, actions: DetailScreenActions) {
    NasaGalleryTheme {
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                DetailTopBar((state as? DetailUIState.Content)?.title?.value ?: stringResource(R.string.media_details), scrollBehavior)
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { innerPadding ->
            when (state) {
                DetailUIState.Loading -> Box(Modifier.fillMaxSize().padding(innerPadding)) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                is DetailUIState.Error -> Column(
                    Modifier.fillMaxSize().padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(stringResource(R.string.unknown_error), color = MaterialTheme.colorScheme.onSurface)
                    if (state.canRetry) OutlinedButton(onClick = actions::retry) {
                        Text(stringResource(R.string.try_again))
                    }
                }
                is DetailUIState.Content -> DetailColumn {
                    Box(Modifier.padding(top = innerPadding.calculateTopPadding())) {
                        when (val media = state.media) {
                            is DetailContent.Image -> {
                                Image(media.url.value)
                                GradientBox(Modifier.align(Alignment.BottomCenter))
                                GradientBox(Modifier.rotate(180f).align(Alignment.TopCenter))
                            }
                            is DetailContent.Video -> DetailVideoPlayer(media.url.value, Modifier.fillMaxWidth())
                            is DetailContent.ExternalVideo -> ExternalVideoPreview(
                                thumbnailUrl = media.thumbnailUrl?.value,
                                onPlayClick = { actions.openExternalVideo(media.url.value) },
                            )
                            is DetailContent.UnavailableVideo -> Column {
                                media.thumbnailUrl?.let { Image(it.value) }
                                Text(stringResource(R.string.video_unavailable), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            DetailContent.Other -> Unit
                        }
                    }
                    Explanation(state.explanation.value, Modifier.padding(bottom = innerPadding.calculateBottomPadding()))
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun DetailTopBar(text: String, scrollBehavior: TopAppBarScrollBehavior) {
    val navigator = LocalNavigator.current
    LargeTopAppBar(
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        ),
        navigationIcon = {
            IconButton(onClick = { navigator?.pop() }) {
                CommonIcon(R.drawable.arrow_back, tint = MaterialTheme.colorScheme.onSurface)
            }
        },
        title = {
            Text(
                text = text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
        },
    )
}

@Composable
private fun DetailColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) = Column(
    modifier = modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState()),
    content = content,
)

@Composable
private fun Image(url: String, modifier: Modifier = Modifier) =
    CommonAsyncImage(
        model = url,
        modifier.fillMaxWidth(),
        contentScale = ContentScale.FillWidth,
        previewPlaceholderRes = R.drawable.ic_planet
    )

@Composable
private fun Explanation(text: String, modifier: Modifier = Modifier) {
    val linkColor = MaterialTheme.colorScheme.primary
    val explanation = remember(text, linkColor) {
        AnnotatedString.fromHtml(
            text,
            linkStyles = TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
        )
    }
    Text(
        text = explanation,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp),
    )
}

@Composable
private fun GradientBox(modifier: Modifier = Modifier) {
    val background = MaterialTheme.colorScheme.background
    val gradient = remember(background) { Brush.verticalGradient(listOf(Color.Transparent, background)) }
    Box(modifier.requiredHeight(40.dp).fillMaxWidth().background(gradient))
}

@Preview
@Composable
private fun DetailScreenPreview() {
    DetailScreenContent(
        DetailUIState.Content(
            MediaTitle("Title"),
            DetailContent.Image(MediaUrl("")),
            MediaExplanation(stringResource(R.string.lorem_ipsum)),
        ),
        actions = object : DetailScreenActions {
            override fun retry() = Unit
            override fun openExternalVideo(url: String) = Unit
        },
    )
}


