package com.kazimirau.rallyadvisor.android.osmand

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle

/**
 * Opens OsmAnd's own dialog in which the rider allows RallyAdvisor to put widgets on the map, and waits for the answer.
 * OsmAnd tells who is asking from `startActivityForResult`, so an activity has to ask; this one is see-through and only
 * lives while the dialog is open. An OsmAnd without the dialog (an older version) is reported as "not shown".
 */
class OsmandAccessActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return   // recreated under the dialog: its answer still arrives here
        val request = Intent(ACTION_REQUEST_PERMISSIONS)
            .setPackage(intent.getStringExtra(EXTRA_PACKAGE))
            .putExtra(EXTRA_GROUPS, arrayOf(GROUP_MAP))
        try {
            startActivityForResult(request, REQUEST_CODE)
        } catch (e: ActivityNotFoundException) {
            answered(shown = false)
        } catch (e: SecurityException) {
            answered(shown = false)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        // Allowed or not, the widgets are simply offered to OsmAnd again; its answer to that is what counts.
        if (requestCode == REQUEST_CODE) answered(shown = true)
    }

    private fun answered(shown: Boolean) {
        intent.getStringExtra(EXTRA_PACKAGE)?.let { osmandWidgets?.onPermissionAnswered(it, shown) }
        finish()
    }

    internal companion object {
        const val EXTRA_PACKAGE = "osmand_package"

        // The names OsmAnd's AidlPermissionRequestActivity listens to.
        private const val ACTION_REQUEST_PERMISSIONS = "net.osmand.aidl.REQUEST_PERMISSIONS"
        private const val EXTRA_GROUPS = "groups"
        private const val GROUP_MAP = "map"
        private const val REQUEST_CODE = 1
    }
}
