package com.kazimirau.rallyadvisor.liaison

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OdometerReadoutTest {
    private val tracking = LiaisonUiState(
        odometer1 = Odometer.fromHundredths(1_234),
        odometer2 = Odometer.fromHundredths(56_789),
        tracking = true,
    )

    @Test
    fun whileTrackingBothOdometersReadAsOnTheScreen() {
        assertEquals(OdometerReadout("12.34", "567.89", DistanceUnit.Km), tracking.odometerReadout(DistanceUnit.Km))
    }

    @Test
    fun theUnitSettingIsApplied() {
        val oneMile = tracking.copy(odometer1 = Odometer(1_609_344), odometer2 = Odometer(1_000_000))
        assertEquals(OdometerReadout("1.00", "0.62", DistanceUnit.Mi), oneMile.odometerReadout(DistanceUnit.Mi))
    }

    @Test
    fun thereIsNothingToShowWhileNotTracking() {
        assertNull(tracking.copy(tracking = false).odometerReadout(DistanceUnit.Km))
    }

    @Test
    fun aStepTooSmallToChangeTheDigitsGivesAnEqualReadout() {
        val before = tracking.odometerReadout(DistanceUnit.Km)
        val after = tracking.copy(
            odometer1 = tracking.odometer1.add(4_000),   // 4 m: under one hundredth of a km
            odometer2 = tracking.odometer2.add(4_000),
            speedMps = 12.0,
        ).odometerReadout(DistanceUnit.Km)
        assertEquals(before, after)
    }
}
