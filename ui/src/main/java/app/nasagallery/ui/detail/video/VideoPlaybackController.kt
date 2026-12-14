package app.nasagallery.ui.detail.video

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class VideoPlaybackController(context: Context, url: String) {
    val player = ExoPlayer.Builder(context.applicationContext).build()
    private val mutableUiState = MutableStateFlow(VideoPlaybackUiState())
    val uiState = mutableUiState.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            mutableUiState.value = VideoPlaybackUiState(
                isPlaying = shouldShowPause,
                isLoading = player.playbackState == Player.STATE_BUFFERING,
                hasError = player.playerError != null,
            )
        }
    }

    init {
        player.setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
            true,
        )
        player.setHandleAudioBecomingNoisy(true)
        player.addListener(listener)
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
    }

    private val shouldShowPause: Boolean
        get() = player.playWhenReady && player.playerError == null &&
            player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED

    fun togglePlayback() {
        if (shouldShowPause) {
            pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition()
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
    }

    fun pause() = player.pause()

    fun release() {
        player.removeListener(listener)
        player.release()
    }
}
