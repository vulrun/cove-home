package app.cove.home.system

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.UserManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * N1: notification counts per app, for icon badges. Filled by [BadgeListener] once the user has
 * given the launcher notification access.
 */
object Badges {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    /** "package/userSerial" to number of notifications. */
    val counts: StateFlow<Map<String, Int>> = _counts

    fun key(packageName: String, userSerial: Long) = "$packageName/$userSerial"

    internal fun publish(map: Map<String, Int>) { _counts.value = map }

    fun hasAccess(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    /** Opens the system page where the user allows notification access. */
    fun requestAccess(context: Context) {
        val cn = ComponentName(context, BadgeListener::class.java)
        val detail = if (Build.VERSION.SDK_INT >= 30) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, cn.flattenToString())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else null
        if (detail == null || !SystemActions.start(context, detail, quiet = true)) {
            SystemActions.start(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

class BadgeListener : NotificationListenerService() {
    override fun onListenerConnected() = recount()
    override fun onListenerDisconnected() = Badges.publish(emptyMap())
    override fun onNotificationPosted(sbn: StatusBarNotification?) = recount()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = recount()
    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) = recount()

    private fun recount() {
        val list = try {
            activeNotifications ?: return
        } catch (t: Throwable) {
            Log.w("CoveBadges", "can't read notifications", t)
            return
        }
        val um = getSystemService(UserManager::class.java)
        val ranking = runCatching { currentRanking }.getOrNull()
        val r = Ranking()
        val out = HashMap<String, Int>()
        for (sbn in list) {
            val n = sbn.notification ?: continue
            if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) continue
            if (sbn.isOngoing) continue
            // The app or the user can turn badges off per channel.
            if (ranking != null && ranking.getRanking(sbn.key, r) && !r.canShowBadge()) continue
            val k = Badges.key(sbn.packageName, um.getSerialNumberForUser(sbn.user))
            out[k] = (out[k] ?: 0) + if (n.number > 0) n.number else 1
        }
        Badges.publish(out)
    }
}
