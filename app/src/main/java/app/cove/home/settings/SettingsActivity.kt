package app.cove.home.settings

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.cove.home.BuildConfig
import app.cove.home.cove
import app.cove.home.data.layout.LayoutBackup
import app.cove.home.data.settings.DrawerSort
import app.cove.home.data.settings.GridSize
import app.cove.home.data.settings.LauncherSettings
import app.cove.home.data.settings.LayoutMode
import app.cove.home.system.Badges
import app.cove.home.system.SystemActions
import app.cove.home.ui.common.AppTile
import app.cove.home.ui.common.CardGroup
import app.cove.home.ui.common.CoveCheck
import app.cove.home.ui.common.CoveDialog
import app.cove.home.ui.common.CoveSlider
import app.cove.home.ui.common.DialogButton
import app.cove.home.ui.common.PrefRow
import app.cove.home.ui.common.RadioRow
import app.cove.home.ui.common.RowDivider
import app.cove.home.ui.common.SplitSwitchRow
import app.cove.home.ui.common.SquircleIcon
import androidx.compose.ui.platform.LocalConfiguration
import app.cove.home.ui.common.SwitchRow
import app.cove.home.ui.common.UnderlineField
import app.cove.home.ui.drawer.AppsSortDialog
import app.cove.home.ui.drawer.DrawerModel
import app.cove.home.ui.theme.CoveTheme
import app.cove.home.ui.theme.CoveType
import app.cove.home.ui.theme.LocalCove
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

/** "Home screen settings". */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { CoveTheme { SettingsScreen(onExit = { finish() }) } }
    }
}

private enum class Page { MAIN, HIDE_APPS, BADGES }

