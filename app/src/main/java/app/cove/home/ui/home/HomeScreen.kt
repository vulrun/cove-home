package app.cove.home.ui.home

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.clearAndSetSemantics
import android.appwidget.AppWidgetProviderInfo
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toAndroidRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.cove.home.ui.theme.LocalIconShape
import app.cove.home.data.db.Container
import app.cove.home.data.db.ItemEntity
import app.cove.home.data.db.ItemType
import app.cove.home.data.settings.LauncherSettings
import app.cove.home.data.settings.LayoutMode
import app.cove.home.system.SystemActions
import app.cove.home.ui.DialogState
import app.cove.home.ui.DragPayload
import app.cove.home.ui.DragSource
import app.cove.home.ui.DropHover
import app.cove.home.ui.HomeMode
import app.cove.home.ui.LauncherViewModel
import app.cove.home.ui.PageRequest
import app.cove.home.ui.PopupTarget
import app.cove.home.ui.QuickAction
import app.cove.home.ui.Strings
import app.cove.home.ui.Surface
import app.cove.home.ui.common.AppTile
import app.cove.home.ui.common.rememberGlide
import app.cove.home.ui.common.rememberLanded
import app.cove.home.ui.common.AppsButtonTile
import app.cove.home.ui.common.FolderTile
import app.cove.home.ui.common.IconLabel
import app.cove.home.ui.common.PageIndicator
import app.cove.home.ui.common.label
import app.cove.home.ui.common.launcherItem
import app.cove.home.ui.common.rootRect
import app.cove.home.ui.theme.LocalOnWallpaper
import app.cove.home.widgets.CoveWidgetHostView
import app.cove.home.widgets.WidgetSizing
import app.cove.home.widgets.WidgetViews
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** The home screen: pages (H1), page indicator, favourites (F1) or the edit toolbar (H23). */
@Composable
fun HomeContent(vm: LauncherViewModel, pager: PagerState, pageIds: List<Long>, settings: LauncherSettings, iconSize: Dp, modifier: Modifier) {
    val layout = vm.layoutNow
    val edit = vm.ui.mode == HomeMode.Edit
    val wp = LocalOnWallpaper.current
    // W1: widget views outlive their cells; those of removed widgets are let go.
    val widgetViews = remember { WidgetViews(vm.widgetHost) }
    val widgetIds = remember(layout) { layout.items.filter { it.type == ItemType.WIDGET }.mapTo(HashSet()) { it.appWidgetId } }
    SideEffect { widgetViews.retain(widgetIds) }
    CompositionLocalProvider(LocalWidgetViews provides widgetViews) {
    Column(modifier) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val fullW = maxWidth
            val fullH = maxHeight
            // In edit mode the toolbar takes the favourites row's place; the pages keep the height
            // they have outside edit mode, so widgets keep their size and aren't asked to redraw.
            val pageH = if (edit) fullH + EditToolbarHeight - hotseatHeight(iconSize) else fullH
            // H4: in edit mode the pages shrink to cards with their neighbours peeking in.
            val side = if (edit) fullW * ((1f - EDIT_SCALE) / 2f) else 0.dp
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = side),
                pageSpacing = if (edit) 12.dp else 0.dp,
                beyondViewportPageCount = 1,
                key = { i -> pageIds.getOrNull(i) ?: (-1000L - i) },
            ) { index ->
                if (index >= pageIds.size) {
                    if (edit) AddPageCard(fullW, fullH) { vm.addPage() }
                    return@HorizontalPager
                }
                val pageId = pageIds[index]
                val items = if (pageId == LauncherViewModel.NEW_PAGE) emptyList() else layout.onPage(pageId)
                if (edit) {
                    EditPageFrame(vm, pageId, index, pageIds.size, pageId == layout.pages.getOrNull(vm.defaultPageIndex(layout))?.id, fullW, pageH) {
                        WorkspacePage(vm, index, pageId, items, settings, iconSize, interactive = false)
                    }
                } else {
                    WorkspacePage(vm, index, pageId, items, settings, iconSize, interactive = true)
                }
            }
        }
        val count = pageIds.size
        PageIndicator(
            count = count, current = pager.currentPage.coerceAtMost(if (edit) count else count - 1), defaultIndex = vm.defaultPageIndex(layout),
            modifier = Modifier.fillMaxWidth().height(22.dp).semantics {
                contentDescription = Strings.pageOf(pager.currentPage.coerceAtMost(count - 1), count)
            },
            color = wp.text,
            addPage = edit,
        )
        if (edit) EditToolbar(vm) else Hotseat(vm, settings, iconSize)
    }
    }
}

