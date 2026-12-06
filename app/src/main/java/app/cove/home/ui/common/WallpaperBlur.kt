package app.cove.home.ui.common

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.function.Consumer
import kotlin.math.roundToInt

/**
 * Blurs the wallpaper behind the launcher window (Apps screen, folders, edit mode).
 * Uses the window's blur-behind (API 31+) where the device allows cross-window blur; elsewhere
 * the screens fall back to a darker scrim.
 */
class WallpaperBlur(private val activity: Activity) {
    var supported by mutableStateOf(false)
        private set
    private var last = 0
    private var wanted = 0f
    private val listener = Consumer<Boolean> { on ->
        supported = on
        last = -1
        set(wanted)
    }

    fun attach() {
        if (Build.VERSION.SDK_INT < 31) return
        val wm = activity.windowManager
        supported = wm.isCrossWindowBlurEnabled
        wm.addCrossWindowBlurEnabledListener(activity.mainExecutor, listener)
    }

    fun detach() {
        if (Build.VERSION.SDK_INT < 31) return
        runCatching { activity.windowManager.removeCrossWindowBlurEnabledListener(listener) }
    }

    /** [fraction] 0 = sharp wallpaper, 1 = fully blurred. */
    fun set(fraction: Float) {
        wanted = fraction
        if (Build.VERSION.SDK_INT < 31) return
        val max = MAX_RADIUS_DP * activity.resources.displayMetrics.density
        // Each change is a window update that costs a frame on slower phones, so the radius moves
        // in a few steps while the Apps screen is dragged open, not every few pixels.
        val r = if (supported) ((fraction.coerceIn(0f, 1f) * STEPS).roundToInt() * max / STEPS).roundToInt() else 0
        if (r == last) return
        last = r
        val w = activity.window
        val lp = w.attributes
        // The blur is drawn by the window's dim layer. With no dim at all, Android 17 on a Pixel 7a
        // kept that layer hidden after the Apps screen opened, so the wallpaper stayed sharp until
        // something else moved the window (the keyboard); a faint dim keeps the layer, and the blur, shown.
        val flags = WindowManager.LayoutParams.FLAG_BLUR_BEHIND or WindowManager.LayoutParams.FLAG_DIM_BEHIND
        lp.flags = if (r > 0) lp.flags or flags else lp.flags and flags.inv()
        lp.dimAmount = if (r > 0) DIM else 0f
        lp.blurBehindRadius = r
        w.attributes = lp
    }

    companion object {
        const val MAX_RADIUS_DP = 44f
        private const val DIM = 0.02f
        private const val STEPS = 6
    }
}

val LocalWallpaperBlur = staticCompositionLocalOf<WallpaperBlur?> { null }
