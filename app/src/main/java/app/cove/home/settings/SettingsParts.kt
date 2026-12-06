package app.cove.home.settings

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cove.home.data.AppInfo
import app.cove.home.data.IconShape
import app.cove.home.data.IconShaper
import app.cove.home.data.settings.GridSize
import app.cove.home.ui.common.CardGroup
import app.cove.home.ui.common.CoveDialog
import app.cove.home.ui.common.CoveSlider
import app.cove.home.ui.common.DialogButton
import app.cove.home.ui.common.RowDivider
import app.cove.home.ui.common.folderColor
import app.cove.home.ui.theme.CoveType
import app.cove.home.ui.theme.LocalCove
import app.cove.home.ui.theme.LocalIconShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

// Pieces of the settings screen: the icon shape card, the grid pickers and the suggestion card.

/**
 * "App icon shape": a live preview of real icons and a folder, four preset shapes and a
 * roundness slider from square to circle. Every icon, folder and highlight follows the choice.
 */
@Composable
internal fun IconShapeCard(roundness: Float, apps: List<AppInfo>, onChange: (Float) -> Unit) {
    val c = LocalCove.current
    val last = IconShape.STEP_COUNT - 1
    var idx by remember(roundness) { mutableIntStateOf((roundness * last).roundToInt().coerceIn(0, last)) }
    val pending = idx / last.toFloat()
    val shape = IconShape.of(pending)
    val sample = apps.take(4)
    val icons = rememberShapedIcons(sample, shape, 52.dp)

    CardGroup {
        // Preview: four apps and a folder, drawn in the shape being chosen.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 20.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // A hairline edge keeps white icons visible on a light card.
            val edge = if (c.dark) Modifier else Modifier.border(1.dp, Color(0x1F000000), shape)
            icons.forEach { Image(it, null, Modifier.size(52.dp).then(edge)) }
            Box(
                Modifier.size(52.dp).clip(shape).background(folderColor(null, 1f)).padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                MiniFolder(icons)
            }
        }
        Text(
            "App icon shape", style = CoveType.rowTitle, color = c.text,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
        )
        Text(
            "Every app icon and folder gets the same outline.", style = CoveType.rowSummary, color = c.textSecondary,
            modifier = Modifier.padding(horizontal = 22.dp),
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            IconShape.PRESETS.forEach { p ->
                ShapeChoice(p, selected = abs(pending - p.roundness) < 0.01f) {
                    idx = (p.roundness * last).roundToInt()
                    onChange(p.roundness)
                }
            }
        }
        RowDivider()
        Text(
            "Corner roundness", style = CoveType.rowTitle, color = c.text,
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp),
        )
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShapeGlyph(IconShape.of(0f), 16.dp, filled = false)
            Spacer(Modifier.width(8.dp))
            CoveSlider(idx, IconShape.STEP_COUNT, { idx = it }, Modifier.weight(1f), onFinished = { onChange(idx / last.toFloat()) })
            Spacer(Modifier.width(8.dp))
            ShapeGlyph(IconShape.of(1f), 16.dp, filled = false)
        }
    }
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

@Composable
private fun ShapeGlyph(shape: IconShape, size: Dp, filled: Boolean) {
    val c = LocalCove.current
    Box(
        Modifier.size(size).then(
            if (filled) Modifier.clip(shape).background(c.textSecondary)
            else Modifier.border(1.5.dp, c.textSecondary, shape),
        ),
    )
}

/** A folder's 3×3 preview inside the shape preview. */
@Composable
private fun MiniFolder(icons: List<ImageBitmap>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (row in 0 until 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (col in 0 until 3) {
                    val icon = icons.getOrNull(row * 3 + col)
                    if (icon != null) Image(icon, null, Modifier.size(10.dp)) else Spacer(Modifier.size(10.dp))
                }
            }
        }
    }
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

// ---- grid pickers ----

internal enum class GridKind { HOME, APPS, FOLDER }

/**
 * Picks a grid by its picture: each option is a small screen (or folder) with its cells drawn
 * in. The choice is applied with Apply.
 */