/** The favourites row's height for an icon size; the edit toolbar takes its place. */
private fun hotseatHeight(iconSize: Dp): Dp = iconSize + 30.dp

private val EditToolbarHeight = 96.dp

/** W1: the Home screen's widget views, for its widget cells. */
private val LocalWidgetViews = staticCompositionLocalOf<WidgetViews?> { null }

@Composable
fun WorkspacePage(
    vm: LauncherViewModel,
    index: Int,
    pageId: Long,
    items: List<ItemEntity>,
    settings: LauncherSettings,
    iconSize: Dp,
    interactive: Boolean,
) {
    val grid = settings.homeGrid
    BoxWithConstraints(
        Modifier.fillMaxSize().padding(horizontal = 8.dp)
            .onGloballyPositioned { if (interactive) vm.drag.zones.pageGrids[index] = it.rootRect() }
            .pointerInput(interactive) {
                if (!interactive) return@pointerInput
                detectTapGestures(
                    onTap = { vm.ui.resizeItemId = null },
                    onLongPress = { vm.enterEditMode() },
                )
            },
    ) {
        val cw = maxWidth / grid.cols
        val ch = maxHeight / grid.rows
        val sess = vm.drag.session
        val hover = sess?.hover as? DropHover.Cell
        if (sess != null && sess.started && hover != null && hover.pageIndex == index && hover.mergeWith == null) {
            Box(
                Modifier.offset(cw * hover.x, ch * hover.y).size(cw * hover.spanX, ch * hover.spanY).padding(4.dp)
                    .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
            )
        }
        items.forEach { item ->
            key(item.id) {
                // M1: glide to the new cell after a clean-up or a move; what was just dropped or
                // resized is already in place.
                val landed = rememberLanded(vm.drag, "item:${item.id}")
                val glide = rememberGlide(cw * item.x, ch * item.y, snap = landed)
                Box(Modifier.offset { glide.value }.size(cw * item.spanX, ch * item.spanY)) {
                    HomeItem(vm, item, DragSource.WORKSPACE, cw, ch, settings.showLabels, iconSize, interactive, settings)
                }
            }
        }
        if (hover?.mergeWith != null && hover.pageIndex == index && sess.started) {
            val m = hover.mergeWith
            IconLabel(
                Strings.RELEASE_TO_CREATE_FOLDER, null,
                Modifier.offset(cw * m.x - cw / 2, ch * m.y - 18.dp).size(cw * 2, 18.dp),
            )
        }
    }
}

