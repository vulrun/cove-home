package app.cove.home.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.cove.home.CoveApp
import app.cove.home.data.AppInfo
import app.cove.home.data.db.AppOverride
import app.cove.home.data.db.Container
import app.cove.home.data.db.ItemEntity
import app.cove.home.data.db.ItemType
import app.cove.home.data.db.appKey
import app.cove.home.data.layout.AppRef
import app.cove.home.data.layout.Layout
import app.cove.home.data.layout.LayoutEditor
import app.cove.home.data.layout.Occupancy
import app.cove.home.data.settings.DrawerSort
import app.cove.home.data.settings.LauncherSettings
import app.cove.home.data.settings.LayoutMode
import app.cove.home.system.Badges
import app.cove.home.system.SystemActions
import app.cove.home.ui.common.LabelWarmup
import app.cove.home.ui.common.Badge
import app.cove.home.ui.drawer.DrawerModel
import app.cove.home.widgets.WidgetSizing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.min
import kotlin.math.roundToInt

sealed interface UiEvent {
    data class Toast(val text: String) : UiEvent
    /** W2: ask the user to allow binding (ACTION_APPWIDGET_BIND for result). */
    data class RequestBind(val appWidgetId: Int, val info: AppWidgetProviderInfo) : UiEvent
    /** Run the widget's configure activity; [reconfigure] for Q12 (result ignored). */
    data class RequestConfigure(val appWidgetId: Int, val reconfigure: Boolean) : UiEvent
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val cove = application as CoveApp
    private val ctx: Context get() = getApplication()

    val ui = LauncherUi()
    val drag = DragController()

