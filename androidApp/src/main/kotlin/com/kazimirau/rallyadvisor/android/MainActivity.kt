package com.kazimirau.rallyadvisor.android

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.kazimirau.rallyadvisor.app.AppMode
import com.kazimirau.rallyadvisor.app.AppRoot
import com.kazimirau.rallyadvisor.app.activeMode
import com.kazimirau.rallyadvisor.app.requiresPortrait
import com.kazimirau.rallyadvisor.app.volumeKeyResetsOdometer
import com.kazimirau.rallyadvisor.app.volumeKeysSetStraight
import com.kazimirau.rallyadvisor.recce.MonotonicClock
import com.kazimirau.rallyadvisor.recce.RecceViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val app by lazy { application as RallyAdvisorApp }
    private val recce: RecceViewModel get() = app.recce
    private lateinit var controller: LiaisonController

    /** True while either Recce settings screen (the Recce settings or the grade settings) is showing; the volume keys do nothing special there. */
    @Volatile
    private var recceSettingsOpen = false

    /** True while the Liaison settings screen is showing; the volume keys keep changing the volume there. */
    @Volatile
    private var liaisonSettingsOpen = false

    private fun volumeKeyActsAsResetOdometer(keyCode: Int): Boolean =
        (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
            app.navigator.let {
                it.screen.value.volumeKeyResetsOdometer(liaisonSettingsOpen) && it.volumeKeyResets.value
            }

    private fun volumeKeyActsAsSetStraight(keyCode: Int): Boolean =
        (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) &&
            app.navigator.screen.value.volumeKeysSetStraight(recceSettingsOpen) &&
            recce.settings.value.volumeKeysSetStraight

    /**
     * On the Recce screen the volume keys are "Set straight" (one press, not a held key) and do not change the volume,
     * but only while the "Volume buttons set straight" setting is on and no settings screen is showing.
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (volumeKeyActsAsSetStraight(keyCode)) {
            if (event.repeatCount == 0) recce.setStraight()
            return true
        }
        if (volumeKeyActsAsResetOdometer(keyCode)) {
            // One press, not a held key. With an editor open tapReset() does nothing, but the key is still taken.
            if (event.repeatCount == 0) app.liaisonModel.tapReset()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        if (volumeKeyActsAsSetStraight(keyCode) || volumeKeyActsAsResetOdometer(keyCode)) true else super.onKeyUp(keyCode, event)

    /** Close app: stop the location service (not a remembered user Stop), save the distance, remove the task. */
    private fun closeApp() {
        app.navigator.exitRequested()   // the next launch is a cold one, even if the process stays alive
        controller.stop()
        // LiaisonService.onDestroy flushes too; this explicit flush is deliberate (the service may not be running).
        app.liaisonModel.flush()
        finishAndRemoveTask()
    }

    override fun onStop() {
        super.onStop()
        // The user may not come back soon: write the unsaved distance now.
        app.liaisonModel.flush()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val navigator = app.navigator
        controller = LiaisonController(this, app.liaisonModel)
        // The process may outlive the activity: a fresh launch re-evaluates the start screen, a recreation does not.
        if (savedInstanceState == null) navigator.onLaunch()

        // Recce stays upright on the wheel; every other screen follows the phone. No repeatOnLifecycle: also requested at creation.
        lifecycleScope.launch {
            navigator.screen.map { it.requiresPortrait() }.distinctUntilChanged().collect { portrait ->
                requestedOrientation =
                    if (portrait) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }

        // Recce's sensors run only while Recce is the active mode (and the activity is started).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                navigator.screen.map { it.activeMode == AppMode.Recce }.distinctUntilChanged()
                    .collectLatest { active -> if (active) recce.run() }
            }
        }

        // GPS tracking runs while Liaison is the active mode and survives minimising (the service keeps going).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                navigator.screen.map { it.activeMode == AppMode.Liaison }.distinctUntilChanged().collect { active ->
                    if (active) {
                        controller.ensureRunning()
                    } else {
                        app.liaisonModel.clearUserStop()
                        controller.stop()
                    }
                }
            }
        }

        // The screen stays on in Recce always, and in Liaison when the setting is on.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(navigator.screen, navigator.keepScreenOn) { screen, keepOn ->
                    when (screen.activeMode) {
                        AppMode.Recce -> true
                        AppMode.Liaison -> keepOn
                        null -> false
                    }
                }.collect { on ->
                    if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }

        // The other app refused the trip meters: ask the rider to allow them there, while this screen is in front.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                app.tripMeterDisplay.needsPermission.collect { needed ->
                    if (needed) app.tripMeterDisplay.askPermission(this@MainActivity)
                }
            }
        }

        setContent {
            AppRoot(
                navigator = navigator,
                recce = recce,
                liaison = app.liaisonModel,
                wallClock = AndroidWallClock,
                monotonic = MonotonicClock,
                appVersion = BuildConfig.VERSION_NAME,
                onStartGps = controller::userStart,
                onStopGps = controller::userStop,
                onCloseApp = ::closeApp,
                backHandler = { enabled, onBack -> BackHandler(enabled = enabled, onBack = onBack) },
                onRecceSettingsOpenChange = { recceSettingsOpen = it },
                onLiaisonSettingsOpenChange = { liaisonSettingsOpen = it },
            )
        }
    }
}