/** One item of the home screen or favourites. */
@Composable
fun HomeItem(
    vm: LauncherViewModel,
    item: ItemEntity,
    source: DragSource,
    cellW: Dp,
    cellH: Dp,
    showLabel: Boolean,
    iconSize: Dp,
    interactive: Boolean,
    settings: LauncherSettings,
) {
    val sess = vm.drag.session
    val hiddenByDrag = sess != null && sess.started && sess.homeItem?.id == item.id
    val alpha = if (hiddenByDrag) 0f else 1f
    val mode = vm.ui.mode
    val selectHome = mode is HomeMode.Select && mode.surface == Surface.HOME
    val selKey = "item:${item.id}"
    val selected = if (selectHome && item.type != ItemType.WIDGET) selKey in vm.ui.selection else null
    val h = sess?.hover
    val mergeTarget = sess?.started == true &&
        ((h as? DropHover.Cell)?.mergeWith?.id == item.id || (h as? DropHover.Hotseat)?.mergeWith?.id == item.id)
    val view = LocalView.current
    val ctx = LocalContext.current
    val a11y = rememberA11yActions(vm, item)
    when (item.type) {
        ItemType.APP -> {
            val app = vm.appOf(item) ?: return
            if (app.key in settings.hiddenApps) return
            val label = vm.label(app)
            AppTile(
                icon = app.icon, label = label, labelColor = vm.labelColor(app)?.let { Color(it) },
                iconSize = iconSize, showLabel = showLabel,
                modifier = Modifier.fillMaxSize().then(if (alpha < 1f) Modifier.alpha(alpha) else Modifier)
                    .launcherItem(
                        enabled = interactive,
                        onTap = { b -> if (!vm.onTapSelectable(selKey)) SystemActions.launch(ctx, app, view, b.toAndroidRect()) },
                        onLongPress = { b, p ->
                            vm.onLongPress(PopupTarget.Item(item), DragPayload.Home(item), source, b, p, app.icon, label)
                        },
                    )
                    .clearAndSetSemantics {
                        contentDescription = label
                        if (selected != null) stateDescription = if (selected) "Selected" else "Not selected"
                        customActions = a11y
                    },
                selected = selected,
                pulsing = vm.ui.locateKey == selKey,
                highlighted = mergeTarget,
                badge = vm.badgeFor(app),
            )
        }
        ItemType.FOLDER -> {
            val layout = vm.layoutNow
            val kids = layout.children(item.id).mapNotNull { vm.appOf(it) }.filter { it.key !in settings.hiddenApps }
            val title = item.title ?: Strings.FOLDER
            FolderTile(
                apps = kids, label = title, color = item.color, opacity = item.opacity, iconSize = iconSize, showLabel = showLabel,
                modifier = Modifier.fillMaxSize().then(if (alpha < 1f) Modifier.alpha(alpha) else Modifier)
                    .launcherItem(
                        enabled = interactive,
                        onTap = { b -> if (!vm.onTapSelectable(selKey)) vm.openFolder(item.id, b) },
                        onLongPress = { b, p -> vm.onLongPress(PopupTarget.Item(item), DragPayload.Home(item), source, b, p, kids.firstOrNull()?.icon, title) },
                    )
                    .clearAndSetSemantics {
                        contentDescription = "Folder $title, ${kids.size} apps"
                        customActions = a11y
                    },
                highlighted = mergeTarget,
                selected = selected,
                pulsing = vm.ui.locateKey == selKey,
                badge = vm.badgeFor(kids),
            )
        }
        ItemType.WIDGET -> WidgetCell(vm, item, cellW, cellH, interactive, settings, alpha)
        ItemType.APPS_BUTTON -> AppsButtonTile(
            iconSize, showLabel,
            Modifier.fillMaxSize().then(if (alpha < 1f) Modifier.alpha(alpha) else Modifier)
                .launcherItem(
                    enabled = interactive,
                    onTap = { vm.openDrawer() },
                    onLongPress = { b, p -> vm.onLongPress(PopupTarget.Item(item), DragPayload.Home(item), source, b, p, null, Strings.APPS) },
                )
                .clearAndSetSemantics { contentDescription = Strings.APPS; customActions = a11y },
        )
    }
}

/** TalkBack actions mirror the long-press menu plus page moves. */
@Composable
private fun rememberA11yActions(vm: LauncherViewModel, item: ItemEntity): List<CustomAccessibilityAction> {
    val t = PopupTarget.Item(item)
    val list = vm.actionsFor(t).map { a -> CustomAccessibilityAction(a.label()) { vm.onQuickAction(a, t); true } }.toMutableList()
    if (item.container == Container.DESKTOP && !vm.settingsNow.lockLayout) {
        list += CustomAccessibilityAction("Move to previous page") { vm.moveItemToPage(item, -1); true }
        list += CustomAccessibilityAction("Move to next page") { vm.moveItemToPage(item, +1); true }
    }
    return list
}

/** F1/F2: favourites, one slot per grid column. Labels are hidden here. */
@Composable
fun Hotseat(vm: LauncherViewModel, settings: LauncherSettings, iconSize: Dp) {
    val cols = settings.homeGrid.cols
    val layout = vm.layoutNow
    val sess = vm.drag.session
    val hover = (sess?.hover as? DropHover.Hotseat)?.takeIf { sess.started }
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(hotseatHeight(iconSize)).padding(horizontal = 8.dp)
            .onGloballyPositioned { vm.drag.zones.hotseat = it.rootRect() },
    ) {
        val slotW = maxWidth / cols
        if (hover != null && hover.index in 0 until cols && hover.mergeWith == null) {
            Box(Modifier.offset(slotW * hover.index, 0.dp).size(slotW, maxHeight), contentAlignment = Alignment.Center) {
                Box(Modifier.size(iconSize + 14.dp).background(Color.White.copy(alpha = 0.18f), LocalIconShape.current))
            }
        }
        // One item per slot. All in one box rather than a box per slot, so that a favourite moving
        // to another slot (to make room for a new one) glides there instead of jumping (M1).
        layout.hotseat.filter { it.x in 0 until cols }.distinctBy { it.x }.forEach { item ->
            key(item.id) {
                val landed = rememberLanded(vm.drag, "item:${item.id}")
                val glide = rememberGlide(slotW * item.x, 0.dp, snap = landed)
                Box(Modifier.offset { glide.value }.size(slotW, maxHeight), contentAlignment = Alignment.Center) {
                    HomeItem(vm, item, DragSource.HOTSEAT, 0.dp, 0.dp, false, iconSize, vm.ui.mode != HomeMode.Edit, settings)
                }
            }
        }
    }
}