@Composable
private fun SettingsScreen(onExit: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.cove
    val repo = app.settings
    val s = repo.state.collectAsState().value ?: LauncherSettings()
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(Page.MAIN) }
    var choice by remember { mutableStateOf<String?>(null) }
    var isDefault by remember { mutableStateOf(SystemActions.isDefaultHome(ctx)) }
    var badgeAccess by remember { mutableStateOf(Badges.hasAccess(ctx)) }
    LifecycleResumeEffect(Unit) {
        isDefault = SystemActions.isDefaultHome(ctx)
        badgeAccess = Badges.hasAccess(ctx)
        onPauseOrDispose { }
    }

    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = SystemActions.isDefaultHome(ctx)
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = LayoutBackup.export(app.layout.snapshot(), app.layout.overridesNow())
                    ctx.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) } ?: error("no stream")
                }.isSuccess
            }
            Toast.makeText(ctx, if (ok) "Layout exported" else "Export failed", Toast.LENGTH_SHORT).show()
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val msg = withContext(Dispatchers.IO) {
                runCatching {
                    val text = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: error("no stream")
                    val imp = LayoutBackup.parse(text)
                    app.layout.replaceAll(imp.pages, imp.items, imp.overrides)
                    app.model.sweepStale()
                    if (imp.skippedWidgets > 0) "Layout imported. ${imp.skippedWidgets} widgets need to be added again." else "Layout imported"
                }.getOrElse { "Import failed: ${it.message}" }
            }
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }
    }

    BackHandler(page != Page.MAIN) { page = Page.MAIN }
    LaunchedEffect(page) { choice = null }
    val homeAndApps = s.layoutMode == LayoutMode.HOME_AND_APPS

    when (page) {
        Page.HIDE_APPS -> HideApps(s, onBack = { page = Page.MAIN }) { key, hide -> scope.launch { repo.setHidden(key, hide) } }
        Page.BADGES -> BadgesPage(s, badgeAccess, onBack = { page = Page.MAIN }, onToggle = { on ->
            if (on && !badgeAccess) Badges.requestAccess(ctx)
            scope.launch { repo.setBadges(on) }
        }) { numbers -> scope.launch { repo.setBadgeNumbers(numbers) } }
        Page.MAIN -> SettingsPage("Home screen", onBack = onExit) {
            if (!isDefault) {
                item {
                    SuggestionCard(
                        "Make Cove Home your home app",
                        "The Home button still opens another app. Set Cove Home as the default to use it everywhere.",
                        "Set as default",
                    ) { runCatching { roleRequest.launch(SystemActions.homeRoleIntent(ctx)) } }
                }
            }
            item {
                StyleCard(
                    s,
                    onScale = { v -> scope.launch { repo.setIconScale(v) } },
                    onLabels = { v -> scope.launch { repo.setShowLabels(v) } },
                    onWidgetLabels = { v -> scope.launch { repo.setShowWidgetLabels(v) } },
                )
            }
            item {
                val apps = app.apps.apps.collectAsState().value.values.filter { !it.isWork }.sortedBy { it.label.lowercase() }
                IconShapeCard(s.iconRoundness, apps) { v -> scope.launch { repo.setIconRoundness(v) } }
            }
            item {
                CardGroup {
                    PrefRow("Home screen layout", if (homeAndApps) "Home and Apps screens" else "Home screen only") { choice = "layout" }
                    RowDivider()
                    PrefRow("Home screen grid", s.homeGrid.label) { choice = "home" }
                    if (homeAndApps) {
                        RowDivider()
                        PrefRow("Apps screen grid", s.appsGrid.columnsLabel) { choice = "apps" }
                    }
                    RowDivider()
                    PrefRow("Folder grid", s.folderGrid.label) { choice = "folder" }
                }
            }
            if (homeAndApps) {
                item {
                    // A3, H22: how the Apps screen is sorted and whether it opens with search.
                    val sortSummary = when (s.drawerSort) {
                        DrawerSort.CUSTOM -> "Custom order"
                        DrawerSort.ALPHABETICAL -> buildList {
                            add("Alphabetical")
                            if (s.drawerFoldersFirst) add("folders first")
                            if (s.drawerCaseSensitive) add("case-sensitive")
                        }.joinToString(", ")
                    }
                    CardGroup {
                        PrefRow("Sort apps", sortSummary) { choice = "sort" }
                        RowDivider()
                        SwitchRow(
                            "Focus search when Apps screen opens", "The keyboard comes up, ready to type",
                            checked = s.searchOnOpen,
                        ) { scope.launch { repo.setSearchOnOpen(it) } }
                    }
                }
            }
            item {
                CardGroup {
                    if (homeAndApps) {
                        SwitchRow("Show Apps screen button on Home screen", checked = s.appsButton) { scope.launch { repo.setAppsButton(it) } }
                        RowDivider()
                    }
                    SwitchRow("Lock Home screen layout", checked = s.lockLayout) { scope.launch { repo.setLockLayout(it) } }
                    if (homeAndApps) {
                        RowDivider()
                        SwitchRow("Add new apps to Home screen", checked = s.addNewApps) { scope.launch { repo.setAddNewApps(it) } }
                    }
                    RowDivider()
                    PrefRow(
                        if (homeAndApps) "Hide apps on Home and Apps screens" else "Hide apps on Home screen",
                        if (s.hiddenApps.isEmpty()) null else "${s.hiddenApps.size} hidden",
                    ) { page = Page.HIDE_APPS }
                }
            }
            item {
                CardGroup {
                    SplitSwitchRow(
                        "App icon badges",
                        when {
                            !s.badges -> null
                            !badgeAccess -> "Allow notification access"
                            s.badgeNumbers -> "Number"
                            else -> "Dot"
                        },
                        checked = s.badges && badgeAccess,
                        onOpen = { page = Page.BADGES },
                    ) { on ->
                        if (on && !badgeAccess) Badges.requestAccess(ctx)
                        scope.launch { repo.setBadges(on) }
                    }
                    RowDivider()
                    SwitchRow("Swipe down for notification panel", checked = s.swipeDownNotifications) { scope.launch { repo.setSwipeDownNotifications(it) } }
                    RowDivider()
                    SwitchRow("Rotate to landscape mode", checked = s.allowRotation) { scope.launch { repo.setAllowRotation(it) } }
                }
            }
            item {
                CardGroup {
                    PrefRow("Default home app", if (isDefault) "Cove Home is your home app" else "Not set") {
                        runCatching { roleRequest.launch(SystemActions.homeRoleIntent(ctx)) }
                    }
                    RowDivider()
                    PrefRow("Export layout", "Save the Home screen layout to a file", summaryAccent = false) { exporter.launch("cove-home-layout.json") }
                    RowDivider()
                    PrefRow("Import layout", "Replace the Home screen layout with one from a file", summaryAccent = false) {
                        importer.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }
                }
            }
            item {
                CardGroup { PrefRow("About Home screen") { choice = "about" } }
            }
        }
    }

    val close = { choice = null }
    when (choice) {
        "layout" -> ChoiceDialog(
            "Home screen layout", listOf("Home and Apps screens", "Home screen only"),
            if (homeAndApps) 0 else 1, close,
        ) { i -> scope.launch { repo.setLayoutMode(if (i == 0) LayoutMode.HOME_AND_APPS else LayoutMode.HOME_ONLY) } }
        "home" -> GridPickerDialog("Home screen grid", GridKind.HOME, GridSize.HOME_PRESETS, s.homeGrid, { it.label }, close) { scope.launch { repo.setHomeGrid(it) } }
        "apps" -> GridPickerDialog("Apps screen grid", GridKind.APPS, GridSize.APPS_PRESETS, s.appsGrid, { it.columnsLabel }, close) { scope.launch { repo.setAppsGrid(it) } }
        "folder" -> GridPickerDialog("Folder grid", GridKind.FOLDER, GridSize.FOLDER_PRESETS, s.folderGrid, { it.label }, close) { scope.launch { repo.setFolderGrid(it) } }
        "sort" -> AppsSortDialog(
            s.drawerSort, s.drawerFoldersFirst, s.drawerCaseSensitive,
            onSort = { v -> scope.launch { repo.setDrawerSort(v) } },
            onFoldersFirst = { v -> scope.launch { repo.setDrawerFoldersFirst(v) } },
            onCaseSensitive = { v -> scope.launch { repo.setDrawerCaseSensitive(v) } },
            onDismiss = close,
        )
        "about" -> {
            val c = LocalCove.current
            CoveDialog(onDismiss = close, title = "Cove Home", buttons = listOf(DialogButton("OK", onClick = close))) {
                Text("Version ${BuildConfig.VERSION_NAME}", style = CoveType.dialogBody, color = c.text)
                Spacer(Modifier.height(6.dp))
                Text("A free and open-source home screen for Android.", style = CoveType.rowSummary, color = c.textSecondary)
            }
        }
    }
}

