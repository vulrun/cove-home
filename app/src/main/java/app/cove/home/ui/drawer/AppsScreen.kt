package app.cove.home.ui.drawer

import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.State
import androidx.compose.ui.semantics.clearAndSetSemantics
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import app.cove.home.data.Updates
import app.cove.home.ui.common.BadgeColor
import app.cove.home.ui.common.appsShadeBrush
import app.cove.home.ui.common.CoveSwitch
import kotlin.math.abs
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toAndroidRect
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import app.cove.home.data.AppInfo
import app.cove.home.data.settings.DrawerSort
import app.cove.home.data.settings.LauncherSettings
import app.cove.home.data.settings.LayoutMode
import app.cove.home.system.SystemActions
import app.cove.home.ui.DialogState
import app.cove.home.ui.DragPayload
import app.cove.home.ui.DragSource
import app.cove.home.ui.DrawerEntry
import app.cove.home.ui.DropHover
import app.cove.home.ui.HomeMode
import app.cove.home.ui.LauncherViewModel
import app.cove.home.ui.PopupTarget
import app.cove.home.ui.Strings
import app.cove.home.ui.Surface
import app.cove.home.ui.common.AppTile
import app.cove.home.ui.common.CoveDialog
import app.cove.home.ui.common.DialogButton
import app.cove.home.ui.common.FolderTile
import app.cove.home.ui.common.Motion
import app.cove.home.ui.common.rememberLanded
import app.cove.home.ui.common.LocalWallpaperBlur
import app.cove.home.ui.common.RadioRow
import app.cove.home.ui.common.label
import app.cove.home.ui.common.launcherItem
import app.cove.home.ui.common.rootRect
import app.cove.home.ui.theme.CoveType
import app.cove.home.ui.theme.LocalCove
import kotlinx.coroutines.delay

/**
 * The Apps screen (A1–A7, A10): one vertically scrolling grid over the blurred wallpaper. The
 * top bar holds the Personal/Work capsule, a search button and ⋮. The search button turns the
 * top into one search bar across the screen, with ⋮ at its end. In home-only mode (H9) it is a
 * search screen.
 */
