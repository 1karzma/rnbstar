package com.onek.rnbstar

import com.onek.rnbstar.notifications.DailySongNotificationScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class DailyNotificationSchedulerTest {
    private val eat = ZoneId.of("Africa/Dar_es_Salaam")

    @Test
    fun detectsWeekdaysOnly() {
        assertTrue(DailySongNotificationScheduler.isWeekday(DayOfWeek.MONDAY))
        assertTrue(DailySongNotificationScheduler.isWeekday(DayOfWeek.WEDNESDAY))
        assertTrue(DailySongNotificationScheduler.isWeekday(DayOfWeek.FRIDAY))
        assertFalse(DailySongNotificationScheduler.isWeekday(DayOfWeek.SATURDAY))
        assertFalse(DailySongNotificationScheduler.isWeekday(DayOfWeek.SUNDAY))
    }

    @Test
    fun schedulesSameDayBefore1500EatOnWeekday() {
        // Mon 2027-01-04 09:30 EAT -> Mon 2027-01-04 15:00 EAT
        val now = ZonedDateTime.of(2027, 1, 4, 9, 30, 0, 0, eat)
        val next = DailySongNotificationScheduler.computeNextTriggerEat(now, alreadyNotifiedToday = false)
        assertEquals(LocalDate.of(2027, 1, 4), next.toLocalDate())
        assertEquals(15, next.hour)
        assertEquals(0, next.minute)
    }

    @Test
    fun advancesFridayAfter1500AndWeekendsToMonday1500Eat() {
        // Fri 2027-01-01 15:01 EAT -> Mon 2027-01-04 15:00 EAT
        val friAfter = ZonedDateTime.of(2027, 1, 1, 15, 1, 0, 0, eat)
        val fromFri = DailySongNotificationScheduler.computeNextTriggerEat(friAfter, alreadyNotifiedToday = false)
        assertEquals(LocalDate.of(2027, 1, 4), fromFri.toLocalDate())
        assertEquals(DayOfWeek.MONDAY, fromFri.dayOfWeek)
        assertEquals(15, fromFri.hour)

        // Sat 2027-01-02 10:00 EAT -> Mon 2027-01-04 15:00 EAT
        val satMorning = ZonedDateTime.of(2027, 1, 2, 10, 0, 0, 0, eat)
        val fromSat = DailySongNotificationScheduler.computeNextTriggerEat(satMorning, alreadyNotifiedToday = false)
        assertEquals(LocalDate.of(2027, 1, 4), fromSat.toLocalDate())

        // Sun 2027-01-03 18:00 EAT -> Mon 2027-01-04 15:00 EAT
        val sunEvening = ZonedDateTime.of(2027, 1, 3, 18, 0, 0, 0, eat)
        val fromSun = DailySongNotificationScheduler.computeNextTriggerEat(sunEvening, alreadyNotifiedToday = false)
        assertEquals(LocalDate.of(2027, 1, 4), fromSun.toLocalDate())
    }

    @Test
    fun enforcesMaxOnePerDayAndRespectsTimezoneAndDisabledState() {
        // 12:00 UTC == 15:00 EAT on Monday 2027-01-04
        val utcNoonMonday = ZonedDateTime.of(2027, 1, 4, 12, 0, 0, 0, ZoneId.of("UTC"))
        assertTrue(DailySongNotificationScheduler.shouldNotifyNow(utcNoonMonday, null, enabled = true))
        assertFalse(DailySongNotificationScheduler.shouldNotifyNow(utcNoonMonday, "2027-01-04", enabled = true))
        assertFalse(DailySongNotificationScheduler.shouldNotifyNow(utcNoonMonday, null, enabled = false))

        // 11:00 UTC == 14:00 EAT (too early)
        val utcEarly = ZonedDateTime.of(2027, 1, 4, 11, 0, 0, 0, ZoneId.of("UTC"))
        assertFalse(DailySongNotificationScheduler.shouldNotifyNow(utcEarly, null, enabled = true))

        // Saturday 15:00 EAT (weekend blocked)
        val satAt3 = ZonedDateTime.of(2027, 1, 2, 15, 0, 0, 0, eat)
        assertFalse(DailySongNotificationScheduler.shouldNotifyNow(satAt3, null, enabled = true))

        // Already notified Monday -> next is Tuesday 15:00 EAT
        val monMorning = ZonedDateTime.of(2027, 1, 4, 10, 0, 0, 0, eat)
        val next = DailySongNotificationScheduler.computeNextTriggerEat(monMorning, alreadyNotifiedToday = true)
        assertEquals(LocalDate.of(2027, 1, 5), next.toLocalDate())
    }
}
