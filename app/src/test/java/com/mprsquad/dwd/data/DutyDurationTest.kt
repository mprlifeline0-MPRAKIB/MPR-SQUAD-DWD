package com.mprsquad.dwd.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DutyDurationTest {
    @Test fun sameDayShiftCalculatesMinutes() {
        assertEquals(480, calculateDutyMinutes("9:00", "17:00"))
    }

    @Test fun overnightShiftCalculatesAcrossMidnight() {
        assertEquals(240, calculateDutyMinutes("22:00", "2:00"))
    }

    @Test fun equalStartAndEndIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            calculateDutyMinutes("9:00", "9:00")
        }
    }
}