@Composable
fun AppsScreen(vm: LauncherViewModel, settings: LauncherSettings, iconSize: Dp, onDragProgress: (Float) -> Unit, onDragStopped: (Float) -> Unit) {
    val ui = vm.ui
    val entries = vm.entriesNow
    val apps = vm.appsNow
    val searchOnly = settings.layoutMode == LayoutMode.HOME_ONLY
    val hasWork = remember(apps) { apps.values.any { it.isWork } }
    val searching = searchOnly || ui.searchFocus || ui.query.isNotEmpty()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val slop = LocalViewConfiguration.current.touchSlop * 1.5f
    val prefetch = remember { AheadPrefetch(lines = 3) }
    @OptIn(ExperimentalFoundationApi::class)
    val grid = remember { LazyGridState(prefetchStrategy = prefetch) }
    val sess = vm.drag.session
    val dragging = sess?.started == true
    val ctx = LocalContext.current
    var menu by remember { mutableStateOf(false) }

    LaunchedEffect(ui.drawerOpen, ui.searchFocus) {
        if (ui.drawerOpen && ui.searchFocus) { delay(50); runCatching { focus.requestFocus() }; keyboard?.show() }
        if (!ui.drawerOpen || !ui.searchFocus) { focusManager.clearFocus(); keyboard?.hide() }
        if (!ui.drawerOpen) { menu = false; grid.scrollToItem(0); ui.drawerTab = 0 }
    }

    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val text = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (r.resultCode == Activity.RESULT_OK && !text.isNullOrBlank()) { ui.query = text; ui.searchFocus = true }
    }
    val voiceIntent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    }
    val canVoice = remember { voiceIntent.resolveActivity(ctx.packageManager) != null }

    // Pulling down at the top of the grid closes the Apps screen (A1).
    val closeConnection = remember {
        object : NestedScrollConnection {
            var pulling = false
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pulling && available.y < 0f) { onDragProgress(available.y); return Offset(0f, available.y) }
                return Offset.Zero
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) { pulling = true; onDragProgress(available.y); return Offset(0f, available.y) }
                return Offset.Zero
            }
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!pulling) return Velocity.Zero
                pulling = false
                onDragStopped(available.y)
                return available
            }
        }
    }
    // Scrolling search results puts the keyboard away; the field stays open.
    val currentKeyboard by rememberUpdatedState(keyboard)
    val hideKeyboard = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 2f) { currentKeyboard?.hide(); focusManager.clearFocus() }
                return Offset.Zero
            }
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // A11, A7: the search bar, and under it the Personal / Work switch while nothing is typed.
    val tabsShown = hasWork && !searchOnly && ui.query.isBlank()
    val topPad = statusTop + 68.dp + if (tabsShown) 48.dp else 0.dp
    // In select mode the action bar covers the bottom, so the last row can scroll up above it.
    val selectingApps = (ui.mode as? HomeMode.Select)?.surface == Surface.APPS
    val bottomPad = navBottom + if (selectingApps) 104.dp else 20.dp

    // A12: a shade over the blurred wallpaper, a little deeper under the top bar and at the bottom
    // edge, as set in "Apps screen background"; darker where the wallpaper can't be blurred.
    val canBlur = LocalWallpaperBlur.current?.supported == true
    val shade = remember(canBlur, settings.appsShadeColor, settings.appsShade, settings.appsEdgeFade) {
        appsShadeBrush(settings.appsShadeColor, settings.appsShade, settings.appsEdgeFade, canBlur)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(shade)) {
        val cols = settings.appsGrid.cols
        prefetch.columns = cols
        val cellW = (maxWidth - 24.dp) / cols
        val cellH = max(cellW * 0.96f, iconSize + 42.dp)
        val cellHPx = with(density) { cellH.toPx() }
        val viewportPx = with(density) { (maxHeight - topPad - bottomPad).toPx() }
        val custom = settings.drawerSort == DrawerSort.CUSTOM
        val rows = ((entries.size + cols - 1) / cols).coerceAtLeast(1) + if (dragging && custom) 1 else 0

        // A10: scroll so that an entry sits about a third of the way down.
        LaunchedEffect(ui.drawerPageRequest) {
            val r = ui.drawerPageRequest ?: return@LaunchedEffect
            val above = (viewportPx / 3f / cellHPx).toInt()
            val first = ((r.index / cols) - above).coerceAtLeast(0) * cols
            if (r.animate) grid.animateScrollToItem(first) else grid.scrollToItem(first)
        }
        // While dragging, holding near the top or bottom edge scrolls the grid.
        LaunchedEffect(sess) {
            val s = sess ?: return@LaunchedEffect
            val edge = with(density) { 72.dp.toPx() }
            val speed = with(density) { 14.dp.toPx() }
            while (vm.drag.session === s && !s.dropped) {
                delay(16)
                if (!s.started || !ui.drawerOpen || searching) continue
                val vp = vm.drag.zones.drawerViewport ?: continue
                val dy = when {
                    s.pos.y < vp.top + edge && s.pos.y > vp.top - edge -> -speed
                    s.pos.y > vp.bottom - edge -> speed
                    else -> 0f
                }
                if (dy != 0f && grid.scrollBy(dy) != 0f) vm.onDragMove(s.pos, slop)
            }
        }
        // The drag code maps a finger to a slot of one tall grid. The grid is lazy, so work out
        // where that tall grid would be from the first item on screen; it moves with the scroll.
        var gridRoot by remember { mutableStateOf(Rect.Zero) }
        LaunchedEffect(grid, cols, cellHPx, rows) {
            snapshotFlow {
                val info = grid.layoutInfo
                val first = info.visibleItemsInfo.firstOrNull()
                Triple(first?.let { it.index to (it.offset.y - info.viewportStartOffset) }, gridRoot, rows)
            }.collect { (first, root, r) ->
                if (first == null || root == Rect.Zero) return@collect
                val top = root.top + first.second - (first.first / cols) * cellHPx
                vm.drag.zones.drawerGrids[0] = Rect(root.left, top, root.right, top + r * cellHPx)
                vm.drag.zones.drawerRows = r
            }
        }

        // The edges fade the grid out; the two gradients are made once per size, not every frame.
        val fade = remember(topPad, navBottom) {
            Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
                val t = topPad.toPx()
                val b = navBottom.toPx()
                val h = size.height
                val top = Brush.verticalGradient(0f to Color.Transparent, (t - 8.dp.toPx()) / h to Color.Transparent, (t + 24.dp.toPx()) / h to Color.Black)
                val bottom = Brush.verticalGradient((h - b - 28.dp.toPx()) / h to Color.Black, (h - b + 4.dp.toPx()) / h to Color.Transparent)
                onDrawWithContent {
                    drawContent()
                    drawRect(top, blendMode = BlendMode.DstIn)
                    drawRect(bottom, blendMode = BlendMode.DstIn)
                }
            }
        }

        // The other lists start from the top each time the Apps screen opens or a search starts.
        val resultsGrid = remember(ui.query.isBlank()) { LazyGridState() }
        val allGrid = remember(ui.drawerOpen) { LazyGridState() }
        val workGrid = remember(ui.drawerOpen) { LazyGridState() }
        val showWork = tabsShown && ui.drawerTab == 1
        val shown = when {
            ui.query.isNotBlank() -> resultsGrid
            searchOnly -> allGrid
            showWork -> workGrid
            else -> grid
        }

        when {
            ui.query.isNotBlank() -> SearchResults(
                vm, ui.query, settings, iconSize, Modifier.fillMaxSize().imePadding().nestedScroll(hideKeyboard).then(fade),
                PaddingValues(top = topPad, bottom = bottomPad), resultsGrid,
            )
            // Home screen only (H9): the search screen lists every app until something is typed.
            searchOnly -> AllApps(
                vm, settings, iconSize, Modifier.fillMaxSize().nestedScroll(hideKeyboard).nestedScroll(closeConnection).then(fade),
                PaddingValues(top = topPad, bottom = bottomPad), allGrid,
            )
            showWork -> WorkApps(vm, settings, iconSize, Modifier.fillMaxSize().nestedScroll(closeConnection).then(fade), PaddingValues(top = topPad, bottom = bottomPad), workGrid)
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                state = grid,
                modifier = Modifier.fillMaxSize().then(fade).nestedScroll(closeConnection)
                    .onGloballyPositioned { co ->
                        val r = co.rootRect()
                        val tp = with(density) { topPad.toPx() }
                        val bp = with(density) { bottomPad.toPx() }
                        vm.drag.zones.drawerViewport = Rect(r.left, r.top + tp, r.right, r.bottom - bp)
                    }
                    .padding(horizontal = 12.dp)
                    .onGloballyPositioned { gridRoot = it.rootRect() },
                contentPadding = PaddingValues(top = topPad, bottom = bottomPad),
                userScrollEnabled = !dragging,
            ) {
                items(
                    count = rows * cols,
                    key = { i -> entries.getOrNull(i)?.ref ?: "gap:$i" },
                    contentType = { i -> when (entries.getOrNull(i)) { is DrawerEntry.App -> 0; is DrawerEntry.Folder -> 1; null -> 2 } },
                ) { slot ->
                    val e = entries.getOrNull(slot)
                    // M1: apps and folders fade in and out, and the rest glide to their new places.
                    // Not what was just dropped: it is already where the finger let go.
                    val still = rememberLanded(vm.drag, e?.ref)
                    val motion = when {
                        e == null -> Modifier
                        still -> Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
                        else -> Modifier.animateItem(fadeInSpec = Motion.fade, placementSpec = Motion.move, fadeOutSpec = Motion.fade)
                    }
                    DrawerCell(vm, e, slot, iconSize, cellH, motion)
                }
            }
        }

        // ---- top: the search bar with ⋮ at its end, and the Personal / Work switch under it ----
        // U1: a newer version marks ⋮ and Settings in its menu with a dot.
        val updateDot = Updates.newerVersion(settings) != null
        val moreMenu: @Composable () -> Unit = {
            if (menu) {
                val full = settings.layoutMode == LayoutMode.HOME_AND_APPS
                DrawerMenu(
                    select = full && !searching,
                    cleanUp = full && custom && !searching,
                    onDismiss = { menu = false },
                    onSelect = { menu = false; ui.mode = HomeMode.Select(Surface.APPS); ui.selection = emptySet() },
                    onCleanUp = { menu = false; ui.dialog = DialogState.CleanUp(Surface.APPS) },
                    onSettings = { menu = false; SystemActions.settings(ctx) },
                    settingsDot = updateDot,
                )
            }
        }
        // A11: at the top of the list the bar is a capsule. Once the list scrolls under it, the
        // capsule widens into a band across the whole top, status bar included; what's inside stays
        // put. Both are read only when drawing, so scrolling doesn't recompose the bar.
        val c = LocalCove.current
        val liftAt = with(density) { 12.dp.roundToPx() }
        val scrolled by remember(shown, liftAt) {
            derivedStateOf { shown.firstVisibleItemIndex > 0 || shown.firstVisibleItemScrollOffset > liftAt }
        }
        val lift = animateFloatAsState(if (scrolled) 1f else 0f, tween(220, easing = FastOutSlowInEasing), label = "barLift")
        val open = animateFloatAsState(if (searching) 1f else 0f, tween(220, easing = FastOutSlowInEasing), label = "searchOpen")
        Column(
            Modifier.fillMaxWidth().drawBehind {
                val t = lift.value
                val inset = 12.dp.toPx() * (1 - t)
                val top = (statusTop + 10.dp).toPx() * (1 - t)
                val capsuleBottom = (statusTop + 56.dp).toPx()
                val bottom = capsuleBottom + ((topPad - 4.dp).toPx() - capsuleBottom) * t
                val r = 23.dp.toPx() * (1 - t)
                drawRoundRect(c.glass, Offset(inset, top), Size(size.width - 2 * inset, bottom - top), CornerRadius(r))
            }.statusBarsPadding().padding(horizontal = 12.dp).padding(top = 10.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(46.dp).onGloballyPositioned { vm.drag.zones.addToHome = it.rootRect() }) {
                if (dragging && sess.isAppLike) {
                    // A6: dragging an app up here closes the Apps screen and places it on Home.
                    val over = sess.hover == DropHover.AddToHome
                    Box(
                        Modifier.fillMaxSize().clip(CircleShape).then(if (over) Modifier.background(c.glassSelected) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) { Text("Drag here to add to Home screen", color = Color.White, style = CoveType.rowSummary) }
                } else {
                    SearchBar(
                        vm, searching, open, focus, closable = !searchOnly,
                        onMic = if (canVoice) ({ runCatching { voice.launch(voiceIntent) } }) else null,
                        more = if (dragging) null else ({
                            Box {
                                PillButton(
                                    Icons.Outlined.MoreVert, if (updateDot) "More options, new version available" else "More options",
                                    c.onGlass, dot = updateDot,
                                ) { menu = true }
                                moreMenu()
                            }
                        }),
                    ) { q -> if (q.isNotBlank()) SystemActions.webSearch(ctx, q) }
                }
            }
            if (tabsShown) ProfileTabs(ui.drawerTab, Modifier.padding(top = 8.dp).fillMaxWidth().height(40.dp)) { ui.drawerTab = it }
        }
    }
}

