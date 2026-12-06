package app.cove.home.data

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.util.Log
import app.cove.home.CoveApp
import app.cove.home.R
import app.cove.home.data.db.ItemEntity
import app.cove.home.data.db.ItemType
import app.cove.home.data.layout.AppRef
import app.cove.home.data.layout.DefaultLayout
import app.cove.home.data.settings.LayoutMode
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Keeps the layout in step with the outside world: first-run default layout, installs and
 * removals (H10), grid changes (H2), home-only mode (H9) and the Apps button (H15).
 */
class LauncherModel(private val app: CoveApp) {
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready

    @OptIn(FlowPreview::class)
    fun start() {
        app.layout.onWidgetsDeleted = { ids ->
            ids.forEach { runCatching { app.widgetHost.deleteAppWidgetId(it) } }
        }
        app.apps.start()
        app.appScope.launch {
            val s0 = app.settings.state.filterNotNull().first()
            app.apps.loaded.first { it }
            if (app.layout.isEmpty()) {
                app.layout.edit(s0.homeGrid) { DefaultLayout.load(app, this, app.apps.apps.value) }
                app.settings.setFirstRunDone()
            }
            sweepStale()
            repairFolderTitles()
            _ready.value = true

            launch { app.apps.events.collect { onPackageEvent(it) } }

            launch {
                app.settings.state.filterNotNull().map { it.homeGrid }.distinctUntilChanged().collect { g ->
                    app.layout.edit(g) { reflow() }
                }
            }

            launch {
                app.settings.state.filterNotNull()
                    .map { Triple(it.layoutMode, it.appsButton, it.homeGrid) }
                    .distinctUntilChanged()
                    .collect { (mode, button, grid) ->
                        app.layout.edit(grid) { ensureAppsButton(button && mode == LayoutMode.HOME_AND_APPS) }
                    }
            }

            // H9: in home-only mode every app has a home icon.
            launch {
                combine(app.settings.state.filterNotNull(), app.apps.apps) { s, a -> s to a }
                    .debounce(300)
                    .collect { (s, apps) ->
                        if (s.layoutMode != LayoutMode.HOME_ONLY) return@collect
                        val layout = app.layout.snapshot()
                        val missing = apps.values.filter { it.key !in layout.homeAppKeys && it.key !in s.hiddenApps }
                            .sortedBy { it.label.lowercase() }
                        if (missing.isNotEmpty()) {
                            app.layout.edit(s.homeGrid) {
                                addAppsToHome(missing.map { AppRef(it.component.flattenToShortString(), it.userSerial) }, layout.homeAppKeys)
                            }
                        }
                    }
            }
        }
    }

    private suspend fun onPackageEvent(e: PackageEvent) {
        val s = app.settings.state.value ?: return
        when (e) {
            is PackageEvent.Added -> if (s.addNewApps && s.layoutMode == LayoutMode.HOME_AND_APPS) {
                val layout = app.layout.snapshot()
                val apps = app.apps.apps.value
                val refs = e.keys.mapNotNull { apps[it] }.filter { it.key !in s.hiddenApps }
                    .map { AppRef(it.component.flattenToShortString(), it.userSerial) }
                if (refs.isNotEmpty()) app.layout.edit(s.homeGrid) { addAppsToHome(refs, layout.homeAppKeys) }
            }
            is PackageEvent.Removed -> sweepStale()
        }
    }

    /** Drops icons of uninstalled or disabled apps and widgets of removed providers. */
    /** Early builds could save a default folder's title as an unresolved "@<resource id>". */
    private suspend fun repairFolderTitles() {
        if (app.layout.snapshot().items.none { it.isBrokenFolder() }) return
        val fallback = app.getString(R.string.folder_default)
        app.layout.edit(app.settings.state.filterNotNull().first().homeGrid) {
            items().filter { it.isBrokenFolder() }.forEach { f ->
                val name = DefaultLayout.resolveString(app, f.title!!).takeUnless { it.matches(UNRESOLVED) } ?: fallback
                update(f.copy(title = name))
            }
        }
    }

    private fun ItemEntity.isBrokenFolder() = type == ItemType.FOLDER && title?.matches(UNRESOLVED) == true

    suspend fun sweepStale() {
        val s = app.settings.state.value ?: return
        val apps = app.apps.apps.value
        val awm = AppWidgetManager.getInstance(app)
        val providers = HashMap<Long, Set<ComponentName>>()
        fun providersOf(serial: Long): Set<ComponentName>? {
            val user = app.apps.userOf(serial) ?: return null
            return providers.getOrPut(serial) {
                runCatching { awm.getInstalledProvidersForProfile(user).map { it.provider }.toSet() }.getOrDefault(emptySet())
            }
        }
        fun appValid(i: ItemEntity): Boolean {
            val c = i.component ?: return false
            if (apps.containsKey("$c#${i.userSerial}")) return true
            if (!app.apps.isProfileAvailable(i.userSerial)) return true
            val cn = ComponentName.unflattenFromString(c) ?: return false
            return app.apps.isActivityEnabled(cn, i.userSerial)
        }
        fun widgetValid(i: ItemEntity): Boolean {
            val cn = i.component?.let { ComponentName.unflattenFromString(it) } ?: return true
            if (!app.apps.isProfileAvailable(i.userSerial)) return true
            val set = providersOf(i.userSerial) ?: return true
            return cn in set
        }
        try {
            app.layout.edit(s.homeGrid) { removeStale(::appValid, ::widgetValid) }
        } catch (t: Throwable) {
            Log.w("CoveModel", "sweep failed", t)
        }
    }

    private companion object {
        val UNRESOLVED = Regex("@\\d+")
    }
}
