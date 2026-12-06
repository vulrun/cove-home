package app.cove.home.ui.common

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.toSize
import kotlin.math.abs

/** The item's unclipped bounds in root px. */
fun LayoutCoordinates.rootRect(): Rect = Rect(positionInRoot(), size.toSize())

/**
 * An up or down swipe over content that has its own touch handling: the home pages' sideways
 * swipe, tiles and widgets. It sees each touch before that content does and takes it once the
 * finger is past the touch slop and moving more up or down than sideways, so a thumb's slanted
 * swipe still counts. A plain draggable came second to the pages, which took slanted swipes.
 * Taps and long presses stay within the slop and are left alone.
 *
 * [onDelta] gets the finger's vertical movement in px, [onEnd] its vertical velocity in px/s
 * (both positive downwards).
 */
fun Modifier.verticalSwipe(
    enabled: () -> Boolean,
    onDelta: (Float) -> Unit,
    onEnd: (Float) -> Unit,
): Modifier = this then VerticalSwipeElement(enabled, onDelta, onEnd)

private class VerticalSwipeElement(
    val enabled: () -> Boolean,
    val onDelta: (Float) -> Unit,
    val onEnd: (Float) -> Unit,
) : ModifierNodeElement<VerticalSwipeNode>() {
    override fun create() = VerticalSwipeNode(enabled, onDelta, onEnd)
    override fun update(node: VerticalSwipeNode) {
        // Read when the finger moves, so a swipe in progress carries on with the new ones.
        node.enabled = enabled
        node.onDelta = onDelta
        node.onEnd = onEnd
    }
    override fun InspectorInfo.inspectableProperties() { name = "verticalSwipe" }
    override fun equals(other: Any?) = other is VerticalSwipeElement && other.enabled === enabled &&
        other.onDelta === onDelta && other.onEnd === onEnd
    override fun hashCode() = (enabled.hashCode() * 31 + onDelta.hashCode()) * 31 + onEnd.hashCode()
}

private class VerticalSwipeNode(
    var enabled: () -> Boolean,
    var onDelta: (Float) -> Unit,
    var onEnd: (Float) -> Unit,
) : DelegatingNode() {
    private val tracker = VelocityTracker()

    init {
        delegate(SuspendingPointerInputModifierNode {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (!enabled()) return@awaitEachGesture
                tracker.resetTracking()
                tracker.addPointerInputChange(down)
                val slop = viewConfiguration.touchSlop
                var total = Offset.Zero
                var mine = false
                var ended = false
                try {
                    while (true) {
                        val ch = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            if (mine) {
                                ch.consume()
                                ended = true
                                onEnd(tracker.calculateVelocity().y)
                            }
                            break
                        }
                        // Someone ahead of us took the touch: an item being dragged.
                        if (!mine && ch.isConsumed) break
                        tracker.addPointerInputChange(ch)
                        val d = ch.position - ch.previousPosition
                        if (mine) {
                            ch.consume()
                            if (d.y != 0f) onDelta(d.y)
                            continue
                        }
                        total += d
                        val dist = total.getDistance()
                        if (dist < slop) continue
                        // Up to about 50° from vertical is a vertical swipe; flatter is the pages'.
                        if (abs(total.x) >= abs(total.y) * 1.2f) break
                        mine = true
                        ch.consume()
                        onDelta(total.y * (1f - slop / dist))
                    }
                } finally {
                    // Cancelled mid-swipe (the window lost the touch): settle rather than stay half open.
                    if (mine && !ended) onEnd(0f)
                }
            }
        })
    }
}

/**
 * Tap and long press for launcher items. Both report the item's bounds in root px; long press
 * also reports the finger, so a drag can start from there (the root tracks the rest).
 *
 * The bounds are read when the finger acts, not tracked: a position callback on every tile ran
 * for every visible tile on every frame of a scroll or page swipe.
 */
fun Modifier.launcherItem(
    enabled: Boolean = true,
    onTap: (Rect) -> Unit,
    onLongPress: ((Rect, Offset) -> Unit)?,
): Modifier = this then LauncherItemElement(enabled, onTap, onLongPress)

private class LauncherItemElement(
    val enabled: Boolean,
    val onTap: (Rect) -> Unit,
    val onLongPress: ((Rect, Offset) -> Unit)?,
) : ModifierNodeElement<LauncherItemNode>() {
    override fun create() = LauncherItemNode(enabled, onTap, onLongPress)
    override fun update(node: LauncherItemNode) = node.update(enabled, onTap, onLongPress)
    override fun InspectorInfo.inspectableProperties() { name = "launcherItem" }
    override fun equals(other: Any?) = other is LauncherItemElement && other.enabled == enabled &&
        other.onTap === onTap && other.onLongPress === onLongPress
    override fun hashCode() = (enabled.hashCode() * 31 + onTap.hashCode()) * 31 + onLongPress.hashCode()
}

private class LauncherItemNode(
    private var enabled: Boolean,
    private var onTap: (Rect) -> Unit,
    private var onLongPress: ((Rect, Offset) -> Unit)?,
) : DelegatingNode(), CompositionLocalConsumerModifierNode {
    private val input = delegate(SuspendingPointerInputModifierNode {
        if (!enabled) return@SuspendingPointerInputModifierNode
        detectTapGestures(
            onTap = { if (isAttached) onTap(requireLayoutCoordinates().rootRect()) },
            onLongPress = { off ->
                val l = onLongPress ?: return@detectTapGestures
                if (!isAttached) return@detectTapGestures
                currentValueOf(LocalHapticFeedback).performHapticFeedback(HapticFeedbackType.LongPress)
                val c = requireLayoutCoordinates()
                l(c.rootRect(), c.positionInRoot() + off)
            },
        )
    })

    fun update(enabled: Boolean, onTap: (Rect) -> Unit, onLongPress: ((Rect, Offset) -> Unit)?) {
        // The handler reads the callbacks when it fires, so only turning it on or off restarts it.
        val restart = enabled != this.enabled
        this.enabled = enabled
        this.onTap = onTap
        this.onLongPress = onLongPress
        if (restart) input.resetPointerInputHandler()
    }
}