/** One cell of the Apps grid: an app, a folder or a gap, with the drop highlight while dragging. */
@Composable
private fun DrawerCell(vm: LauncherViewModel, e: DrawerEntry?, slot: Int, iconSize: Dp, cellH: Dp, modifier: Modifier = Modifier) {
    val ui = vm.ui
    val view = LocalView.current
    val ctx = LocalContext.current
    val sess = vm.drag.session
    val hover = (sess?.hover as? DropHover.DrawerSlot)?.takeIf { sess.started }
    Box(modifier.fillMaxWidth().height(cellH)) {
        if (hover != null && hover.mergeWith == null && hover.slot == slot) {
            Box(Modifier.fillMaxSize().padding(6.dp).background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp)))
        }
        if (e == null) return@Box
        val mode = ui.mode
        val selecting = mode is HomeMode.Select && mode.surface == Surface.APPS
        val draggedAway = sess?.started == true && when (val p = sess.payload) {
            is DragPayload.Drawer -> (p.app?.let { "app:${it.key}" } ?: p.item?.let { "item:${it.id}" }) == e.ref
            else -> false
        }
        val merge = hover?.mergeWith?.ref == e.ref
        val selKey = when (e) { is DrawerEntry.App -> "app:${e.app.key}"; is DrawerEntry.Folder -> "item:${e.folder.id}" }
        val selected = if (selecting) selKey in ui.selection else null
        val mod = Modifier.fillMaxSize().then(if (draggedAway) Modifier.alpha(0f) else Modifier)
        when (e) {
            is DrawerEntry.App -> {
                val t = PopupTarget.DrawerApp(e.app, e.item)
                AppTile(
                    e.app.icon, e.label, vm.labelColor(e.app)?.let { Color(it) }, iconSize, true,
                    mod.launcherItem(
                        onTap = { b -> if (!vm.onTapSelectable(selKey)) SystemActions.launch(ctx, e.app, view, b.toAndroidRect()) },
                        onLongPress = { b, p -> vm.onLongPress(t, DragPayload.Drawer(e.app, e.item), DragSource.DRAWER, b, p, e.app.icon, e.label) },
                    ).clearAndSetSemantics {
                        contentDescription = e.label
                        if (selected != null) stateDescription = if (selected) "Selected" else "Not selected"
                        customActions = vm.actionsFor(t).map { a -> CustomAccessibilityAction(a.label()) { vm.onQuickAction(a, t); true } }
                    },
                    onScrim = true, selected = selected, pulsing = ui.locateKey == e.ref, highlighted = merge,
                    badge = vm.badgeFor(e.app),
                )
            }
            is DrawerEntry.Folder -> {
                val t = PopupTarget.DrawerFolder(e.folder)
                FolderTile(
                    e.apps, e.label, e.folder.color, e.folder.opacity, iconSize, true,
                    mod.launcherItem(
                        onTap = { b -> if (!vm.onTapSelectable(selKey)) vm.openFolder(e.folder.id, b) },
                        onLongPress = { b, p -> vm.onLongPress(t, DragPayload.Drawer(null, e.folder), DragSource.DRAWER, b, p, e.apps.firstOrNull()?.icon, e.label) },
                    ).clearAndSetSemantics {
                        contentDescription = "Folder ${e.label}, ${e.apps.size} apps"
                        customActions = vm.actionsFor(t).map { a -> CustomAccessibilityAction(a.label()) { vm.onQuickAction(a, t); true } }
                    },
                    onScrim = true, highlighted = merge, selected = selected, pulsing = ui.locateKey == e.ref,
                    badge = vm.badgeFor(e.apps),
                )
            }
        }
    }
}

