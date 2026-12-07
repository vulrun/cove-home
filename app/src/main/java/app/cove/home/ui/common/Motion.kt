package app.cove.home.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import app.cove.home.ui.DragController

/**
 * M1: one motion for everything that moves, appears or leaves: apps going into and out of folders,
 * installs and uninstalls, clean-ups, sorting, favourites making room. Soft, and settled in about a
 * third of a second, so it never holds up the next tap.
 */
object Motion {
    val fade: FiniteAnimationSpec<Float> = spring(stiffness = Spring.StiffnessMediumLow)
    val move: FiniteAnimationSpec<IntOffset> =
        spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)

    /** D2: a folder growing out of its tile, with a touch of overshoot. */
    val folderOpen: FiniteAnimationSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 380f)

    /** D2: a folder shrinking back into its tile, quicker and without overshoot. */
    val folderClose: FiniteAnimationSpec<Float> = spring(dampingRatio = 1f, stiffness = 600f)
}

/**
 * M1: where an absolutely placed item is drawn. Read [value] only inside `Modifier.offset { }`, so
 * the frames of a move only place the item again, without recomposing it.
 */
class Glide internal constructor(
    private val anim: Animatable<IntOffset, AnimationVector2D>,
    private val target: IntOffset,
    private val snap: Boolean,
) {
    // When snapping, the target is used straight away: waiting for the effect to snap the
    // animation would show the item at its old place for a frame.
    val value: IntOffset get() = if (snap) target else anim.value
}

/**
 * M1: glides an item from its old place when ([x], [y]) changes. With [snap] it goes there at once:
 * for an item that was just dropped or resized, which is already where the finger let go.
 */
@Composable
fun rememberGlide(x: Dp, y: Dp, snap: Boolean): Glide {
    val target = with(LocalDensity.current) { IntOffset(x.roundToPx(), y.roundToPx()) }
    val anim = remember { Animatable(target, IntOffset.VectorConverter) }
    LaunchedEffect(target, snap) {
        if (snap) anim.snapTo(target) else anim.animateTo(target, Motion.move)
    }
    return Glide(anim, target, snap)
}

/**
 * M1: an item's opacity, rising from nothing the first time it is shown when [appear] is true.
 * Read it only inside `Modifier.graphicsLayer { }`.
 */
@Composable
fun rememberFadeIn(appear: Boolean): Animatable<Float, AnimationVector1D> {
    val alpha = remember { Animatable(if (appear) 0f else 1f) }
    LaunchedEffect(Unit) { alpha.animateTo(1f, Motion.fade) }
    return alpha
}

/**
 * M1: whether [ref] ("app:…" or "item:…") was just dropped or resized, so it should land without
 * moving or fading. Derived per item, so a drop recomposes only the item that landed.
 */
@Composable
fun rememberLanded(drag: DragController, ref: String?): Boolean {
    val landed by remember(ref) { derivedStateOf { ref != null && ref in drag.landed } }
    return landed
}