/** A settings page: a large title that scrolls away, then a small one beside a round back button. */
@Composable
private fun SettingsPage(title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    val c = LocalCove.current
    val list = rememberLazyListState()
    val collapsed by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The large title takes about a quarter of a portrait screen and less in landscape.
    val headerH = (LocalConfiguration.current.screenHeightDp * 0.27f).dp.coerceIn(120.dp, 240.dp)
    Box(Modifier.fillMaxSize().background(c.background)) {
        LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = navBottom + 24.dp)) {
            item {
                Box(
                    Modifier.fillMaxWidth().statusBarsPadding().height(headerH).padding(start = 28.dp, end = 28.dp, bottom = 24.dp),
                    contentAlignment = Alignment.BottomStart,
                ) { Text(title, style = CoveType.largeTitle, color = c.text) }
            }
            content()
        }
        // Collapsed bar: solid while content scrolls under it, with a short fade below.
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth()
                    .background(if (collapsed) c.background else Color.Transparent)
                    .statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(48.dp).shadow(if (c.dark) 0.dp else 2.dp, CircleShape).clip(CircleShape)
                        .background(if (c.dark) Color(0xFF333335) else Color.White)
                        .clickable(onClickLabel = "Back", onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = c.text) }
                AnimatedVisibility(collapsed, enter = fadeIn(), exit = fadeOut()) {
                    Text(title, style = CoveType.barTitle, color = c.text, modifier = Modifier.padding(start = 16.dp))
                }
            }
            if (collapsed) {
                Box(Modifier.fillMaxWidth().height(14.dp).background(Brush.verticalGradient(listOf(c.background, c.background.copy(alpha = 0f)))))
            }
        }
    }
}

/** H12: a preview, the app size slider and the label switches. */
@Composable
private fun StyleCard(s: LauncherSettings, onScale: (Float) -> Unit, onLabels: (Boolean) -> Unit, onWidgetLabels: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val c = LocalCove.current
    val apps = ctx.cove.apps.apps.collectAsState().value.values.filter { !it.isWork }.sortedBy { it.label.lowercase() }.take(4)
    val steps = LauncherSettings.ICON_SCALES
    var idx by remember(s.iconScale) { mutableIntStateOf(steps.indexOfFirst { it >= s.iconScale - 0.001f }.coerceAtLeast(0)) }
    val scale = steps[idx.coerceIn(0, steps.lastIndex)]
    CardGroup {
        Row(
            Modifier.fillMaxWidth().height(190.dp).padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                SampleWidget(Modifier.fillMaxWidth().weight(1f))
                if (s.showWidgetLabels) {
                    Text("Clock", style = CoveType.small, color = c.text, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceEvenly) {
                apps.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        row.forEach { a ->
                            AppTile(a.icon, a.label, c.text, (44 * scale).dp, s.showLabels, Modifier.width(72.dp), onScrim = false, outlined = !c.dark)
                        }
                    }
                }
            }
        }
        Text("App size on Home and Apps screens", style = CoveType.rowTitle, color = c.text, modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp))
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Apps, null, tint = c.textSecondary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            CoveSlider(idx, steps.size, { idx = it }, Modifier.weight(1f), onFinished = { onScale(steps[idx.coerceIn(0, steps.lastIndex)]) })
        }
        RowDivider()
        SwitchRow("Show app labels on Home screen", checked = s.showLabels, onChange = onLabels)
        RowDivider()
        SwitchRow("Show labels for widgets", checked = s.showWidgetLabels, onChange = onWidgetLabels)
    }
}

