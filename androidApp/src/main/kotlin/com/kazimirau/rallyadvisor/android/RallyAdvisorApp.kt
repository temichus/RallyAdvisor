package com.kazimirau.rallyadvisor.android

import android.app.Application
import com.kazimirau.rallyadvisor.android.osmand.OsmandWidgets
import com.kazimirau.rallyadvisor.app.AppNavigator
import com.kazimirau.rallyadvisor.liaison.DistanceTracker
import com.kazimirau.rallyadvisor.liaison.LiaisonModel
import com.kazimirau.rallyadvisor.recce.MonotonicClock
import com.kazimirau.rallyadvisor.recce.RecceViewModel
import com.kazimirau.rallyadvisor.recce.ZeroReference
import kotlinx.coroutines.MainScope

/**
 * Owns the objects that must outlive the activity: the navigator, the Liaison model the GPS service feeds and the Recce
 * view model (built here, like `IosApp.recce` on iOS, so an activity recreation keeps it).
 */
class RallyAdvisorApp : Application() {
    private val gpsPrefs by lazy { getSharedPreferences(GPS_PERMISSION_PREFS, MODE_PRIVATE) }

    /** A location permission request was launched at some time, also in an earlier process. Wrong-typed values read as false. */
    var gpsPermissionAsked: Boolean
        get() = gpsPrefs.all[KEY_ASKED] as? Boolean ?: false
        set(value) = gpsPrefs.edit().putBoolean(KEY_ASKED, value).apply()

    /** The system no longer shows the permission dialog ("don't ask again"); persisted so a later process still knows. */
    var gpsPermissionPermanentlyDenied: Boolean
        get() = gpsPrefs.all[KEY_PERMANENTLY_DENIED] as? Boolean ?: false
        set(value) = gpsPrefs.edit().putBoolean(KEY_PERMANENTLY_DENIED, value).apply()

    val navigator: AppNavigator by lazy { AppNavigator(SharedPrefsAppSettingsStorage(this)) }

    val liaisonModel: LiaisonModel by lazy {
        LiaisonModel(
            storage = SharedPrefsLiaisonStorage(this),
            wallClock = AndroidWallClock,
            monotonic = MonotonicClock,
            tracker = DistanceTracker(),
        )
    }

    val recce: RecceViewModel by lazy {
        RecceViewModel(
            source = AndroidOrientationSource(this),
            zero = ZeroReference(SharedPrefsZeroStorage(this)),
            configStorage = SharedPrefsGradeConfigStorage(this),
            libraryStorage = SharedPrefsScaleLibraryStorage(this),
            settingsStorage = SharedPrefsRecceSettingsStorage(this),
            migratedScaleName = getString(R.string.migrated_scale_name),
            clock = MonotonicClock,
        )
    }

    /** Where the trip meters are shown outside the app: as widgets on the OsmAnd map. A tap there resets Odometer 1. */
    val tripMeterDisplay: TripMeterDisplay by lazy { OsmandWidgets(this, resetOdometer1 = { liaisonModel.tapReset() }) }

    override fun onCreate() {
        super.onCreate()
        // For the whole life of the process: the GPS service, not the activity, decides when there is something to show.
        MainScope().feedTripMeters(liaisonModel, navigator, tripMeterDisplay)
    }

    private companion object {
        const val GPS_PERMISSION_PREFS = "gps_permission"
        const val KEY_ASKED = "asked_ever"
        const val KEY_PERMANENTLY_DENIED = "permanently_denied"
    }
}
