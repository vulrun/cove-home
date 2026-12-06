package app.cove.home.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.cove.home.data.db.appKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** A launchable activity of one user profile. */
data class AppInfo(
    val key: String,
    val component: ComponentName,
    val user: UserHandle,
    val userSerial: Long,
    val label: String,
    val icon: ImageBitmap,
    /** A system app that can't be uninstalled (only updates can). */
    val isSystem: Boolean,
    val isWork: Boolean,
    val category: Int,
) {
    val packageName: String get() = component.packageName
}

sealed interface PackageEvent {
    data class Added(val packageName: String, val userSerial: Long, val keys: List<String>) : PackageEvent
    data class Removed(val packageName: String, val userSerial: Long) : PackageEvent
}

/** Every launchable app of every profile, kept current through [LauncherApps.Callback]. */
class AppsRepository(
    private val context: Context,
    private val scope: CoroutineScope,
    /** The icon roundness setting; null until it has been read. */
    private val roundness: Flow<Float?>,
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val density = context.resources.displayMetrics.densityDpi
    private val iconPx = (ICON_DP * context.resources.displayMetrics.density).roundToInt()
    private val shaper = IconShaper(context)
    @Volatile private var shape: IconShape = IconShape.Default
    private val mutex = Mutex()

    private val _apps = MutableStateFlow<Map<String, AppInfo>>(emptyMap())
    val apps: StateFlow<Map<String, AppInfo>> = _apps
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded
    private val _events = MutableSharedFlow<PackageEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<PackageEvent> = _events

    val myUserSerial: Long get() = userManager.getSerialNumberForUser(Process.myUserHandle())

    fun serialOf(user: UserHandle): Long = userManager.getSerialNumberForUser(user)
    fun userOf(serial: Long): UserHandle? = userManager.getUserForSerialNumber(serial)

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) {
            scope.launch {
                val added = reloadPackage(packageName, user)
                if (added.isNotEmpty()) _events.emit(PackageEvent.Added(packageName, serialOf(user), added))
            }
        }

        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            scope.launch {
                reloadPackage(packageName, user)
                _events.emit(PackageEvent.Removed(packageName, serialOf(user)))
            }
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            scope.launch {
                val added = reloadPackage(packageName, user)
                if (added.isNotEmpty()) _events.emit(PackageEvent.Added(packageName, serialOf(user), added))
                // A component may have been disabled: let the model drop stale items.
                _events.emit(PackageEvent.Removed(packageName, serialOf(user)))
            }
        }

        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            scope.launch { reloadAll() }
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            scope.launch { reloadAll() }
        }
    }

    fun start() {
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        scope.launch {
            // Draw the first icons in the saved shape, then redraw them all whenever it changes.
            roundness.filterNotNull().map { IconShape.of(it) }.distinctUntilChanged().collect { s ->
                shape = s
                reloadAll()
            }
        }
    }

    suspend fun reloadAll() = mutex.withLock {
        val map = withContext(Dispatchers.IO) {
            val out = LinkedHashMap<String, AppInfo>()
            for (user in launcherApps.profiles) {
                val serial = serialOf(user)
                for (info in launcherApps.getActivityList(null, user)) {
                    toApp(info, user, serial)?.let { out[it.key] = it }
                }
            }
            out
        }
        _apps.value = map
        _loaded.value = true
    }

    /** Re-reads one package and returns the keys that are new. */
    private suspend fun reloadPackage(pkg: String, user: UserHandle): List<String> = mutex.withLock {
        val serial = serialOf(user)
        val fresh = withContext(Dispatchers.IO) {
            runCatching { launcherApps.getActivityList(pkg, user) }.getOrDefault(emptyList())
                .mapNotNull { toApp(it, user, serial) }
        }
        val cur = _apps.value
        val next = LinkedHashMap<String, AppInfo>()
        cur.forEach { (k, v) -> if (!(v.packageName == pkg && v.userSerial == serial)) next[k] = v }
        fresh.forEach { next[it.key] = it }
        _apps.value = next
        fresh.map { it.key }.filter { it !in cur }
    }

    private fun toApp(info: LauncherActivityInfo, user: UserHandle, serial: Long): AppInfo? {
        if (info.componentName.packageName == context.packageName) return null
        return try {
            val ai = info.applicationInfo
            val isSystem = ai.flags and ApplicationInfo.FLAG_SYSTEM != 0 &&
                ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0
            val bmp = shaper.shape(info.getIcon(density), iconPx, user, shape)
            val component = info.componentName
            AppInfo(
                key = appKey(component.flattenToShortString(), serial),
                component = component,
                user = user,
                userSerial = serial,
                label = info.label?.toString()?.trim().orEmpty().ifEmpty { component.packageName },
                icon = bmp.asImageBitmap(),
                isSystem = isSystem,
                isWork = user != Process.myUserHandle(),
                category = ai.category,
            )
        } catch (t: Throwable) {
            Log.w(TAG, "can't load ${info.componentName}", t)
            null
        }
    }

    fun isActivityEnabled(component: ComponentName, serial: Long): Boolean {
        val user = userOf(serial) ?: return false
        return runCatching { launcherApps.isActivityEnabled(component, user) }.getOrDefault(false)
    }

    fun isProfileAvailable(serial: Long): Boolean {
        val user = userOf(serial) ?: return false
        return userManager.isUserUnlocked(user) && !userManager.isQuietModeEnabled(user)
    }

    companion object {
        private const val TAG = "CoveApps"
        /** Icons are drawn once at this size and scaled down where shown. */
        const val ICON_DP = 84
    }
}
