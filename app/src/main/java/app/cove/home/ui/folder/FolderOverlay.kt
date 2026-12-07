package app.cove.home.ui.folder

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign
import app.cove.home.ui.theme.LocalCove
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toAndroidRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cove.home.data.db.Container
import app.cove.home.data.db.ItemEntity
import app.cove.home.data.settings.DrawerSort
import app.cove.home.data.settings.LauncherSettings
import app.cove.home.ui.drawer.DrawerModel
import app.cove.home.system.SystemActions
import app.cove.home.ui.DialogState
import app.cove.home.ui.DragPayload
import app.cove.home.ui.DragSource
import app.cove.home.ui.DropHover
import app.cove.home.ui.LauncherViewModel
import app.cove.home.ui.PopupTarget
import app.cove.home.ui.Strings
import app.cove.home.ui.common.AppTile
import app.cove.home.ui.common.PageIndicator
import app.cove.home.ui.common.launcherItem
import app.cove.home.ui.common.rememberFadeIn
import app.cove.home.ui.common.rememberGlide
import app.cove.home.ui.common.rememberLanded
import app.cove.home.ui.common.rootRect

/** D2–D6: the open folder, with its title, colour, add button and paged grid. */
@Composable
fun FolderOverlay(vm: LauncherViewModel, folder: ItemEntity, settings: LauncherSettings, iconSize: Dp) {
    val layout = vm.layoutNow
    val inDrawer = folder.container == Container.DRAWER
    val shown = layout.children(folder.id).filter { k -> vm.appOf(k)?.let { it.key !in settings.hiddenApps } == true }
    // A folder on the Apps screen follows the Apps screen's alphabetical order (A3).
    val kids = if (inDrawer && settings.drawerSort == DrawerSort.ALPHABETICAL) {
        val byName = DrawerModel.labelOrder(settings.drawerCaseSensitive)
        shown.sortedWith(compareBy(byName) { k -> vm.appOf(k)?.let { vm.label(it) } ?: "" })
    } else shown
    // M1: apps already in the folder when it opened don't fade in; ones added later do.
    val known = remember(folder.id) { kids.mapTo(HashSet()) { it.id } }
    val fg = settings.folderGrid
    val per = fg.cols * fg.rows
    val pages = ((kids.size + per - 1) / per).coerceAtLeast(1)
    val count = rememberUpdatedState(pages)
    val pager = rememberPagerState { count.value }
    val title = folder.title ?: Strings.FOLDER
    val cove = LocalCove.current
    val panel = folder.color?.let { Color(it).copy(alpha = (0.6f + 0.36f * folder.opacity).coerceAtMost(0.97f)) }
        ?: if (cove.dark) Color(0xF0232325) else Color(0xF2F6F6F8)
    val onPanel = if (panel.luminance() > 0.5f) Color(0xFF1B1B1F) else Color.White
    val view = LocalView.current
    val ctx = LocalContext.current
    val sess = vm.drag.session

    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { vm.ui.folderPage = it } }

    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f))
            .pointerInput(Unit) { detectTapGestures { vm.closeFolder() } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth(0.88f).widthIn(max = 520.dp).clip(RoundedCornerShape(34.dp)).background(panel)
                .onGloballyPositioned { vm.drag.zones.folderPanel = it.rootRect() }
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 22.dp)
                .semantics { paneTitle = "Folder $title" },
        ) {
            // Colour on the left, the name in the middle, add apps on the right.
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.ui.dialog = DialogState.FolderColor(folder.id) }) { Icon(Icons.Outlined.Palette, "Folder colour", tint = onPanel.copy(alpha = 0.8f)) }
                Text(
                    title, color = onPanel, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 1,
                    modifier = Modifier.weight(1f).clickable(onClickLabel = "Edit folder name") {
                        vm.ui.dialog = DialogState.EditFolderName(folder.id, title)
                    },
                )
                IconButton(onClick = { vm.ui.dialog = DialogState.FolderApps(folder.id) }) { Icon(Icons.Outlined.Add, "Add apps", tint = onPanel.copy(alpha = 0.8f)) }
            }
            Spacer(Modifier.height(8.dp))
            val cellH = iconSize + 46.dp
            HorizontalPager(pager, Modifier.fillMaxWidth().height(cellH * fg.rows)) { page ->
                BoxWithConstraints(
                    Modifier.fillMaxSize().onGloballyPositioned { vm.drag.zones.folderGrids[page] = it.rootRect() },
                ) {
                    val cw = maxWidth / fg.cols
                    val ch = maxHeight / fg.rows
                    val hover = (sess?.hover as? DropHover.FolderSlot)?.takeIf { sess.started && it.folderId == folder.id }
                    if (hover != null && hover.index / per == page) {
                        val i = (hover.index % per).coerceAtMost(kids.size)
                        Box(
                            Modifier.offset(cw * (i % fg.cols), ch * (i / fg.cols)).size(cw, ch).padding(6.dp)
                                .background(onPanel.copy(alpha = 0.15f), RoundedCornerShape(16.dp)),
                        )
                    }
                    for (i in 0 until per) {
                        val item = kids.getOrNull(page * per + i) ?: break
                        val app = vm.appOf(item) ?: continue
                        key(item.id) {
                            val label = vm.label(app)
                            val payload = if (inDrawer) DragPayload.Drawer(app, item) else DragPayload.Home(item)
                            val target = if (inDrawer) PopupTarget.DrawerApp(app, item) else PopupTarget.Item(item)
                            val hidden = sess?.started == true && sess.draggedId == item.id
                            // M1: glide to the new cell when an app leaves or the order changes.
                            val landed = rememberLanded(vm.drag, "item:${item.id}")
                            val glide = rememberGlide(cw * (i % fg.cols), ch * (i / fg.cols), snap = landed)
                            val isNew = remember { item.id !in known }
                            SideEffect { known += item.id }
                            val fade = rememberFadeIn(isNew && !landed)
                            AppTile(
                                app.icon, label, vm.labelColor(app)?.let { Color(it) } ?: onPanel, iconSize, true,
                                Modifier.offset { glide.value }.size(cw, ch).graphicsLayer { alpha = fade.value }
                                    .then(if (hidden) Modifier.alpha(0f) else Modifier)
                                    .launcherItem(
                                        onTap = { b -> SystemActions.launch(ctx, app, view, b.toAndroidRect()) },
                                        onLongPress = { b, p -> vm.onLongPress(target, payload, DragSource.FOLDER, b, p, app.icon, label) },
                                    )
                                    .clearAndSetSemantics { contentDescription = label },
                                onScrim = onPanel == Color.White,
                                badge = vm.badgeFor(app),
                            )
                        }
                    }
                }
            }
            if (pages > 1) {
                PageIndicator(pages, pager.currentPage, -1, Modifier.fillMaxWidth().height(20.dp).padding(top = 8.dp), color = onPanel)
            }
        }
    }
}
