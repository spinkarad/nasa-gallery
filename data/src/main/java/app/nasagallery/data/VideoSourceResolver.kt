package app.nasagallery.data

import app.nasagallery.common.entity.MediaUrl
import org.jsoup.Jsoup
import org.koin.core.annotation.Single

@Single
class VideoSourceResolver {
    fun resolve(html: String?): MediaUrl? = Jsoup.parseBodyFragment(html.orEmpty(), "https://science.nasa.gov/")
        .select("video[src], video source[src]")
        .asSequence()
        .map { it.absUrl("src") }
        .firstOrNull { it.startsWith("https://") }
        ?.let(::MediaUrl)
}
