package com.kazimirau.rallyadvisor.liaison

/**
 * The two trip meters as text, for a display outside the app's own screen (a widget in a map app). Two readouts are
 * equal while the digits are, so a display that skips equal values is redrawn once per hundredth, not once per GPS fix.
 */
data class OdometerReadout(val odometer1: String, val odometer2: String, val unit: DistanceUnit)

/** What an outside display shows: the trip meters in [unit] while tracking, null (nothing) while GPS is off. */
fun LiaisonUiState.odometerReadout(unit: DistanceUnit): OdometerReadout? =
    if (tracking) OdometerReadout(odometer1.display(unit), odometer2.display(unit), unit) else null
