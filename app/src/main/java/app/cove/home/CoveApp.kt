package app.cove.home

import android.app.Application
import android.content.Context
import app.cove.home.data.AppsRepository
import app.cove.home.data.LauncherModel
import app.cove.home.data.db.CoveDatabase
import app.cove.home.data.layout.LayoutRepository
import app.cove.home.data.settings.SettingsRepository
import app.cove.home.widgets.CoveWidgetHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.map

/** Process-wide objects (manual dependency injection). */
class CoveApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val db by lazy { CoveDatabase.open(this) }
    val settings by lazy { SettingsRepository(this, appScope) }
    val apps by lazy { AppsRepository(this, appScope, settings.state.map { it?.iconRoundness }) }
    val layout by lazy { LayoutRepository(db) }
    val widgetHost by lazy { CoveWidgetHost(this) }
    val model by lazy { LauncherModel(this) }

    override fun onCreate() {
        super.onCreate()
        model.start()
    }
}

val Context.cove: CoveApp get() = applicationContext as CoveApp
