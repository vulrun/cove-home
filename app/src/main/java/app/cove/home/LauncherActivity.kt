package app.cove.home

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import android.appwidget.AppWidgetManager
import android.graphics.Color
import app.cove.home.data.Updates
import app.cove.home.ui.LauncherRoot
import app.cove.home.ui.LauncherViewModel
import app.cove.home.ui.UiEvent
import app.cove.home.ui.common.LocalWallpaperBlur
import app.cove.home.ui.common.WallpaperBlur
import androidx.compose.runtime.CompositionLocalProvider
import app.cove.home.ui.theme.CoveTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The home activity. */
class LauncherActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()
    private var resumed = false
    private val blur by lazy { WallpaperBlur(this) }

    /** W2: the system's "allow this app to create widgets?" dialog. */
    private val bindWidget = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.onBindResult(it.resultCode == RESULT_OK)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        blur.attach()
        setContent {
            CompositionLocalProvider(LocalWallpaperBlur provides blur) { CoveTheme { LauncherRoot(vm) } }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.events.collect { handle(it) }
            }
        }
        // H11: portrait unless the user allows rotation.
        lifecycleScope.launch {
            vm.settings.map { it.allowRotation }.distinctUntilChanged().collect { allow ->
                requestedOrientation = if (allow) ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    private fun handle(e: UiEvent) {
        when (e) {
            is UiEvent.Toast -> Toast.makeText(this, e.text, Toast.LENGTH_SHORT).show()
            is UiEvent.RequestBind -> {
                // Keep the same id: the dialog grants it, then we continue with it (W2).
                val i = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, e.appWidgetId)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, e.info.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, e.info.profile)
                try {
                    bindWidget.launch(i)
                } catch (t: Throwable) {
                    Log.w(TAG, "bind dialog unavailable", t)
                    vm.onBindResult(false)
                }
            }
            is UiEvent.RequestConfigure -> try {
                vm.widgetHost.startAppWidgetConfigureActivityForResult(
                    this, e.appWidgetId, 0, if (e.reconfigure) REQ_RECONFIGURE else REQ_CONFIGURE, null,
                )
            } catch (t: Throwable) {
                Log.w(TAG, "configure failed", t)
                if (!e.reconfigure) vm.onConfigureResult(true)
            }
        }
    }

    @Deprecated("Widget configuration still reports through onActivityResult")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        when (requestCode) {
            REQ_CONFIGURE -> vm.onConfigureResult(resultCode == RESULT_OK)
            REQ_RECONFIGURE -> Unit
            else -> super.onActivityResult(requestCode, resultCode, data)
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { vm.widgetHost.startListening() }.onFailure { Log.w(TAG, "widget host", it) }
    }

    override fun onStop() {
        super.onStop()
        runCatching { vm.widgetHost.stopListening() }
    }

    override fun onDestroy() {
        blur.detach()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        Updates.checkIfDue(cove)
    }

    override fun onPause() {
        super.onPause()
        resumed = false
    }

    /** H25: Home closes everything and returns to the default page. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            val alreadyOnTop = resumed && intent.flags and Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT == 0
            vm.onHomeIntent(alreadyOnTop)
        }
    }

    companion object {
        private const val TAG = "CoveHome"
        private const val REQ_CONFIGURE = 0x5C01
        private const val REQ_RECONFIGURE = 0x5C02
    }
}
