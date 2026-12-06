package app.cove.home.data.layout

import androidx.room.withTransaction
import app.cove.home.data.db.AppOverride
import app.cove.home.data.db.Container
import app.cove.home.data.db.CoveDatabase
import app.cove.home.data.db.ItemEntity
import app.cove.home.data.db.ItemType
import app.cove.home.data.db.LayoutDao
import app.cove.home.data.db.PageEntity
import app.cove.home.data.db.appKey
import app.cove.home.data.settings.GridSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * All layout changes go through [edit], which runs one transaction at a time.
 * Widget ids freed by an edit are handed to [onWidgetsDeleted] after it commits.
 */
class LayoutRepository(private val db: CoveDatabase) {
    private val dao = db.dao()
    private val mutex = Mutex()
    var onWidgetsDeleted: (List<Int>) -> Unit = {}

    val layout: Flow<Layout> = combine(dao.observePages(), dao.observeItems()) { p, i -> Layout(p, i) }
    val overrides: Flow<Map<String, AppOverride>> = dao.observeOverrides().map { l -> l.associateBy { it.key } }

    suspend fun <T> edit(grid: GridSize, block: suspend LayoutEditor.() -> T): T {
        val (result, freed) = mutex.withLock {
            db.withTransaction {
                val e = LayoutEditor(dao, grid)
                val r = e.block()
                r to e.removedWidgetIds.toList()
            }
        }
        if (freed.isNotEmpty()) onWidgetsDeleted(freed)
        return result
    }

    suspend fun isEmpty(): Boolean = dao.pages().isEmpty()
    suspend fun snapshot(): Layout = Layout(dao.pages(), dao.items())
    suspend fun overridesNow(): List<AppOverride> = dao.overrides()

    suspend fun setOverride(key: String, label: String?, color: Int?) {
        if (label == null && color == null) dao.deleteOverride(key) else dao.upsertOverride(AppOverride(key, label, color))
    }

    suspend fun replaceAll(pages: List<PageEntity>, items: List<ItemEntity>, overrides: List<AppOverride>) = mutex.withLock {
        val freed = db.withTransaction {
            val old = dao.items().filter { it.type == ItemType.WIDGET && it.appWidgetId != -1 }.map { it.appWidgetId }
            dao.clearItems(); dao.clearPages()
            pages.forEach { dao.insertPage(it) }
            items.forEach { dao.insert(it) }
            dao.overrides().forEach { dao.deleteOverride(it.key) }
            overrides.forEach { dao.upsertOverride(it) }
            old
        }
        if (freed.isNotEmpty()) onWidgetsDeleted(freed)
    }
}

/** Layout operations inside one transaction. Reads always see earlier writes of the same edit. */
class LayoutEditor internal constructor(private val dao: LayoutDao, val grid: GridSize) {
    internal val removedWidgetIds = mutableListOf<Int>()

    suspend fun items(): List<ItemEntity> = dao.items()
    suspend fun pages(): List<PageEntity> = dao.pages()
    suspend fun item(id: Long): ItemEntity? = dao.item(id)
    suspend fun insert(item: ItemEntity): Long = dao.insert(item)
    suspend fun update(item: ItemEntity) = dao.update(item)

    private suspend fun children(folderId: Long) =
        items().filter { it.container == Container.FOLDER && it.parentId == folderId }.sortedBy { it.rank }

    suspend fun occupancy(pageId: Long, ignore: Set<Long> = emptySet()): Occupancy =
        Occupancy.of(items().filter { it.container == Container.DESKTOP && it.parentId == pageId }, grid.cols, grid.rows, ignore)

    // ---- pages ----

    suspend fun appendPage(): Long {
        val ps = pages()
        return dao.insertPage(PageEntity(rank = (ps.maxOfOrNull { it.rank } ?: -1) + 1))
    }

    suspend fun reorderPages(orderedIds: List<Long>) {
        val ps = pages().associateBy { it.id }
        dao.updatePages(orderedIds.mapIndexedNotNull { i, id -> ps[id]?.copy(rank = i) })
    }

    /** H4: deletes a page and everything on it. The last page can't be deleted. */
    suspend fun deletePage(pageId: Long): Boolean {
        val ps = pages()
        if (ps.size <= 1) return false
        delete(items().filter { it.container == Container.DESKTOP && it.parentId == pageId }.map { it.id })
        dao.deletePage(pageId)
        reorderPages(ps.filter { it.id != pageId }.map { it.id })
        return true
    }

