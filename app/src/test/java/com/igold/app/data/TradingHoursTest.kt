package com.igold.app.data

import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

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