package com.kazimirau.rallyadvisor.android.osmand

import android.app.Activity
import android.os.Bundle

/**
 * What a tap on the Odometer 1 widget starts. OsmAnd can only start an activity on a tap, so this one draws nothing,
 * passes the tap on and is gone at once; with its own empty task affinity it does not bring RallyAdvisor's screen in
 * front of the map.
 */
class OsmandResetActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreation is not a new tap.
        if (savedInstanceState == null) osmandWidgets?.onWidgetTapped(intent?.getStringExtra(EXTRA_TOKEN))
        finish()   // Theme.NoDisplay: must be finished before onResume
    }

    internal companion object {
        const val EXTRA_TOKEN = "token"
    }
}