/** How much a page shrinks in edit mode. */
private const val EDIT_SCALE = 0.76f

/**
 * H3/H4: a page in edit mode, drawn as a rounded translucent card with the page shrunk inside.
 * A house above it marks (or sets) the default page; the bin deletes it. Long-press and drag
 * to reorder.
 */
@Composable
private fun EditPageFrame(
    vm: LauncherViewModel,
    pageId: Long,
    index: Int,
    count: Int,
    isDefault: Boolean,
    fullW: Dp,
    fullH: Dp,
    content: @Composable () -> Unit,
) {
    var dx by remember { mutableFloatStateOf(0f) }
    val currentIndex by rememberUpdatedState(index)
    val currentCount by rememberUpdatedState(count)
    val wp = LocalOnWallpaper.current
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().height(48.dp)) {
            IconButton(onClick = { vm.setDefaultPage(pageId) }, modifier = Modifier.align(Alignment.Center)) {
                Icon(
                    if (isDefault) Icons.Filled.Home else Icons.Outlined.Home,
                    if (isDefault) "Default page" else "Set as default page",
                    tint = wp.text.copy(alpha = if (isDefault) 1f else 0.7f),
                )
            }
            if (count > 1) {
                IconButton(onClick = { vm.requestDeletePage(pageId) }, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Icon(Icons.Outlined.DeleteOutline, "Delete page", tint = wp.text.copy(alpha = 0.85f))
                }
            }
        }
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(bottom = 8.dp)
                .graphicsLayer { translationX = dx }
                .clip(RoundedCornerShape(30.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .pointerInput(pageId) {
                    detectTapGestures {
                        vm.ui.mode = HomeMode.Normal
                        vm.ui.homePageRequest = PageRequest(currentIndex, true)
                    }
                }
                .pointerInput(pageId) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { vm.announce("Started dragging " + Strings.pageOf(currentIndex, currentCount)) },
                        onDrag = { c, a ->
                            c.consume()
                            dx += a.x
                            val w = size.width * 0.5f
                            if (dx > w && currentIndex < currentCount - 1) { vm.movePage(currentIndex, currentIndex + 1); dx -= size.width }
                            else if (dx < -w && currentIndex > 0) { vm.movePage(currentIndex, currentIndex - 1); dx += size.width }
                        },
                        onDragEnd = { dx = 0f },
                        onDragCancel = { dx = 0f },
                    )
                }
                .semantics {
                    contentDescription = Strings.pageOf(index, count)
                    onClick(label = "Open page") { vm.ui.mode = HomeMode.Normal; vm.ui.homePageRequest = PageRequest(index, true); true }
                    customActions = listOf(
                        CustomAccessibilityAction("Move page left") { vm.movePage(index, index - 1); true },
                        CustomAccessibilityAction("Move page right") { vm.movePage(index, index + 1); true },
                        CustomAccessibilityAction("Set as default page") { vm.setDefaultPage(pageId); true },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // The page keeps its real layout and is scaled down as a whole.
            Box(Modifier.requiredSize(fullW, fullH).graphicsLayer { scaleX = EDIT_SCALE; scaleY = EDIT_SCALE }) { content() }
        }
    }
}

@Composable
private fun AddPageCard(fullW: Dp, fullH: Dp, onAdd: () -> Unit) {
    val wp = LocalOnWallpaper.current
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(48.dp))
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(30.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .clickable(onClickLabel = "Add page") { onAdd() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, "Add page", tint = wp.text, modifier = Modifier.size(44.dp))
        }
    }
}