/** Every app, A–Z (the search screen in home-only mode before anything is typed). */
@Composable
private fun AllApps(vm: LauncherViewModel, settings: LauncherSettings, iconSize: Dp, modifier: Modifier, pad: PaddingValues, state: LazyGridState) {
    val apps = vm.appsNow
    val list = remember(apps, settings.hiddenApps, vm.overridesNow) {
        apps.values.filter { it.key !in settings.hiddenApps }.sortedBy { vm.label(it).lowercase() }
    }
    AppGrid(vm, list, settings, iconSize, modifier, pad, state, dimHidden = false, animate = true) {}
}

/** A7: the work profile's apps, A–Z. */
@Composable
private fun WorkApps(vm: LauncherViewModel, settings: LauncherSettings, iconSize: Dp, modifier: Modifier, pad: PaddingValues, state: LazyGridState) {
    val apps = vm.appsNow
    val list = remember(apps, settings.hiddenApps, vm.overridesNow) {
        apps.values.filter { it.isWork && it.key !in settings.hiddenApps }.sortedBy { vm.label(it).lowercase() }
    }
    AppGrid(vm, list, settings, iconSize, modifier, pad, state, dimHidden = false, animate = true) {}
}

@Composable
private fun AppGrid(
    vm: LauncherViewModel,
    list: List<AppInfo>,
    settings: LauncherSettings,
    iconSize: Dp,
    modifier: Modifier,
    pad: PaddingValues,
    state: LazyGridState,
    dimHidden: Boolean,
    animate: Boolean,
    footer: androidx.compose.foundation.lazy.grid.LazyGridScope.() -> Unit,
) {
    val view = LocalView.current
    val ctx = LocalContext.current
    LazyVerticalGrid(GridCells.Fixed(settings.appsGrid.cols), modifier.padding(horizontal = 12.dp), state, contentPadding = pad) {
        items(list, key = { it.key }) { a: AppInfo ->
            val t = PopupTarget.SearchResult(a)
            AppTile(
                a.icon, vm.label(a), vm.labelColor(a)?.let { Color(it) }, iconSize, true,
                Modifier.height(iconSize + 52.dp)
                    // M1: installs and uninstalls fade, and the rest glide.
                    .then(if (animate) Modifier.animateItem(fadeInSpec = Motion.fade, placementSpec = Motion.move, fadeOutSpec = Motion.fade) else Modifier)
                    .launcherItem(
                        onTap = { b -> SystemActions.launch(ctx, a, view, b.toAndroidRect()) },
                        onLongPress = { b, p -> vm.onLongPress(t, null, DragSource.DRAWER, b, p, a.icon, vm.label(a)) },
                    ).clearAndSetSemantics {
                        contentDescription = vm.label(a)
                        customActions = vm.actionsFor(t).map { x -> CustomAccessibilityAction(x.label()) { vm.onQuickAction(x, t); true } }
                    },
                onScrim = true, dimmed = dimHidden && a.key in settings.hiddenApps, badge = vm.badgeFor(a),
            )
        }
        footer()
    }
}

