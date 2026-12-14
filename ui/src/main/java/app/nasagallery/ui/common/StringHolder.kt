package app.nasagallery.ui.common

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.LocalDate as JavaLocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

interface StringHolder {
    @get:Composable
    val string: String

    class Resource(@StringRes val resId: Int, private val args: List<Any>) : StringHolder {

        constructor(@StringRes resId: Int, vararg args: Any) : this(resId, args.toList())

        override val string
            @Composable get() = stringResource(resId, *args.toTypedArray())
    }

    class Date(private val value: LocalDate) : StringHolder {
        override val string: String
            @Composable get() {
                val locale = LocalConfiguration.current.locales[0]
                val currentYear = JavaLocalDate.now(ZoneOffset.UTC).year
                val formatter = remember(locale, value.year, currentYear) {
                    val skeleton = if (value.year == currentYear) "MMMd" else "yMMMd"
                    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
                }
                return value.toJavaLocalDate().format(formatter)
            }
    }

    class Value(private val value: String) : StringHolder {
        override val string @Composable get() = value
    }
}
