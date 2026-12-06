package app.cove.home.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Draws every app icon in the same shape and at the same visual size, whatever the app ships:
 * - adaptive icons: background and foreground layers, clipped to the shape;
 * - legacy icons that are already a filled square or circle: stretched to fill the shape, with
 *   any uncovered corner painted in the icon's own edge colour;
 * - other legacy icons (a bare logo): centred on a white plate, sized by their visible part.
 * Work-profile icons get the system's work badge afterwards.
 */
class IconShaper(private val context: Context) {

    fun shape(src: Drawable, sizePx: Int, user: UserHandle? = null, shape: IconShape = IconShape.Default): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val layer = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val lc = Canvas(layer)
        if (src is AdaptiveIconDrawable) {
            // Layers are 108 dp with the inner 72 dp visible: extend them by 25 % on each side.
            val inset = (sizePx * 0.25f).toInt()
            src.background?.let { it.setBounds(-inset, -inset, sizePx + inset, sizePx + inset); it.draw(lc) }
                ?: lc.drawColor(Color.WHITE)
            src.foreground?.let { it.setBounds(-inset, -inset, sizePx + inset, sizePx + inset); it.draw(lc) }
        } else {
            drawLegacy(src, lc, sizePx)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(layer, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        Canvas(out).drawPath(shape.path(sizePx.toFloat()), paint)
        layer.recycle()
        if (user != null && user != Process.myUserHandle()) {
            val badged = context.packageManager.getUserBadgedIcon(BitmapDrawable(context.resources, out), user)
            if (badged !is BitmapDrawable || badged.bitmap !== out) return badged.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        }
        return out
    }

    private fun drawLegacy(src: Drawable, canvas: Canvas, size: Int) {
        val probe = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        src.setBounds(0, 0, size, size)
        src.draw(Canvas(probe))
        val px = IntArray(size * size)
        probe.getPixels(px, 0, size, 0, 0, size, size)
        probe.recycle()

        // Visible bounds, and how much of them is solid.
        var l = size; var t = size; var r = -1; var b = -1; var solid = 0
        for (y in 0 until size) {
            val row = y * size
            for (x in 0 until size) {
                val a = px[row + x] ushr 24
                if (a > 24) {
                    if (x < l) l = x
                    if (x > r) r = x
                    if (y < t) t = y
                    if (y > b) b = y
                    if (a > 200) solid++
                }
            }
        }
        if (r < 0) { canvas.drawColor(Color.WHITE); return }
        val bw = r - l + 1
        val bh = b - t + 1
        val coverage = solid.toFloat() / (bw * bh)
        val aspect = bw.toFloat() / bh
        // A filled square, squircle or circle (a circle covers π/4 ≈ 0.785 of its box).
        val filled = coverage >= 0.74f && aspect in 0.88f..1.14f && max(bw, bh) >= size * 0.5f

        val dst: FloatArray
        if (filled) {
            canvas.drawColor(edgeColor(px, size, l, t, r, b))
            // Cover the frame with a little overscan, so the icon's own rounded edge is cut away.
            val over = size * OVERSCAN
            dst = floatArrayOf(-over, -over, size + over, size + over)
        } else {
            canvas.drawColor(Color.WHITE)
            val s = size * LOGO_SCALE / max(bw, bh)
            val w = bw * s
            val h = bh * s
            dst = floatArrayOf((size - w) / 2, (size - h) / 2, (size + w) / 2, (size + h) / 2)
        }
        // Redraw the drawable itself (not the probe) so that scaling up stays sharp.
        val sx = (dst[2] - dst[0]) / bw
        val sy = (dst[3] - dst[1]) / bh
        val left = dst[0] - l * sx
        val top = dst[1] - t * sy
        src.setBounds(left.roundToInt(), top.roundToInt(), (left + size * sx).roundToInt(), (top + size * sy).roundToInt())
        src.draw(canvas)
    }

    /** The colour just inside the middle of each side of the box, averaged; white if none is solid. */
    private fun edgeColor(px: IntArray, size: Int, l: Int, t: Int, r: Int, b: Int): Int {
        val ix = ((r - l) * 0.06f).toInt().coerceAtLeast(1)
        val iy = ((b - t) * 0.06f).toInt().coerceAtLeast(1)
        val cx = (l + r) / 2
        val cy = (t + b) / 2
        val samples = listOf(cx to t + iy, cx to b - iy, l + ix to cy, r - ix to cy)
        var rs = 0; var gs = 0; var bs = 0; var n = 0
        for ((x, y) in samples) {
            val c = px[y.coerceIn(0, size - 1) * size + x.coerceIn(0, size - 1)]
            if (c ushr 24 > 200) { rs += Color.red(c); gs += Color.green(c); bs += Color.blue(c); n++ }
        }
        return if (n == 0) Color.WHITE else Color.rgb(rs / n, gs / n, bs / n)
    }

    companion object {
        /** How much of a white plate a bare logo's visible part fills. */
        const val LOGO_SCALE = 0.64f
        private const val OVERSCAN = 0.03f
    }
}

/**
 * The outline shared by every icon, folder and highlight: the superellipse |x|ⁿ + |y|ⁿ = 1.
 * [roundness] runs from 0 (a square) through the default squircle (0.6) to 1 (a circle).
 */
@Immutable
class IconShape private constructor(val roundness: Float) : Shape {
    /** The exponent n: infinite for a square, 4.6 at the default, 2 for a circle. */
    private val exponent: Double = 2.0 / roundness.toDouble().pow(K)

