package app.cove.home.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import app.cove.home.ui.theme.CoveType
import app.cove.home.ui.theme.LocalCove
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.cove.home.ui.PopupState
import app.cove.home.ui.QuickAction
import kotlin.math.roundToInt

fun QuickAction.label(): String = when (this) {
    QuickAction.SELECT -> "Select"
    QuickAction.ADD_TO_HOME -> "Add to Home"
    QuickAction.SET_FAVOURITE -> "Add to favourites"
    QuickAction.APP_INFO -> "App info"
    QuickAction.UNINSTALL -> "Uninstall"
    QuickAction.REMOVE -> "Remove"
    QuickAction.EDIT_NAME -> "Edit name"
    QuickAction.LOCATE -> "Locate app"
    QuickAction.FOLDER_NAME -> "Edit folder name"
    QuickAction.FOLDER_COLOR -> "Folder colour"
    QuickAction.DELETE_FOLDER -> "Delete folder"
    QuickAction.WIDGET_SETTINGS -> "Settings"
}

fun QuickAction.icon(): ImageVector = when (this) {
    QuickAction.SELECT -> Icons.Outlined.CheckCircleOutline
    QuickAction.ADD_TO_HOME -> Icons.Outlined.AddCircleOutline
    QuickAction.SET_FAVOURITE -> Icons.Outlined.StarOutline
    QuickAction.APP_INFO -> Icons.Outlined.Info
    QuickAction.UNINSTALL -> Icons.Outlined.Delete
    QuickAction.REMOVE -> Icons.Outlined.RemoveCircleOutline
    QuickAction.EDIT_NAME -> Icons.Outlined.Edit
    QuickAction.LOCATE -> Icons.Outlined.MyLocation
    QuickAction.FOLDER_NAME -> Icons.Outlined.Edit
    QuickAction.FOLDER_COLOR -> Icons.Outlined.Palette
    QuickAction.DELETE_FOLDER -> Icons.Outlined.DeleteOutline
    QuickAction.WIDGET_SETTINGS -> Icons.Outlined.Settings
}

/**
 * The long-press menu: a rounded panel of icon buttons with short labels, four to a row, placed
 * above its item when there is room, otherwise below.
 */
@Composable
fun QuickOptionsPopup(
    state: PopupState,
    title: String,
    actions: List<QuickAction>,
    onAction: (QuickAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalCove.current
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } }) {
        val anchor = state.anchor
        Layout(
            content = {
                val perRow = 4
                val cols = actions.size.coerceIn(1, perRow)
                Column(
                    Modifier.width(76.dp * cols + 16.dp)
                        .shadow(10.dp, RoundedCornerShape(26.dp), clip = false)
                        .clip(RoundedCornerShape(26.dp)).background(c.surface)
                        .padding(8.dp)
                        .semantics { paneTitle = "$title options" },
                ) {
                    actions.chunked(perRow).forEach { row ->
                        Row {
                            row.forEach { a ->
                                Column(
                                    Modifier.width(76.dp).clip(RoundedCornerShape(18.dp)).clickable { onAction(a) }.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(a.icon(), null, Modifier.size(24.dp), tint = if (a == QuickAction.UNINSTALL) c.danger else c.text)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        a.label(), style = CoveType.small, color = c.text, textAlign = TextAlign.Center,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
        ) { measurables, constraints ->
            val p = measurables.first().measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight))
            val margin = 12.dp.roundToPx()
            val above = anchor.top - p.height - margin
            val y = if (above >= margin * 4) above.roundToInt()
            else (anchor.bottom + margin).roundToInt().coerceAtMost(constraints.maxHeight - p.height - margin)
            val x = (anchor.center.x - p.width / 2f).roundToInt().coerceIn(margin, (constraints.maxWidth - p.width - margin).coerceAtLeast(margin))
            layout(constraints.maxWidth, constraints.maxHeight) { p.place(x, y) }
        }
    }
}