    val settings: StateFlow<LauncherSettings> = cove.settings.state.filterNotNull()
        .stateIn(viewModelScope, SharingStarted.Eagerly, cove.settings.state.value ?: LauncherSettings())
    val apps: StateFlow<Map<String, AppInfo>> = cove.apps.apps
    val layout: StateFlow<Layout> = cove.layout.layout.stateIn(viewModelScope, SharingStarted.Eagerly, Layout.EMPTY)
    val overrides: StateFlow<Map<String, AppOverride>> = cove.layout.overrides
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val ready: StateFlow<Boolean> = cove.model.ready
    val drawerEntries: StateFlow<List<DrawerEntry?>> =
        combine(apps, layout, settings, overrides) { a, l, s, o -> DrawerModel.build(a, l, s, o) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Snapshot-state mirrors of the flows above. Composables read these so they recompose
    // when the data changes, even when their own parameters didn't (strong skipping).
    var layoutNow by mutableStateOf(Layout.EMPTY); private set
    var appsNow by mutableStateOf<Map<String, AppInfo>>(emptyMap()); private set
    var overridesNow by mutableStateOf<Map<String, AppOverride>>(emptyMap()); private set
    var settingsNow by mutableStateOf(settings.value); private set
    var entriesNow by mutableStateOf<List<DrawerEntry?>>(emptyList()); private set
    var badgesNow by mutableStateOf<Map<String, Int>>(emptyMap()); private set

    init {
        viewModelScope.launch { layout.collect { layoutNow = it } }
        viewModelScope.launch { apps.collect { appsNow = it } }
        viewModelScope.launch { overrides.collect { overridesNow = it } }
        viewModelScope.launch { settings.collect { settingsNow = it } }
        viewModelScope.launch { drawerEntries.collect { entriesNow = it } }
        viewModelScope.launch { Badges.counts.collect { badgesNow = it } }
        viewModelScope.launch(Dispatchers.Default) {
            combine(apps, overrides) { a, o -> a.values.map { o[it.key]?.label ?: it.label } }
                .collect { LabelWarmup.warm(ctx, it) }
        }
    }

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val widgetHost get() = cove.widgetHost
    private val s: LauncherSettings get() = settings.value
    private val grid get() = s.homeGrid

    // ---- lookups ----

    fun label(app: AppInfo): String = overridesNow[app.key]?.label ?: app.label
    fun labelColor(app: AppInfo): Int? = overridesNow[app.key]?.labelColor
    fun appOf(item: ItemEntity): AppInfo? = item.appKey?.let { appsNow[it] ?: apps.value[it] }
    fun ref(app: AppInfo) = AppRef(app.component.flattenToShortString(), app.userSerial)

    /** N1: the badge of an app, or of a folder (the sum of its apps). */
    fun badgeFor(app: AppInfo): Badge = Badge.of(badgesNow[Badges.key(app.packageName, app.userSerial)] ?: 0, settingsNow)
    fun badgeFor(apps: List<AppInfo>): Badge =
        Badge.of(apps.sumOf { badgesNow[Badges.key(it.packageName, it.userSerial)] ?: 0 }, settingsNow)

    fun widgetInfo(item: ItemEntity): AppWidgetProviderInfo? =
        runCatching { AppWidgetManager.getInstance(ctx).getAppWidgetInfo(item.appWidgetId) }.getOrNull()

    fun defaultPageIndex(l: Layout = layout.value): Int =
        l.pageIndexOf(s.defaultPageId).takeIf { it >= 0 } ?: 0

    private fun toast(text: String) { _events.trySend(UiEvent.Toast(text)) }
    fun announce(text: String) { ui.announcement = ""; ui.announcement = text }

    private suspend fun <T> edit(block: suspend LayoutEditor.() -> T): T = cove.layout.edit(grid, block)

    private fun folderTitle(a: AppInfo?, b: AppInfo?): String {
        // D3: name a new folder after the apps' shared category when they have one.
        val ca = a?.category ?: ApplicationInfo.CATEGORY_UNDEFINED
        if (ca != ApplicationInfo.CATEGORY_UNDEFINED && ca == b?.category) {
            ApplicationInfo.getCategoryTitle(ctx, ca)?.toString()?.let { return it }
        }
        return Strings.FOLDER
    }

    // ---- taps ----

    /** Returns true when the tap was used for selection (select mode). */
    fun onTapSelectable(key: String): Boolean {
        if (ui.mode !is HomeMode.Select) return false
        ui.selection = if (key in ui.selection) ui.selection - key else ui.selection + key
        return true
    }

    fun openFolder(id: Long) {
        ui.popup = null
        ui.folderPage = 0
        ui.openFolderId = id
        announce(Strings.FOLDER_OPENED)
    }

    fun closeFolder() {
        if (ui.openFolderId != null) announce(Strings.FOLDER_CLOSED)
        ui.openFolderId = null
        drag.zones.folderPanel = null
        drag.zones.folderGrids.clear()
    }

    /** Opens the Apps screen; with "Focus search" on (H22) the search field opens too. */
    fun openDrawer(search: Boolean = s.searchOnOpen) {
        ui.popup = null
        ui.resizeItemId = null
        if (ui.mode == HomeMode.Edit) ui.mode = HomeMode.Normal
        ui.searchFocus = search || s.layoutMode == LayoutMode.HOME_ONLY
        ui.drawerOpen = true
    }

    fun closeDrawer() {
        ui.drawerOpen = false
        ui.searchFocus = false
        ui.query = ""
        if ((ui.mode as? HomeMode.Select)?.surface == Surface.APPS) exitSelect()
        if (ui.openFolderId?.let { layout.value.byId[it]?.container } == Container.DRAWER) closeFolder()
        drag.zones.addToHome = null
    }

    fun enterEditMode() {
        if (ui.mode != HomeMode.Normal) return
        ui.popup = null
        ui.resizeItemId = null
        ui.mode = HomeMode.Edit
    }

    fun exitSelect() {
        ui.mode = HomeMode.Normal
        ui.selection = emptySet()
    }

    /** H25. */
    fun onHomeIntent(alreadyOnTop: Boolean) {
        closeAll()
        ui.homePageRequest = PageRequest(defaultPageIndex(), animate = alreadyOnTop)
    }

    fun closeAll() {
        drag.session = null
        ui.popup = null
        ui.dialog = null
        ui.resizeItemId = null
        ui.widgetPicker = false
        closeFolder()
        closeDrawer()
        ui.mode = HomeMode.Normal
        ui.selection = emptySet()
    }

    /** Back closes the top-most thing. A launcher never finishes on back. */
    fun onBack() {
        when {
            ui.popup != null -> ui.popup = null
            ui.dialog != null -> ui.dialog = null
            ui.resizeItemId != null -> ui.resizeItemId = null
            ui.widgetPicker -> ui.widgetPicker = false
            ui.openFolderId != null -> closeFolder()
            ui.mode is HomeMode.Select -> exitSelect()
            ui.drawerOpen && (ui.searchFocus || ui.query.isNotEmpty()) && s.layoutMode == LayoutMode.HOME_AND_APPS -> closeSearch()
            ui.drawerOpen -> closeDrawer()
            ui.mode == HomeMode.Edit -> ui.mode = HomeMode.Normal
        }
    }

    // ---- long press and drag ----

    /**
     * A long press on an item: shows quick options and arms a drag that starts once the finger
     * moves. [bounds] is the item and [pointer] the finger, both in root px.
     */
    fun onLongPress(
        target: PopupTarget,
        payload: DragPayload?,
        source: DragSource,
        bounds: Rect,
        pointer: Offset,
        icon: ImageBitmap?,
        label: String,
        spanX: Int = 1,
        spanY: Int = 1,
        widgetInfo: AppWidgetProviderInfo? = null,
    ) {
        if (ui.mode is HomeMode.Select || ui.mode == HomeMode.Edit) return
        ui.resizeItemId = null
        ui.popup = PopupState(target, bounds)
        drag.session = payload?.let {
            DragSession(it, source, icon, label, bounds.size, pointer - bounds.topLeft, pointer, spanX, spanY, widgetInfo)
        }
    }

    private fun isDrawerDrag(sess: DragSession) = sess.payload is DragPayload.Drawer

    fun onDragMove(p: Offset, slopPx: Float) {
        val sess = drag.session ?: return
        if (sess.dropped) return
        sess.pos = p
        if (!sess.started) {
            if ((p - sess.start).getDistance() < slopPx) return
            if (s.lockLayout && !isDrawerDrag(sess)) {
                drag.session = null
                toast(Strings.LAYOUT_LOCKED)
                return
            }
            if (sess.payload is DragPayload.Drawer && sess.payload.app == null && s.drawerSort == DrawerSort.ALPHABETICAL) {
                // Folders only move in custom order.
                drag.session = null
                return
            }
            sess.started = true
            ui.popup = null
            ui.resizeItemId = null
        }
        sess.hover = resolveHover(sess)
    }

    fun onDragEnd() {
        val sess = drag.session ?: return
        if (sess.dropped) return
        if (!sess.started) {
            drag.session = null
            val item = sess.homeItem
            if (item?.type == ItemType.WIDGET && !s.lockLayout) ui.resizeItemId = item.id
            return
        }
        sess.dropped = true
        val landed = landedRefs(sess)
        drag.landed = landed
        viewModelScope.launch {
            val before = layoutNow
            val entriesBefore = entriesNow
            val changed = try {
                performDrop(sess)
            } catch (t: Throwable) {
                Log.w(TAG, "drop failed", t)
                false
            }
            // Keep the item hidden until what the screens draw from has changed, not only the
            // database, so it isn't shown for a frame at its old place.
            if (changed) withTimeoutOrNull(600) {
                snapshotFlow { layoutNow }.first { it !== before }
                if (sess.hover is DropHover.DrawerSlot) snapshotFlow { entriesNow }.first { it !== entriesBefore }
            }
            if (drag.session === sess) drag.session = null
            settleLanded(landed)
        }
    }

    /** M1: what a drop puts down, by the refs the screens key their items with. */
    private fun landedRefs(sess: DragSession): Set<String> = when (val p = sess.payload) {
        is DragPayload.Home -> setOf("item:${p.item.id}")
        is DragPayload.Drawer -> setOfNotNull(p.app?.let { "app:${it.key}" }, p.item?.let { "item:${it.id}" })
    }

    /** M1: once the screens have caught up, what landed moves normally again. */
    private suspend fun settleLanded(landed: Set<String>) {
        delay(500)
        if (drag.landed === landed) drag.landed = emptySet()
    }

    /** The drawer closes when a drag leaves it through the top strip. */
    fun onAddToHomeHover() {
        val sess = drag.session ?: return
        if (sess.started && ui.drawerOpen) {
            closeDrawer()
            sess.hover = DropHover.None
        }
    }

    fun homePageIds(l: Layout = layout.value): List<Long> {
        val ids = l.pages.map { it.id }
        return if (drag.session?.started == true && ui.mode == HomeMode.Normal) ids + NEW_PAGE else ids
    }

    private fun resolveHover(sess: DragSession): DropHover {
        val p = sess.pos
        val z = drag.zones
        for ((k, r) in z.targets) if (r.contains(p) && targetAllowed(k, sess)) return DropHover.Target(k)
        ui.openFolderId?.let { fid ->
            val panel = z.folderPanel
            if (panel != null && panel.contains(p)) return folderSlot(fid, p)
            if (panel != null && sess.source == DragSource.FOLDER) closeFolder()
        }
        if (ui.drawerOpen) {
            z.addToHome?.let { if (it.contains(p) && sess.isAppLike) return DropHover.AddToHome }
            val inView = z.drawerViewport?.contains(p) ?: true
            z.drawerGrids[0]?.let {
                if (inView && it.contains(p)) return drawerSlot(sess, p)
                // A5: the empty space below the last row puts the app after the last entry.
                if (p.y >= it.bottom) return drawerEnd(sess)
            }
            return DropHover.None
        }
        if (isDrawerDrag(sess) && sess.payload.let { it is DragPayload.Drawer && it.app == null }) return DropHover.None
        if (z.hotseat.contains(p) && sess.widgetInfo == null && sess.homeItem?.type != ItemType.WIDGET) return hotseatSlot(sess, p)
        val index = ui.currentHomePage
        val g = z.pageGrids[index] ?: return DropHover.None
        if (p.y < g.top || p.y > g.bottom) return DropHover.None
        return cellHover(sess, index, g, p)
    }

    private fun targetAllowed(k: DropTargetKind, sess: DragSession): Boolean = when (k) {
        DropTargetKind.REMOVE -> sess.homeItem != null
        DropTargetKind.APP_INFO, DropTargetKind.UNINSTALL -> dragApp(sess) != null
    }

    private fun dragApp(sess: DragSession): AppInfo? = when (val p = sess.payload) {
        is DragPayload.Home -> appOf(p.item)
        is DragPayload.Drawer -> p.app
    }

    private fun cellHover(sess: DragSession, pageIndex: Int, g: Rect, p: Offset): DropHover {
        val cols = grid.cols
        val rows = grid.rows
        val cw = g.width / cols
        val ch = g.height / rows
        val pageId = homePageIds().getOrNull(pageIndex) ?: return DropHover.None
        val items = if (pageId == NEW_PAGE) emptyList() else layout.value.onPage(pageId)
        val dragId = sess.homeItem?.id
        val sx = sess.spanX.coerceIn(1, cols)
        val sy = sess.spanY.coerceIn(1, rows)
        val cx = ((p.x - g.left) / cw).toInt().coerceIn(0, cols - 1)
        val cy = ((p.y - g.top) / ch).toInt().coerceIn(0, rows - 1)
        if (sess.isAppLike) {
            val target = items.firstOrNull {
                it.id != dragId && it.x == cx && it.y == cy && it.spanX == 1 && it.spanY == 1 &&
                    (it.type == ItemType.APP || it.type == ItemType.FOLDER)
            }
            if (target != null) {
                val center = Offset(g.left + (cx + 0.5f) * cw, g.top + (cy + 0.5f) * ch)
                if ((p - center).getDistance() < min(cw, ch) * 0.4f) return DropHover.Cell(pageIndex, cx, cy, 1, 1, target)
            }
        }
        val (x0, y0) = if (sx == 1 && sy == 1) cx to cy else {
            val tl = p - sess.touchOffset
            ((tl.x - g.left) / cw).roundToInt().coerceIn(0, cols - sx) to ((tl.y - g.top) / ch).roundToInt().coerceIn(0, rows - sy)
        }
        val occ = Occupancy.of(items, cols, rows, setOfNotNull(dragId))
        val c = occ.nearestVacant(x0, y0, sx, sy) ?: return DropHover.NoSpace
        return DropHover.Cell(pageIndex, c.x, c.y, sx, sy, null)
    }

    private fun hotseatSlot(sess: DragSession, p: Offset): DropHover {
        val r = drag.zones.hotseat
        val cols = grid.cols
        val w = r.width / cols
        val idx = ((p.x - r.left) / w).toInt().coerceIn(0, cols - 1)
        val dragId = sess.homeItem?.id
        val occupant = layout.value.hotseat.firstOrNull { it.x == idx && it.id != dragId }
        if (occupant != null && sess.isAppLike && (occupant.type == ItemType.APP || occupant.type == ItemType.FOLDER)) {
            val cx = r.left + (idx + 0.5f) * w
            if (kotlin.math.abs(p.x - cx) < w * 0.3f) return DropHover.Hotseat(idx, occupant)
        }
        return DropHover.Hotseat(idx, null)
    }

    private fun folderSlot(folderId: Long, p: Offset): DropHover {
        val g = drag.zones.folderGrids[ui.folderPage] ?: return DropHover.FolderSlot(folderId, Int.MAX_VALUE)
        val fg = s.folderGrid
        val col = ((p.x - g.left) / (g.width / fg.cols)).toInt().coerceIn(0, fg.cols - 1)
        val row = ((p.y - g.top) / (g.height / fg.rows)).toInt().coerceIn(0, fg.rows - 1)
        return DropHover.FolderSlot(folderId, ui.folderPage * fg.cols * fg.rows + row * fg.cols + col)
    }

    private fun drawerSlot(sess: DragSession, p: Offset): DropHover {
        // The Apps screen is one tall grid that scrolls; its rect moves with the scroll.
        val g = drag.zones.drawerGrids[0] ?: return DropHover.None
        val ag = s.appsGrid
        val rows = drag.zones.drawerRows.coerceAtLeast(1)
        val cw = g.width / ag.cols
        val ch = g.height / rows
        val col = ((p.x - g.left) / cw).toInt().coerceIn(0, ag.cols - 1)
        val row = ((p.y - g.top) / ch).toInt().coerceIn(0, rows - 1)
        val slot = row * ag.cols + col
        val entries = drawerEntries.value
        val occupant = entries.getOrNull(slot)
        val draggedRef = drawerRef(sess)
        if (occupant != null && occupant.ref != draggedRef && sess.isAppLike) {
            val center = Offset(g.left + (col + 0.5f) * cw, g.top + (row + 0.5f) * ch)
            if ((p - center).getDistance() < min(cw, ch) * 0.4f) return DropHover.DrawerSlot(slot, occupant)
        }
        return DropHover.DrawerSlot(if (s.drawerSort == DrawerSort.CUSTOM) slot else -1, null)
    }

    /** A5: below the Apps grid. In custom order, the slot after the last entry; in A–Z, anywhere. */
    private fun drawerEnd(sess: DragSession): DropHover {
        if (s.drawerSort != DrawerSort.CUSTOM) return DropHover.DrawerSlot(-1, null)
        val draggedRef = drawerRef(sess)
        val last = drawerEntries.value.indexOfLast { it != null && it.ref != draggedRef }
        return DropHover.DrawerSlot(last + 1, null)
    }

    private fun drawerRef(sess: DragSession): String? = when (val p = sess.payload) {
        is DragPayload.Drawer -> p.app?.let { "app:${it.key}" } ?: p.item?.let { "item:${it.id}" }
        else -> null
    }

    // ---- drop ----

    private suspend fun performDrop(sess: DragSession): Boolean {
        return when (val h = sess.hover) {
            is DropHover.Target -> when (h.kind) {
                DropTargetKind.APP_INFO -> { dragApp(sess)?.let { SystemActions.appInfo(ctx, it) }; false }
                DropTargetKind.UNINSTALL -> { dragApp(sess)?.let { uninstall(it) }; false }
                DropTargetKind.REMOVE -> {
                    val item = sess.homeItem ?: return false
                    if (item.type == ItemType.APPS_BUTTON) cove.settings.setAppsButton(false)
                    edit { delete(listOf(item.id)) }
                    true
                }
            }
            is DropHover.Cell -> dropOnCell(sess, h)
            is DropHover.Hotseat -> dropOnHotseat(sess, h)
            is DropHover.FolderSlot -> dropInFolder(sess, h)
            is DropHover.DrawerSlot -> dropOnDrawer(sess, h)
            DropHover.NoSpace -> { toast(Strings.NO_SPACE_PAGE); false }
            else -> false
        }
    }

    /** Copying from the Apps screen to Home is an "add"; it obeys the layout lock (H8). */
    private fun homeBlocked(sess: DragSession): Boolean {
        if (isDrawerDrag(sess) && s.lockLayout) { toast(Strings.LAYOUT_LOCKED); return true }
        return false
    }

    private suspend fun dropOnCell(sess: DragSession, h: DropHover.Cell): Boolean {
        if (homeBlocked(sess)) return false
        val pageId = homePageIds().getOrNull(h.pageIndex) ?: return false
        val homeId = sess.homeItem?.id
        val newApp = (sess.payload as? DragPayload.Drawer)?.app
        var created = false
        val ok = edit {
            val pid = if (pageId == NEW_PAGE) appendPage() else pageId
            val m = h.mergeWith
            if (m != null && item(m.id) != null) {
                created = m.type == ItemType.APP
                mergeInto(m.id, homeId, newApp?.let { ref(it) }, folderTitle(appOf(m), newApp ?: sess.homeItem?.let { appOf(it) })) != null
            } else {
                val occ = occupancy(pid, setOfNotNull(homeId))
                val c = if (occ.isFree(h.x, h.y, h.spanX, h.spanY)) app.cove.home.data.layout.Cell(h.x, h.y)
                else occ.nearestVacant(h.x, h.y, h.spanX, h.spanY) ?: return@edit false
                if (homeId != null) moveTo(homeId, Container.DESKTOP, pid, c.x, c.y)
                else if (newApp != null) insert(newApp(ref(newApp), Container.DESKTOP, pid, c.x, c.y))
                true
            }
        }
        if (!ok) toast(Strings.NO_SPACE_PAGE)
        if (created) announce(Strings.FOLDER_CREATED)
        return ok
    }

    private suspend fun dropOnHotseat(sess: DragSession, h: DropHover.Hotseat): Boolean {
        if (homeBlocked(sess)) return false
        val homeId = sess.homeItem?.id
        val newApp = (sess.payload as? DragPayload.Drawer)?.app
        var created = false
        val ok = edit {
            val m = h.mergeWith
            if (m != null && item(m.id) != null) {
                created = m.type == ItemType.APP
                mergeInto(m.id, homeId, newApp?.let { ref(it) }, folderTitle(appOf(m), newApp ?: sess.homeItem?.let { appOf(it) })) != null
            } else {
                if (!makeRoomInHotseat(h.index, homeId)) return@edit false
                if (homeId != null) moveTo(homeId, Container.HOTSEAT, 0, x = h.index)
                else if (newApp != null) insert(newApp(ref(newApp), Container.HOTSEAT, x = h.index))
                true
            }
        }
        if (!ok) toast(Strings.NO_SPACE_FAVOURITES)
        if (created) announce(Strings.FOLDER_CREATED)
        return ok
    }

    private suspend fun dropInFolder(sess: DragSession, h: DropHover.FolderSlot): Boolean {
        val folder = layout.value.byId[h.folderId] ?: return false
        val inDrawer = folder.container == Container.DRAWER
        return when (val p = sess.payload) {
            is DragPayload.Home -> {
                if (inDrawer || p.item.type != ItemType.APP) return false
                edit { moveInFolder(p.item.id, h.folderId, h.index) }
                true
            }
            is DragPayload.Drawer -> {
                val app = p.app ?: return false
                val item = p.item
                edit {
                    when {
                        item != null && (item.container == Container.DRAWER || (item.container == Container.FOLDER && inDrawer)) && inDrawer ->
                            moveInFolder(item.id, h.folderId, h.index)
                        else -> {
                            val id = insert(newApp(ref(app), Container.FOLDER, h.folderId, rank = Int.MAX_VALUE))
                            moveInFolder(id, h.folderId, h.index)
                        }
                    }
                }
                true
            }
        }
    }

    private suspend fun dropOnDrawer(sess: DragSession, h: DropHover.DrawerSlot): Boolean {
        val p = sess.payload as? DragPayload.Drawer ?: return false
        val target = h.mergeWith
        if (target != null && p.app != null) {
            val app = p.app
            val entries = drawerEntries.value
            val slot = entries.indexOf(target)
            edit {
                // Pin everything else where it is first, so the new folder moves nothing.
                if (s.drawerSort == DrawerSort.CUSTOM) setDrawerSlots(drawerSlotMap(entries, except = setOfNotNull(drawerRef(sess))), appRefs())
                val targetId = when (target) {
                    is DrawerEntry.Folder -> target.folder.id
                    is DrawerEntry.App -> target.item?.takeIf { it.container == Container.DRAWER }?.id
                        ?: ensureDrawerItem(ref(target.app), slot)
                }
                val movingId = p.item?.id
                mergeInto(targetId, movingId, if (movingId == null) ref(app) else null, folderTitle((target as? DrawerEntry.App)?.app, app))
            }
            if (target is DrawerEntry.App) announce(Strings.FOLDER_CREATED)
            return true
        }
        val item = p.item
        if (s.drawerSort == DrawerSort.ALPHABETICAL || h.slot < 0) {
            // Only taking an app out of a drawer folder means something here.
            if (item != null && item.container == Container.FOLDER) {
                edit { delete(listOf(item.id)) }
                return true
            }
            return false
        }
        val entries = drawerEntries.value
        val slots = HashMap<Int, DrawerEntry>()
        entries.forEachIndexed { i, e -> if (e != null) slots[i] = e }
        val draggedRef = drawerRef(sess) ?: return false
        slots.entries.firstOrNull { it.value.ref == draggedRef }?.key?.let { slots.remove(it) }
        val target2 = h.slot
        if (slots.containsKey(target2)) {
            var end = target2
            while (slots.containsKey(end)) end++
            for (k in end downTo target2 + 1) slots[k] = slots.getValue(k - 1)
            slots.remove(target2)
        }
        val map = HashMap<String, Int>()
        slots.forEach { (slot, e) -> map[e.ref] = slot }
        val fromFolder = item != null && item.container == Container.FOLDER
        if (!fromFolder) map[draggedRef] = target2
        edit {
            if (fromFolder) moveTo(item!!.id, Container.DRAWER, 0, rank = target2)
            setDrawerSlots(map, appRefs())
        }
        return true
    }

    // ---- quick options (Q1–Q5, Q7–Q10, Q12) ----

    fun actionsFor(t: PopupTarget): List<QuickAction> {
        val locked = s.lockLayout
        val drawer = s.layoutMode == LayoutMode.HOME_AND_APPS
        val out = mutableListOf<QuickAction>()
        when (t) {
            is PopupTarget.Item -> when (t.item.type) {
                ItemType.APP -> {
                    val app = appOf(t.item)
                    if (t.item.container != Container.FOLDER) out += QuickAction.SELECT
                    if (!locked && t.item.container == Container.DESKTOP) out += QuickAction.SET_FAVOURITE
                    out += QuickAction.EDIT_NAME
                    if (drawer) out += QuickAction.LOCATE
                    out += QuickAction.APP_INFO
                    if (app != null && !app.isSystem) out += QuickAction.UNINSTALL
                    if (!locked) out += QuickAction.REMOVE
                }
                ItemType.FOLDER -> {
                    out += QuickAction.SELECT
                    out += QuickAction.FOLDER_NAME
                    out += QuickAction.FOLDER_COLOR
                    if (!locked && t.item.container == Container.DESKTOP) out += QuickAction.SET_FAVOURITE
                    if (!locked) out += QuickAction.DELETE_FOLDER
                }
                ItemType.WIDGET -> {
                    val info = widgetInfo(t.item)
                    if (info?.configure != null) out += QuickAction.WIDGET_SETTINGS
                    out += QuickAction.APP_INFO
                    if (!locked) out += QuickAction.REMOVE
                }
                ItemType.APPS_BUTTON -> if (!locked) out += QuickAction.REMOVE
            }
            is PopupTarget.DrawerApp -> {
                if (t.item?.container != Container.FOLDER) out += QuickAction.SELECT
                if (!locked) { out += QuickAction.ADD_TO_HOME; out += QuickAction.SET_FAVOURITE }
                out += QuickAction.EDIT_NAME
                out += QuickAction.APP_INFO
                if (!t.app.isSystem) out += QuickAction.UNINSTALL
            }
            is PopupTarget.DrawerFolder -> {
                out += QuickAction.SELECT
                out += QuickAction.FOLDER_NAME
                out += QuickAction.FOLDER_COLOR
                out += QuickAction.DELETE_FOLDER
            }
            is PopupTarget.SearchResult -> {
                if (drawer) out += QuickAction.LOCATE
                if (!locked) out += QuickAction.ADD_TO_HOME
                out += QuickAction.APP_INFO
                if (!t.app.isSystem) out += QuickAction.UNINSTALL
            }
        }
        return out
    }

    private fun targetApp(t: PopupTarget): AppInfo? = when (t) {
        is PopupTarget.Item -> appOf(t.item)
        is PopupTarget.DrawerApp -> t.app
        is PopupTarget.SearchResult -> t.app
        is PopupTarget.DrawerFolder -> null
    }

    private fun selectionKey(t: PopupTarget): String? = when (t) {
        is PopupTarget.Item -> "item:${t.item.id}"
        is PopupTarget.DrawerApp -> "app:${t.app.key}"
        is PopupTarget.DrawerFolder -> "item:${t.folder.id}"
        is PopupTarget.SearchResult -> null
    }

    fun onQuickAction(a: QuickAction, t: PopupTarget) {
        ui.popup = null
        drag.session = null
        val app = targetApp(t)
        val folder = (t as? PopupTarget.DrawerFolder)?.folder ?: (t as? PopupTarget.Item)?.item?.takeIf { it.type == ItemType.FOLDER }
        when (a) {
            QuickAction.SELECT -> {
                val key = selectionKey(t) ?: return
                ui.mode = HomeMode.Select(if (t is PopupTarget.Item) Surface.HOME else Surface.APPS)
                ui.selection = setOf(key)
            }
            QuickAction.ADD_TO_HOME -> app?.let { addToHome(listOf(it)) }
            QuickAction.SET_FAVOURITE -> setFavourite(t)
            QuickAction.APP_INFO -> app?.let { SystemActions.appInfo(ctx, it) }
            QuickAction.UNINSTALL -> app?.let { uninstall(it) }
            QuickAction.REMOVE -> (t as? PopupTarget.Item)?.item?.let { item ->
                viewModelScope.launch {
                    if (item.type == ItemType.APPS_BUTTON) cove.settings.setAppsButton(false)
                    edit { delete(listOf(item.id)) }
                }
            }
            QuickAction.EDIT_NAME -> app?.let { ui.dialog = DialogState.EditLabel(it) }
            QuickAction.LOCATE -> app?.let { locate(it) }
            QuickAction.FOLDER_NAME -> folder?.let { ui.dialog = DialogState.EditFolderName(it.id, it.title ?: "") }
            QuickAction.FOLDER_COLOR -> folder?.let { ui.dialog = DialogState.FolderColor(it.id) }
            QuickAction.DELETE_FOLDER -> folder?.let {
                val text = when {
                    it.container == Container.DRAWER -> Strings.DELETE_FOLDER_DRAWER
                    s.layoutMode == LayoutMode.HOME_ONLY -> Strings.DELETE_FOLDER_HOME_ONLY
                    else -> Strings.DELETE_FOLDER_HOME
                }
                ui.dialog = DialogState.DeleteFolder(it.id, text)
            }
            QuickAction.WIDGET_SETTINGS -> (t as? PopupTarget.Item)?.item?.let {
                _events.trySend(UiEvent.RequestConfigure(it.appWidgetId, reconfigure = true))
            }
        }
    }

    fun uninstall(app: AppInfo) = SystemActions.uninstall(ctx, app.packageName, app.user)

    /** Adds apps to Home, and [folders] from the Apps screen as copies with the same name, colour and apps. */
    fun addToHome(list: List<AppInfo>, folders: List<ItemEntity> = emptyList()) {
        if (s.lockLayout) { toast(Strings.LAYOUT_LOCKED); return }
        viewModelScope.launch {
            val l = layout.value
            val startPage = l.pages.getOrNull(ui.currentHomePage)?.id
            edit {
                var from = startPage
                for (a in list) {
                    val (pid, c) = findSpot(1, 1, from)
                    insert(newApp(ref(a), Container.DESKTOP, pid, c.x, c.y))
                    from = pid
                }
                for (f in folders) {
                    val kids = l.children(f.id).filter { it.type == ItemType.APP }
                    if (kids.isEmpty()) continue
                    val (pid, c) = findSpot(1, 1, from)
                    val id = insert(f.copy(id = 0, container = Container.DESKTOP, parentId = pid, x = c.x, y = c.y, rank = 0))
                    kids.forEachIndexed { i, k -> insert(k.copy(id = 0, container = Container.FOLDER, parentId = id, x = 0, y = 0, rank = i)) }
                    from = pid
                }
            }
            toast(Strings.ADDED_TO_HOME)
        }
    }

    private fun setFavourite(t: PopupTarget) {
        viewModelScope.launch {
            val ok = edit {
                val slot = firstFreeHotseatSlot() ?: return@edit false
                when (t) {
                    is PopupTarget.Item -> moveTo(t.item.id, Container.HOTSEAT, 0, x = slot)
                    is PopupTarget.DrawerApp -> insert(newApp(ref(t.app), Container.HOTSEAT, x = slot))
                    else -> return@edit false
                }
                true
            }
            if (!ok) toast(Strings.NO_SPACE_FAVOURITES)
        }
    }

    /** A10: shows where an app is and pulses it. */
    fun locate(app: AppInfo) {
        if (s.layoutMode == LayoutMode.HOME_ONLY) {
            val l = layout.value
            val item = l.items.firstOrNull { it.appKey == app.key && l.isOnHome(it) } ?: return
            val top = if (item.container == Container.FOLDER) l.byId[item.parentId] ?: item else item
            closeDrawer()
            if (top.container == Container.DESKTOP) ui.homePageRequest = PageRequest(l.pageIndexOf(top.parentId).coerceAtLeast(0), true)
            pulse("item:${top.id}")
            return
        }
        ui.query = ""
        ui.searchFocus = false
        if (!ui.drawerOpen) openDrawer(search = false)
        val entries = drawerEntries.value
        val idx = entries.indexOfFirst { e ->
            (e is DrawerEntry.App && e.app.key == app.key) || (e is DrawerEntry.Folder && e.apps.any { it.key == app.key })
        }
        if (idx < 0) return
        ui.drawerTab = 0
        ui.drawerPageRequest = PageRequest(idx, true)
        pulse(entries[idx]!!.ref)
    }

    private fun pulse(key: String) {
        ui.locateKey = key
        viewModelScope.launch {
            delay(2600)
            if (ui.locateKey == key) ui.locateKey = null
        }
    }

    /** Accessibility: moves a home-screen item to the previous or next page. */
    fun moveItemToPage(item: ItemEntity, delta: Int) {
        if (s.lockLayout) { toast(Strings.LAYOUT_LOCKED); return }
        val l = layout.value
        val idx = when (item.container) {
            Container.DESKTOP -> l.pageIndexOf(item.parentId)
            else -> ui.currentHomePage
        }
        val target = idx + delta
        viewModelScope.launch {
            edit {
                val pid = pages().getOrNull(target)?.id ?: if (target >= 0) appendPage() else return@edit
                val occ = occupancy(pid, setOf(item.id))
                val c = occ.firstVacant(item.spanX, item.spanY) ?: run { toast(Strings.NO_SPACE_PAGE); return@edit }
                moveTo(item.id, Container.DESKTOP, pid, c.x, c.y)
            }
            val n = layout.value.pages.size
            ui.homePageRequest = PageRequest(target.coerceIn(0, (n - 1).coerceAtLeast(0)), true)
            announce(Strings.pageOf(target, n))
        }
    }

    // ---- dialogs ----

    fun setLabel(app: AppInfo, label: String?, color: Int?) {
        val l = label?.trim()?.takeIf { it.isNotEmpty() && it != app.label }
        viewModelScope.launch { cove.layout.setOverride(app.key, l, color) }
        ui.dialog = null
    }

    fun renameFolder(id: Long, title: String) {
        ui.dialog = null
        viewModelScope.launch {
            edit { item(id)?.let { update(it.copy(title = title.trim().take(MAX_FOLDER_NAME).ifEmpty { Strings.FOLDER })) } }
        }
    }

    fun setFolderColor(id: Long, color: Int?, opacity: Float) {
        viewModelScope.launch { edit { item(id)?.let { update(it.copy(color = color, opacity = opacity)) } } }
    }

    fun deleteFolder(id: Long) {
        ui.dialog = null
        if (ui.openFolderId == id) closeFolder()
        viewModelScope.launch {
            edit {
                val f = item(id) ?: return@edit
                if (s.layoutMode == LayoutMode.HOME_ONLY && f.container != Container.DRAWER) {
                    // In home-only mode the apps would vanish; put them back on the home screen.
                    val kids = items().filter { it.container == Container.FOLDER && it.parentId == id }
                    update(f.copy(container = Container.DRAWER))
                    var from: Long? = null
                    for (k in kids) {
                        val (pid, c) = findSpot(1, 1, from)
                        update(k.copy(container = Container.DESKTOP, parentId = pid, x = c.x, y = c.y))
                        from = pid
                    }
                }
                delete(listOf(id))
            }
        }
    }

    fun setFolderApps(folderId: Long, selected: List<AppInfo>) {
        ui.dialog = null
        viewModelScope.launch { edit { setFolderApps(folderId, selected.map { ref(it) }) } }
    }

    // ---- selection (Q1 / H7) ----

    /**
     * The actions of select mode, each with whether it applies to the current selection. The bar
     * shows them all from the start, greyed out until something they apply to is picked.
     */
    fun selectActions(): List<Pair<SelectAction, Boolean>> {
        val mode = ui.mode as? HomeMode.Select ?: return emptyList()
        val sel = ui.selection
        val l = layout.value
        val selectedApps = selectedApps()
        val items = sel.mapNotNull { k -> k.removePrefix("item:").toLongOrNull()?.let { l.byId[it] } }
        val folders = items.filter { it.type == ItemType.FOLDER }
        val unlocked = !s.lockLayout
        val out = mutableListOf<Pair<SelectAction, Boolean>>()
        if (mode.surface == Surface.HOME) {
            if (unlocked) {
                out += SelectAction.CREATE_FOLDER to (items.count { it.type == ItemType.APP } >= 2)
                out += SelectAction.REMOVE to items.isNotEmpty()
            }
        } else {
            // Apps screen: apps and folders can both be picked. A folder goes to Home as a copy.
            if (unlocked) out += SelectAction.ADD_TO_HOME to (selectedApps.isNotEmpty() || folders.isNotEmpty())
            out += SelectAction.CREATE_FOLDER to (selectedApps.size >= 2 && folders.isEmpty())
            // Into a folder already on the Apps screen; folders don't go inside folders.
            out += SelectAction.MOVE_TO_FOLDER to
                (selectedApps.isNotEmpty() && folders.isEmpty() && entriesNow.any { it is DrawerEntry.Folder })
            // Only folders, nothing else: with apps picked too, "Delete" would read as acting on them.
            out += SelectAction.DELETE_FOLDER to (folders.isNotEmpty() && folders.size == sel.size)
        }
        out += SelectAction.UNINSTALL to selectedApps.any { !it.isSystem }
        return out
    }

    private fun selectedApps(): List<AppInfo> {
        val l = layout.value
        return ui.selection.mapNotNull { k ->
            when {
                k.startsWith("app:") -> apps.value[k.removePrefix("app:")]
                k.startsWith("item:") -> k.removePrefix("item:").toLongOrNull()?.let { l.byId[it] }?.let { appOf(it) }
                else -> null
            }
        }
    }

    fun onSelectAction(a: SelectAction) {
        val mode = ui.mode as? HomeMode.Select ?: return
        val l = layout.value
        val selApps = selectedApps()
        val selItems = ui.selection.mapNotNull { k -> k.removePrefix("item:").toLongOrNull()?.let { l.byId[it] } }
        val selFolders = selItems.filter { it.type == ItemType.FOLDER }
        if (a == SelectAction.MOVE_TO_FOLDER) {
            // Select mode stays on while the folder is picked, so Cancel goes back to the selection.
            if (selApps.isNotEmpty() && selFolders.isEmpty()) ui.dialog = DialogState.MoveToFolder(selApps.map { it.key })
            return
        }
        exitSelect()
        when (a) {
            SelectAction.MOVE_TO_FOLDER -> Unit
            SelectAction.UNINSTALL -> selApps.filter { !it.isSystem }.forEach { uninstall(it) }
            SelectAction.ADD_TO_HOME -> addToHome(selApps, selFolders)
            SelectAction.DELETE_FOLDER -> if (selFolders.isNotEmpty() && selApps.isEmpty()) ui.dialog = DialogState.DeleteFolders(selFolders.map { it.id })
            SelectAction.REMOVE -> viewModelScope.launch { edit { delete(selItems.map { it.id }) } }
            SelectAction.CREATE_FOLDER -> viewModelScope.launch {
                if (mode.surface == Surface.HOME) {
                    val appsItems = selItems.filter { it.type == ItemType.APP }
                    val first = appsItems.firstOrNull() ?: return@launch
                    edit {
                        val fid = mergeInto(first.id, appsItems[1].id, null, folderTitle(appOf(first), appOf(appsItems[1]))) ?: return@edit
                        appsItems.drop(2).forEach { mergeInto(fid, it.id, null, Strings.FOLDER) }
                    }
                } else {
                    val entries = drawerEntries.value
                    val first = selApps.first()
                    val slot = entries.indexOfFirst { it is DrawerEntry.App && it.app.key == first.key }.coerceAtLeast(0)
                    edit {
                        val targetId = ensureDrawerItem(ref(first), slot)
                        val fid = mergeInto(targetId, null, ref(selApps[1]), folderTitle(first, selApps[1])) ?: return@edit
                        selApps.drop(2).forEach { mergeInto(fid, null, ref(it), Strings.FOLDER) }
                    }
                }
                announce(Strings.FOLDER_CREATED)
            }
        }
    }

    /** H7: moves apps picked on the Apps screen into one of its folders, after the apps already in it. */
    fun moveToFolder(folderId: Long, appKeys: List<String>) {
        ui.dialog = null
        exitSelect()
        val inFolders = layout.value.drawerFolderAppKeys
        val moving = appKeys.mapNotNull { apps.value[it] }.filter { it.key !in inFolders }
        if (moving.isEmpty()) return
        val entries = drawerEntries.value
        viewModelScope.launch {
            val name = edit {
                val folder = item(folderId)?.takeIf { it.type == ItemType.FOLDER && it.container == Container.DRAWER }
                    ?: return@edit null
                // As when dragging an app into a folder: pin the rest of a custom order first, so
                // the apps leave gaps instead of shifting everything after them.
                if (s.drawerSort == DrawerSort.CUSTOM) {
                    setDrawerSlots(drawerSlotMap(entries, except = moving.map { "app:${it.key}" }.toSet()), appRefs())
                }
                val drawerApps = items().filter { it.container == Container.DRAWER && it.type == ItemType.APP }
                    .associateBy { it.appKey }
                moving.forEach { a ->
                    val existing = drawerApps[a.key]
                    mergeInto(folder.id, existing?.id, if (existing == null) ref(a) else null, Strings.FOLDER)
                }
                folder.title?.takeIf { it.isNotBlank() } ?: Strings.FOLDER
            }
            if (name != null) announce(Strings.movedToFolder(moving.size, name))
        }
    }

    // ---- pages (H3, H4, H5) ----

    fun addPage() {
        if (s.lockLayout) { toast(Strings.LAYOUT_LOCKED); return }
        viewModelScope.launch {
            edit { appendPage() }
            val n = layout.first { it.pages.size > 0 }.pages.size
            ui.homePageRequest = PageRequest(n - 1, true)
            announce(Strings.PAGE_ADDED)
        }
    }

    fun requestDeletePage(pageId: Long) {
        if (s.lockLayout) { toast(Strings.LAYOUT_LOCKED); return }
        if (layout.value.pages.size <= 1) return
        if (layout.value.onPage(pageId).isEmpty()) deletePage(pageId) else ui.dialog = DialogState.DeletePage(pageId)
    }

    fun deletePage(pageId: Long) {
        ui.dialog = null
        viewModelScope.launch {
            edit { deletePage(pageId) }
            if (s.defaultPageId == pageId) cove.settings.setDefaultPage(0)
            announce(Strings.PAGE_REMOVED)
        }
    }

    fun setDefaultPage(pageId: Long) {
        viewModelScope.launch { cove.settings.setDefaultPage(pageId) }
    }

    /** H4: moves a page one step; spoken as "Now at Home screen page x of y". */
    fun movePage(from: Int, to: Int) {
        if (s.lockLayout) { toast(Strings.LAYOUT_LOCKED); return }
        val ids = layout.value.pages.map { it.id }.toMutableList()
        if (from !in ids.indices || to !in ids.indices || from == to) return
        val id = ids.removeAt(from)
        ids.add(to, id)
        viewModelScope.launch {
            edit { reorderPages(ids) }
            ui.homePageRequest = PageRequest(to, true)
            announce(Strings.nowAtPage(to, ids.size))
        }
    }

    fun cleanUp(surface: Surface) {
        ui.dialog = null
        viewModelScope.launch {
            if (surface == Surface.HOME) {
                edit { cleanUpPages() }
            } else {
                // A4: drop the gaps of the custom order.
                val entries = drawerEntries.value.filterNotNull()
                val map = entries.mapIndexed { i, e -> e.ref to i }.toMap()
                edit { setDrawerSlots(map, appRefs()) }
            }
        }
    }

    fun setDrawerSort(sort: DrawerSort) {
        viewModelScope.launch {
            if (sort == DrawerSort.CUSTOM && s.drawerSort != DrawerSort.CUSTOM) {
                // As on One UI, custom order starts from what's on screen now.
                val entries = drawerEntries.value
                edit { setDrawerSlots(drawerSlotMap(entries), appRefs()) }
            }
            cove.settings.setDrawerSort(sort)
        }
    }

    /** Each entry's slot on the Apps screen, to save custom order whole. */
    private fun drawerSlotMap(entries: List<DrawerEntry?>, except: Set<String> = emptySet()): Map<String, Int> {
        val map = HashMap<String, Int>()
        entries.forEachIndexed { i, e -> if (e != null && e.ref !in except) map[e.ref] = i }
        return map
    }

    private fun appRefs() = apps.value.values.associate { it.key to ref(it) }

    fun setDrawerFoldersFirst(on: Boolean) {
        viewModelScope.launch { cove.settings.setDrawerFoldersFirst(on) }
    }

    fun setDrawerCaseSensitive(on: Boolean) {
        viewModelScope.launch { cove.settings.setDrawerCaseSensitive(on) }
    }

    /** Opens the search field at the top of the Apps screen. */
    fun openSearch() {
        ui.popup = null
        ui.searchFocus = true
    }

    /** Closes the search field and clears what was typed. */
    fun closeSearch() {
        ui.query = ""
        ui.searchFocus = false
    }

    // ---- widgets (W1–W3, W11) ----

    private data class PendingWidget(
        val id: Int, val info: AppWidgetProviderInfo, val pageId: Long, val x: Int, val y: Int, val spanX: Int, val spanY: Int,
    )

    private var pendingWidget: PendingWidget? = null

    private fun cellPx(): Pair<Float, Float>? {
        val g = drag.zones.pageGrids[ui.currentHomePage] ?: drag.zones.pageGrids.values.firstOrNull() ?: return null
        return g.width / grid.cols to g.height / grid.rows
    }

    fun spansFor(info: AppWidgetProviderInfo): WidgetSizing.Spans {
        val (cw, ch) = cellPx() ?: (200f to 200f)
        return WidgetSizing.defaultSpans(info, cw, ch, grid.cols, grid.rows)
    }

    /** W1/W2: places a widget on the current page, binding it first (consent dialog if needed). */
    fun addWidget(info: AppWidgetProviderInfo) {
        if (s.lockLayout) { toast(Strings.LAYOUT_LOCKED); return }
        val l = layout.value
        val page = l.pages.getOrNull(ui.currentHomePage) ?: l.pages.firstOrNull() ?: return
        val spans = spansFor(info)
        val occ = Occupancy.of(l.onPage(page.id), grid.cols, grid.rows)
        val c = occ.firstVacant(spans.x, spans.y)
        if (c == null) { toast(Strings.NO_SPACE_PAGE); return }
        ui.widgetPicker = false
        ui.mode = HomeMode.Normal
        val host = cove.widgetHost
        val id = host.allocateAppWidgetId()
        pendingWidget = PendingWidget(id, info, page.id, c.x, c.y, spans.x, spans.y)
        val ok = runCatching {
            AppWidgetManager.getInstance(ctx).bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null)
        }.getOrDefault(false)
        if (ok) afterBind() else _events.trySend(UiEvent.RequestBind(id, info))
    }

