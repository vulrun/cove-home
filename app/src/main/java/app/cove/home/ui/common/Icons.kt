package app.cove.home.ui.common

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.cove.home.data.AppInfo
import app.cove.home.ui.theme.FolderStyle
import app.cove.home.ui.theme.LocalFolderStyle
import app.cove.home.ui.theme.LocalIconShape
import app.cove.home.data.settings.LauncherSettings
import app.cove.home.ui.theme.LocalOnWallpaper
import app.cove.home.ui.theme.Palette

/** Badge colour on icons. */
val BadgeColor = Color(0xFFE5602A)

/** A label drawn on the wallpaper or a scrim, with a soft shadow for contrast. */
@Composable
fun IconLabel(text: String, color: Color?, modifier: Modifier = Modifier, onScrim: Boolean = false) {
    val wp = LocalOnWallpaper.current
    val c = color ?: if (onScrim) Color.White else wp.text
    Text(
        text = text,
        modifier = modifier,
        color = c,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        style = TextStyle(
            fontSize = 13.sp,
            letterSpacing = (-0.1).sp,
            shadow = when {
                onScrim -> Shadow(Color(0x55000000), Offset(0f, 1f), 3f)
                !wp.darkText -> Shadow(Color(0x88000000), Offset(0f, 1.5f), 5f)
                else -> null
            },
        ),
    )
}

/** The picture plus label used for apps everywhere. */
@Composable
fun AppTile(
    icon: ImageBitmap?,
    label: String,
    labelColor: Color?,
    iconSize: Dp,
    showLabel: Boolean,
    modifier: Modifier = Modifier,
    onScrim: Boolean = false,
    selected: Boolean? = null,
    pulsing: Boolean = false,
    dimmed: Boolean = false,
    highlighted: Boolean = false,
    badge: Badge = Badge.None,
    /** A hairline edge so white icons stay visible on light cards. */
    outlined: Boolean = false,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.Center) {
            val pulse = if (pulsing) pulseScale() else 1f
            if (highlighted) Box(Modifier.size(iconSize * 1.18f).background(Color(0x55FFFFFF), LocalIconShape.current))
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    // A layer only while pulsing: an idle layer per tile costs every frame of a scroll.
                    modifier = Modifier.size(iconSize).then(if (pulsing) Modifier.scale(pulse) else Modifier)
                        .then(if (outlined) Modifier.border(1.dp, Color(0x1F000000), LocalIconShape.current) else Modifier),
                    alpha = if (dimmed) 0.45f else 1f,
                )
            } else {
                Box(Modifier.size(iconSize).clip(LocalIconShape.current).background(Color(0x55FFFFFF)))
            }
            if (pulsing) Box(Modifier.size(iconSize * 1.16f).border(2.dp, Color.White, LocalIconShape.current))
            BadgeMark(badge, iconSize, Modifier.align(Alignment.TopEnd))
            if (selected != null) SelectMark(selected, Modifier.align(Alignment.TopStart).offset((-4).dp, (-4).dp))
        }
        if (showLabel) {
            Spacer(Modifier.height(iconSize * 0.1f + 1.dp))
            IconLabel(label, labelColor, Modifier.fillMaxWidth().padding(horizontal = 4.dp), onScrim)
        }
    }
}

/** An app icon in lists; on light backgrounds it gets a hairline edge. */
@Composable
fun SquircleIcon(icon: ImageBitmap, size: Dp, modifier: Modifier = Modifier) {
    val dark = app.cove.home.ui.theme.LocalCove.current.dark
    Image(
        icon, null,
        modifier.size(size).then(if (!dark) Modifier.border(1.dp, Color(0x1F000000), LocalIconShape.current) else Modifier),
    )
}

/** What a badge shows: nothing, a dot or a number. */
@Immutable
sealed interface Badge {
    data object None : Badge
    data object Dot : Badge
    data class Count(val n: Int) : Badge

    companion object {
        fun of(count: Int, settings: LauncherSettings): Badge = when {
            !settings.badges || count <= 0 -> None
            settings.badgeNumbers -> Count(count)
            else -> Dot
        }
    }
}

@Composable
private fun BadgeMark(badge: Badge, iconSize: Dp, modifier: Modifier) {
    when (badge) {
        Badge.None -> Unit
        Badge.Dot -> Box(modifier.offset(1.dp, (-1).dp).size(iconSize * 0.2f).background(BadgeColor, CircleShape))
        is Badge.Count -> {
            val d = (iconSize * 0.3f).coerceIn(17.dp, 24.dp)
            Box(
                modifier.offset(d * 0.28f, -d * 0.28f).defaultMinSize(minWidth = d).height(d)
                    .background(BadgeColor, RoundedCornerShape(d / 2)).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (badge.n > 99) "99+" else badge.n.toString(), color = Color.White,
                    fontSize = (d.value * 0.55f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    style = TextStyle(lineHeight = (d.value * 0.6f).sp),
                )
            }
        }
    }
}

