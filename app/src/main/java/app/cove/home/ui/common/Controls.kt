package app.cove.home.ui.common

import android.view.Gravity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import app.cove.home.ui.theme.CoveType
import app.cove.home.ui.theme.LocalCove
import kotlin.math.roundToInt

// The launcher's own controls: switch, slider, radio, check, cards, rows and bottom dialogs.

@Composable
fun CoveSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = LocalCove.current
    val t by animateFloatAsState(if (checked) 1f else 0f, tween(180), label = "switch")
    val track by animateColorAsState(if (checked) c.accent else c.switchOffTrack, tween(180), label = "track")
    val mod = if (onCheckedChange != null) {
        modifier.clickable(
            interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = enabled, role = Role.Switch,
        ) { onCheckedChange(!checked) }
    } else modifier
    Canvas(mod.size(width = 40.dp, height = 24.dp).semantics { stateDescription = if (checked) "On" else "Off" }) {
        val alpha = if (enabled) 1f else 0.4f
        val h = size.height
        drawRoundRect(track.copy(alpha = track.alpha * alpha), cornerRadius = CornerRadius(h / 2, h / 2))
        val r = h / 2 - 3.dp.toPx()
        val cx = h / 2 + t * (size.width - h)
        drawCircle(Color.White.copy(alpha = alpha), r, Offset(cx, h / 2))
    }
}

/** A stepped slider: grey track, a dot per step and a ring thumb. [value] is a step index. */
@Composable
fun CoveSlider(value: Int, steps: Int, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier, onFinished: () -> Unit = {}) {
    val c = LocalCove.current
    val cur by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onFinished)
    var dragX by remember { mutableFloatStateOf(-1f) }
    fun indexAt(x: Float, width: Float, pad: Float): Int {
        val f = ((x - pad) / (width - 2 * pad)).coerceIn(0f, 1f)
        return (f * (steps - 1)).roundToInt()
    }
    Canvas(
        modifier.fillMaxWidth().height(36.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(cur.toFloat(), 0f..(steps - 1).toFloat(), steps - 2)
                setProgress { v -> change(v.roundToInt().coerceIn(0, steps - 1)); finished(); true }
            }
            .pointerInput(steps) {
                val pad = 12.dp.toPx()
                detectTapGestures { o -> change(indexAt(o.x, size.width.toFloat(), pad)); finished() }
            }
            .pointerInput(steps) {
                val pad = 12.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { o -> dragX = o.x },
                    onDragEnd = { dragX = -1f; finished() },
                    onDragCancel = { dragX = -1f; finished() },
                ) { ch, dx ->
                    ch.consume()
                    dragX += dx
                    val i = indexAt(dragX, size.width.toFloat(), pad)
                    if (i != cur) change(i)
                }
            },
    ) {
        val pad = 12.dp.toPx()
        val y = size.height / 2
        val w = size.width - 2 * pad
        val th = 4.dp.toPx()
        drawRoundRect(c.sliderTrack, Offset(pad - th, y - th / 2), Size(w + 2 * th, th), CornerRadius(th / 2, th / 2))
        val dot = if (c.dark) Color(0xFF6A6A6E) else Color(0xFFB0B0B5)
        for (i in 0 until steps) drawCircle(dot, 2.5.dp.toPx(), Offset(pad + w * i / (steps - 1).coerceAtLeast(1), y))
        val tx = pad + w * value / (steps - 1).coerceAtLeast(1)
        drawCircle(c.card, 10.dp.toPx(), Offset(tx, y))
        drawCircle(c.accent, 9.dp.toPx(), Offset(tx, y), style = Stroke(3.dp.toPx()))
    }
}

