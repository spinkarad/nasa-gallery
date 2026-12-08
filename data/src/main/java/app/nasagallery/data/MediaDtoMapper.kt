package app.nasagallery.data

import app.nasagallery.common.Mapper
import app.nasagallery.common.entity.MediaExplanation
import app.nasagallery.common.entity.MediaId
import app.nasagallery.common.entity.MediaTitle
import app.nasagallery.common.entity.MediaUrl
import app.nasagallery.domain.entity.Media
import app.nasagallery.domain.entity.VideoSource
import kotlinx.datetime.LocalDate
import org.koin.core.annotation.Single

@Single
class MediaDtoMapper(private val videoSourceResolver: VideoSourceResolver) : Mapper<List<NasaMediaDto>, Result<List<Media>>> {
    override suspend fun map(from: List<NasaMediaDto>) = runCatching {
        from.map { dto ->
            with(dto) {
                val id = MediaId(date)
                val title = MediaTitle(title)
                val explanation = MediaExplanation(explanation)
                val date = LocalDate.parse(date)
                val imageUrl = hdUrl?.takeIf { it.isNotBlank() }?.let(::MediaUrl)
                when (mediaType) {
                    "image" if imageUrl != null -> Media.Image(id, date, imageUrl, title, explanation)
                    "video", "iframe" -> {
                        val videoUrl = videoSourceResolver.resolve(basicHtml)
                        val externalUrl = url?.takeIf { it.startsWith("https://") }?.let(::MediaUrl)
                        val source = when {
                            videoUrl != null -> VideoSource.Direct(videoUrl)
                            externalUrl != null -> VideoSource.External(externalUrl)
                            else -> VideoSource.Unavailable
                        }
                        Media.Video(id, date, source, title, explanation, imageUrl)
                    }
                    else -> Media.Other(id, date, title, explanation)
                }
            }
        }
    }
}