    fun path(size: Float, left: Float = 0f, top: Float = 0f): Path {
        val p = Path()
        if (roundness < 0.01f) {
            p.addRect(left, top, left + size, top + size, Path.Direction.CW)
            return p
        }
        val half = size / 2f
        val cx = left + half
        val cy = top + half
        val e = 2.0 / exponent
        // A quarter at a time; the parametric form puts most points on the corners.
        for (q in 0 until 4) {
            for (i in 0 until STEPS) {
                val a = Math.PI / 2 * (q + i.toDouble() / STEPS)
                val c = cos(a)
                val s = sin(a)
                val x = cx + half * Math.signum(c) * abs(c).pow(e)
                val y = cy + half * Math.signum(s) * abs(s).pow(e)
                if (q == 0 && i == 0) p.moveTo(x.toFloat(), y.toFloat()) else p.lineTo(x.toFloat(), y.toFloat())
            }
        }
        p.close()
        return p
    }

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val s = minOf(size.width, size.height)
        val p = path(s)
        if (size.width != size.height) {
            p.transform(android.graphics.Matrix().apply { setScale(size.width / s, size.height / s) })
        }
        return Outline.Generic(p.asComposePath())
    }

    override fun equals(other: Any?) = other is IconShape && other.roundness == roundness
    override fun hashCode() = roundness.hashCode()
    override fun toString() = "IconShape($roundness)"

    data class Preset(val label: String, val roundness: Float)

    companion object {
        const val DEFAULT_ROUNDNESS = 0.6f
        private const val STEPS = 48
        /** Chosen so that the default roundness gives the classic squircle exponent 4.6. */
        private val K = ln(2.0 / 4.6) / ln(DEFAULT_ROUNDNESS.toDouble())

        val Default = IconShape(DEFAULT_ROUNDNESS)

        /** Slider steps: 0.0, 0.1 … 1.0. */
        const val STEP_COUNT = 11

        val PRESETS = listOf(
            Preset("Square", 0f),
            Preset("Rounded", 0.4f),
            Preset("Squircle", DEFAULT_ROUNDNESS),
            Preset("Circle", 1f),
        )

        private val cache = HashMap<Float, IconShape>()

        fun of(roundness: Float): IconShape {
            // Snap to the slider's steps so equal settings share one shape object.
            val r = ((roundness.coerceIn(0f, 1f) * (STEP_COUNT - 1)).roundToInt() / (STEP_COUNT - 1).toFloat())
            return synchronized(cache) { cache.getOrPut(r) { IconShape(r) } }
        }
    }
}