@Composable
private fun SearchResults(vm: LauncherViewModel, query: String, settings: LauncherSettings, iconSize: Dp, modifier: Modifier, pad: PaddingValues, state: LazyGridState) {
    val apps = vm.appsNow
    val results = remember(query, apps, vm.overridesNow) { DrawerModel.search(apps.values, query) { vm.label(it) } }
    val ctx = LocalContext.current
    // Results change with every letter typed; animating them would only slow the list down.
    AppGrid(vm, results, settings, iconSize, modifier, pad, state, dimHidden = true, animate = false) {
        if (query.isNotBlank()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val c = LocalCove.current
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(24.dp)).background(c.glass)
                        .clickable { SystemActions.webSearch(ctx, query) }.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.TravelExplore, null, tint = Color.White)
                    Spacer(Modifier.size(14.dp))
                    Text("Search the web for “$query”", color = Color.White, style = CoveType.rowTitle)
                }
            }
        }
    }
}

/** The Personal / Work capsule. */
@Composable
private fun ProfileTabs(selected: Int, modifier: Modifier, onSelect: (Int) -> Unit) {
    val c = LocalCove.current
    val pos by animateFloatAsState(selected.toFloat(), tween(220), label = "tab")
    BoxWithConstraints(modifier.fillMaxHeight().clip(CircleShape).background(c.glass).padding(4.dp)) {
        val half = maxWidth / 2
        Box(Modifier.offset { IntOffset((constraints.maxWidth / 2f * pos).roundToInt(), 0) }.width(half).fillMaxHeight().clip(CircleShape).background(c.glassSelected))
        Row(Modifier.fillMaxSize()) {
            listOf("Personal", "Work").forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape).clickable { onSelect(i) }
                        .semantics { this.selected = i == selected },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, color = if (i == selected) c.onGlass else c.onGlassSecondary,
                        fontSize = 16.sp, fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

/** The ⋮ menu of the Apps screen; while searching it keeps only what still applies. Sorting is in settings. */
@Composable
private fun DrawerMenu(
    select: Boolean,
    cleanUp: Boolean,
    onDismiss: () -> Unit,
    onSelect: () -> Unit,
    onCleanUp: () -> Unit,
    onSettings: () -> Unit,
    settingsDot: Boolean,
) {
    val c = LocalCove.current
    val density = LocalDensity.current
    Popup(
        alignment = Alignment.TopEnd,
        offset = with(density) { IntOffset(0, 54.dp.roundToPx()) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier.width(220.dp).clip(RoundedCornerShape(22.dp)).background(c.surface).padding(vertical = 8.dp),
        ) {
            @Composable
            fun Item(text: String, onClick: () -> Unit, dot: Boolean = false) {
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text, style = CoveType.rowTitle, color = c.text, modifier = Modifier.weight(1f))
                    if (dot) Box(Modifier.size(8.dp).background(BadgeColor, CircleShape))
                }
            }
            if (select) Item("Select", onSelect)
            if (cleanUp) Item("Clean up pages", onCleanUp)
            Item("Settings", onSettings, dot = settingsDot)
        }
    }
}

