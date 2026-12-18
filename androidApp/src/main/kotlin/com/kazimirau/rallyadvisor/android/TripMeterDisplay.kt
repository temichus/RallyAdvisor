package com.kazimirau.rallyadvisor.android

import android.app.Activity
import com.kazimirau.rallyadvisor.app.AppNavigator
import com.kazimirau.rallyadvisor.liaison.DistanceUnit
import com.kazimirau.rallyadvisor.liaison.LiaisonModel
import com.kazimirau.rallyadvisor.liaison.OdometerReadout
import com.kazimirau.rallyadvisor.liaison.odometerReadout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * A place outside RallyAdvisor's own screen that shows the two trip meters, such as widgets on the map of another app.
 * Every call comes from the main thread. This interface is all the rest of the app knows about such a place.
 */
interface TripMeterDisplay {
    /** Show these values, in place of whatever was shown before. */
    fun show(readout: OdometerReadout)

    /** Tracking stopped: take the trip meters off the outside screen. */
    fun clear()

    /** True while the other app refuses the trip meters until the rider allows them there. */
    val needsPermission: StateFlow<Boolean>

    /** Asks the rider for that permission, at most once; only a visible activity can. Does nothing when not needed. */
    fun askPermission(activity: Activity)
}

/** Keeps [display] showing the trip meters while GPS tracking runs, in the unit set in the app, and clears it after. */
fun CoroutineScope.feedTripMeters(model: LiaisonModel, navigator: AppNavigator, display: TripMeterDisplay): Job = launch {
    combine(model.state, navigator.useMiles) { state, miles ->
        state.odometerReadout(if (miles) DistanceUnit.Mi else DistanceUnit.Km)
    }.distinctUntilChanged().collect { readout ->
        if (readout != null) display.show(readout) else display.clear()
    }
}