@Composable
fun CoveRadio(selected: Boolean, modifier: Modifier = Modifier) {
    val c = LocalCove.current
    Canvas(modifier.size(22.dp)) {
        val r = size.minDimension / 2
        if (selected) {
            drawCircle(c.accent, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            drawCircle(c.accent, r - 5.dp.toPx())
        } else {
            drawCircle(c.switchOffTrack, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
        }
    }
}

/** Round check used in pickers. */
@Composable
fun CoveCheck(checked: Boolean, modifier: Modifier = Modifier) {
    val c = LocalCove.current
    Box(
        modifier.size(24.dp).clip(CircleShape)
            .background(if (checked) c.accent else Color.Transparent)
            .border(if (checked) 0.dp else 2.dp, if (checked) Color.Transparent else c.switchOffTrack, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

/** The name of a group of settings cards, in line with the rows' text. */
@Composable
fun SectionHeader(title: String) {
    val c = LocalCove.current
    Text(
        title, style = CoveType.rowSummary, fontWeight = FontWeight.SemiBold, color = c.textSecondary,
        modifier = Modifier.fillMaxWidth().padding(start = 34.dp, end = 34.dp, top = 18.dp, bottom = 4.dp).semantics { heading() },
    )
}

/** A rounded card holding a group of rows. */
@Composable
fun CardGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalCove.current
    Column(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(26.dp)).background(c.card).padding(vertical = 4.dp),
        content = content,
    )
}

@Composable
fun RowDivider() {
    val c = LocalCove.current
    Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp).height(0.8.dp).background(c.divider))
}

/**
 * A settings row: title, an optional blue summary and a trailing control. [onClick] is the last
 * parameter so that `PrefRow("Title") { … }` is the click handler, never composable content.
 */
@Composable
fun PrefRow(
    title: String,
    summary: String? = null,
    enabled: Boolean = true,
    summaryAccent: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalCove.current
    val alpha = if (enabled) 1f else 0.4f
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = CoveType.rowTitle, color = c.text.copy(alpha = alpha))
            if (!summary.isNullOrEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(summary, style = CoveType.rowSummary, color = (if (summaryAccent) c.accentText else c.textSecondary).copy(alpha = alpha))
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun SwitchRow(title: String, summary: String? = null, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    PrefRow(title, summary, enabled, summaryAccent = true, trailing = { CoveSwitch(checked, null, enabled = enabled) }) {
        onChange(!checked)
    }
}

/** A row whose text opens a page and whose switch, behind a thin divider, toggles the feature. */
@Composable
fun SplitSwitchRow(title: String, summary: String?, checked: Boolean, onOpen: () -> Unit, onChange: (Boolean) -> Unit) {
    val c = LocalCove.current
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).clickable(onClick = onOpen).padding(start = 22.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)) {
            Text(title, style = CoveType.rowTitle, color = c.text)
            if (!summary.isNullOrEmpty()) Text(summary, style = CoveType.rowSummary, color = c.accentText)
        }
        Box(Modifier.width(1.dp).height(28.dp).background(c.divider))
        Box(Modifier.clickable { onChange(!checked) }.padding(start = 18.dp, end = 22.dp, top = 18.dp, bottom = 18.dp)) {
            CoveSwitch(checked, null)
        }
    }
}

/** A round translucent button, as used over the wallpaper and the Apps screen. */
@Composable
fun GlassButton(icon: ImageVector, description: String, modifier: Modifier = Modifier, size: Dp = 46.dp, onClick: () -> Unit) {
    val c = LocalCove.current
    Box(
        modifier.size(size).clip(CircleShape).background(c.glass)
            .clickable(onClickLabel = description, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = c.onGlass, modifier = Modifier.size(22.dp))
    }
}

// ---- dialogs ----

data class DialogButton(val text: String, val danger: Boolean = false, val enabled: Boolean = true, val onClick: () -> Unit)

/**
 * A dialog card pinned to the bottom of the screen with full-width text buttons separated by thin
 * dividers.
 */
@Composable
fun CoveDialog(
    onDismiss: () -> Unit,
    title: String?,
    buttons: List<DialogButton>,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val c = LocalCove.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        SideEffect { (view.parent as? DialogWindowProvider)?.window?.setGravity(Gravity.BOTTOM) }
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().navigationBarsPadding().imePadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(28.dp)).background(c.surface)
                .padding(top = 24.dp, bottom = 8.dp),
        ) {
            if (title != null) {
                Text(title, style = CoveType.dialogTitle, color = c.text, modifier = Modifier.padding(horizontal = 24.dp))
                Spacer(Modifier.height(14.dp))
            }
            if (content != null) {
                Column(Modifier.padding(horizontal = 24.dp)) { content() }
                Spacer(Modifier.height(12.dp))
            }
            if (buttons.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    buttons.forEachIndexed { i, b ->
                        if (i > 0) Box(Modifier.width(1.dp).height(20.dp).background(c.divider))
                        Box(
                            Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp))
                                .clickable(enabled = b.enabled, onClick = b.onClick),
                            contentAlignment = Alignment.Center,
                        ) {
                            val col = if (b.danger) c.danger else c.accentText
                            Text(b.text, style = CoveType.button, color = if (b.enabled) col else col.copy(alpha = 0.4f), textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

/** A radio row inside a dialog. */
@Composable
fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalCove.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoveRadio(selected)
        Spacer(Modifier.width(16.dp))
        Text(label, style = CoveType.dialogBody, color = c.text)
    }
}

/** A single-line text field with an accent underline and a character count. */
@Composable
fun UnderlineField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    maxLength: Int,
    focus: FocusRequester,
    placeholder: String = "",
    onDone: () -> Unit = {},
) {
    val c = LocalCove.current
    Column {
        Box(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            if (value.text.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, style = CoveType.dialogBody, color = c.textSecondary)
            BasicTextField(
                value = value,
                onValueChange = { if (it.text.length <= maxLength) onValueChange(it) },
                singleLine = true,
                textStyle = TextStyle(fontSize = 17.sp, color = c.text),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(c.accent))
        Text(
            "${value.text.length}/$maxLength", style = CoveType.small, color = c.textSecondary,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.End,
        )
    }
}