    /** First free spot for an [sx]×[sy] item, from page [fromPageId] on; adds a page when all are full. */
    suspend fun findSpot(sx: Int, sy: Int, fromPageId: Long? = null): Pair<Long, Cell> {
        val ps = pages()
        val start = fromPageId?.let { id -> ps.indexOfFirst { it.id == id } }?.takeIf { it >= 0 } ?: 0
        val all = items()
        for (p in ps.drop(start)) {
            val occ = Occupancy.of(all.filter { it.container == Container.DESKTOP && it.parentId == p.id }, grid.cols, grid.rows)
            occ.firstVacant(sx, sy)?.let { return p.id to it }
        }
        return appendPage() to Cell(0, 0)
    }

    // ---- items ----

    fun newApp(app: AppRef, container: Int, parentId: Long = 0, x: Int = 0, y: Int = 0, rank: Int = 0) = ItemEntity(
        type = ItemType.APP, container = container, parentId = parentId, x = x, y = y, rank = rank,
        component = app.component, userSerial = app.userSerial,
    )

    /** Deletes items, the contents of deleted folders, and frees their widget ids. */
    suspend fun delete(ids: Collection<Long>) {
        if (ids.isEmpty()) return
        val all = items()
        val doomed = ids.toMutableSet()
        all.filter { it.container == Container.FOLDER && it.parentId in ids }.forEach { doomed += it.id }
        all.filter { it.id in doomed && it.type == ItemType.WIDGET && it.appWidgetId != -1 }
            .forEach { removedWidgetIds += it.appWidgetId }
        val parents = all.filter { it.id in doomed && it.container == Container.FOLDER && it.parentId !in doomed }
            .map { it.parentId }.toSet()
        dao.deleteItems(doomed.toList())
        parents.forEach { normalizeFolder(it) }
    }

    /** A folder left with one app becomes that app; an empty folder is deleted. Ranks are compacted. */
    suspend fun normalizeFolder(folderId: Long) {
        val f = item(folderId) ?: return
        if (f.type != ItemType.FOLDER) return
        val kids = children(folderId)
        when (kids.size) {
            0 -> dao.deleteItems(listOf(folderId))
            1 -> {
                dao.update(kids[0].copy(container = f.container, parentId = f.parentId, x = f.x, y = f.y, rank = f.rank))
                dao.deleteItems(listOf(folderId))
            }
            else -> kids.forEachIndexed { i, k -> if (k.rank != i) dao.update(k.copy(rank = i)) }
        }
    }

    /** Moves an existing item; tidies the folder it came out of. */
    suspend fun moveTo(id: Long, container: Int, parentId: Long, x: Int = 0, y: Int = 0, rank: Int = 0) {
        val it = item(id) ?: return
        val oldFolder = if (it.container == Container.FOLDER && !(container == Container.FOLDER && parentId == it.parentId)) it.parentId else null
        dao.update(it.copy(container = container, parentId = parentId, x = x, y = y, rank = rank))
        oldFolder?.let { f -> normalizeFolder(f) }
    }

    // ---- favourites row (F1, F2) ----

    /** Frees favourites slot [index] by shifting neighbours. False when the row is full. */
    suspend fun makeRoomInHotseat(index: Int, ignoreId: Long?): Boolean {
        val cols = grid.cols
        val others = items().filter { it.container == Container.HOTSEAT && it.id != ignoreId }
        if (others.size >= cols) return false
        val slots = arrayOfNulls<ItemEntity>(cols)
        val overflow = mutableListOf<ItemEntity>()
        others.sortedBy { it.x }.forEach { if (it.x in 0 until cols && slots[it.x] == null) slots[it.x] = it else overflow += it }
        overflow.forEach { o -> val free = slots.indexOfFirst { it == null }; if (free >= 0) slots[free] = o }
        val i = index.coerceIn(0, cols - 1)
        if (slots[i] != null) {
            val right = (i + 1 until cols).firstOrNull { slots[it] == null }
            val left = (i - 1 downTo 0).firstOrNull { slots[it] == null }
            if (right != null && (left == null || right - i <= i - left)) {
                for (k in right downTo i + 1) slots[k] = slots[k - 1]
            } else if (left != null) {
                for (k in left until i) slots[k] = slots[k + 1]
            } else return false
            slots[i] = null
        }
        slots.forEachIndexed { k, s -> if (s != null && s.x != k) dao.update(s.copy(x = k)) }
        return true
    }

    fun hotseatHasRoom(items: List<ItemEntity>): Boolean = items.count { it.container == Container.HOTSEAT } < grid.cols

