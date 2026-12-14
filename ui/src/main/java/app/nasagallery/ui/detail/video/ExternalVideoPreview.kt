package app.nasagallery.ui.detail.video

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.nasagallery.ui.R
import app.nasagallery.ui.common.CommonAsyncImage

@Composable
internal fun ExternalVideoPreview(
    thumbnailUrl: String?,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) {
        if (thumbnailUrl != null) {
            CommonAsyncImage(
                model = thumbnailUrl,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                previewPlaceholderRes = R.drawable.ic_planet,
            )
        }
        IconButton(
            onClick = onPlayClick,
            modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.7f), CircleShape),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_play),
                contentDescription = stringResource(R.string.open_video_externally),
                tint = Color.White,
            )
        }
    }
}
