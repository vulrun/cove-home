package app.cove.home.ui.common

import android.content.Context
import android.graphics.Paint
import android.text.TextPaint
import android.util.TypedValue

/**
 * Lays out every app label once, off the main thread, in the style of [IconLabel]. The first
 * label that needs a fallback font (an emoji, another script) loads that font, which took 5 ms
 * inside a scroll frame on a Pixel 7a; doing it here also caches the shaped words, which the
 * platform shares across threads.
 */
object LabelWarmup {
    private val done = HashSet<String>()

    fun warm(context: Context, labels: Collection<String>) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 13f, context.resources.displayMetrics)
            letterSpacing = -0.1f / 13f
        }
        synchronized(done) {
            for (label in labels) if (done.add(label)) paint.measureText(label)
        }
    }
}