    suspend fun firstFreeHotseatSlot(): Int? {
        val used = items().filter { it.container == Container.HOTSEAT }.map { it.x }.toSet()
        return (0 until grid.cols).firstOrNull { it !in used }
    }

    // ---- folders (D1, D6) ----

    /** Drops an item or a new app onto [targetId]: makes a folder, or adds to one. Returns the folder id. */
    suspend fun mergeInto(targetId: Long, movingId: Long?, newApp: AppRef?, title: String): Long? {
        val target = item(targetId) ?: return null
        return when (target.type) {
            ItemType.FOLDER -> {
                val rank = children(targetId).size
                if (movingId != null) moveTo(movingId, Container.FOLDER, targetId, rank = rank)
                else if (newApp != null) insert(newApp(newApp, Container.FOLDER, targetId, rank = rank))
                targetId
            }
            ItemType.APP -> {
                val folderId = insert(
                    ItemEntity(
                        type = ItemType.FOLDER, container = target.container, parentId = target.parentId,
                        x = target.x, y = target.y, rank = target.rank, title = title,
                    )
                )
                dao.update(target.copy(container = Container.FOLDER, parentId = folderId, x = 0, y = 0, rank = 0))
                if (movingId != null) moveTo(movingId, Container.FOLDER, folderId, rank = 1)
                else if (newApp != null) insert(newApp(newApp, Container.FOLDER, folderId, rank = 1))
                folderId
            }
            else -> null
        }
    }

    /** Puts [id] at [index] inside folder [folderId] (reorder, or move in from elsewhere). */
    suspend fun moveInFolder(id: Long, folderId: Long, index: Int) {
        val moving = item(id) ?: return
        val kids = children(folderId).filter { it.id != id }.toMutableList()
        val oldFolder = if (moving.container == Container.FOLDER && moving.parentId != folderId) moving.parentId else null
        kids.add(index.coerceIn(0, kids.size), moving.copy(container = Container.FOLDER, parentId = folderId, x = 0, y = 0))
        kids.forEachIndexed { i, k -> dao.update(k.copy(rank = i)) }
        oldFolder?.let { normalizeFolder(it) }
    }

    /** D6: makes the folder hold exactly [apps], keeping the order of those already in it. */
    suspend fun setFolderApps(folderId: Long, apps: List<AppRef>) {
        val kids = children(folderId)
        val wanted = apps.map { it.key }.toSet()
        val keep = kids.filter { k -> k.type == ItemType.APP && appKey(k.component ?: "", k.userSerial) in wanted }
        dao.deleteItems(kids.filter { it !in keep }.map { it.id })
        val have = keep.map { appKey(it.component ?: "", it.userSerial) }.toSet()
        var rank = keep.size
        keep.forEachIndexed { i, k -> if (k.rank != i) dao.update(k.copy(rank = i)) }
        apps.filter { it.key !in have }.forEach { insert(newApp(it, Container.FOLDER, folderId, rank = rank++)) }
        normalizeFolder(folderId)
    }

    // ---- home-wide changes ----

    /** H5: packs each page's items in reading order and drops empty pages. */
    suspend fun cleanUpPages() {
        val all = items()
        for (p in pages()) {
            val onPage = all.filter { it.container == Container.DESKTOP && it.parentId == p.id }.sortedWith(compareBy({ it.y }, { it.x }))
            val occ = Occupancy(grid.cols, grid.rows)
            val misfits = mutableListOf<ItemEntity>()
            for (it in onPage) {
                val c = occ.firstVacant(it.spanX, it.spanY)
                if (c == null) { misfits += it; continue }
                occ.mark(c.x, c.y, it.spanX, it.spanY)
                if (c.x != it.x || c.y != it.y) dao.update(it.copy(x = c.x, y = c.y))
            }
            misfits.forEach { m -> val (pid, c) = findSpot(m.spanX, m.spanY, p.id); dao.update(m.copy(parentId = pid, x = c.x, y = c.y)) }
        }
        removeEmptyPages()
    }

    suspend fun removeEmptyPages() {
        val all = items()
        val ps = pages()
        val empty = ps.filter { p -> all.none { it.container == Container.DESKTOP && it.parentId == p.id } }
        val kept = ps - empty.toSet()
        val drop = if (kept.isEmpty()) empty.drop(1) else empty
        drop.forEach { dao.deletePage(it.id) }
        reorderPages(ps.filter { it !in drop }.map { it.id })
    }