/** A round icon button inside the search bar. */
@Composable
private fun PillButton(icon: ImageVector, description: String, tint: Color, iconSize: Dp = 22.dp, dot: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(iconSize))
        // A dot at the icon's top end, as on an app icon with a badge.
        if (dot) Box(Modifier.align(Alignment.TopEnd).offset((-7).dp, 7.dp).size(8.dp).background(BadgeColor, CircleShape))
    }
}

/**
 * A11: the search bar across the top. Until it is tapped it shows only "Search apps" and ⋮ ([more]).
 * While searching, a back arrow slides in at its start that closes the search ([closable]; in
 * home-only mode the Apps screen is the search, so a search icon stays there instead), and voice
 * search or Clear comes before ⋮. Its background is drawn by the header, so that it can widen.
 */
@Composable
private fun SearchBar(
    vm: LauncherViewModel,
    searching: Boolean,
    open: State<Float>,
    focus: FocusRequester,
    closable: Boolean,
    onMic: (() -> Unit)?,
    more: (@Composable () -> Unit)?,
    onSubmit: (String) -> Unit,
) {
    val ui = vm.ui
    val c = LocalCove.current
    val arrowShown by remember(open) { derivedStateOf { open.value > 0f } }
    Row(
        Modifier.fillMaxSize().clip(CircleShape)
            .then(if (searching) Modifier else Modifier.clickable(onClickLabel = "Search", role = Role.Button) { vm.openSearch() })
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (closable) {
            // Laid out at full size and uncovered as the slot widens, so nothing inside reflows.
            Box(
                Modifier.clipToBounds().layout { m, _ ->
                    val full = 44.dp.roundToPx()
                    val rest = 12.dp.roundToPx()
                    val p = m.measure(Constraints.fixed(full, 40.dp.roundToPx()))
                    val w = (rest + (full - rest) * open.value).roundToInt()
                    layout(w, p.height) { p.placeRelative(w - full, 0) }
                }.graphicsLayer { alpha = open.value },
            ) {
                if (arrowShown) PillButton(Icons.AutoMirrored.Outlined.ArrowBack, "Close search", c.onGlass) { vm.closeSearch() }
            }
        } else {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Search, null, tint = c.onGlassSecondary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(4.dp))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (ui.query.isEmpty()) {
                Text(
                    "Search apps", color = c.onGlassSecondary, fontSize = 17.sp, maxLines = 1,
                    // While searching, the field below says it.
                    modifier = if (searching) Modifier.clearAndSetSemantics {} else Modifier,
                )
            }
            if (searching) {
                BasicTextField(
                    value = ui.query,
                    onValueChange = { ui.query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
                    cursorBrush = SolidColor(c.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit(ui.query) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = "Search apps" },
                )
            }
        }
        if (searching) {
            when {
                ui.query.isNotEmpty() -> PillButton(Icons.Outlined.Close, "Clear", c.onGlassSecondary, 20.dp) { ui.query = "" }
                onMic != null -> PillButton(Icons.Outlined.Mic, "Voice search", c.onGlassSecondary, onClick = onMic)
            }
        }
        more?.invoke()
    }
}