/** H23: Wallpaper and style, Widgets, Clean up pages (H5) and Settings. */
@Composable
private fun EditToolbar(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().height(EditToolbarHeight).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        ToolbarButton(Icons.Outlined.Image, "Wallpaper and style", Modifier.weight(1f)) { SystemActions.wallpaper(ctx) }
        ToolbarButton(Icons.Outlined.Widgets, "Widgets", Modifier.weight(1f)) { vm.ui.widgetPicker = true }
        ToolbarButton(Icons.Outlined.CleaningServices, "Clean up pages", Modifier.weight(1f)) { vm.ui.dialog = DialogState.CleanUp(Surface.HOME) }
        ToolbarButton(Icons.Outlined.Settings, "Settings", Modifier.weight(1f)) { SystemActions.settings(ctx) }
    }
}

@Composable
private fun ToolbarButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val wp = LocalOnWallpaper.current
    Column(
        modifier.fillMaxHeight().clip(RoundedCornerShape(18.dp)).clickable(onClickLabel = label, onClick = onClick).padding(top = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = wp.text, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            label, color = wp.text, fontSize = 13.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, maxLines = 2,
            style = TextStyle(shadow = if (wp.darkText) null else Shadow(Color(0x88000000), Offset(0f, 1.5f), 5f)),
        )
    }
}

// ---- widgets ----

