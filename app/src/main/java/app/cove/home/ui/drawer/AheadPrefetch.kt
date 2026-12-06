package app.cove.home.ui.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.grid.LazyGridLayoutInfo
import androidx.compose.foundation.lazy.grid.LazyGridPrefetchScope
import androidx.compose.foundation.lazy.grid.LazyGridPrefetchStrategy
import androidx.compose.foundation.lazy.layout.LazyLayoutPrefetchState
import androidx.compose.foundation.lazy.layout.NestedPrefetchScope

/**
 * Builds the next [lines] rows of the Apps screen ahead of the scroll, in the idle time between
 * frames. The default builds one row, which a fling outruns, so tiles were then built inside the
 * frame that showed them.
 */
@OptIn(ExperimentalFoundationApi::class)
internal class AheadPrefetch(private val lines: Int) : LazyGridPrefetchStrategy {
    /** Columns of the grid, to know where the last row is. */
    var columns = 1
    private val scheduled = HashMap<Int, List<LazyLayoutPrefetchState.PrefetchHandle>>()
    private var forward = true
    private var total = -1

    override fun LazyGridPrefetchScope.onScroll(delta: Float, layoutInfo: LazyGridLayoutInfo) {
        val visible = layoutInfo.visibleItemsInfo
        if (visible.isEmpty() || delta == 0f) return
        val fwd = delta < 0f
        if (fwd != forward) {
            cancelAll()
            forward = fwd
        }
        val first = visible.first().row
        val last = visible.last().row
        // Rows on screen are in use, rows behind are done with: just forget them.
        scheduled.keys.removeAll { if (fwd) it <= last else it >= first }
        val lastRow = (layoutInfo.totalItemsCount - 1) / columns.coerceAtLeast(1)
        for (k in 1..lines) {
            val row = if (fwd) last + k else first - k
            if (row < 0 || row > lastRow) break
            if (row !in scheduled) scheduled[row] = scheduleLinePrefetch(row)
        }
    }

    override fun LazyGridPrefetchScope.onVisibleItemsUpdated(layoutInfo: LazyGridLayoutInfo) {
        // The list itself changed: rows built ahead may now hold other items.
        if (layoutInfo.totalItemsCount != total) {
            total = layoutInfo.totalItemsCount
            cancelAll()
        }
    }

    override fun NestedPrefetchScope.onNestedPrefetch(firstVisibleItemIndex: Int) = Unit

    private fun cancelAll() {
        scheduled.values.forEach { handles -> handles.forEach { it.cancel() } }
        scheduled.clear()
    }
}
