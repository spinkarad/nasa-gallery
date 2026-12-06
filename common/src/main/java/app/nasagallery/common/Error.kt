package app.nasagallery.common

class ConnectionError(cause: Throwable? = null) : IllegalStateException("No connection", cause)

class HttpError(val statusCode: Int) : IllegalStateException("Data request failed (HTTP $statusCode)") {
    val canRetry: Boolean
        get() = statusCode == 408 || statusCode == 429 || statusCode in 500..599
}
