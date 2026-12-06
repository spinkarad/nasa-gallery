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
                    "video", "iframe" -> NasaMedia.Video(
                        id, date, videoSourceResolver.resolve(basicHtml), title, explanation, imageUrl
                    )
                    else -> NasaMedia.Other(id, date, title, explanation)
                }
            }
        }
    }
}
