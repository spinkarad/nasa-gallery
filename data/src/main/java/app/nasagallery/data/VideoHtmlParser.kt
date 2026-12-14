package app.nasagallery.data

import app.nasagallery.domain.entity.MediaUrl
import org.jsoup.Jsoup
import org.koin.core.annotation.Single

@Single
class VideoHtmlParser {
    fun extractSources(html: String?): List<MediaUrl> = Jsoup.parseBodyFragment(html.orEmpty(), "https://science.nasa.gov/")
        .select("video[src], video source[src]")
        .map { MediaUrl(it.absUrl("src")) }
}
