package app.nasagallery.data

import app.nasagallery.common.Mapper
import app.nasagallery.common.entity.MediaExplanation
import app.nasagallery.common.entity.MediaId
import app.nasagallery.common.entity.MediaTitle
import app.nasagallery.common.entity.MediaUrl
import kotlinx.datetime.LocalDate
import org.koin.core.annotation.Single

@Single
class NasaMediaDtoToNasaMedia(private val videoSourceResolver: VideoSourceResolver) : Mapper<List<NasaMediaDto>, Result<List<NasaMedia>>> {
    override suspend fun map(from: List<NasaMediaDto>) = runCatching {
        from.map { dto ->
            with(dto) {
                val id = MediaId(date)
                val title = MediaTitle(title)
                val explanation = MediaExplanation(explanation)
                val date = LocalDate.parse(date)
                val imageUrl = hdUrl?.takeIf { it.isNotBlank() }?.let(::MediaUrl)
                when (mediaType) {
                    "image" if imageUrl != null -> NasaMedia.Image(id, date, imageUrl, title, explanation)
                    "video", "iframe" -> {
                        val videoUrl = videoSourceResolver.resolve(basicHtml)
                        NasaMedia.Video(
                            id, date, videoUrl, title, explanation, imageUrl,
                            externalUrl = if (videoUrl == null) {
                                url?.takeIf { it.startsWith("https://") }?.let(::MediaUrl)
                            } else null,
                        )
                    }
                    else -> NasaMedia.Other(id, date, title, explanation)
                }
            }
        }
    }
}
