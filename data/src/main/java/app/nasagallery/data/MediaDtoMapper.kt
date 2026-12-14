package app.nasagallery.data

import app.nasagallery.domain.entity.Media
import app.nasagallery.domain.entity.MediaExplanation
import app.nasagallery.domain.entity.MediaId
import app.nasagallery.domain.entity.MediaTitle
import app.nasagallery.domain.entity.MediaUrl
import app.nasagallery.domain.entity.VideoSource
import kotlinx.datetime.LocalDate
import org.koin.core.annotation.Single

@Single
class MediaDtoMapper(private val videoHtmlParser: VideoHtmlParser) {
    fun map(from: List<NasaMediaDto>): Result<List<Media>> = runCatching {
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
                        val source = VideoSource.select(
                            directUrls = videoHtmlParser.extractSources(basicHtml),
                            externalUrl = url?.let(::MediaUrl),
                        )
                        Media.Video(id, date, source, title, explanation, imageUrl)
                    }
                    else -> Media.Other(id, date, title, explanation)
                }
            }
        }
    }
}