    /** H2: after a grid change, moves anything that no longer fits. */
    suspend fun reflow() {
        val cols = grid.cols
        val rows = grid.rows
        // Favourites beyond the new column count go to the home screen.
        val hs = items().filter { it.container == Container.HOTSEAT }.sortedBy { it.x }
        hs.forEachIndexed { i, it ->
            if (i < cols) { if (it.x != i) dao.update(it.copy(x = i)) }
            else { val (pid, c) = findSpot(1, 1); dao.update(it.copy(container = Container.DESKTOP, parentId = pid, x = c.x, y = c.y)) }
        }
        for (p in pages()) {
            val onPage = items().filter { it.container == Container.DESKTOP && it.parentId == p.id }
            val misfits = onPage.filter { it.x + it.spanX > cols || it.y + it.spanY > rows || it.x < 0 || it.y < 0 }
            if (misfits.isEmpty()) continue
            val occ = Occupancy.of(onPage, cols, rows, misfits.map { it.id }.toSet())
            for (m in misfits.sortedWith(compareBy({ it.y }, { it.x }))) {
                val sx = m.spanX.coerceAtMost(cols)
                val sy = m.spanY.coerceAtMost(rows)
                val c = occ.nearestVacant(m.x.coerceAtMost(cols - sx), m.y.coerceAtMost(rows - sy), sx, sy)
                if (c != null) {
                    occ.mark(c.x, c.y, sx, sy)
                    dao.update(m.copy(x = c.x, y = c.y, spanX = sx, spanY = sy))
                } else {
                    val (pid, c2) = findSpot(sx, sy, p.id)
                    dao.update(m.copy(parentId = pid, x = c2.x, y = c2.y, spanX = sx, spanY = sy))
                }
            }
        }
    }

    /** H9/H10: gives each app that isn't on the home screen yet an icon. */
    suspend fun addAppsToHome(apps: List<AppRef>, homeKeys: Set<String>) {
        val have = homeKeys.toMutableSet()
        var lastPage: Long? = null
        for (a in apps) {
            if (a.key in have) continue
            val (pid, c) = findSpot(1, 1, lastPage)
            insert(newApp(a, Container.DESKTOP, pid, c.x, c.y))
            have += a.key
            lastPage = pid
        }
    }

    /** H15. */
    suspend fun ensureAppsButton(enabled: Boolean) {
        val existing = items().filter { it.type == ItemType.APPS_BUTTON }
        if (!enabled) { delete(existing.map { it.id }); return }
        if (existing.isNotEmpty()) return
        val slot = firstFreeHotseatSlot()
        if (slot != null) {
            insert(ItemEntity(type = ItemType.APPS_BUTTON, container = Container.HOTSEAT, x = slot))
        } else {
            val (pid, c) = findSpot(1, 1)
            insert(ItemEntity(type = ItemType.APPS_BUTTON, container = Container.DESKTOP, parentId = pid, x = c.x, y = c.y))
        }
    }

    /** Removes app items of a package that are gone, and widgets whose provider is gone. */
    suspend fun removeStale(isAppValid: (ItemEntity) -> Boolean, isWidgetValid: (ItemEntity) -> Boolean) {
        val doomed = items().filter {
            (it.type == ItemType.APP && !isAppValid(it)) || (it.type == ItemType.WIDGET && !isWidgetValid(it))
        }
        delete(doomed.map { it.id })
    }

    // ---- Apps screen custom order (A3, A4, A5) ----

    /** Writes slots for drawer entries: "app:<key>" or "item:<id>". Missing app entries are created. */
    suspend fun setDrawerSlots(slots: Map<String, Int>, appRefs: Map<String, AppRef>) {
        val drawer = items().filter { it.container == Container.DRAWER }
        val byRef = drawer.associateBy { if (it.type == ItemType.APP) "app:${appKey(it.component ?: "", it.userSerial)}" else "item:${it.id}" }
        for ((ref, slot) in slots) {
            val existing = byRef[ref]
            if (existing != null) {
                if (existing.rank != slot) dao.update(existing.copy(rank = slot))
            } else if (ref.startsWith("app:")) {
                val a = appRefs[ref.removePrefix("app:")] ?: continue
                insert(newApp(a, Container.DRAWER, rank = slot))
            }
        }
    }

    /** The drawer item for an app, created at [rank] if missing. */
    suspend fun ensureDrawerItem(app: AppRef, rank: Int): Long {
        items().firstOrNull { it.container == Container.DRAWER && it.type == ItemType.APP && it.component == app.component && it.userSerial == app.userSerial }
            ?.let { return it.id }
        return insert(newApp(app, Container.DRAWER, rank = rank))
    }
}
