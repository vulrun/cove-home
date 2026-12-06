package app.cove.home.data.layout

import app.cove.home.data.db.Container
import app.cove.home.data.db.ItemEntity
import app.cove.home.data.db.ItemType
import app.cove.home.data.db.PageEntity
import app.cove.home.data.db.appKey
import kotlin.math.max
import kotlin.math.min

data class Cell(val x: Int, val y: Int)

/** An app identified the way items store it. */
data class AppRef(val component: String, val userSerial: Long) {
    val key: String get() = appKey(component, userSerial)
}

/** Which cells of one page are taken. */
class Occupancy(val cols: Int, val rows: Int) {
    private val cells = Array(cols) { BooleanArray(rows) }

    fun mark(x: Int, y: Int, sx: Int, sy: Int) {
        for (i in max(0, x) until min(cols, x + sx)) for (j in max(0, y) until min(rows, y + sy)) cells[i][j] = true
    }

    fun isFree(x: Int, y: Int, sx: Int, sy: Int): Boolean {
        if (x < 0 || y < 0 || x + sx > cols || y + sy > rows) return false
        for (i in x until x + sx) for (j in y until y + sy) if (cells[i][j]) return false
        return true
    }

    fun firstVacant(sx: Int, sy: Int): Cell? {
        for (y in 0..rows - sy) for (x in 0..cols - sx) if (isFree(x, y, sx, sy)) return Cell(x, y)
        return null
    }

    /** The free spot closest to (x, y). */
    fun nearestVacant(x: Int, y: Int, sx: Int, sy: Int): Cell? {
        var best: Cell? = null
        var bestD = Int.MAX_VALUE
        for (j in 0..rows - sy) for (i in 0..cols - sx) {
            if (!isFree(i, j, sx, sy)) continue
            val d = (i - x) * (i - x) + (j - y) * (j - y)
            if (d < bestD) { bestD = d; best = Cell(i, j) }
        }
        return best
    }

    val freeCount: Int get() = cells.sumOf { c -> c.count { !it } }

    companion object {
        fun of(items: List<ItemEntity>, cols: Int, rows: Int, ignore: Set<Long> = emptySet()): Occupancy {
            val o = Occupancy(cols, rows)
            items.forEach { if (it.id !in ignore) o.mark(it.x, it.y, it.spanX, it.spanY) }
            return o
        }
    }
}

/** A read-only snapshot of the layout database. */
data class Layout(val pages: List<PageEntity>, val items: List<ItemEntity>) {
    val byId: Map<Long, ItemEntity> by lazy { items.associateBy { it.id } }
    private val desktop by lazy { items.filter { it.container == Container.DESKTOP }.groupBy { it.parentId } }
    private val folders by lazy { items.filter { it.container == Container.FOLDER }.groupBy { it.parentId } }

    fun onPage(pageId: Long): List<ItemEntity> = desktop[pageId].orEmpty()
    fun children(folderId: Long): List<ItemEntity> = folders[folderId].orEmpty().sortedBy { it.rank }
    val hotseat: List<ItemEntity> by lazy { items.filter { it.container == Container.HOTSEAT }.sortedBy { it.x } }
    val drawer: List<ItemEntity> by lazy { items.filter { it.container == Container.DRAWER } }

    /** On a page, in favourites, or in a folder that is. */
    fun isOnHome(item: ItemEntity): Boolean = when (item.container) {
        Container.DESKTOP, Container.HOTSEAT -> true
        Container.FOLDER -> byId[item.parentId]?.let { it.container == Container.DESKTOP || it.container == Container.HOTSEAT } == true
        else -> false
    }

    fun isInDrawer(item: ItemEntity): Boolean = when (item.container) {
        Container.DRAWER -> true
        Container.FOLDER -> byId[item.parentId]?.container == Container.DRAWER
        else -> false
    }

    val homeAppKeys: Set<String> by lazy {
        items.filter { it.type == ItemType.APP && isOnHome(it) }.mapNotNull { it.appKey }.toSet()
    }

    /** Apps kept inside folders of the Apps screen. */
    val drawerFolderAppKeys: Set<String> by lazy {
        items.filter { it.container == Container.FOLDER && byId[it.parentId]?.container == Container.DRAWER }
            .mapNotNull { it.appKey }.toSet()
    }

    fun pageIndexOf(pageId: Long): Int = pages.indexOfFirst { it.id == pageId }

    companion object {
        val EMPTY = Layout(emptyList(), emptyList())
    }
}
