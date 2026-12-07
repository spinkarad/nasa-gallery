package app.nasagallery.detail

import android.R.attr.navigationIcon
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.nasagallery.NasaGalleryTheme
import app.nasagallery.R
import app.nasagallery.common.CommonAsyncImage
import app.nasagallery.common.CommonIcon
import app.nasagallery.common.ImageResource
import app.nasagallery.common.MaterialColors
import app.nasagallery.common.PreviewData
import app.nasagallery.common.VerticalGradient
import app.nasagallery.common.alpha60
import app.nasagallery.common.alpha70
import app.nasagallery.common.entity.MediaExplanation
import app.nasagallery.common.entity.MediaId
import app.nasagallery.common.entity.MediaTitle
import app.nasagallery.common.entity.MediaUrl
import app.nasagallery.common.get
import app.nasagallery.common.isNotNull
import app.nasagallery.detail.video.DetailVideoPlayer
import app.nasagallery.detail.video.ExternalVideoPreview
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

data class DetailScreen(val id: MediaId) : Screen {
    @Composable
    override fun Content() {
        val viewModel: DetailViewModel = koinViewModel(parameters = { parametersOf(id) })
        val uriHandler = LocalUriHandler.current
        DetailScreenContent(viewModel.media ?: return, uriHandler::openUri)
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun DetailScreenContent(state: DetailUIState, onOpenExternalVideo: (String) -> Unit) {
    NasaGalleryTheme {
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = { DetailTopBar(state.title.value, scrollBehavior) },
            containerColor = Color.Black,
        ) { innerPadding ->
            DetailColumn() {
                val url = state.url?.value
                Box(Modifier.padding(top = innerPadding.calculateTopPadding())) {
                    if (state.videoUrl != null) {
                        DetailVideoPlayer(state.videoUrl.value, Modifier.fillMaxWidth())
                    } else if (state.externalVideoUrl != null) {
                        ExternalVideoPreview(
                            thumbnailUrl = url,
                            onPlayClick = { onOpenExternalVideo(state.externalVideoUrl.value) },
                        )
                    } else if (url.isNotNull()) {
                        Image(url)
                    }
                    if (!state.isVideo) GradientBox(Modifier.align(Alignment.BottomCenter))
                    if (!state.isVideo) GradientBox(
                        Modifier
                            .rotate(180f)
                            .align(Alignment.TopCenter))
                }
                if (state.isVideo && state.videoUrl == null && state.externalVideoUrl == null) {
                    Text(stringResource(R.string.video_unavailable), Modifier.padding(16.dp), color = MaterialColors.Gray[400])
                }
                Explanation(
                    state.explanation.value,
                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                )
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
            containerColor = Color.Black.alpha70,
            scrolledContainerColor = Color.Black.alpha70,
        ),
        navigationIcon = {
            IconButton(onClick = { navigator?.pop() }) {
                CommonIcon(R.drawable.arrow_back, tint = MaterialColors.Gray[700])
            }
        },
        title = {
            Text(
                text = text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialColors.DeepPurple[200],
                fontWeight = FontWeight(700),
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
    val explanation = remember(text) {
        AnnotatedString.fromHtml(
            text,
            linkStyles = TextLinkStyles(style = SpanStyle(textDecoration = TextDecoration.Underline)),
        )
    }
    Text(
        text = explanation,
        fontSize = 15.sp,
        color = MaterialColors.Gray[600],
        modifier = modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp),
    )
}

@Composable
private fun GradientBox(modifier: Modifier = Modifier) = Box(
    modifier = modifier
        .requiredHeight(40.dp)
        .fillMaxWidth()
        .background(VerticalGradient.transparentToBlack)
)

@Preview
@Composable
private fun DetailScreenPreview() {
    DetailScreenContent(
        DetailUIState(
            MediaTitle("Title"),
            MediaUrl(""),
            MediaExplanation(stringResource(R.string.lorem_ipsum)),
        ),
        onOpenExternalVideo = {},
    )
}