    fun onBindResult(ok: Boolean) {
        val p = pendingWidget ?: return
        if (ok) afterBind() else {
            runCatching { cove.widgetHost.deleteAppWidgetId(p.id) }
            pendingWidget = null
            toast(Strings.WIDGET_BIND_DENIED)
        }
    }

    private fun afterBind() {
        val p = pendingWidget ?: return
        val optional = Build.VERSION.SDK_INT >= 31 &&
            p.info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0
        if (p.info.configure != null && !optional) _events.trySend(UiEvent.RequestConfigure(p.id, reconfigure = false))
        else commitWidget()
    }

    fun onConfigureResult(ok: Boolean) {
        val p = pendingWidget ?: return
        if (ok) commitWidget() else {
            runCatching { cove.widgetHost.deleteAppWidgetId(p.id) }
            pendingWidget = null
        }
    }

    private fun commitWidget() {
        val p = pendingWidget ?: return
        pendingWidget = null
        viewModelScope.launch {
            val ok = edit {
                val occ = occupancy(p.pageId)
                val c = if (occ.isFree(p.x, p.y, p.spanX, p.spanY)) app.cove.home.data.layout.Cell(p.x, p.y)
                else occ.firstVacant(p.spanX, p.spanY)
                val (pid, cell) = if (c != null) p.pageId to c else findSpot(p.spanX, p.spanY, p.pageId)
                insert(
                    ItemEntity(
                        type = ItemType.WIDGET, container = Container.DESKTOP, parentId = pid, x = cell.x, y = cell.y,
                        spanX = p.spanX, spanY = p.spanY, component = p.info.provider.flattenToShortString(),
                        userSerial = cove.apps.serialOf(p.info.profile), appWidgetId = p.id,
                    )
                )
                true
            }
            if (!ok) runCatching { cove.widgetHost.deleteAppWidgetId(p.id) }
        }
    }