@Composable
private fun WidgetCell(vm: LauncherViewModel, item: ItemEntity, cellW: Dp, cellH: Dp, interactive: Boolean, settings: LauncherSettings, alpha: Float) {
    val ctx = LocalContext.current
    val info = remember(item.appWidgetId) { vm.widgetInfo(item) }
    val label = remember(info) { info?.loadLabel(ctx.packageManager) ?: "Widget" }
    val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val a11y = rememberA11yActions(vm, item)
    val views = LocalWidgetViews.current
    val density = LocalDensity.current
    // The widget's content area in whole dp: the view less the padding Android puts around
    // widgets. Reported sizes must fit it, or the provider's size-specific layouts don't apply.
    var contentDp by remember { mutableStateOf(IntSize.Zero) }
    Box(Modifier.fillMaxSize().then(if (alpha < 1f) Modifier.alpha(alpha) else Modifier)) {
        Column(Modifier.fillMaxSize().padding(4.dp)) {
            if (info == null) {
                Box(
                    Modifier.weight(1f).fillMaxWidth().background(Color(0x44000000), RoundedCornerShape(16.dp))
                        .launcherItem(interactive, onTap = {}, onLongPress = { b, p ->
                            vm.onLongPress(PopupTarget.Item(item), DragPayload.Home(item), DragSource.WORKSPACE, b, p, null, label, item.spanX, item.spanY)
                        }),
                    contentAlignment = Alignment.Center,
                ) { Text("Widget unavailable", color = Color.White) }
            } else {
                val hostView = remember { arrayOfNulls<View>(1) }
                AndroidView(
                    factory = { c ->
                        (views?.obtain(c, item.appWidgetId, info) ?: vm.widgetHost.createView(c, item.appWidgetId, info)).also { hostView[0] = it }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .onGloballyPositioned { c ->
                            holder[0] = c
                            val v = hostView[0] ?: return@onGloballyPositioned
                            val size = with(density) {
                                IntSize(
                                    (c.size.width - v.paddingLeft - v.paddingRight).toDp().value.toInt(),
                                    (c.size.height - v.paddingTop - v.paddingBottom).toDp().value.toInt(),
                                )
                            }
                            if (size != contentDp) contentDp = size
                        }
                        .semantics { contentDescription = label; customActions = a11y },
                    update = { v ->
                        (v as? CoveWidgetHostView)?.onLongPress = if (!interactive) null else { x, y ->
                            holder[0]?.takeIf { it.isAttached }?.let { c ->
                                val b = c.rootRect()
                                vm.onLongPress(
                                    PopupTarget.Item(item), DragPayload.Home(item), DragSource.WORKSPACE, b,
                                    b.topLeft + Offset(x, y), null, label, item.spanX, item.spanY, info,
                                )
                            }
                        }
                    },
                )
            }
            if (settings.showWidgetLabels) IconLabel(label, null, Modifier.fillMaxWidth().padding(top = 2.dp))
        }
        if (interactive && vm.ui.resizeItemId == item.id) ResizeFrame(vm, item, info, cellW, cellH, settings)
    }
    // Reported once the size has settled, so passing sizes (the first frames, a resize in
    // progress) never make the provider redraw.
    LaunchedEffect(item.appWidgetId, contentDp) {
        if (contentDp.width <= 0 || contentDp.height <= 0) return@LaunchedEffect
        delay(300)
        vm.reportWidgetSize(item.appWidgetId, contentDp.width, contentDp.height)
    }
}

/** W3: a frame with edge handles; sizes snap to cells and respect the widget's limits. */
@Composable
private fun BoxScope.ResizeFrame(vm: LauncherViewModel, item: ItemEntity, info: AppWidgetProviderInfo?, cellW: Dp, cellH: Dp, settings: LauncherSettings) {
    val density = LocalDensity.current
    val cw = with(density) { cellW.toPx() }
    val ch = with(density) { cellH.toPx() }
    val g = settings.homeGrid
    val minS = info?.let { WidgetSizing.minSpans(it, cw, ch, g.cols, g.rows) } ?: WidgetSizing.Spans(1, 1)
    val maxS = info?.let { WidgetSizing.maxSpans(it, cw, ch, g.cols, g.rows) } ?: WidgetSizing.Spans(g.cols, g.rows)
    var dl by remember { mutableFloatStateOf(0f) }
    var dt by remember { mutableFloatStateOf(0f) }
    var dr by remember { mutableFloatStateOf(0f) }
    var db by remember { mutableFloatStateOf(0f) }

    fun target(): IntArray {
        var x = item.x
        var y = item.y
        var sx = item.spanX
        var sy = item.spanY
        val l = (dl / cw).roundToInt()
        val r = (dr / cw).roundToInt()
        val t = (dt / ch).roundToInt()
        val b = (db / ch).roundToInt()
        if (l != 0) { val nsx = (sx - l).coerceIn(minS.x, maxS.x); x += sx - nsx; sx = nsx }
        if (r != 0) sx = (sx + r).coerceIn(minS.x, maxS.x)
        if (t != 0) { val nsy = (sy - t).coerceIn(minS.y, maxS.y); y += sy - nsy; sy = nsy }
        if (b != 0) sy = (sy + b).coerceIn(minS.y, maxS.y)
        if (x < 0) { sx += x; x = 0 }
        if (y < 0) { sy += y; y = 0 }
        sx = sx.coerceAtMost(g.cols - x)
        sy = sy.coerceAtMost(g.rows - y)
        return intArrayOf(x, y, sx, sy)
    }

    fun commit() {
        val (x, y, sx, sy) = target()
        if (vm.isCellFree(item, x, y, sx, sy)) vm.resizeWidget(item, x, y, sx, sy)
        dl = 0f; dt = 0f; dr = 0f; db = 0f
    }

    val canX = minS.x != maxS.x
    val canY = minS.y != maxS.y
    val t = target()
    val w = with(density) { (t[2] * cw).toDp() }
    val h = with(density) { (t[3] * ch).toDp() }
    val ox = ((t[0] - item.x) * cw).roundToInt()
    val oy = ((t[1] - item.y) * ch).roundToInt()
    Box(
        Modifier.offset { IntOffset(ox, oy) }.size(w, h)
            .border(2.dp, Color.White, RoundedCornerShape(18.dp)),
    ) {
        @Composable
        fun Handle(align: Alignment, onDrag: (Offset) -> Unit) {
            Box(
                Modifier.align(align).size(28.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(onDragEnd = { commit() }, onDragCancel = { commit() }) { c, a -> c.consume(); onDrag(a) }
                    },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(14.dp).background(Color.White, CircleShape).border(2.dp, Color(0xFF3A7BFF), CircleShape)) }
        }
        if (canX) {
            Handle(Alignment.CenterStart) { dl += it.x }
            Handle(Alignment.CenterEnd) { dr += it.x }
        }
        if (canY) {
            Handle(Alignment.TopCenter) { dt += it.y }
            Handle(Alignment.BottomCenter) { db += it.y }
        }
    }
}

/** True when the home screen has an Apps screen to swipe to. */
fun LauncherSettings.hasDrawer() = layoutMode == LayoutMode.HOME_AND_APPS
