package app.cove.home.ui.theme

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.cove.home.CoveApp
import app.cove.home.data.IconShape

/**
 * The launcher's colours. The look follows the reference app's design language (flat black or
 * light-grey pages, rounded cards, one blue accent), with values of our own.
 */
@Immutable
data class CoveColors(
    val dark: Boolean,
    /** Page background of settings and full-screen lists. */
    val background: Color,
    /** Grouped-list cards. */
    val card: Color,
    /** Dialogs, menus and the long-press panel. */
    val surface: Color,
    val text: Color,
    val textSecondary: Color,
    val accent: Color,
    /** Summaries and links. */
    val accentText: Color,
    val divider: Color,
    val switchOffTrack: Color,
    val sliderTrack: Color,
    val danger: Color,
    /** Round buttons and capsules drawn over the wallpaper or the Apps screen. */
    val glass: Color,
    val glassSelected: Color,
    val onGlass: Color,
    val onGlassSecondary: Color,
)

val DarkCove = CoveColors(
    dark = true,
    background = Color(0xFF010101),
    card = Color(0xFF171719),
    surface = Color(0xFF242426),
    text = Color(0xFFF7F7F8),
    textSecondary = Color(0xFF9A9A9F),
    accent = Color(0xFF3E7BFF),
    accentText = Color(0xFF5B92FF),
    divider = Color(0xFF2A2A2D),
    switchOffTrack = Color(0xFF616166),
    sliderTrack = Color(0xFF3A3A3C),
    danger = Color(0xFFFF5D5D),
    glass = Color(0xE0353537),
    glassSelected = Color(0xFF68686B),
    onGlass = Color.White,
    onGlassSecondary = Color(0xFF9E9EA2),
)

val LightCove = CoveColors(
    dark = false,
    background = Color(0xFFF3F3F5),
    card = Color(0xFFFFFFFF),
    surface = Color(0xFFFCFCFD),
    text = Color(0xFF111113),
    textSecondary = Color(0xFF707075),
    accent = Color(0xFF2F6BFF),
    accentText = Color(0xFF2F6BFF),
    divider = Color(0xFFE6E6E9),
    switchOffTrack = Color(0xFFB9B9BE),
    sliderTrack = Color(0xFFD9D9DD),
    danger = Color(0xFFE5484D),
    glass = Color(0xE0353537),
    glassSelected = Color(0xFF68686B),
    onGlass = Color.White,
    onGlassSecondary = Color(0xFF9E9EA2),
)

val LocalCove = staticCompositionLocalOf { DarkCove }

/** The outline of icons, folders and icon highlights, from the "App icon shape" setting. */
val LocalIconShape = staticCompositionLocalOf { IconShape.Default }

/** D4, D11: a folder's colour (ARGB; null is Cove's grey) and opacity, 0–1. */
data class FolderStyle(val color: Int?, val opacity: Float)

/** D11: the style of folders that have none of their own, from the "Folder style" setting. */
val LocalFolderStyle = staticCompositionLocalOf { FolderStyle(null, 1f) }

/** Text styles used across the launcher. The system font is used; no font is bundled. */
object CoveType {
    val largeTitle = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, lineHeight = 40.sp)
    val barTitle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold)
    val rowTitle = TextStyle(fontSize = 17.sp, lineHeight = 22.sp)
    val rowSummary = TextStyle(fontSize = 14.sp, lineHeight = 18.sp)
    val section = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium)
    val dialogTitle = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp)
    val dialogBody = TextStyle(fontSize = 16.sp, lineHeight = 22.sp)
    val button = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold)
    val iconLabel = TextStyle(fontSize = 13.sp, lineHeight = 16.sp)
    val small = TextStyle(fontSize = 12.sp, lineHeight = 15.sp)
}

