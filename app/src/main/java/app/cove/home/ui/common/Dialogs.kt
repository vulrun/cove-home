package app.cove.home.ui.common

import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.luminance
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.cove.home.data.AppInfo
import app.cove.home.ui.DialogState
import app.cove.home.ui.DrawerEntry
import app.cove.home.ui.LauncherViewModel
import app.cove.home.ui.Strings
import app.cove.home.ui.Surface as LSurface
import app.cove.home.ui.drawer.DrawerModel
import app.cove.home.ui.theme.LocalFolderStyle
import app.cove.home.ui.theme.CoveType
import app.cove.home.ui.theme.LocalCove
import app.cove.home.ui.theme.Palette
import kotlin.math.roundToInt

@Composable
fun LauncherDialogs(vm: LauncherViewModel) {
    val d = vm.ui.dialog ?: return
    val close = { vm.ui.dialog = null }
    when (d) {
        is DialogState.EditLabel -> EditLabelDialog(vm, d.app, close)
        is DialogState.EditFolderName -> TextDialog("Edit folder name", d.current, LauncherViewModel.MAX_FOLDER_NAME, close) { vm.renameFolder(d.folderId, it) }
        is DialogState.FolderColor -> FolderColorDialog(vm, d.folderId, close)
        is DialogState.DeleteFolder -> ConfirmDialog(Strings.DELETE_FOLDER_TITLE, d.text, "Delete", close) { vm.deleteFolder(d.folderId) }
        is DialogState.DeleteFolders -> ConfirmDialog(
            Strings.deleteFoldersTitle(d.folderIds.size), Strings.deleteFoldersText(d.folderIds.size), "Delete", close,
        ) { d.folderIds.forEach { vm.deleteFolder(it) } }
        is DialogState.DeletePage -> ConfirmDialog(Strings.DELETE_PAGE_TITLE, Strings.DELETE_PAGE_TEXT, "Delete", close) { vm.deletePage(d.pageId) }
        is DialogState.CleanUp -> ConfirmDialog(
            Strings.CLEAN_UP_TITLE, if (d.surface == LSurface.HOME) Strings.CLEAN_UP_HOME else Strings.CLEAN_UP_APPS, "Clean up", close, danger = false,
        ) { vm.cleanUp(d.surface) }
        is DialogState.FolderApps -> FolderAppsDialog(vm, d.folderId, close)
        is DialogState.MoveToFolder -> MoveToFolderDialog(vm, d.appKeys, close)
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onDismiss: () -> Unit, danger: Boolean = true, onConfirm: () -> Unit) {
    val c = LocalCove.current
    CoveDialog(
        onDismiss = onDismiss, title = title,
        buttons = listOf(DialogButton("Cancel", onClick = onDismiss), DialogButton(confirm, danger = danger, onClick = onConfirm)),
    ) {
        Text(text, style = CoveType.dialogBody, color = c.text)
    }
}

@Composable
fun TextDialog(title: String, initial: String, maxLength: Int, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var value by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, initial.length))) }
    val focus = remember { FocusRequester() }
    CoveDialog(
        onDismiss = onDismiss, title = title,
        buttons = listOf(DialogButton("Cancel", onClick = onDismiss), DialogButton("Done") { onDone(value.text) }),
    ) {
        UnderlineField(value, { value = it }, maxLength, focus, onDone = { onDone(value.text) })
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    }
}

/** Q8 / H13: edit name, label colour and reset. */
@Composable
private fun EditLabelDialog(vm: LauncherViewModel, app: AppInfo, onDismiss: () -> Unit) {
    val current = vm.label(app)
    var value by remember { mutableStateOf(TextFieldValue(current, TextRange(0, current.length))) }
    var color by remember { mutableStateOf(vm.labelColor(app)) }
    val focus = remember { FocusRequester() }
    val c = LocalCove.current
    CoveDialog(
        onDismiss = onDismiss, title = "Edit name",
        buttons = listOf(
            DialogButton("Reset") { vm.setLabel(app, null, null) },
            DialogButton("Cancel", onClick = onDismiss),
            DialogButton("Done") { vm.setLabel(app, value.text, color) },
        ),
    ) {
        UnderlineField(value, { value = it }, 60, focus)
        Spacer(Modifier.height(12.dp))
        Text("Label colour", style = CoveType.section, color = c.textSecondary)
        Spacer(Modifier.height(10.dp))
        ColorSwatches(Palette.label, color) { color = it }
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatches(colors: List<Int>, selected: Int?, onSelect: (Int?) -> Unit) {
    val c = LocalCove.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        colors.forEach { col ->
            val isSel = selected == col
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Color(col))
                    .border(if (isSel) 3.dp else 1.dp, if (isSel) c.accent else c.divider, CircleShape)
                    .clickable { onSelect(if (isSel) null else col) }
                    .semantics { contentDescription = "Colour"; this.selected = isSel },
                contentAlignment = Alignment.Center,
            ) {
                // The ring alone is lost on a blue swatch, so the chosen one also gets a tick.
                if (isSel) Icon(Icons.Outlined.Check, null, Modifier.size(18.dp), tint = if (Color(col).luminance() > 0.5f) Color.Black else Color.White)
            }
        }
    }
}

