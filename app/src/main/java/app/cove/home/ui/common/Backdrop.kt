package app.cove.home.ui.common

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A12: the shade over the wallpaper behind the Apps screen, [shade] strong in the middle and
 * [edgeFade] deeper under the search bar (a little less at the bottom edge). Where the phone can't
 * blur behind a window ([canBlur] false), the same shade is darker, so labels stay readable over
 * a sharp wallpaper. Turning the blur down in settings doesn't darken it: the user chose that.
 */
fun appsShadeBrush(color: Int, shade: Float, edgeFade: Float, canBlur: Boolean): Brush {
    val base = Color(color).copy(alpha = 1f)
    val mid = if (canBlur) shade else shade + (1f - shade) * 0.45f
    val top = (mid + edgeFade).coerceIn(0f, 1f)
    val bottom = (mid + edgeFade * 0.7f).coerceIn(0f, 1f)
    return Brush.verticalGradient(
        0f to base.copy(alpha = top), 0.2f to base.copy(alpha = mid),
        0.72f to base.copy(alpha = mid), 1f to base.copy(alpha = bottom),
    )
}

/** A12: the blur radius behind the Apps screen for a strength of 0–1. */
fun appsBlurRadius(strength: Float): Dp = (WallpaperBlur.MAX_RADIUS_DP * strength.coerceIn(0f, 1f)).dp