/** A clock card used only in the style preview. */
@Composable
private fun SampleWidget(modifier: Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() } }
    val time = remember(now) { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(now)) }
    val date = remember(now) { java.text.SimpleDateFormat("EEE, d MMM", java.util.Locale.getDefault()).format(Date(now)) }
    Column(
        modifier.clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF2D5BD8), Color(0xFF6E9BF5))))
            .padding(16.dp),
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(time, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
        Text(date, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(0.8f).height(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.35f)))
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth(0.55f).height(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)))
    }
}

@Composable
private fun ChoiceDialog(title: String, options: List<String>, selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    CoveDialog(onDismiss = onDismiss, title = title, buttons = listOf(DialogButton("Cancel", onClick = onDismiss))) {
        options.forEachIndexed { i, o -> RadioRow(o, i == selected) { onPick(i); onDismiss() } }
    }
}

/** N1: badges on or off, and their style. */
@Composable
private fun BadgesPage(s: LauncherSettings, access: Boolean, onBack: () -> Unit, onToggle: (Boolean) -> Unit, onNumbers: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val c = LocalCove.current
    SettingsPage("App icon badges", onBack) {
        item {
            CardGroup { SwitchRow(if (s.badges) "On" else "Off", checked = s.badges, onChange = onToggle) }
        }
        if (s.badges && !access) {
            item {
                CardGroup {
                    PrefRow("Allow notification access", "Badges count the notifications of each app. Nothing leaves your phone.") {
                        Badges.requestAccess(ctx)
                    }
                }
            }
        }
        item {
            Text("Badge style", style = CoveType.section, color = c.textSecondary, modifier = Modifier.padding(start = 30.dp, top = 16.dp, bottom = 4.dp))
        }
        item {
            CardGroup {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                    RadioRow("Number", s.badgeNumbers) { onNumbers(true) }
                    RadioRow("Dot", !s.badgeNumbers) { onNumbers(false) }
                }
            }
        }
    }
}

/** H14: launcher-only hidden list. */
@Composable
private fun HideApps(s: LauncherSettings, onBack: () -> Unit, onToggle: (String, Boolean) -> Unit) {
    val ctx = LocalContext.current
    val c = LocalCove.current
    val apps = ctx.cove.apps.apps.collectAsState().value.values.sortedBy { it.label.lowercase() }
    var query by remember { mutableStateOf(TextFieldValue("")) }
    val focus = remember { FocusRequester() }
    val shown = if (query.text.isBlank()) apps else DrawerModel.search(apps, query.text) { it.label }
    SettingsPage("Hide apps", onBack) {
        item {
            CardGroup {
                Box(Modifier.padding(horizontal = 22.dp, vertical = 6.dp)) {
                    UnderlineField(query, { query = it }, 40, focus, placeholder = "Search")
                }
            }
        }
        item { Spacer(Modifier.height(6.dp)) }
        itemsIndexed(shown, key = { _, a -> a.key }) { i, a ->
            val hidden = a.key in s.hiddenApps
            val top = if (i == 0) 26.dp else 0.dp
            val bottom = if (i == shown.lastIndex) 26.dp else 0.dp
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
                    .background(c.card)
                    .clickable { onToggle(a.key, !hidden) }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SquircleIcon(a.icon, 44.dp)
                Spacer(Modifier.width(16.dp))
                Text(a.label + if (a.isWork) " (work)" else "", Modifier.weight(1f), style = CoveType.rowTitle, color = c.text)
                CoveCheck(hidden)
            }
        }
    }
}
