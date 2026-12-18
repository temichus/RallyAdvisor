package com.kazimirau.rallyadvisor.android.osmand

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.RemoteException
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import com.kazimirau.rallyadvisor.android.R
import com.kazimirau.rallyadvisor.android.RallyAdvisorApp
import com.kazimirau.rallyadvisor.android.TripMeterDisplay
import com.kazimirau.rallyadvisor.liaison.DistanceUnit
import com.kazimirau.rallyadvisor.liaison.OdometerReadout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.osmand.aidlapi.IOsmAndAidlInterface
import net.osmand.aidlapi.mapwidget.AMapWidget
import net.osmand.aidlapi.mapwidget.AddMapWidgetParams
import net.osmand.aidlapi.mapwidget.RemoveMapWidgetParams
import net.osmand.aidlapi.mapwidget.UpdateMapWidgetParams
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Shows the two trip meters as text widgets on the OsmAnd map, through OsmAnd's AIDL service. A tap on the Odometer 1
 * widget resets Odometer 1, as a tap on its card does.
 *
 * OsmAnd keeps a widget only in memory, so both are sent again every time its service connects, also after OsmAnd was
 * closed and started again. Binding to the service starts OsmAnd's process if it is not running.
 */
class OsmandWidgets(context: Context, private val resetOdometer1: () -> Unit) : TripMeterDisplay {
    private val context = context.applicationContext
    private val prefs by lazy { this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private val main = Handler(Looper.getMainLooper())

    /** A binder call waits for OsmAnd to answer, so the calls queue here, in order, off the main thread. */
    private val calls = Executors.newSingleThreadExecutor()

    private val icons = OdometerIcons(context)

    /** Travels in the tap intent of the widget and comes back in [OsmandResetActivity]; a tap from anyone else lacks it. */
    private val token = UUID.randomUUID().toString()

    /** One per installed OsmAnd, by package name. Main thread only, like everything below that is not marked otherwise. */
    private val links = mutableMapOf<String, Link>()
    private var readout: OdometerReadout? = null
    private var lastBindAttemptMs: Long? = null

    /** Whether the last look for each OsmAnd package found its service; only a change is logged. */
    private val known = mutableMapOf<String, Boolean>()

    /** The OsmAnd package whose permission dialog is open now. */
    private var asking: String? = null

    /** OsmAnd packages without a permission dialog (older versions): the rider allows RallyAdvisor in OsmAnd by hand. */
    private val withoutDialog = mutableSetOf<String>()

    private val _needsPermission = MutableStateFlow(false)
    override val needsPermission: StateFlow<Boolean> = _needsPermission.asStateFlow()

    override fun show(readout: OdometerReadout) {
        this.readout = readout
        bindMissing()
        links.values.forEach { it.push() }
    }

    override fun clear() {
        readout = null
        lastBindAttemptMs = null
        val old = links.values.toList()
        links.clear()
        old.forEach { it.removeAndUnbind() }
        updateNeedsPermission()
    }

    override fun askPermission(activity: Activity) {
        if (asking != null) return
        val link = links.values.firstOrNull { it.refused && canAsk(it.pack) } ?: return
        asking = link.pack
        updateNeedsPermission()
        activity.startActivity(Intent(activity, OsmandAccessActivity::class.java).putExtra(OsmandAccessActivity.EXTRA_PACKAGE, link.pack))
    }

    /** From [OsmandAccessActivity]. [shown] is false when this OsmAnd has no permission dialog (an older version). */
    internal fun onPermissionAnswered(pack: String, shown: Boolean) {
        Log.i(TAG, "permission dialog of $pack: ${if (shown) "answered" else "not available"}")
        asking = null
        if (shown) {
            prefs.edit().putBoolean(KEY_ASKED + pack, true).apply()
        } else if (withoutDialog.add(pack)) {
            Toast.makeText(context, R.string.osmand_allow_hint, Toast.LENGTH_LONG).show()
        }
        links[pack]?.retryNow()
        updateNeedsPermission()
    }

    /** From [OsmandResetActivity]: the rider tapped the Odometer 1 widget on the OsmAnd map. */
    internal fun onWidgetTapped(tapToken: String?) {
        if (tapToken == token) resetOdometer1() else Log.w(TAG, "a tap without the right token is ignored")
    }

    /** The dialog is shown once per OsmAnd package, ever; after a "no" the rider can still allow RallyAdvisor in OsmAnd. */
    private fun canAsk(pack: String) = pack !in withoutDialog && !prefs.getBoolean(KEY_ASKED + pack, false)

    private fun updateNeedsPermission() {
        _needsPermission.value = asking == null && links.values.any { it.refused && canAsk(it.pack) }
    }

    /** Binds to every installed OsmAnd that is not bound yet. A missing one is looked for again only after a while. */
    private fun bindMissing() {
        val missing = OSMAND_PACKAGES.filter { it !in links }
        if (missing.isEmpty()) return
        val now = SystemClock.elapsedRealtime()
        lastBindAttemptMs?.let { if (now - it < REBIND_MS) return }
        lastBindAttemptMs = now
        for (pack in missing) {
            val link = Link(pack)
            val found = try {
                context.bindService(Intent(SERVICE_ACTION).setPackage(pack), link, Context.BIND_AUTO_CREATE)
            } catch (e: SecurityException) {
                Log.w(TAG, "binding to $pack is not allowed", e)
                false
            }
            // Said once per package: the look is repeated for as long as the trip meters are on.
            if (found != known[pack]) Log.i(TAG, "bind to $pack: ${if (found) "service found" else "no service"}")
            known[pack] = found
            if (found) links[pack] = link else link.unbind()
        }
    }

    private fun widgets(readout: OdometerReadout): List<AMapWidget> {
        val unit = context.getString(
            if (readout.unit == DistanceUnit.Mi) R.string.osmand_widget_unit_mi else R.string.osmand_widget_unit_km,
        )
        val tap = Intent(context, OsmandResetActivity::class.java).putExtra(OsmandResetActivity.EXTRA_TOKEN, token)
        // The icons are RallyAdvisor's own "ODO 1" and "ODO 2" badges. The icon names are drawables of OsmAnd itself, for
        // an OsmAnd that cannot read the badges; one it does not have is simply not drawn.
        return listOf(
            AMapWidget(
                WIDGET_ODOMETER_1, "ic_action_obd_fuel_remaining", context.getString(R.string.osmand_widget_odometer_1),
                "widget_obd_fuel_remaining_day", "widget_obd_fuel_remaining_night", readout.odometer1, unit, 50, tap,
            ).withBadge(1),
            AMapWidget(
                WIDGET_ODOMETER_2, "ic_action_distance", context.getString(R.string.osmand_widget_odometer_2),
                "widget_trip_recording_day", "widget_trip_recording_night", readout.odometer2, unit, 51, null,
            ).withBadge(2),
        )
    }

    private fun AMapWidget.withBadge(number: Int) = apply {
        icons.uri(number)?.toString()?.let { setIconUris(null, it, it) }
    }

    /** The connection to one OsmAnd package. The callbacks of [ServiceConnection] arrive on the main thread. */
    private inner class Link(val pack: String) : ServiceConnection {
        private var api: IOsmAndAidlInterface? = null
        private var sending = false
        private var sendAgain = false
        private var retryAtMs = 0L

        /** What OsmAnd said to the last send: true, the widgets are in; false, it refused them; null, not known yet. */
        private var shown: Boolean? = null

        /** OsmAnd turned the widgets down: RallyAdvisor is not allowed in it (yet). */
        val refused get() = shown == false

        private val current get() = links[pack] === this

        override fun onServiceConnected(name: ComponentName, service: IBinder) {
            if (!current) return
            Log.i(TAG, "connected to $pack")
            api = IOsmAndAidlInterface.Stub.asInterface(service)
            shown = null
            icons.grantTo(pack)
            retryNow()
        }

        /** OsmAnd's process is gone and its widgets with it; the system connects again when OsmAnd is back. */
        override fun onServiceDisconnected(name: ComponentName) {
            Log.i(TAG, "disconnected from $pack")
            api = null
        }

        /** OsmAnd was updated, removed or force-stopped: this binding is dead for good, a new one is made. */
        override fun onBindingDied(name: ComponentName) = drop("binding died")

        override fun onNullBinding(name: ComponentName) = drop("no binder")

        private fun drop(why: String) {
            Log.i(TAG, "$pack: $why")
            if (!current) return
            links.remove(pack)
            lastBindAttemptMs = null
            api = null
            unbind()
            updateNeedsPermission()
            // The odometers of a rider who stands still do not change, so no [show] would look for OsmAnd again.
            main.postDelayed({ if (readout != null) bindMissing() }, REBIND_AFTER_LOSS_MS)
        }

        fun retryNow() {
            retryAtMs = 0L
            push()
        }

        /** Sends the latest readout. While one send is on its way the next waits and then carries the newest values. */
        fun push() {
            val api = api ?: return
            val readout = readout ?: return
            if (refused && SystemClock.elapsedRealtime() < retryAtMs) return
            if (sending) {
                sendAgain = true
                return
            }
            sending = true
            val widgets = widgets(readout)
            calls.execute {
                val result = send(api, widgets)
                main.post { onSent(result) }
            }
        }

        /** On the calls thread. True: both widgets are in OsmAnd. False: OsmAnd refused. Null: the call itself failed. */
        private fun send(api: IOsmAndAidlInterface, widgets: List<AMapWidget>): Boolean? = try {
            widgets.all { api.updateMapWidget(UpdateMapWidgetParams(it)) || api.addMapWidget(AddMapWidgetParams(it)) }
        } catch (e: RemoteException) {
            null   // OsmAnd died during the call; onServiceDisconnected follows
        } catch (e: RuntimeException) {
            Log.w(TAG, "$pack failed to take the widgets", e)
            null
        }

        private fun onSent(result: Boolean?) {
            sending = false
            if (result != null && result != shown) {
                Log.i(TAG, "$pack: ${if (result) "widgets shown" else "widgets refused, RallyAdvisor is not allowed in OsmAnd"}")
                shown = result
            }
            if (result == false) {
                // The rider may allow RallyAdvisor in OsmAnd's own settings at any time: offer the widgets again later.
                retryAtMs = SystemClock.elapsedRealtime() + REFUSED_RETRY_MS
                main.postDelayed({ if (current) push() }, REFUSED_RETRY_MS)
            }
            updateNeedsPermission()
            if (sendAgain) {
                sendAgain = false
                if (current) push()
            }
        }

        /** After [clear]: takes the widgets off the map, then lets go of OsmAnd. Queued behind any send still waiting. */
        fun removeAndUnbind() {
            val api = api
            this.api = null
            if (api == null) {
                unbind()
                return
            }
            calls.execute {
                try {
                    api.removeMapWidget(RemoveMapWidgetParams(WIDGET_ODOMETER_1))
                    api.removeMapWidget(RemoveMapWidgetParams(WIDGET_ODOMETER_2))
                } catch (e: RemoteException) {
                    // OsmAnd is gone, and the widgets with it
                } catch (e: RuntimeException) {
                    Log.w(TAG, "$pack failed to remove the widgets", e)
                }
                main.post { unbind() }
            }
        }

        fun unbind() {
            try {
                context.unbindService(this)
            } catch (e: IllegalArgumentException) {
                // was never registered
            }
        }
    }

    private companion object {
        const val TAG = "OsmandWidgets"
        const val SERVICE_ACTION = "net.osmand.aidl.OsmandAidlServiceV2"

        /** OsmAnd+, OsmAnd (free) and the nightly build. */
        val OSMAND_PACKAGES = listOf("net.osmand.plus", "net.osmand", "net.osmand.dev")

        const val WIDGET_ODOMETER_1 = "rallyadvisor_odometer_1"
        const val WIDGET_ODOMETER_2 = "rallyadvisor_odometer_2"

        /** How long a missing OsmAnd is left alone before looking for it again. */
        const val REBIND_MS = 30_000L

        /** How long after a binding died OsmAnd is looked for again. */
        const val REBIND_AFTER_LOSS_MS = 5_000L

        /** How long a refusal stands before the widgets are offered again. */
        const val REFUSED_RETRY_MS = 15_000L

        const val PREFS = "osmand_widgets"
        const val KEY_ASKED = "asked_"
    }
}

/** How the two activities of this package find the [OsmandWidgets] of the process: the application owns the only one. */
internal val Activity.osmandWidgets: OsmandWidgets?
    get() = (application as? RallyAdvisorApp)?.tripMeterDisplay as? OsmandWidgets
