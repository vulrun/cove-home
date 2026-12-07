package app.cove.home.system

import android.app.ActivityOptions
import android.app.SearchManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.os.UserHandle
import android.util.Log
import android.view.View
import android.widget.Toast
import app.cove.home.data.AppInfo
import app.cove.home.settings.SettingsActivity

/** Everything that leaves the launcher: launching apps, App info, uninstall, wallpaper, search. */
object SystemActions {
    private const val TAG = "CoveActions"

    /**
     * R4: opens an app with a clip-reveal animation from its icon. [bounds] is the icon in [view]'s
     * coordinates. Remote (icon-to-window) animations need a privileged permission, so none is used.
     */
    fun launch(context: Context, app: AppInfo, view: View?, bounds: Rect?) {
        val la = context.getSystemService(LauncherApps::class.java)
        val opts = if (view != null && bounds != null) {
            ActivityOptions.makeClipRevealAnimation(view, bounds.left, bounds.top, bounds.width(), bounds.height())
        } else null
        val screenBounds = bounds?.let { b ->
            val loc = IntArray(2)
            view?.getLocationOnScreen(loc)
            Rect(b).apply { offset(loc[0], loc[1]) }
        }
        try {
            la.startMainActivity(app.component, app.user, screenBounds, opts?.toBundle())
        } catch (e: Exception) {
            Log.w(TAG, "launch ${app.component} failed", e)
            Toast.makeText(context, "App isn't available", Toast.LENGTH_SHORT).show()
        }
    }

    fun appInfo(context: Context, app: AppInfo, bounds: Rect? = null) {
        try {
            context.getSystemService(LauncherApps::class.java).startAppDetailsActivity(app.component, app.user, bounds, null)
        } catch (e: Exception) {
            Log.w(TAG, "app info failed", e)
        }
    }

    /** Q5: the system asks the user to confirm. */
    fun uninstall(context: Context, packageName: String, user: UserHandle) {
        val i = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null))
            .putExtra(Intent.EXTRA_USER, user)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
        start(context, i)
    }

    /** H23: the system wallpaper picker. */
    fun wallpaper(context: Context) {
        val i = Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        start(context, Intent.createChooser(i, "Wallpaper").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun settings(context: Context) {
        start(context, Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Opens a web page in the browser. */
    fun openUrl(context: Context, url: String) {
        start(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Hands a query to the web search app (Google app or browser). */
    fun webSearch(context: Context, query: String) {
        val i = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!start(context, i, quiet = true)) {
            start(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /**
     * H21: opens the notification panel. There is no public API, so this calls the status bar
     * service's hidden method, which needs only the normal EXPAND_STATUS_BAR permission.
     */
    @android.annotation.SuppressLint("WrongConstant")
    fun expandNotifications(context: Context): Boolean = try {
        val sbm = context.getSystemService("statusbar")
        Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(sbm)
        true
    } catch (t: Throwable) {
        Log.w(TAG, "can't open the notification panel", t)
        false
    }

    fun isDefaultHome(context: Context): Boolean {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            val rm = context.getSystemService(RoleManager::class.java) ?: return false
            return rm.isRoleAvailable(RoleManager.ROLE_HOME) && rm.isRoleHeld(RoleManager.ROLE_HOME)
        }
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val r = context.packageManager.resolveActivity(home, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        return r?.activityInfo?.packageName == context.packageName
    }

    /** Asks to become the home app: the role dialog on Android 10+, the system's home settings before. */
    fun homeRoleIntent(context: Context): Intent {
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                return rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(android.provider.Settings.ACTION_HOME_SETTINGS)
    }

    fun start(context: Context, intent: Intent, quiet: Boolean = false): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        if (!quiet) Toast.makeText(context, "No app can do this", Toast.LENGTH_SHORT).show()
        false
    } catch (e: SecurityException) {
        Log.w(TAG, "start refused", e)
        false
    }
}
