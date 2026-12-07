package app.cove.home.ui

import androidx.compose.runtime.withFrameNanos
import app.cove.home.data.db.Container
import app.cove.home.ui.common.Motion
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.semantics.clearAndSetSemantics
import android.app.Activity
import android.app.WallpaperManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.FolderDelete
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import app.cove.home.data.db.ItemType
import app.cove.home.data.settings.LayoutMode
import app.cove.home.ui.common.AppTile
import app.cove.home.ui.common.FolderTile
import app.cove.home.ui.common.IconLabel
import app.cove.home.ui.common.LauncherDialogs
import app.cove.home.ui.common.QuickOptionsPopup
import app.cove.home.ui.common.rememberIconSizes
import app.cove.home.ui.common.LocalWallpaperBlur
import app.cove.home.system.SystemActions
import app.cove.home.ui.theme.CoveType
import app.cove.home.ui.theme.LocalCove
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import app.cove.home.ui.common.rootRect
import app.cove.home.ui.common.verticalSwipe
import app.cove.home.ui.drawer.AppsScreen
import app.cove.home.ui.folder.FolderOverlay
import app.cove.home.ui.home.HomeContent
import app.cove.home.ui.theme.LocalOnWallpaper
import app.cove.home.ui.theme.rememberOnWallpaper
import app.cove.home.ui.widgets.WidgetPicker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The whole launcher window: home, Apps screen, folder, menus, drag layer and dialogs. */
@Composable
fun LauncherRoot(vm: LauncherViewModel) {
    val ui = vm.ui
    val settings by vm.settings.collectAsState()
    val layout by vm.layout.collectAsState()
    val ready by vm.ready.collectAsState()
    vm.apps.collectAsState().value
    vm.overrides.collectAsState().value
    vm.drawerEntries.collectAsState().value
    val onWallpaper = rememberOnWallpaper()
    val sizes = rememberIconSizes(settings)
    val iconSize = sizes.home
    val blur = LocalWallpaperBlur.current
    val density = LocalDensity.current
    val view = LocalView.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val slop = LocalViewConfiguration.current.touchSlop * 1.5f

    // ---- pager of home pages ----
    val edit = ui.mode == HomeMode.Edit
    val pageIds = vm.homePageIds(layout)
    val pageCount = pageIds.size + if (edit) 1 else 0
    val countState = rememberUpdatedState(pageCount.coerceAtLeast(1))
    val pager = rememberPagerState { countState.value }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { ui.currentHomePage = it } }
    LaunchedEffect(ready) { if (ready) pager.scrollToPage(vm.defaultPageIndex(vm.layout.value)) }
    LaunchedEffect(ui.homePageRequest) {
        val r = ui.homePageRequest ?: return@LaunchedEffect
        val target = r.index.coerceIn(0, (countState.value - 1).coerceAtLeast(0))
        if (r.animate) pager.animateScrollToPage(target) else pager.scrollToPage(target)
    }

    // H24: wallpaper follows the pages.
    val realPages by rememberUpdatedState(layout.pages.size)
    LaunchedEffect(pager) {
        val wm = WallpaperManager.getInstance(ctx)
        snapshotFlow { (pager.currentPage + pager.currentPageOffsetFraction) to realPages }.collect { (pos, n) ->
            val token = view.windowToken ?: return@collect
            val steps = if (n > 1) 1f / (n - 1) else 0f
            runCatching {
                wm.setWallpaperOffsetSteps(steps, 1f)
                wm.setWallpaperOffsets(token, if (n > 1) (pos / (n - 1)).coerceIn(0f, 1f) else 0.5f, 0.5f)
            }
        }
    }

    val homeBlur = remember(density) {
        if (Build.VERSION.SDK_INT >= 31) with(density) { BlurEffect(24.dp.toPx(), 24.dp.toPx(), TileMode.Decal) } else null
    }

    // ---- Apps screen progress (A1) ----
    var drawerJob by remember { mutableStateOf<Job?>(null) }
    fun animateDrawer(target: Float, velocity: Float = 0f) {
        drawerJob?.cancel()
        drawerJob = scope.launch {
            animate(ui.drawerProgress, target, velocity, spring(dampingRatio = 1f, stiffness = 420f)) { v, _ -> ui.drawerProgress = v }
        }
    }
    LaunchedEffect(ui.drawerOpen) { animateDrawer(if (ui.drawerOpen) 1f else 0f) }
    var heightPx by remember { mutableFloatStateOf(1f) }
    // How far the finger moves to open the Apps screen all the way: about a third of the screen,
    // at most 320 dp. It was the whole height, so a relaxed swipe left it barely shown, and a
    // slow one had to cover 30% of the screen before it would stay open.
    fun travel() = with(density) { (heightPx * 0.32f).coerceIn(200.dp.toPx(), 320.dp.toPx()) }
    val showApps by remember { derivedStateOf { ui.drawerProgress > 0.001f || ui.drawerOpen } }
    var appsComposed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(400); appsComposed = true }
    val canSwipe = ui.mode == HomeMode.Normal && ui.openFolderId == null && vm.drag.session == null
    val homeSwipeOn = rememberUpdatedState(canSwipe && !ui.drawerOpen)
    var swipeDown by remember { mutableFloatStateOf(0f) }
    fun dragDrawer(dy: Float) {
        drawerJob?.cancel()
        ui.drawerProgress = (ui.drawerProgress - dy / travel()).coerceIn(0f, 1f)
    }
    fun homeSwipe(dy: Float) {
        swipeDown = if (ui.drawerProgress <= 0f && dy > 0f) swipeDown + dy else if (dy < 0f) 0f else swipeDown
        dragDrawer(dy)
    }
    // A flick either way decides. Released slowly, the Apps screen opens once a quarter of the
    // way there, and closes once pulled a quarter of the way back.
    fun settleDrawer(velocity: Float) {
        val fling = with(density) { 300.dp.toPx() }
        val open = when {
            velocity < -fling -> true
            velocity > fling -> false
            ui.drawerOpen -> ui.drawerProgress > 0.75f
            else -> ui.drawerProgress > 0.25f
        }
        if (open) vm.openDrawer() else vm.closeDrawer()
        animateDrawer(if (open) 1f else 0f, -velocity / travel())
    }
    fun settleHomeSwipe(velocity: Float) {
        // H21: a downward swipe on Home opens the notification panel.
        val pulled = swipeDown
        swipeDown = 0f
        if (!ui.drawerOpen && ui.drawerProgress < 0.02f && settings.swipeDownNotifications &&
            (pulled > with(density) { 64.dp.toPx() } || (velocity > 1200f && pulled > 0f))
        ) {
            ui.drawerProgress = 0f
            SystemActions.expandNotifications(ctx)
            return
        }
        settleDrawer(velocity)
    }

    // Status bar icons follow the wallpaper, or stay light over the dark Apps screen.
    val appsMostlyOpen by remember { derivedStateOf { ui.drawerProgress >= 0.5f } }
    // Decide here, in composition, so every state the result depends on is tracked; reads inside
    // SideEffect are not, and the bars would miss the widget list opening.
    val pickerOpen = ui.widgetPicker
    val folderOpen = ui.openFolderId != null
    val lightBars = when {
        pickerOpen -> !isDark(ctx)
        appsMostlyOpen || folderOpen -> false
        else -> onWallpaper.darkText
    }
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = lightBars
        }
    }

    BackHandler { vm.onBack() }

    // ---- folder open and close (D2) ----
    // The folder stays on screen until it has shrunk back into its tile; [folderAnim] is how far open.
    var shownFolderId by remember { mutableStateOf<Long?>(null) }
    val folderAnim = remember { Animatable(0f) }
    LaunchedEffect(ui.openFolderId) {
        val id = ui.openFolderId
        if (id != null) {
            if (shownFolderId != id) {
                folderAnim.snapTo(0f)
                shownFolderId = id
                // Let the folder be built and drawn, still hidden, before it starts to grow: building
                // it is the slow frame, and the animation's clock would run on through it.
                withFrameNanos { }
                withFrameNanos { }
            }
            folderAnim.animateTo(1f, Motion.folderOpen)
        } else if (shownFolderId != null) {
            folderAnim.animateTo(0f, Motion.folderClose)
            shownFolderId = null
        }
    }

    // The wallpaper blurs behind the Apps screen, folders, the widget list and edit mode. Behind the
    // Apps screen, and a folder opened from it, only as much as "Apps screen background" asks (A12).
    // A folder on Home blurs it as far as the folder is open.
    LaunchedEffect(blur) {
        snapshotFlow {
            val overlay = ui.widgetPicker || ui.mode == HomeMode.Edit
            val folder = if (ui.drawerOpen) 0f else folderAnim.value.coerceIn(0f, 1f)
            maxOf(ui.drawerProgress * settings.appsBlur, if (overlay && !ui.drawerOpen) 1f else 0f, folder)
        }.collect { blur?.set(it) }
    }
    val editDim by animateFloatAsState(if (ui.mode == HomeMode.Edit) 1f else 0f, tween(250), label = "editDim")

    // Edge scroll while dragging (H6).
    val sess = vm.drag.session
    LaunchedEffect(sess) {
        val s = sess ?: return@LaunchedEffect
        var dwell = 0
        val edge = with(density) { 28.dp.toPx() }
        while (vm.drag.session === s && !s.dropped) {
            delay(60)
            if (!s.started || ui.drawerOpen || ui.openFolderId != null) { dwell = 0; continue }
            val w = view.width.toFloat()
            val dir = when {
                s.pos.x < edge -> -1
                s.pos.x > w - edge -> 1
                else -> 0
            }
            if (dir == 0) { dwell = 0; continue }
            dwell += 60
            if (dwell >= 480) {
                val target = pager.currentPage + dir
                if (target in 0 until pager.pageCount) {
                    pager.animateScrollToPage(target)
                    vm.onDragMove(s.pos, slop)
                }
                dwell = -360
            }
        }
    }
    // A6: hovering the top strip of the Apps screen hands the drag to Home.
    LaunchedEffect(sess?.hover) {
        if (sess?.hover == DropHover.AddToHome) {
            delay(350)
            if (vm.drag.session?.hover == DropHover.AddToHome) vm.onAddToHomeHover()
        }
    }

    CompositionLocalProvider(LocalOnWallpaper provides onWallpaper) {
        Box(
            Modifier.fillMaxSize()
                .onGloballyPositioned { heightPx = it.size.height.toFloat().coerceAtLeast(1f) }
                // The drag layer: once a long press armed a drag, the root follows the finger.
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val s = vm.drag.session ?: continue
                            if (s.dropped) continue
                            val ch = ev.changes.firstOrNull() ?: continue
                            if (!ch.pressed) {
                                vm.onDragEnd()
                                if (s.started) ev.changes.forEach { it.consume() }
                                continue
                            }
                            vm.onDragMove(ch.position, slop)
                            ev.changes.forEach { it.consume() }
                        }
                    }
                },
        ) {
            // ---- home ----
            // The swipe that opens the Apps screen sits on a wrapper whose modifiers never change,
            // so the gesture survives the home content's per-frame fade, scale and blur.
            if (editDim > 0f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = editDim }.background(Color.Black.copy(alpha = 0.22f)))
            Box(
                Modifier.fillMaxSize().verticalSwipe(
                    enabled = { homeSwipeOn.value }, onDelta = ::homeSwipe, onEnd = ::settleHomeSwipe,
                ),
            ) {
                HomeContent(
                    vm, pager, pageIds, settings, iconSize,
                    Modifier.fillMaxSize()
                        .graphicsLayer {
                            val p = ui.drawerProgress
                            // Home fades out under the Apps screen. Re-blurring the whole screen at a
                            // new radius every frame of the swipe was the main cost of opening it.
                            alpha = (1f - 1.6f * p).coerceIn(0f, 1f)
                            val sc = 1f - 0.06f * p
                            scaleX = sc; scaleY = sc
                            // Folders and the widget list blur the home content behind them (API 31+),
                            // with one fixed blur that is made once.
                            renderEffect = if (shownFolderId != null || ui.widgetPicker) homeBlur else null
                        }
                        // Out of the accessibility tree while the Apps screen covers it: TalkBack should not
                        // reach hidden tiles, and every node in the tree is re-measured as the grid scrolls.
                        .then(if (appsMostlyOpen) Modifier.clearAndSetSemantics {} else Modifier)
                        .statusBarsPadding()
                        .padding(top = 8.dp)
                        .navigationBarsPadding(),
                )
            }

            // ---- Apps screen ----
            // Composed once, shortly after start, and kept: building every tile in the first frame
            // of a swipe stalls the gesture. While hidden it is placed off-screen at alpha 0, so it
            // neither draws nor takes touches.
            if (appsComposed || showApps) {
                Box(
                    Modifier.fillMaxSize()
                        .layout { m, cs ->
                            val pl = m.measure(cs)
                            layout(pl.width, pl.height) { pl.place(if (showApps) 0 else -2 * pl.width, 0) }
                        }
                        .then(if (showApps) Modifier else Modifier.clearAndSetSemantics {})
                        .graphicsLayer {
                        val p = ui.drawerProgress
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * size.height * 0.25f
                    },
                ) {
                    AppsScreen(
                        vm, settings, sizes.apps,
                        onDragProgress = ::dragDrawer,
                        onDragStopped = ::settleDrawer,
                    )
                }
            }

            // ---- open folder ----
            shownFolderId?.let { id -> layout.byId[id] }?.let { f ->
                val folderIcons = if (f.container == Container.DRAWER) sizes.apps else sizes.home
                FolderOverlay(vm, f, settings, folderIcons, ui.folderOrigin, closing = ui.openFolderId != f.id) { folderAnim.value }
            }

            // ---- top bars ----
            if (sess != null && sess.started && !ui.drawerOpen) DropTargetBar(vm, sess)
            if (ui.mode is HomeMode.Select) SelectionBar(vm)

            if (ui.widgetPicker) WidgetPicker(vm) { ui.widgetPicker = false }

            // ---- long-press menu ----
            ui.popup?.let { st ->
                val title = when (val t = st.target) {
                    is PopupTarget.Item -> when (t.item.type) {
                        ItemType.APP -> vm.appOf(t.item)?.let { vm.label(it) } ?: ""
                        ItemType.FOLDER -> t.item.title ?: Strings.FOLDER
                        ItemType.APPS_BUTTON -> Strings.APPS
                        else -> vm.widgetInfo(t.item)?.loadLabel(ctx.packageManager) ?: ""
                    }
                    is PopupTarget.DrawerApp -> vm.label(t.app)
                    is PopupTarget.DrawerFolder -> t.folder.title ?: Strings.FOLDER
                    is PopupTarget.SearchResult -> vm.label(t.app)
                }
                QuickOptionsPopup(st, title, vm.actionsFor(st.target), { a -> vm.onQuickAction(a, st.target) }) {
                    ui.popup = null
                    vm.drag.session?.takeIf { !it.started }?.let { vm.drag.session = null }
                }
            }

            // ---- drag preview ----
            if (sess != null && sess.started) DragPreview(vm, sess, iconSize)

            LauncherDialogs(vm)

            // Spoken feedback for TalkBack.
            Text(
                ui.announcement, color = Color.Transparent,
                modifier = Modifier.size(1.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

private fun isDark(ctx: android.content.Context): Boolean =
    (ctx.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES

/** H6: "App info", "Remove" and "Uninstall" targets while dragging, as capsules at the top. */
@Composable
private fun DropTargetBar(vm: LauncherViewModel, sess: DragSession) {
    val app = when (val p = sess.payload) {
        is DragPayload.Home -> vm.appOf(p.item)
        is DragPayload.Drawer -> p.app
    }
    val targets = buildList {
        if (app != null) add(DropTargetKind.APP_INFO)
        if (sess.homeItem != null) add(DropTargetKind.REMOVE)
        if (app != null && !app.isSystem) add(DropTargetKind.UNINSTALL)
    }
    val c = LocalCove.current
    DisposableEffect(Unit) { onDispose { vm.drag.zones.targets.clear() } }
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().height(76.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        targets.forEach { k ->
            val over = (sess.hover as? DropHover.Target)?.kind == k
            val (icon, label) = when (k) {
                DropTargetKind.APP_INFO -> Icons.Outlined.Info to "App info"
                DropTargetKind.REMOVE -> Icons.Outlined.RemoveCircleOutline to "Remove"
                DropTargetKind.UNINSTALL -> Icons.Outlined.Delete to "Uninstall"
            }
            val danger = k != DropTargetKind.APP_INFO && over
            Row(
                Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                    .background(if (danger) c.danger else if (over) c.glassSelected else c.glass)
                    .onGloballyPositioned { vm.drag.zones.targets[k] = it.rootRect() },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(label, color = Color.White, style = CoveType.rowSummary, maxLines = 1)
            }
        }
    }
}

/** Q1 / H7: "N selected" at the top and the actions for the selection at the bottom. */
@Composable
private fun SelectionBar(vm: LauncherViewModel) {
    val actions = vm.selectActions()
    val c = LocalCove.current
    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp).height(46.dp)
                .clip(CircleShape).background(c.glass).padding(start = 4.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { vm.exitSelect() }) { Icon(Icons.Outlined.Close, "Done", tint = Color.White) }
            Text(
                if (vm.ui.selection.isEmpty()) "Select items" else "${vm.ui.selection.size} selected",
                color = Color.White, style = CoveType.barTitle,
            )
        }
        // Shown from the start, so it is clear what selecting is for; actions that don't apply yet are grey.
        if (actions.isNotEmpty()) {
            Row(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp)).background(c.surface).padding(vertical = 6.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                actions.forEach { (a, enabled) ->
                    val (icon, label) = when (a) {
                        SelectAction.ADD_TO_HOME -> Icons.Outlined.AddCircleOutline to "Add to Home"
                        SelectAction.CREATE_FOLDER -> Icons.Outlined.CreateNewFolder to "Create folder"
                        SelectAction.MOVE_TO_FOLDER -> Icons.AutoMirrored.Outlined.DriveFileMove to Strings.MOVE_TO_FOLDER
                        SelectAction.DELETE_FOLDER -> Icons.Outlined.FolderDelete to "Delete folder"
                        SelectAction.REMOVE -> Icons.Outlined.RemoveCircleOutline to "Remove"
                        SelectAction.UNINSTALL -> Icons.Outlined.Delete to "Uninstall"
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = enabled, onClickLabel = label) { vm.onSelectAction(a) }
                            .padding(horizontal = 2.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val tint = c.text.copy(alpha = if (enabled) 1f else 0.4f)
                        Icon(icon, null, tint = tint)
                        Spacer(Modifier.height(4.dp))
                        // Two lines, so five actions fit on a narrow phone without cutting labels off.
                        Text(label, style = CoveType.small, color = tint, maxLines = 2, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun DragPreview(vm: LauncherViewModel, sess: DragSession, iconSize: androidx.compose.ui.unit.Dp) {
    val density = LocalDensity.current
    val tl = sess.pos - sess.touchOffset
    val w = with(density) { sess.visualSize.width.toDp() }
    val h = with(density) { sess.visualSize.height.toDp() }
    Box(
        Modifier.offset { IntOffset(tl.x.roundToInt(), tl.y.roundToInt()) }.size(w, h)
            .graphicsLayer { scaleX = 1.08f; scaleY = 1.08f; alpha = 0.95f },
        contentAlignment = Alignment.Center,
    ) {
        val item = sess.homeItem
        when {
            item?.type == ItemType.WIDGET || sess.widgetInfo != null -> Box(
                Modifier.fillMaxSize().padding(4.dp).background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) { IconLabel(sess.label, Color.White, onScrim = true) }
            item?.type == ItemType.FOLDER || (sess.payload as? DragPayload.Drawer)?.let { it.app == null } == true -> {
                val f = item ?: (sess.payload as DragPayload.Drawer).item
                val kids = f?.let { vm.layoutNow.children(it.id).mapNotNull { c -> vm.appOf(c) } } ?: emptyList()
                FolderTile(kids, sess.label, f?.color, f?.opacity ?: 1f, iconSize, false)
            }
            else -> AppTile(sess.icon, sess.label, null, iconSize, false)
        }
    }
}
