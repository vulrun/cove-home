package app.cove.home.widgets

import android.annotation.SuppressLint
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import kotlin.math.ceil
import kotlin.math.hypot

/**
 * W1: one view per widget for as long as the Home screen is on screen. A widget whose cell leaves
 * the composition (entering edit mode, a page far from the current one, a move to another page)
 * gets the same view back, so it isn't inflated again and lists inside it don't reload.
 */
class WidgetViews(private val host: AppWidgetHost) {
    private val views = HashMap<Int, AppWidgetHostView>()

    fun obtain(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView {
        val v = views.getOrPut(appWidgetId) { host.createView(context, appWidgetId, info) }
        // The cell that showed it last may be leaving in this same frame.
        (v.parent as? ViewGroup)?.removeView(v)
        return v
    }

    /** Forgets the views of widgets that are no longer on the Home screen. */
    fun retain(appWidgetIds: Set<Int>) {
        views.keys.retainAll(appWidgetIds)
    }
}

/** The launcher's widget host (W1–W3). */
class CoveWidgetHost(context: Context) : AppWidgetHost(context.applicationContext, HOST_ID) {
    override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
        CoveWidgetHostView(context)

    companion object {
        const val HOST_ID = 0x0C0E
    }
}

/**
 * A widget view that reports a long press anywhere on it, even over the widget's own buttons
 * and lists, and then takes the rest of the gesture away from them so it can be dragged.
 */
// The view handles no clicks itself: taps go to the widget's own views, and onTouchEvent only
// tracks the long press. Calling performClick on every touch-up would announce false clicks.
@SuppressLint("ClickableViewAccessibility")
class CoveWidgetHostView(context: Context) : AppWidgetHostView(context) {
    /** Called with the press position in this view's pixels. */
    var onLongPress: ((Float, Float) -> Unit)? = null
    private var downX = 0f
    private var downY = 0f
    private var longPressed = false
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val trigger = Runnable {
        longPressed = true
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        onLongPress?.invoke(downX, downY)
        val cancel = MotionEvent.obtain(0, 0, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        for (i in 0 until childCount) getChildAt(i).dispatchTouchEvent(cancel)
        cancel.recycle()
    }

    private fun track(ev: MotionEvent) {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                longPressed = false
                downX = ev.x; downY = ev.y
                removeCallbacks(trigger)
                postDelayed(trigger, ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_MOVE -> if (hypot(ev.x - downX, ev.y - downY) > slop) removeCallbacks(trigger)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> removeCallbacks(trigger)
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        track(ev)
        return longPressed
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        track(ev)
        // Keep receiving the gesture on empty widget areas so the long press can fire.
        return true
    }

    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
        if (disallowIntercept) removeCallbacks(trigger)
        super.requestDisallowInterceptTouchEvent(disallowIntercept)
    }
}

/** Widget size rules (W3, W11). Cell sizes are in pixels. */
object WidgetSizing {
    data class Spans(val x: Int, val y: Int)

    fun defaultSpans(info: AppWidgetProviderInfo, cellW: Float, cellH: Float, cols: Int, rows: Int): Spans {
        if (Build.VERSION.SDK_INT >= 31 && info.targetCellWidth > 0 && info.targetCellHeight > 0) {
            return Spans(info.targetCellWidth.coerceIn(1, cols), info.targetCellHeight.coerceIn(1, rows))
        }
        return Spans(span(info.minWidth, cellW, cols), span(info.minHeight, cellH, rows))
    }

    fun minSpans(info: AppWidgetProviderInfo, cellW: Float, cellH: Float, cols: Int, rows: Int): Spans {
        val d = defaultSpans(info, cellW, cellH, cols, rows)
        val canX = info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0
        val canY = info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0
        val mw = if (info.minResizeWidth in 1..info.minWidth) info.minResizeWidth else info.minWidth
        val mh = if (info.minResizeHeight in 1..info.minHeight) info.minResizeHeight else info.minHeight
        return Spans(
            if (canX) span(mw, cellW, cols).coerceAtMost(d.x) else d.x,
            if (canY) span(mh, cellH, rows).coerceAtMost(d.y) else d.y,
        )
    }

    fun maxSpans(info: AppWidgetProviderInfo, cellW: Float, cellH: Float, cols: Int, rows: Int): Spans {
        val d = defaultSpans(info, cellW, cellH, cols, rows)
        val canX = info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0
        val canY = info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0
        var mx = cols
        var my = rows
        if (Build.VERSION.SDK_INT >= 31) {
            if (info.maxResizeWidth > 0) mx = span(info.maxResizeWidth, cellW, cols).coerceAtLeast(d.x)
            if (info.maxResizeHeight > 0) my = span(info.maxResizeHeight, cellH, rows).coerceAtLeast(d.y)
        }
        return Spans(if (canX) mx else d.x, if (canY) my else d.y)
    }

    private fun span(px: Int, cell: Float, max: Int): Int =
        if (cell <= 0f) 1 else ceil(px / cell - 0.05f).toInt().coerceIn(1, max)

    /**
     * Tells the provider the size its content is drawn at, in whole dp. Nothing is sent when
     * Android already has that size: a provider answers every report by sending its views again,
     * and some redraw the whole widget when they do.
     */
    fun reportSize(awm: AppWidgetManager, appWidgetId: Int, widthDp: Int, heightDp: Int) {
        if (sameSize(runCatching { awm.getAppWidgetOptions(appWidgetId) }.getOrNull(), widthDp, heightDp)) return
        val b = Bundle()
        b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
        b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
        b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
        b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        if (Build.VERSION.SDK_INT >= 31) {
            b.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(SizeF(widthDp.toFloat(), heightDp.toFloat())))
        }
        runCatching { awm.updateAppWidgetOptions(appWidgetId, b) }
    }

    private fun sameSize(cur: Bundle?, w: Int, h: Int): Boolean {
        if (cur == null) return false
        val same = cur.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, -1) == w &&
            cur.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, -1) == w &&
            cur.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, -1) == h &&
            cur.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, -1) == h
        if (!same || Build.VERSION.SDK_INT < 31) return same
        val sizes = if (Build.VERSION.SDK_INT >= 33) {
            cur.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        } else {
            @Suppress("DEPRECATION")
            cur.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        }
        return sizes?.singleOrNull()?.let { it.width == w.toFloat() && it.height == h.toFloat() } == true
    }
}
