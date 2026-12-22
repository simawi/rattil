package com.noorquran.app.ui

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.res.ResourcesCompat
import com.noorquran.app.R

/**
 * Quranic text fonts (both SIL Open Font License 1.1; licence texts in
 * assets/licenses/). Amiri Quran is the Mushaf default; Scheherazade New
 * is the selectable alternative in settings.
 */
val AmiriQuranFamily = FontFamily(Font(R.font.amiri_quran))
val ScheherazadeFamily = FontFamily(Font(R.font.scheherazade_new))

const val READER_FONT_AMIRI = "amiri"
const val READER_FONT_SCHEHERAZADE = "scheherazade"

fun readerFontFamily(setting: String): FontFamily =
    if (setting == READER_FONT_SCHEHERAZADE) ScheherazadeFamily else AmiriQuranFamily

/** Native typeface for Canvas-drawn Mushaf lines and share images. */
fun readerTypeface(context: Context, setting: String): Typeface {
    val resId =
        if (setting == READER_FONT_SCHEHERAZADE) R.font.scheherazade_new
        else R.font.amiri_quran
    return ResourcesCompat.getFont(context, resId) ?: Typeface.SERIF
}