@Composable
internal fun GridPickerDialog(
    title: String,
    kind: GridKind,
    presets: List<GridSize>,
    current: GridSize,
    label: (GridSize) -> String,
    onDismiss: () -> Unit,
    onPick: (GridSize) -> Unit,
) {
    val c = LocalCove.current
    val options = remember(presets, current) { (presets + current).distinctBy { label(it) } }
    var chosen by remember { mutableStateOf(options.first { label(it) == label(current) }) }
    CoveDialog(
        onDismiss = onDismiss, title = title,
        buttons = listOf(
            DialogButton("Cancel", onClick = onDismiss),
            DialogButton("Apply") { onPick(chosen); onDismiss() },
        ),
    ) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            options.forEach { g ->
                val selected = label(g) == label(chosen)
                Column(
                    Modifier.clip(RoundedCornerShape(16.dp)).clickable { chosen = g }
                        .semantics { role = Role.RadioButton; this.selected = selected; contentDescription = label(g) }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Same-height slots keep the labels on one line when the pictures differ.
                    Box(Modifier.height(glyphSlot(kind)), contentAlignment = Alignment.Center) { GridGlyph(g, kind, selected) }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        label(g), style = CoveType.rowSummary,
                        color = if (selected) c.accentText else c.text,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

private fun glyphSlot(kind: GridKind): Dp = if (kind == GridKind.FOLDER) 92.dp else 112.dp

/** A grid option drawn as a phone screen with a dock (home), a scrolling list (apps) or a folder. */
@Composable
private fun GridGlyph(g: GridSize, kind: GridKind, selected: Boolean) {
    val c = LocalCove.current
    val roundness = LocalIconShape.current.roundness
    val (w, h) = when (kind) {
        GridKind.HOME, GridKind.APPS -> 58.dp to 112.dp
        GridKind.FOLDER -> 66.dp to (66.dp * (g.rows / g.cols.toFloat())).coerceIn(56.dp, 92.dp)
    }
    val frame = if (c.dark) Color(0xFF2A2A2D) else Color(0xFFE9E9EE)
    val cell = if (selected) c.accent else c.textSecondary.copy(alpha = if (c.dark) 0.7f else 0.55f)
    Canvas(Modifier.size(w, h)) {
        val corner = (if (kind == GridKind.FOLDER) 14.dp else 12.dp).toPx()
        drawRoundRect(frame, cornerRadius = CornerRadius(corner))
        drawRoundRect(
            if (selected) c.accent else c.divider, cornerRadius = CornerRadius(corner),
            style = Stroke((if (selected) 2.dp else 1.dp).toPx()),
        )
        val pad = 7.dp.toPx()
        val top = if (kind == GridKind.FOLDER) pad else 12.dp.toPx()
        val dock = if (kind == GridKind.HOME) 16.dp.toPx() else 0f
        val rows = if (kind == GridKind.APPS) 6 else g.rows
        val cw = (size.width - 2 * pad) / g.cols
        val ch = (size.height - top - pad - dock) / rows
        val d = min(cw, ch) * 0.64f
        val r = CornerRadius(d / 2 * roundness)
        fun dot(x: Float, y: Float) = drawRoundRect(cell, Offset(x - d / 2, y - d / 2), Size(d, d), r)
        for (row in 0 until rows) for (col in 0 until g.cols) {
            dot(pad + cw * (col + 0.5f), top + ch * (row + 0.5f))
        }
        if (kind == GridKind.HOME) {
            val line = size.height - pad - dock
            drawLine(c.divider, Offset(pad + 2.dp.toPx(), line), Offset(size.width - pad - 2.dp.toPx(), line), 1.dp.toPx())
            val y = size.height - pad - dock / 2
            for (col in 0 until g.cols) dot(pad + cw * (col + 0.5f), y)
        }
        if (kind == GridKind.APPS) {
            // The search pill at the bottom.
            val pw = size.width * 0.6f
            val ph = 5.dp.toPx()
            drawRoundRect(cell.copy(alpha = cell.alpha * 0.6f), Offset((size.width - pw) / 2, size.height - pad - ph), Size(pw, ph), CornerRadius(ph / 2))
        }
    }
}

// ---- suggestion card ----

/** A card that suggests one action, with a blue text button, as shown above the settings. */
@Composable
internal fun SuggestionCard(title: String, text: String, action: String, onAction: () -> Unit) {
    val c = LocalCove.current
    CardGroup {
        Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 4.dp)) {
            Text(title, style = CoveType.rowTitle.copy(fontWeight = FontWeight.SemiBold), color = c.text)
            Spacer(Modifier.height(4.dp))
            Text(text, style = CoveType.rowSummary, color = c.textSecondary)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 2.dp), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onAction).padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(action, style = CoveType.button.copy(fontSize = CoveType.rowSummary.fontSize), color = c.accentText)
            }
        }
    }
}
