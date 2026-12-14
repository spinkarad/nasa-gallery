package app.nasagallery.ui.common

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object VerticalGradient {
    val imageScrim = Brush.verticalGradient(
        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.96f)),
    )
}
