package com.fantasticefive.calma.feature.student

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGreetingTest {
    @Test fun periodsUseDeviceLocalTime() {
        val midnight = LocalDateTime.of(2027, 1, 1, 0, 0)
        for ((hour, period) in listOf(0 to "malam", 4 to "malam", 5 to "pagi", 10 to "pagi",
                11 to "siang", 14 to "siang", 15 to "sore", 17 to "sore", 18 to "malam", 23 to "malam")) {
            assertEquals("Selamat $period, Sari.", homeGreeting(midnight.withHour(hour), " Sari "))
        }
        assertEquals("Selamat malam.", homeGreeting(midnight, null))
        assertEquals("Selamat malam.", homeGreeting(midnight, " "))
        assertEquals("Jumat, 1 Januari", homeDate(midnight))
        assertEquals("Kamis, 31 Desember", homeDate(midnight.minusMinutes(1)))
    }
}
