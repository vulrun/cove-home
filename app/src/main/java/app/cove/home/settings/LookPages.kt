package app.cove.home.settings

import android.app.WallpaperManager
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import app.cove.home.data.AppInfo
import app.cove.home.data.IconShape
import app.cove.home.data.IconShaper
import app.cove.home.data.settings.LauncherSettings
import app.cove.home.ui.common.AppTile
import app.cove.home.ui.common.CardGroup
import app.cove.home.ui.common.ColorSwatches
import app.cove.home.ui.common.CoveSlider
import app.cove.home.ui.common.FolderTile
import app.cove.home.ui.common.PrefRow
import app.cove.home.ui.common.RowDivider
import app.cove.home.ui.common.appsBlurRadius
import app.cove.home.ui.common.appsShadeBrush
import app.cove.home.ui.common.folderColor
import app.cove.home.ui.common.folderPanelColor
import app.cove.home.ui.common.rememberIconSizes
import app.cove.home.ui.theme.CoveType
import app.cove.home.ui.theme.FolderStyle
import app.cove.home.ui.theme.LocalCove
import app.cove.home.ui.theme.LocalFolderStyle
import app.cove.home.ui.theme.LocalIconShape
import app.cove.home.ui.theme.Palette
import java.util.function.Consumer
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Settings pages for how icons, folders and the Apps screen look, each with a live preview at the top.
// A launcher can't read the wallpaper image (Android keeps it private), so the previews paint a
// stand-in from the wallpaper's own colours.

// ---- H12, H12b: icon size and shape ----

/** H12, H12b: how big app icons are, and the outline every icon, folder and highlight shares. */
@Composable
internal fun IconsPage(
    s: LauncherSettings,
    apps: List<AppInfo>,
    onBack: () -> Unit,
    onScale: (Float) -> Unit,
    onRoundness: (Float) -> Unit,
) {
    val c = LocalCove.current
    val scales = LauncherSettings.ICON_SCALES
    val last = IconShape.STEP_COUNT - 1
    var size by remember(s.iconScale) { mutableIntStateOf(scales.indexOfFirst { it >= s.iconScale - 0.001f }.coerceAtLeast(0)) }
    var round by remember(s.iconRoundness) { mutableIntStateOf((s.iconRoundness * last).roundToInt().coerceIn(0, last)) }
    val scale = scales[size.coerceIn(0, scales.lastIndex)]
    val roundness = round / last.toFloat()

    SettingsPage("Icon size and shape", onBack) {
        item { CardGroup { IconsPreview(s.copy(iconScale = scale), IconShape.of(roundness), apps) } }
        item {
            CardGroup {
                SliderRow("Size", "${(scale * 100).roundToInt()}%", "On the Home and Apps screens") {
                    Icon(Icons.Outlined.Apps, null, tint = c.textSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    CoveSlider(size, scales.size, { size = it }, Modifier.weight(1f), onFinished = { onScale(scales[size]) })
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Outlined.Apps, null, tint = c.textSecondary, modifier = Modifier.size(24.dp))
                }
            }
        }
        item {
            CardGroup {
                Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp)) {
                    Text("Shape", style = CoveType.rowTitle, color = c.text)
                    Spacer(Modifier.height(2.dp))
                    Text("Every app icon, folder and highlight uses the same outline.", style = CoveType.rowSummary, color = c.textSecondary)
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconShape.PRESETS.forEach { p ->
                        ShapeChoice(p, selected = abs(roundness - p.roundness) < 0.01f) {
                            round = (p.roundness * last).roundToInt()
                            onRoundness(p.roundness)
                        }
                    }
                }
                RowDivider()
                SliderRow("Corner roundness", presetOf(roundness)?.label ?: "${(roundness * 100).roundToInt()}%") {
                    ShapeGlyph(IconShape.of(0f))
                    Spacer(Modifier.width(8.dp))
                    CoveSlider(round, IconShape.STEP_COUNT, { round = it }, Modifier.weight(1f), onFinished = { onRoundness(round / last.toFloat()) })
                    Spacer(Modifier.width(8.dp))
                    ShapeGlyph(IconShape.of(1f))
                }
            }
        }
        item {
            CardGroup {
                PrefRow("Reset to default", "100%, Squircle", summaryAccent = false) {
                    size = scales.indexOf(1f)
                    round = (IconShape.DEFAULT_ROUNDNESS * last).roundToInt()
                    onScale(1f)
                    onRoundness(IconShape.DEFAULT_ROUNDNESS)
                }
            }
        }
    }
}