    /** W3: new position and spans from the resize frame. */
    fun resizeWidget(item: ItemEntity, x: Int, y: Int, spanX: Int, spanY: Int) {
        if (x == item.x && y == item.y && spanX == item.spanX && spanY == item.spanY) return
        // M1: the widget is already drawn at its new size and place, so it doesn't glide there.
        val landed = setOf("item:${item.id}")
        drag.landed = landed
        viewModelScope.launch {
            edit {
                val occ = occupancy(item.parentId, setOf(item.id))
                if (occ.isFree(x, y, spanX, spanY)) item(item.id)?.let { update(it.copy(x = x, y = y, spanX = spanX, spanY = spanY)) }
            }
            settleLanded(landed)
        }
    }

    fun isCellFree(item: ItemEntity, x: Int, y: Int, sx: Int, sy: Int): Boolean =
        Occupancy.of(layout.value.onPage(item.parentId), grid.cols, grid.rows, setOf(item.id)).isFree(x, y, sx, sy)

    fun reportWidgetSize(appWidgetId: Int, wDp: Float, hDp: Float) =
        WidgetSizing.reportSize(AppWidgetManager.getInstance(ctx), appWidgetId, wDp, hDp)

    fun providerComponent(item: ItemEntity): ComponentName? = item.component?.let { ComponentName.unflattenFromString(it) }

    fun appKeyOf(component: String, serial: Long) = appKey(component, serial)

    companion object {
        private const val TAG = "CoveVM"
        const val NEW_PAGE = -1L
        const val MAX_FOLDER_NAME = 40
    }
}
