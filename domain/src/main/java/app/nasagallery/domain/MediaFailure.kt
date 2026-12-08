package app.nasagallery.domain

sealed class MediaFailure(val canRetry: Boolean, message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Unavailable(cause: Throwable? = null) : MediaFailure(true, "Media is temporarily unavailable", cause)
    class Rejected : MediaFailure(false, "Media request was rejected")
    class NotFound : MediaFailure(false, "Media was not found")
    class InvalidContent(cause: Throwable) : MediaFailure(false, "Media content is invalid", cause)
}