/** The preset a roundness matches, if any. */
private fun presetOf(roundness: Float): IconShape.Preset? = IconShape.PRESETS.firstOrNull { abs(it.roundness - roundness) < 0.01f }

/**
 * Two rows of the Home screen, real apps and a folder, at the Home screen's icon size for [s]
 * and in [shape], over a stand-in wallpaper.
 */
@Composable
private fun IconsPreview(s: LauncherSettings, shape: IconShape, apps: List<AppInfo>) {
    val colors = rememberWallpaperSampleColors()
    val cols = s.homeGrid.cols
    val iconSize = rememberIconSizes(s).home
    val tiles = cols * 2 - 1
    val sample = apps.take(tiles + 9)
    // Shaped once at the largest size, so moving the size slider doesn't redraw them.
    val icons = rememberShapedIcons(sample, shape, 84.dp)
    val shaped = sample.zip(icons) { a, icon -> a.copy(icon = icon) }
    val inFolder = shaped.drop(tiles).ifEmpty { shaped }.take(9)
    Box(
        Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(20.dp))
            .clearAndSetSemantics { contentDescription = "Preview of app icons and a folder" },
    ) {
        WallpaperSample(colors, 0.dp, Modifier.matchParentSize())
        CompositionLocalProvider(LocalIconShape provides shape) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    val row = shaped.take(cols)
                    row.forEach { a -> AppTile(a.icon, a.label, null, iconSize, s.showLabels, Modifier.weight(1f), onScrim = true) }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Row(Modifier.fillMaxWidth()) {
                    FolderTile(inFolder, "Folder", null, 1f, iconSize, s.showLabels, Modifier.weight(1f), onScrim = true)
                    val row = shaped.drop(cols).take(cols - 1)
                    row.forEach { a -> AppTile(a.icon, a.label, null, iconSize, s.showLabels, Modifier.weight(1f), onScrim = true) }
                    repeat(cols - 1 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** H12, H12b: the row on the main settings page, with an app icon in the chosen shape as its mark. */
@Composable
internal fun IconsRow(s: LauncherSettings, sample: AppInfo?, onClick: () -> Unit) {
    val c = LocalCove.current
    val shape = presetOf(s.iconRoundness)?.label ?: "roundness ${(s.iconRoundness * 100).roundToInt()}%"
    PrefRow(
        "Icon size and shape", "Size ${(s.iconScale * 100).roundToInt()}%, $shape",
        trailing = {
            if (sample != null) Image(sample.icon, null, Modifier.size(30.dp))
            else Box(Modifier.size(30.dp).clip(IconShape.of(s.iconRoundness)).background(c.textSecondary))
        },
        onClick = onClick,
    )
}

/** A preset: the shape, ringed when selected, and its name. */
@Composable
private fun ShapeChoice(p: IconShape.Preset, selected: Boolean, onClick: () -> Unit) {
    val c = LocalCove.current
    Column(
        Modifier.width(76.dp).clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .semantics { role = Role.RadioButton; this.selected = selected; contentDescription = p.label }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(48.dp)
                .border(if (selected) 2.dp else 1.dp, if (selected) c.accent else c.divider, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(30.dp).clip(IconShape.of(p.roundness))
                    .background(if (selected) c.accent else c.textSecondary.copy(alpha = 0.45f)),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            p.label, style = CoveType.small, textAlign = TextAlign.Center,
            color = if (selected) c.accentText else c.text,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

/** An outline of [shape], at the ends of the roundness slider. */
@Composable
private fun ShapeGlyph(shape: IconShape) {
    Box(Modifier.size(16.dp).border(1.5.dp, LocalCove.current.textSecondary, shape))
}

/**
 * The given apps' icons drawn in [shape] at [size]. The apps' own drawables are loaded once,
 * then redrawn whenever the shape changes; the saved icons are shown until then.
 */
@Composable
private fun rememberShapedIcons(apps: List<AppInfo>, shape: IconShape, size: Dp): List<ImageBitmap> {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val keys = apps.map { it.key }
    var sources by remember(keys) { mutableStateOf<List<Drawable>>(emptyList()) }
    LaunchedEffect(keys) { sources = withContext(Dispatchers.IO) { loadDrawables(ctx, apps) } }
    val shaper = remember { IconShaper(ctx) }
    val lock = remember { Mutex() }
    var shaped by remember(keys) { mutableStateOf<List<ImageBitmap>?>(null) }
    LaunchedEffect(sources, shape, px) {
        // Until every drawable has loaded, the saved icons are shown.
        if (sources.isEmpty() || sources.size != apps.size) return@LaunchedEffect
        shaped = withContext(Dispatchers.Default) {
            lock.withLock { sources.map { shaper.shape(it, px, shape = shape).asImageBitmap() } }
        }
    }
    return shaped ?: apps.map { it.icon }
}

private fun loadDrawables(ctx: Context, apps: List<AppInfo>): List<Drawable> {
    val la = ctx.getSystemService(LauncherApps::class.java)
    val dpi = ctx.resources.displayMetrics.densityDpi
    return apps.mapNotNull { a ->
        runCatching {
            la.getActivityList(a.packageName, a.user).firstOrNull { it.componentName == a.component }?.getIcon(dpi)
        }.getOrNull()
    }
}

// ---- D11: folder style ----

/** D11: the colour and opacity of every folder that has no colour of its own. */
@Composable
internal fun FolderStylePage(s: LauncherSettings, apps: List<AppInfo>, onBack: () -> Unit, onSave: (Int?, Float) -> Unit) {
    val c = LocalCove.current
    val steps = 11
    // Cove's grey stands for "no colour" in the swatches.
    val grey = Palette.folderDefault.toArgb()
    var color by remember(s.folderColor) { mutableStateOf(s.folderColor) }
    var opacity by remember(s.folderOpacity) { mutableIntStateOf((s.folderOpacity * (steps - 1)).roundToInt()) }
    val style = FolderStyle(color, opacity / (steps - 1f))
    fun save() = onSave(color, opacity / (steps - 1f))

    SettingsPage("Folder style", onBack) {
        item { CardGroup { FolderStylePreview(style, apps) } }
        item {
            CardGroup {
                Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 16.dp)) {
                    Text("Colour", style = CoveType.rowTitle, color = c.text)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "For every folder you haven't given a colour of its own. Grey is Cove's default.",
                        style = CoveType.rowSummary, color = c.textSecondary,
                    )
                    Spacer(Modifier.height(14.dp))
                    ColorSwatches(listOf(grey) + Palette.folder.filter { !nearGrey(it) }, color ?: grey) { picked ->
                        color = picked?.takeIf { it != grey }
                        save()
                    }
                }
                RowDivider()
                SliderRow("Opacity", "${opacity * 10}%") {
                    CoveSlider(opacity, steps, { opacity = it }, Modifier.weight(1f), onFinished = { save() })
                }
            }
        }
        item {
            CardGroup {
                PrefRow("Reset to default", "Grey, 100%", summaryAccent = false) {
                    color = null
                    opacity = steps - 1
                    onSave(null, 1f)
                }
            }
        }
    }
}

/** Palette.folder's near-black, which looks just like Cove's grey next to it. */
private fun nearGrey(color: Int): Boolean {
    val g = Palette.folderDefault
    val x = Color(color)
    return kotlin.math.abs(x.red - g.red) + kotlin.math.abs(x.green - g.green) + kotlin.math.abs(x.blue - g.blue) < 0.06f
}

/** A folder on the Home screen and the same folder open, over a stand-in wallpaper. */
@Composable
private fun FolderStylePreview(style: FolderStyle, apps: List<AppInfo>) {
    val c = LocalCove.current
    val colors = rememberWallpaperSampleColors()
    val sample = apps.take(9)
    Box(
        Modifier.fillMaxWidth().height(236.dp).padding(12.dp).clip(RoundedCornerShape(20.dp))
            .clearAndSetSemantics { contentDescription = "Preview of a folder, closed and open" },
    ) {
        WallpaperSample(colors, 0.dp, Modifier.fillMaxSize())
        CompositionLocalProvider(LocalFolderStyle provides style) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FolderTile(sample, "Folder", null, 1f, 60.dp, true, Modifier.width(88.dp), onScrim = true)
                val panel = folderPanelColor(style, c.dark)
                val onPanel = if (panel.luminance() > 0.5f) Color(0xFF1B1B1F) else Color.White
                Column(
                    Modifier.width(172.dp).clip(RoundedCornerShape(26.dp)).background(panel).padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Folder", color = onPanel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    for (row in 0 until 3) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            for (col in 0 until 3) {
                                val a = sample.getOrNull(row * 3 + col)
                                if (a != null) Image(a.icon, null, Modifier.size(34.dp)) else Spacer(Modifier.size(34.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** D11: the row on the main settings page, with the folder colour as its mark. */
@Composable
internal fun FolderStyleRow(s: LauncherSettings, onClick: () -> Unit) {
    val c = LocalCove.current
    PrefRow(
        "Folder style", "Opacity ${(s.folderOpacity * 100).roundToInt()}%",
        trailing = {
            Box(
                Modifier.size(30.dp).clip(RoundedCornerShape(9.dp))
                    .background(folderColor(s.folderColor, s.folderOpacity)).border(1.dp, c.divider, RoundedCornerShape(9.dp)),
            )
        },
        onClick = onClick,
    )
}

// ---- A12: Apps screen background ----

/** A12: blur, colour, shade and edge fade of the Apps screen background. */
@Composable
internal fun AppsBackgroundPage(
    s: LauncherSettings,
    apps: List<AppInfo>,
    title: String,
    onBack: () -> Unit,
    onSave: (blur: Float, color: Int, shade: Float, edgeFade: Float) -> Unit,
) {
    val c = LocalCove.current
    val d = LauncherSettings()
    // Blur in tenths; shade and edge fade in steps of 5%.
    var blur by remember(s.appsBlur) { mutableIntStateOf((s.appsBlur * 10).roundToInt()) }
    var color by remember(s.appsShadeColor) { mutableIntStateOf(s.appsShadeColor) }
    var shade by remember(s.appsShade) { mutableIntStateOf((s.appsShade * 20).roundToInt()) }
    var edge by remember(s.appsEdgeFade) { mutableIntStateOf((s.appsEdgeFade * 20).roundToInt()) }
    val edgeSteps = (LauncherSettings.MAX_EDGE_FADE * 20).roundToInt() + 1
    fun save() = onSave(blur / 10f, color, shade / 20f, edge / 20f)
    val canBlur = rememberCanBlur()

    SettingsPage(title, onBack) {
        item { AppsBackgroundPreview(blur / 10f, color, shade / 20f, edge / 20f, canBlur, apps, s) }
        item {
            CardGroup {
                SliderRow("Blur", if (canBlur) "${blur * 10}%" else "Not available", enabled = canBlur) {
                    CoveSlider(blur, 11, { if (canBlur) blur = it }, Modifier.weight(1f), onFinished = { if (canBlur) save() })
                }
                if (!canBlur) {
                    Text(
                        "This phone can't blur behind the Apps screen right now (some phones never can, and battery " +
                            "saver can turn it off), so the shade is drawn darker.",
                        style = CoveType.rowSummary, color = c.textSecondary,
                        modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 12.dp),
                    )
                }
                RowDivider()
                Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 16.dp)) {
                    Text("Colour", style = CoveType.rowTitle, color = c.text)
                    Spacer(Modifier.height(2.dp))
                    Text("The tint over the wallpaper. Labels stay white, so the colours are deep.", style = CoveType.rowSummary, color = c.textSecondary)
                    Spacer(Modifier.height(14.dp))
                    ColorSwatches(Palette.appsShade, color) { picked ->
                        if (picked != null) { color = picked; save() }
                    }
                }
                RowDivider()
                SliderRow("Shade", "${shade * 5}%") {
                    CoveSlider(shade, 21, { shade = it }, Modifier.weight(1f), onFinished = { save() })
                }
                RowDivider()
                SliderRow("Edge fade", "${edge * 5}%", "How much deeper the shade gets at the top and bottom") {
                    CoveSlider(edge, edgeSteps, { edge = it }, Modifier.weight(1f), onFinished = { save() })
                }
            }
        }
        item {
            CardGroup {
                PrefRow("Reset to default", "Blur 100%, black, shade ${(d.appsShade * 100).roundToInt()}%, edge fade ${(d.appsEdgeFade * 100).roundToInt()}%", summaryAccent = false) {
                    blur = 10
                    color = d.appsShadeColor
                    shade = (d.appsShade * 20).roundToInt()
                    edge = (d.appsEdgeFade * 20).roundToInt()
                    onSave(d.appsBlur, d.appsShadeColor, d.appsShade, d.appsEdgeFade)
                }
            }
        }
    }
}

/**
 * The Apps screen in miniature: the screen is laid out at full size and scaled down, so icons,
 * labels, the search bar and the blur radius all keep their real proportions.
 */
@Composable
private fun AppsBackgroundPreview(blur: Float, color: Int, shade: Float, edgeFade: Float, canBlur: Boolean, apps: List<AppInfo>, s: LauncherSettings) {
    val c = LocalCove.current
    val density = LocalDensity.current
    val win = LocalWindowInfo.current.containerSize
    if (win.width <= 0 || win.height <= 0) return
    val previewW = 200.dp
    val scale = with(density) { previewW.toPx() } / win.width
    val previewH = with(density) { (win.height * scale).toDp() }
    val colors = rememberWallpaperSampleColors()
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(previewW, previewH).clip(shape).border(1.dp, c.divider, shape)
                .clearAndSetSemantics { contentDescription = "Preview of the Apps screen" },
        ) {
            Box(
                Modifier.layout { m, _ ->
                    val p = m.measure(Constraints.fixed(win.width, win.height))
                    layout(previewW.roundToPx(), previewH.roundToPx()) {
                        p.placeWithLayer(0, 0) {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                    }
                },
            ) {
                WallpaperSample(colors, if (canBlur) appsBlurRadius(blur) else 0.dp, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(appsShadeBrush(color, shade, edgeFade, canBlur)))
                MiniAppsScreen(apps, s)
            }
        }
    }
}

/** The search bar and the first rows of apps, laid out as the Apps screen lays them out. */
@Composable
private fun MiniAppsScreen(apps: List<AppInfo>, s: LauncherSettings) {
    val c = LocalCove.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val iconSize = rememberIconSizes(s).apps
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cols = s.appsGrid.cols
        val cellW = (maxWidth - 24.dp) / cols
        val cellH = max(cellW * 0.96f, iconSize + 42.dp)
        val rows = ceil(((maxHeight - statusTop - 68.dp) / cellH).toDouble()).toInt().coerceAtLeast(1)
        Column(Modifier.fillMaxSize().padding(top = statusTop + 10.dp).padding(horizontal = 12.dp)) {
            Row(
                Modifier.fillMaxWidth().height(46.dp).clip(CircleShape).background(c.glass).padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Search apps", color = c.onGlassSecondary, fontSize = 17.sp, maxLines = 1, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.MoreVert, null, tint = c.onGlass, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(12.dp))
            apps.take(cols * rows).chunked(cols).forEach { row ->
                Row(Modifier.fillMaxWidth().height(cellH)) {
                    row.forEach { a -> AppTile(a.icon, a.label, null, iconSize, true, Modifier.weight(1f).fillMaxSize(), onScrim = true) }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** A12: the row on the main settings page, with the shade colour as its mark. */
@Composable
internal fun AppsBackgroundRow(s: LauncherSettings, title: String, onClick: () -> Unit) {
    val c = LocalCove.current
    PrefRow(
        title, "Blur ${(s.appsBlur * 100).roundToInt()}%, shade ${(s.appsShade * 100).roundToInt()}%",
        trailing = {
            Box(Modifier.size(30.dp).clip(CircleShape).background(Color(s.appsShadeColor)).border(1.dp, c.divider, CircleShape))
        },
        onClick = onClick,
    )
}

// ---- shared ----

/** A slider row: its title, its value on the right, an optional summary and the slider. */
@Composable
private fun SliderRow(
    title: String,
    value: String,
    summary: String? = null,
    enabled: Boolean = true,
    slider: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val c = LocalCove.current
    val alpha = if (enabled) 1f else 0.4f
    Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = CoveType.rowTitle, color = c.text.copy(alpha = alpha), modifier = Modifier.weight(1f))
            Text(value, style = CoveType.rowSummary, color = c.accentText.copy(alpha = alpha))
        }
        if (summary != null) {
            Text(summary, style = CoveType.rowSummary, color = c.textSecondary, modifier = Modifier.padding(horizontal = 22.dp, vertical = 2.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) { slider() }
    }
}

/**
 * Whether this phone blurs behind windows now (API 31+): some never do, and battery saver can
 * turn it off for a while.
 */
@Composable
private fun rememberCanBlur(): Boolean {
    if (Build.VERSION.SDK_INT < 31) return false
    val ctx = LocalContext.current
    val wm = remember(ctx) { ctx.getSystemService(WindowManager::class.java) }
    var on by remember { mutableStateOf(wm.isCrossWindowBlurEnabled) }
    DisposableEffect(wm) {
        val l = Consumer<Boolean> { on = it }
        wm.addCrossWindowBlurEnabledListener(ctx.mainExecutor, l)
        onDispose { wm.removeCrossWindowBlurEnabledListener(l) }
    }
    return on
}

/** The wallpaper's three main colours (API 27+), or calm blues and violets where there are none. */
@Composable
private fun rememberWallpaperSampleColors(): List<Color> {
    val ctx = LocalContext.current
    return remember(ctx) {
        // Read as ARGB inside the version check: WallpaperColors' getters are API 27 too.
        val found: List<Int?> = if (Build.VERSION.SDK_INT >= 27) {
            runCatching {
                val wc = WallpaperManager.getInstance(ctx).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                listOf(wc?.primaryColor?.toArgb(), wc?.secondaryColor?.toArgb(), wc?.tertiaryColor?.toArgb())
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val primary = found.getOrNull(0)?.let { Color(it) } ?: Color(0xFF34507A)
        val second = found.getOrNull(1)?.let { Color(it) } ?: lerp(primary, Color(0xFF8C6BB1), 0.6f)
        val third = found.getOrNull(2)?.let { Color(it) } ?: lerp(second, Color(0xFFE3A86B), 0.5f)
        listOf(primary, second, third)
    }
}

/**
 * A stand-in wallpaper in [colors]: soft shapes and thin light lines, which show clearly how much
 * the blur softens them.
 */
@Composable
private fun WallpaperSample(colors: List<Color>, blur: Dp, modifier: Modifier) {
    val (a, b, t) = colors
    Canvas(modifier.then(if (blur > 0.dp) Modifier.blur(blur, BlurredEdgeTreatment.Rectangle) else Modifier)) {
        val w = size.width
        val h = size.height
        drawRect(Brush.linearGradient(listOf(a, b), Offset.Zero, Offset(w, h)))
        drawCircle(t, w * 0.42f, Offset(w * 0.86f, h * 0.2f))
        drawCircle(lerp(b, Color.White, 0.25f), w * 0.36f, Offset(w * 0.1f, h * 0.55f))
        drawCircle(lerp(a, Color.Black, 0.3f), w * 0.42f, Offset(w * 0.74f, h * 0.9f))
        val line = Color.White.copy(alpha = 0.22f)
        for (i in 0..8) {
            val x = w * i / 8f
            drawLine(line, Offset(x - w * 0.3f, h), Offset(x + w * 0.3f, 0f), strokeWidth = w * 0.012f)
        }
    }
}
