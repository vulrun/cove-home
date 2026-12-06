package app.cove.home.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class GridSize(val cols: Int, val rows: Int) {
    val label: String get() = "$cols×$rows"
    val columnsLabel: String get() = "$cols columns"
    fun encode() = "${cols}x$rows"

    companion object {
        fun decode(s: String?, def: GridSize): GridSize {
            val p = s?.split('x') ?: return def
            if (p.size != 2) return def
            val c = p[0].toIntOrNull() ?: return def
            val r = p[1].toIntOrNull() ?: return def
            return GridSize(c, r)
        }

        /** H2. */
        val HOME_PRESETS = listOf(GridSize(4, 5), GridSize(4, 6), GridSize(5, 5), GridSize(5, 6))
        /** A2: the Apps screen scrolls vertically, so only the column count matters. */
        val APPS_PRESETS = listOf(GridSize(4, 6), GridSize(5, 6), GridSize(6, 6))
        /** D5. */
        val FOLDER_PRESETS = listOf(
            GridSize(3, 3), GridSize(3, 4), GridSize(4, 4), GridSize(4, 5), GridSize(5, 5),
            GridSize(5, 6), GridSize(6, 6), GridSize(6, 7), GridSize(7, 7),
        )
    }
}

enum class LayoutMode { HOME_AND_APPS, HOME_ONLY }

enum class DrawerSort { ALPHABETICAL, CUSTOM }

data class LauncherSettings(
    val homeGrid: GridSize = GridSize(4, 6),
    val appsGrid: GridSize = GridSize(4, 6),
    val folderGrid: GridSize = GridSize(3, 4),
    /** H12: icon scale, one of [ICON_SCALES]. */
    val iconScale: Float = 1f,
    /** Icon outline: 0 = square, 0.6 = squircle (default), 1 = circle. See [app.cove.home.data.IconShape]. */
    val iconRoundness: Float = app.cove.home.data.IconShape.DEFAULT_ROUNDNESS,
    val showLabels: Boolean = true,
    /** W8. */
    val showWidgetLabels: Boolean = false,
    val layoutMode: LayoutMode = LayoutMode.HOME_AND_APPS,
    /** H15. */
    val appsButton: Boolean = false,
    /** H8. */
    val lockLayout: Boolean = false,
    /** H10. */
    val addNewApps: Boolean = true,
    /** H14: app keys. */
    val hiddenApps: Set<String> = emptySet(),
    /** H22: the Apps screen opens with the search field focused and the keyboard up. */
    val searchOnOpen: Boolean = false,
    /** H11. */
    val allowRotation: Boolean = false,
    /** N1: badges on icons; numbers, or a dot when false. */
    val badges: Boolean = true,
    val badgeNumbers: Boolean = true,
    /** H21. */
    val swipeDownNotifications: Boolean = true,
    /** A3. */
    val drawerSort: DrawerSort = DrawerSort.ALPHABETICAL,
    /** A3, alphabetical order: folders before apps. */
    val drawerFoldersFirst: Boolean = false,
    /** A3, alphabetical order: capitals before small letters ("Zoom" before "eBay"). */
    val drawerCaseSensitive: Boolean = false,
    /** H3: page id, 0 = first page. */
    val defaultPageId: Long = 0,
    val firstRunDone: Boolean = false,
) {
    companion object {
        val ICON_SCALES = listOf(0.8f, 0.9f, 1f, 1.1f, 1.2f)
    }
}

private val Context.settingsStore by preferencesDataStore("settings")

class SettingsRepository(context: Context, scope: CoroutineScope) {
    private val store = context.applicationContext.settingsStore

    private object K {
        val homeGrid = stringPreferencesKey("home_grid")
        val appsGrid = stringPreferencesKey("apps_grid")
        val folderGrid = stringPreferencesKey("folder_grid")
        val iconScale = floatPreferencesKey("icon_scale")
        val iconRoundness = floatPreferencesKey("icon_roundness")
        val showLabels = booleanPreferencesKey("show_labels")
        val showWidgetLabels = booleanPreferencesKey("show_widget_labels")
        val layoutMode = stringPreferencesKey("layout_mode")
        val appsButton = booleanPreferencesKey("apps_button")
        val lockLayout = booleanPreferencesKey("lock_layout")
        val addNewApps = booleanPreferencesKey("add_new_apps")
        val hiddenApps = stringSetPreferencesKey("hidden_apps")
        // The key keeps its first name so the saved choice carries over.
        val searchOnOpen = booleanPreferencesKey("swipe_up_search")
        val allowRotation = booleanPreferencesKey("allow_rotation")
        val badges = booleanPreferencesKey("badges")
        val badgeNumbers = booleanPreferencesKey("badge_numbers")
        val swipeDown = booleanPreferencesKey("swipe_down_notifications")
        val drawerSort = stringPreferencesKey("drawer_sort")
        val drawerFoldersFirst = booleanPreferencesKey("drawer_folders_first")
        val drawerCaseSensitive = booleanPreferencesKey("drawer_case_sensitive")
        val defaultPage = longPreferencesKey("default_page")
        val firstRunDone = booleanPreferencesKey("first_run_done")
    }

