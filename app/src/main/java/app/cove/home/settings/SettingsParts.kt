package app.cove.home.settings

import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cove.home.data.settings.GridSize
import app.cove.home.ui.common.CardGroup
import app.cove.home.ui.common.CoveDialog
import app.cove.home.ui.common.DialogButton
import app.cove.home.ui.theme.CoveType
import app.cove.home.ui.theme.LocalCove
import app.cove.home.ui.theme.LocalIconShape
import kotlin.math.min

// Pieces of the settings screen: the grid pickers and the suggestion card.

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

/** A grid option drawn as a phone screen with a dock (home), rows of apps (apps) or a folder. */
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