/** D4: colour palette and opacity. */
@Composable
private fun FolderColorDialog(vm: LauncherViewModel, folderId: Long, onDismiss: () -> Unit) {
    val f = vm.layoutNow.byId[folderId] ?: return
    // D11: a folder without its own colour shows the default style, so the dialog starts from it.
    val default = LocalFolderStyle.current
    var color by remember { mutableStateOf(f.color) }
    val steps = 11
    var opacity by remember { mutableIntStateOf((folderStyleOf(f.color, f.opacity, default).opacity * (steps - 1)).roundToInt()) }
    var opacityMoved by remember { mutableStateOf(false) }
    val c = LocalCove.current
    fun apply() {
        val op = opacity / (steps - 1f)
        val stored = when {
            // Until the slider moves, the folder keeps following the default opacity.
            !opacityMoved -> f.opacity
            // Without a colour of its own, exactly 100% reads as "follow the default" (folderStyleOf),
            // so 100% under a lighter default is stored just below it.
            color == null && op >= 1f && default.opacity < 1f -> 0.999f
            else -> op
        }
        vm.setFolderColor(folderId, color, stored)
    }
    CoveDialog(
        onDismiss = onDismiss, title = "Folder colour",
        buttons = listOf(
            DialogButton("Default") { vm.setFolderColor(folderId, null, 1f); onDismiss() },
            DialogButton("Done") { apply(); onDismiss() },
        ),
    ) {
        ColorSwatches(Palette.folder, color) { color = it; apply() }
        Spacer(Modifier.height(18.dp))
        Text("Opacity ${opacity * 10}%", style = CoveType.section, color = c.textSecondary)
        CoveSlider(opacity, steps, { opacity = it; opacityMoved = true }, onFinished = { apply() })
    }
}

/** H7: picks the Apps screen folder that the apps chosen in select mode move into. */
@Composable
private fun MoveToFolderDialog(vm: LauncherViewModel, appKeys: List<String>, onDismiss: () -> Unit) {
    val c = LocalCove.current
    // In the order the Apps screen shows them.
    val folders = vm.entriesNow.filterIsInstance<DrawerEntry.Folder>()
    // Rows are 60 dp: six and a half fit, so the cut-off row shows that the list scrolls. At most
    // half the launcher's window (read here, outside the dialog's own), so it fits in landscape.
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val maxList = minOf(390.dp, windowHeight / 2)
    CoveDialog(onDismiss = onDismiss, title = Strings.MOVE_TO_FOLDER, buttons = listOf(DialogButton("Cancel", onClick = onDismiss))) {
        LazyColumn(Modifier.heightIn(max = maxList)) {
            items(folders, key = { it.folder.id }) { f ->
                val name = f.label.ifBlank { Strings.FOLDER }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .clickable(onClickLabel = "Move here") { vm.moveToFolder(f.folder.id, appKeys) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FolderTile(f.apps, name, f.folder.color, f.folder.opacity, 44.dp, showLabel = false)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, style = CoveType.rowTitle, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(Strings.appCount(f.apps.size), style = CoveType.rowSummary, color = c.textSecondary)
                    }
                }
            }
        }
    }
}

/** D6: choose the apps a folder holds. */
@Composable
private fun FolderAppsDialog(vm: LauncherViewModel, folderId: Long, onDismiss: () -> Unit) {
    val layout = vm.layoutNow
    val apps = vm.appsNow
    val initial = remember(folderId) {
        layout.children(folderId).mapNotNull { vm.appOf(it) }.map { it.key }
    }
    var chosen by remember { mutableStateOf(initial) }
    var query by remember { mutableStateOf(TextFieldValue("")) }
    val all = remember(apps) { apps.values.sortedBy { vm.label(it).lowercase() } }
    val shown = if (query.text.isBlank()) all else DrawerModel.search(all, query.text) { vm.label(it) }
    val c = LocalCove.current
    val focus = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(12.dp)
                .clip(RoundedCornerShape(28.dp)).background(c.surface).padding(top = 22.dp, bottom = 8.dp),
        ) {
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text("Add apps", style = CoveType.dialogTitle, color = c.text)
                Text("${chosen.size} selected", style = CoveType.rowSummary, color = c.accentText)
                Spacer(Modifier.height(8.dp))
                UnderlineField(query, { query = it }, 40, focus, placeholder = Strings.SEARCH_HINT)
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                items(shown, key = { it.key }) { a ->
                    val on = a.key in chosen
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .clickable { chosen = if (on) chosen - a.key else chosen + a.key }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SquircleIcon(a.icon, 40.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(vm.label(a), Modifier.weight(1f), style = CoveType.rowTitle, color = c.text)
                        CoveCheck(on)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(DialogButton("Cancel", onClick = onDismiss), DialogButton("Done") { vm.setFolderApps(folderId, chosen.mapNotNull { apps[it] }) })
                    .forEachIndexed { i, b ->
                        if (i > 0) Box(Modifier.width(1.dp).height(20.dp).background(c.divider))
                        Box(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).clickable(onClick = b.onClick),
                            contentAlignment = Alignment.Center,
                        ) { Text(b.text, style = CoveType.button, color = c.accentText) }
                    }
            }
        }
    }
}