@Composable
fun CoveTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (dark) DarkCove else LightCove
    // Material 3 pieces that are still used (text fields, menus) take the same colours.
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = c.accent, onPrimary = Color.White,
        secondary = c.accent, tertiary = c.accent,
        background = c.background, onBackground = c.text,
        surface = c.surface, onSurface = c.text,
        surfaceVariant = c.card, onSurfaceVariant = c.textSecondary,
        surfaceContainer = c.surface, surfaceContainerHigh = c.surface, surfaceContainerHighest = c.card,
        surfaceContainerLow = c.card, surfaceContainerLowest = c.background,
        outline = c.divider, outlineVariant = c.divider,
        error = c.danger,
    )
    val ctx = LocalContext.current
    val settings = remember(ctx) { (ctx.applicationContext as? CoveApp)?.settings?.state }?.collectAsState()?.value
    val roundness = settings?.iconRoundness ?: IconShape.DEFAULT_ROUNDNESS
    val folder = settings?.let { FolderStyle(it.folderColor, it.folderOpacity) } ?: FolderStyle(null, 1f)
    CompositionLocalProvider(LocalCove provides c, LocalIconShape provides IconShape.of(roundness), LocalFolderStyle provides folder) {
        MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
    }
}

/** Text drawn straight on the wallpaper. */
data class OnWallpaper(val text: Color, val shadow: Color, val darkText: Boolean)

val LocalOnWallpaper = staticCompositionLocalOf { OnWallpaper(Color.White, Color(0x99000000), false) }

/** Follows the wallpaper's "supports dark text" hint (API 31+); white text otherwise. */
@Composable
fun rememberOnWallpaper(): OnWallpaper {
    val ctx = LocalContext.current
    fun read(colors: WallpaperColors?): Boolean =
        Build.VERSION.SDK_INT >= 31 && colors != null && colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
    var dark by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT >= 31 &&
                runCatching { read(WallpaperManager.getInstance(ctx).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)) }.getOrDefault(false),
        )
    }
    DisposableEffect(Unit) {
        if (Build.VERSION.SDK_INT < 31) return@DisposableEffect onDispose { }
        val wm = WallpaperManager.getInstance(ctx)
        val l = WallpaperManager.OnColorsChangedListener { colors, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0) dark = read(colors)
        }
        wm.addOnColorsChangedListener(l, Handler(Looper.getMainLooper()))
        onDispose { wm.removeOnColorsChangedListener(l) }
    }
    return if (dark) OnWallpaper(Color(0xFF1B1B1F), Color(0x33FFFFFF), true)
    else OnWallpaper(Color.White, Color(0x99000000), false)
}

/** H13 label colours and D4 folder colours. Index 0 of [folder] is the default (none). */
object Palette {
    val label = listOf(
        0xFFFFFFFF, 0xFF202124, 0xFFFF6B6B, 0xFFFFA94D, 0xFFFFD43B,
        0xFF69DB7C, 0xFF66D9E8, 0xFF4DABF7, 0xFFB197FC, 0xFFF783AC, 0xFFC0A080,
    ).map { it.toInt() }
    val folder = listOf(
        0xFFF4F4F6, 0xFFB8AE90, 0xFFE5484D, 0xFFF08A3C, 0xFFF2C94C,
        0xFF4CAF7A, 0xFF5BC0DE, 0xFF3E7BFF, 0xFF8E6BD8, 0xFFE06AA0, 0xFF202022,
    ).map { it.toInt() }

    /** Folder tile and panel colour when the user hasn't picked one. */
    val folderDefault = Color(0xFF1E1E20)

    /** A12: shade colours for the Apps screen, all deep enough for white labels. Black is the default. */
    val appsShade = listOf(
        0xFF000000, 0xFF26262B, 0xFF0B1A33, 0xFF16336B, 0xFF0D3B3E, 0xFF143A26,
        0xFF2B1A4A, 0xFF431A3C, 0xFF4A1717, 0xFF3D2A1A,
    ).map { it.toInt() }
}