@Composable
fun SelectMark(selected: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier.size(24.dp).clip(CircleShape)
            .background(if (selected) Color(0xFF3E7BFF) else Color(0x66000000))
            .border(1.5.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun pulseScale(): Float {
    val t = rememberInfiniteTransition(label = "pulse")
    val v by t.animateFloat(1f, 1.12f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "pulse")
    return v
}

/** D2/D4: a squircle holding up to nine app previews, in the folder's colour. */
@Composable
fun FolderTile(
    apps: List<AppInfo>,
    label: String,
    color: Int?,
    opacity: Float,
    iconSize: Dp,
    showLabel: Boolean,
    modifier: Modifier = Modifier,
    onScrim: Boolean = false,
    highlighted: Boolean = false,
    selected: Boolean? = null,
    pulsing: Boolean = false,
    badge: Badge = Badge.None,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(contentAlignment = Alignment.Center) {
            val style = folderStyleOf(color, opacity, LocalFolderStyle.current)
            val bg = folderColor(style.color, style.opacity)
            val scale = if (highlighted) 1.12f else if (pulsing) pulseScale() else 1f
            Box(
                Modifier.size(iconSize).then(if (scale != 1f) Modifier.scale(scale) else Modifier).clip(LocalIconShape.current).background(bg).padding(iconSize * 0.12f),
            ) {
                FolderPreview(apps, iconSize * 0.76f)
            }
            BadgeMark(badge, iconSize, Modifier.align(Alignment.TopEnd))
            if (selected != null) SelectMark(selected, Modifier.align(Alignment.TopStart).offset((-4).dp, (-4).dp))
        }
        if (showLabel) {
            Spacer(Modifier.height(iconSize * 0.1f + 1.dp))
            IconLabel(label, null, Modifier.fillMaxWidth().padding(horizontal = 4.dp), onScrim)
        }
    }
}

/** A folder's colour at its opacity; the default is a dark translucent grey. */
fun folderColor(color: Int?, opacity: Float): Color {
    val base = color?.let { Color(it) } ?: Palette.folderDefault
    return base.copy(alpha = (0.4f + 0.55f * opacity).coerceIn(0f, 1f))
}

/**
 * D4, D11: how a folder looks. A folder with a colour of its own keeps it. One without takes
 * [default]'s colour, and its opacity too unless it was given one (anything under 100%).
 */
fun folderStyleOf(color: Int?, opacity: Float, default: FolderStyle): FolderStyle = when {
    color != null -> FolderStyle(color, opacity)
    opacity >= 1f -> default
    else -> FolderStyle(default.color, opacity)
}

/**
 * D4: the open folder's panel, in the same colour as its tile (Cove's grey when it has none), a
 * little more opaque so the names on it stay readable.
 */
fun folderPanelColor(style: FolderStyle): Color {
    val base = style.color?.let { Color(it) } ?: Palette.folderDefault
    return base.copy(alpha = (0.6f + 0.36f * style.opacity).coerceAtMost(0.97f))
}

@Composable
private fun FolderPreview(apps: List<AppInfo>, area: Dp) {
    val gap = area * 0.06f
    val small = (area - gap * 2) / 3
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        for (row in 0 until 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (col in 0 until 3) {
                    val a = apps.getOrNull(row * 3 + col)
                    if (a != null) Image(a.icon, null, Modifier.size(small)) else Spacer(Modifier.size(small))
                }
            }
        }
    }
}

/** H15: the Apps button. */
@Composable
fun AppsButtonTile(iconSize: Dp, showLabel: Boolean, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(
            Modifier.size(iconSize).clip(LocalIconShape.current).background(Color(0x66FFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            val dot = Color.White
            Canvas(Modifier.size(iconSize * 0.42f)) {
                val step = size.width / 2f
                for (i in 0..2) for (j in 0..2) drawCircle(dot, radius = size.width / 11f, center = Offset(i * step, j * step))
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(iconSize * 0.1f + 1.dp))
            IconLabel("Apps", null, Modifier.fillMaxWidth())
        }
    }
}

/** Page dots; the default page shows a small house (H1, H3). [addPage] draws a trailing plus. */
@Composable
fun PageIndicator(
    count: Int,
    current: Int,
    defaultIndex: Int,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    addPage: Boolean = false,
) {
    Row(modifier, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until count) {
            val active = i == current
            val c = if (active) color else color.copy(alpha = 0.45f)
            if (i == defaultIndex && count > 1) {
                Icon(Icons.Filled.Home, null, tint = c, modifier = Modifier.padding(horizontal = 3.dp).size(10.dp))
            } else {
                Box(Modifier.padding(horizontal = 4.dp).size(6.dp).clip(CircleShape).background(c))
            }
        }
        if (addPage) {
            val active = current >= count
            Text("+", color = if (active) color else color.copy(alpha = 0.45f), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

@Composable
fun FillBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

/** Icon sizes for the home screen and the Apps screen, from the screen size and the grids. */
@Immutable
data class IconSizes(val home: Dp, val apps: Dp)

/**
 * Icons take about 60 % of a cell's width, as in the reference, and shrink when cells are short
 * (landscape). [LauncherSettings.iconScale] then scales them.
 */
@Composable
fun rememberIconSizes(settings: LauncherSettings): IconSizes {
    val conf = LocalConfiguration.current
    val w = conf.screenWidthDp.dp
    val h = conf.screenHeightDp.dp
    return remember(w, h, settings.homeGrid, settings.appsGrid, settings.iconScale) {
        val home = settings.homeGrid
        val cellW = (w - 16.dp) / home.cols
        val cellH = (h - 200.dp) / home.rows
        val homeIcon = min(cellW * 0.6f, cellH * 0.62f) * settings.iconScale
        val appsCellW = (w - 24.dp) / settings.appsGrid.cols
        val appsIcon = (appsCellW * 0.6f) * settings.iconScale
        IconSizes(homeIcon.coerceIn(34.dp, 84.dp), appsIcon.coerceIn(34.dp, 84.dp))
    }
}