    /** Null until the stored values have been read. */
    val state: StateFlow<LauncherSettings?> = store.data.map { p -> read(p) }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private fun read(p: Preferences): LauncherSettings {
        val d = LauncherSettings()
        return LauncherSettings(
            homeGrid = GridSize.decode(p[K.homeGrid], d.homeGrid),
            appsGrid = GridSize.decode(p[K.appsGrid], d.appsGrid),
            folderGrid = GridSize.decode(p[K.folderGrid], d.folderGrid),
            iconScale = p[K.iconScale] ?: d.iconScale,
            iconRoundness = p[K.iconRoundness] ?: d.iconRoundness,
            showLabels = p[K.showLabels] ?: d.showLabels,
            showWidgetLabels = p[K.showWidgetLabels] ?: d.showWidgetLabels,
            layoutMode = p[K.layoutMode]?.let { runCatching { LayoutMode.valueOf(it) }.getOrNull() } ?: d.layoutMode,
            appsButton = p[K.appsButton] ?: d.appsButton,
            lockLayout = p[K.lockLayout] ?: d.lockLayout,
            addNewApps = p[K.addNewApps] ?: d.addNewApps,
            hiddenApps = p[K.hiddenApps] ?: d.hiddenApps,
            searchOnOpen = p[K.searchOnOpen] ?: d.searchOnOpen,
            allowRotation = p[K.allowRotation] ?: d.allowRotation,
            badges = p[K.badges] ?: d.badges,
            badgeNumbers = p[K.badgeNumbers] ?: d.badgeNumbers,
            swipeDownNotifications = p[K.swipeDown] ?: d.swipeDownNotifications,
            drawerSort = p[K.drawerSort]?.let { runCatching { DrawerSort.valueOf(it) }.getOrNull() } ?: d.drawerSort,
            drawerFoldersFirst = p[K.drawerFoldersFirst] ?: d.drawerFoldersFirst,
            drawerCaseSensitive = p[K.drawerCaseSensitive] ?: d.drawerCaseSensitive,
            defaultPageId = p[K.defaultPage] ?: d.defaultPageId,
            firstRunDone = p[K.firstRunDone] ?: d.firstRunDone,
        )
    }

    suspend fun setHomeGrid(g: GridSize) = store.edit { it[K.homeGrid] = g.encode() }
    suspend fun setAppsGrid(g: GridSize) = store.edit { it[K.appsGrid] = g.encode() }
    suspend fun setFolderGrid(g: GridSize) = store.edit { it[K.folderGrid] = g.encode() }
    suspend fun setIconScale(v: Float) = store.edit { it[K.iconScale] = v }
    suspend fun setIconRoundness(v: Float) = store.edit { it[K.iconRoundness] = v.coerceIn(0f, 1f) }
    suspend fun setShowLabels(v: Boolean) = store.edit { it[K.showLabels] = v }
    suspend fun setShowWidgetLabels(v: Boolean) = store.edit { it[K.showWidgetLabels] = v }
    suspend fun setLayoutMode(v: LayoutMode) = store.edit { it[K.layoutMode] = v.name }
    suspend fun setAppsButton(v: Boolean) = store.edit { it[K.appsButton] = v }
    suspend fun setLockLayout(v: Boolean) = store.edit { it[K.lockLayout] = v }
    suspend fun setAddNewApps(v: Boolean) = store.edit { it[K.addNewApps] = v }
    suspend fun setSearchOnOpen(v: Boolean) = store.edit { it[K.searchOnOpen] = v }
    suspend fun setAllowRotation(v: Boolean) = store.edit { it[K.allowRotation] = v }
    suspend fun setBadges(v: Boolean) = store.edit { it[K.badges] = v }
    suspend fun setBadgeNumbers(v: Boolean) = store.edit { it[K.badgeNumbers] = v }
    suspend fun setSwipeDownNotifications(v: Boolean) = store.edit { it[K.swipeDown] = v }
    suspend fun setDrawerSort(v: DrawerSort) = store.edit { it[K.drawerSort] = v.name }
    suspend fun setDrawerFoldersFirst(v: Boolean) = store.edit { it[K.drawerFoldersFirst] = v }
    suspend fun setDrawerCaseSensitive(v: Boolean) = store.edit { it[K.drawerCaseSensitive] = v }
    suspend fun setDefaultPage(id: Long) = store.edit { it[K.defaultPage] = id }
    suspend fun setFirstRunDone() = store.edit { it[K.firstRunDone] = true }

    suspend fun setHidden(key: String, hidden: Boolean) = store.edit {
        val cur = it[K.hiddenApps] ?: emptySet()
        it[K.hiddenApps] = if (hidden) cur + key else cur - key
    }
}
