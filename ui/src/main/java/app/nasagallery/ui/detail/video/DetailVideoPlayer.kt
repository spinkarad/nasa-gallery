package app.nasagallery.ui.detail.video

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import app.nasagallery.ui.R

@OptIn(UnstableApi::class)
@Composable
fun DetailVideoPlayer(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    var controller by remember(url) { mutableStateOf<VideoPlaybackController?>(null) }

    DisposableEffect(context, url) {
        val playback = VideoPlaybackController(context, url)
        controller = playback
        onDispose { playback.release() }
    }

    val playback = controller
    DisposableEffect(lifecycleOwner, playback) {
        val observer = object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) { playback?.pause() }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (playback != null) {
        val state by playback.uiState.collectAsStateWithLifecycle()
        VideoPlaybackContent(
            state,
            playback::togglePlayback,
            if (state.isPlaying) modifier.keepScreenOn() else modifier,
        ) {
            ContentFrame(
                player = playback.player,
                // Keep scrolling text and controls composited with the video.
                surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        Box(modifier.aspectRatio(VIDEO_ASPECT_RATIO).background(Color.Black))
    }
}

@Composable
internal fun VideoPlaybackContent(
    state: VideoPlaybackUiState,
    onPlayPauseClick: () -> Unit,
    modifier: Modifier = Modifier,
    videoContent: @Composable () -> Unit,
) {
    Box(modifier.aspectRatio(VIDEO_ASPECT_RATIO).background(Color.Black)) {
        videoContent()
        if (state.isLoading) CircularProgressIndicator(Modifier.align(Alignment.Center))
        if (state.hasError) {
            Text(
                stringResource(R.string.video_playback_error),
                color = Color.White,
                modifier = Modifier.align(Alignment.Center).padding(16.dp),
            )
        }
        IconButton(
            onClick = onPlayPauseClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.7f), CircleShape),
        ) {
            Icon(
                painter = painterResource(if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = stringResource(if (state.isPlaying) R.string.pause_video else R.string.play_video),
                tint = Color.White,
            )
        }
    }
}

private const val VIDEO_ASPECT_RATIO = 16f / 9f