/**
 * A3: how the Apps screen is sorted. Alphabetical order can put folders first and can tell
 * capitals from small letters; apps inside folders follow the same order.
 */
@Composable
fun AppsSortDialog(
    sort: DrawerSort,
    foldersFirst: Boolean,
    caseSensitive: Boolean,
    onSort: (DrawerSort) -> Unit,
    onFoldersFirst: (Boolean) -> Unit,
    onCaseSensitive: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalCove.current
    val alphabetical = sort == DrawerSort.ALPHABETICAL
    CoveDialog(onDismiss = onDismiss, title = "Sort", buttons = listOf(DialogButton("Done", onClick = onDismiss))) {
        RadioRow("Custom order", sort == DrawerSort.CUSTOM) { onSort(DrawerSort.CUSTOM) }
        RadioRow("Alphabetical order", alphabetical) { onSort(DrawerSort.ALPHABETICAL) }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(0.8.dp).background(c.divider))
        Spacer(Modifier.height(4.dp))
        DialogSwitch("Folders first", "Folders before apps, both A–Z", foldersFirst, alphabetical) { onFoldersFirst(!foldersFirst) }
        DialogSwitch("Case-sensitive", "Capitals first: “Zoom” before “eBay”", caseSensitive, alphabetical) { onCaseSensitive(!caseSensitive) }
        if (!alphabetical) {
            Text("These apply to alphabetical order.", style = CoveType.small, color = c.textSecondary, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun DialogSwitch(title: String, summary: String, checked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val c = LocalCove.current
    val a = if (enabled) 1f else 0.4f
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = enabled, onClick = onToggle).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = CoveType.dialogBody, color = c.text.copy(alpha = a))
            Text(summary, style = CoveType.small, color = c.textSecondary.copy(alpha = a))
        }
        Spacer(Modifier.width(12.dp))
        CoveSwitch(checked, null, enabled = enabled)
    }
}
