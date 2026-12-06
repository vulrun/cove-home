package app.cove.home.ui.widgets

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import app.cove.home.ui.theme.CoveType
import app.cove.home.ui.theme.LocalCove
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import app.cove.home.ui.LauncherViewModel
import app.cove.home.ui.drawer.DrawerModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class WidgetGroup(val packageName: String, val label: String, val icon: ImageBitmap?, val widgets: List<AppWidgetProviderInfo>)

/** W1: apps A–Z with their widgets; tap a preview, then Add. */
@Composable
fun WidgetPicker(vm: LauncherViewModel, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val groups by produceState<List<WidgetGroup>?>(null) { value = withContext(Dispatchers.IO) { loadGroups(ctx) } }
    var expanded by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }
    var query by remember { mutableStateOf("") }
    val c = LocalCove.current
    Surface(Modifier.fillMaxSize(), color = c.background.copy(alpha = 0.97f)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(c.card).clickable(onClickLabel = "Back", onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = c.text) }
                Text("Widgets", style = CoveType.barTitle, color = c.text, modifier = Modifier.weight(1f).padding(start = 16.dp))
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).height(50.dp).clip(CircleShape).background(c.card).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, null, tint = c.textSecondary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search widgets", color = c.textSecondary, fontSize = 17.sp)
                    BasicTextField(
                        query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = c.text, fontSize = 17.sp), cursorBrush = SolidColor(c.accent),
                    )
                }
            }
            val all = groups
            if (all == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Loading…") }
                return@Column
            }
            val q = DrawerModel.normalize(query.trim())
            val shown = if (q.isEmpty()) all else all.filter { g ->
                DrawerModel.normalize(g.label).contains(q) || g.widgets.any { DrawerModel.normalize(it.loadLabel(ctx.packageManager)).contains(q) }
            }
            LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(shown, key = { it.packageName }) { g ->
                    val open = expanded == g.packageName || q.isNotEmpty()
                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(26.dp)).background(c.card)) {
                        Row(
                            Modifier.fillMaxWidth().clickable { expanded = if (expanded == g.packageName) null else g.packageName }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            g.icon?.let { app.cove.home.ui.common.SquircleIcon(it, 40.dp) }
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(g.label, style = CoveType.rowTitle, color = c.text)
                                Text(
                                    if (g.widgets.size == 1) "1 widget" else "${g.widgets.size} widgets",
                                    style = CoveType.rowSummary, color = c.textSecondary,
                                )
                            }
                            Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = c.textSecondary)
                        }
                        if (open) {
                            LazyRow(
                                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(g.widgets, key = { it.provider.flattenToShortString() + it.profile.hashCode() }) { w ->
                                    WidgetCard(vm, w, selected == w, onSelect = { selected = if (selected == w) null else w }) {
                                        vm.addWidget(w)
                                        onClose()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetCard(vm: LauncherViewModel, info: AppWidgetProviderInfo, selected: Boolean, onSelect: () -> Unit, onAdd: () -> Unit) {
    val ctx = LocalContext.current
    val label = remember(info) { info.loadLabel(ctx.packageManager) }
    val spans = remember(info) { vm.spansFor(info) }
    Column(
        Modifier.width(176.dp).clip(RoundedCornerShape(20.dp))
            .background(LocalCove.current.background)
            .then(if (selected) Modifier.border(2.dp, LocalCove.current.accent, RoundedCornerShape(20.dp)) else Modifier)
            .clickable(onClickLabel = "Select") { onSelect() }
            .padding(10.dp)
            .semantics { contentDescription = "$label, ${spans.x} by ${spans.y}" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
            WidgetPreview(info)
            // Taps go to the card, not to the preview's own views.
            Box(Modifier.fillMaxSize().clickable(onClickLabel = "Select") { onSelect() })
        }
        Spacer(Modifier.height(8.dp))
        val cc = LocalCove.current
        Text(label, style = CoveType.rowSummary, color = cc.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${spans.x}×${spans.y}", style = CoveType.small, color = cc.textSecondary)
        if (selected) {
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.clip(CircleShape).background(cc.accent).clickable(onClickLabel = "Add", onClick = onAdd).padding(horizontal = 26.dp, vertical = 8.dp),
            ) { Text("Add", color = Color.White, style = CoveType.button) }
        }
    }
}

/** Live preview layout on API 31+, else the preview image, else the app icon. */
@Composable
private fun WidgetPreview(info: AppWidgetProviderInfo) {
    val ctx = LocalContext.current
    if (Build.VERSION.SDK_INT >= 31 && info.previewLayout != 0) {
        AndroidView(
            factory = { c ->
                AppWidgetHostView(c).apply {
                    setAppWidget(-1, info)
                    updateAppWidget(RemoteViews(info.provider.packageName, info.previewLayout))
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    StaticPreview(info)
}

/** The provider's preview image, or its icon. */
@Composable
private fun StaticPreview(info: AppWidgetProviderInfo) {
    val ctx = LocalContext.current
    var img by remember(info) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(info) {
        img = withContext(Dispatchers.IO) {
            runCatching {
                val d = info.loadPreviewImage(ctx, 0) ?: info.loadIcon(ctx, ctx.resources.displayMetrics.densityDpi)
                val w = d.intrinsicWidth.coerceIn(1, 480)
                val h = (if (d.intrinsicWidth > 0) d.intrinsicHeight * w / d.intrinsicWidth else w).coerceIn(1, 480)
                d.toBitmap(w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
            }.getOrNull()
        }
    }
    img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
}

private fun loadGroups(ctx: Context): List<WidgetGroup> {
    val awm = AppWidgetManager.getInstance(ctx)
    val la = ctx.getSystemService(LauncherApps::class.java)
    val pm = ctx.packageManager
    val density = ctx.resources.displayMetrics.densityDpi
    val shaper = app.cove.home.data.IconShaper(ctx)
    val shape = app.cove.home.data.IconShape.of(
        (ctx.applicationContext as app.cove.home.CoveApp).settings.state.value?.iconRoundness ?: app.cove.home.data.IconShape.DEFAULT_ROUNDNESS,
    )
    val all = la.profiles.flatMap { runCatching { awm.getInstalledProvidersForProfile(it) }.getOrDefault(emptyList()) }
    return all.groupBy { it.provider.packageName }.map { (pkg, list) ->
        val ai = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
        val label = ai?.loadLabel(pm)?.toString() ?: pkg
        val px = (40 * ctx.resources.displayMetrics.density).toInt()
        val icon = runCatching { shaper.shape(ai?.loadIcon(pm) ?: list.first().loadIcon(ctx, density), px, shape = shape).asImageBitmap() }.getOrNull()
        WidgetGroup(pkg, label, icon, list.sortedBy { it.loadLabel(pm) })
    }.sortedBy { it.label.lowercase() }
}
