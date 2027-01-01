package com.igold.app.data

import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals

class TradingHoursTest {

    private fun cal(millis: Long): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone("Asia/Shanghai")).apply { timeInMillis = millis }

    private fun at(h: Int, m: Int): Long {
        val c = Calendar.getInstance(TimeZone.getTimeZone("Asia/Shanghai"))
        c.set(2026, Calendar.DECEMBER, 10, h, m, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    @Test
    fun holidays() {
        // 2027-01-01 周五元旦：国际盘与国内盘均休市
        val newYear = cal(millis(2027, 1, 1, 15, 0))
        assertTrue(TradingHours.INTERNATIONAL.isHoliday(newYear))
        assertFalse(TradingHours.INTERNATIONAL.isOpen(newYear))
        assertEquals("休市", TradingHours.INTERNATIONAL.statusText(newYear))
        assertTrue(TradingHours.SHFE.isHoliday(newYear))

        // 2027-10-01 国庆：国内盘休市，国际盘正常
        val national = cal(millis(2027, 10, 1, 10, 0))
        assertTrue(TradingHours.SHFE.isHoliday(national))
        assertFalse(TradingHours.SHFE.isOpen(national))
        assertFalse(TradingHours.INTERNATIONAL.isHoliday(national))

        // 普通工作日不命中节假日
        val normal = cal(at(10, 0))
        assertFalse(TradingHours.INTERNATIONAL.isHoliday(normal))
    }

    private fun millis(year: Int, month: Int, day: Int, h: Int, mi: Int): Long {
        val c = Calendar.getInstance(TimeZone.getTimeZone("Asia/Shanghai"))
        c.set(year, month - 1, day, h, mi, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    @Test
    fun printAll() {
        for (hm in listOf(0 to 30, 3 to 0, 9 to 4, 11 to 0, 15 to 30, 20 to 0, 22 to 0)) {
            val c = cal(at(hm.first, hm.second))
            println("---- ${hm.first}:${hm.second} tz=${TimeZone.getDefault().id}")
            println("INTL  ${TradingHours.INTERNATIONAL.sessionText(c)}  open=${TradingHours.INTERNATIONAL.isOpen(c)}")
            println("SHFE  ${TradingHours.SHFE.sessionText(c)}  open=${TradingHours.SHFE.isOpen(c)}")
            println("SGE   ${TradingHours.SGE_TD.sessionText(c)}  open=${TradingHours.SGE_TD.isOpen(c)}")
            println("SPOT  ${TradingHours.SGE_SPOT.sessionText(c)}  open=${TradingHours.SGE_SPOT.isOpen(c)}")
            println("CNH   ${TradingHours.CNH.sessionText(c)}  open=${TradingHours.CNH.isOpen(c)}")
        }
    }
}
