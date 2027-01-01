package com.igold.app.data

import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals

/**
 * 市场状态判定回归：节假日休市优先、行情滞后兜底、时段窗兜底。
 * 2027-01-01 元旦国际盘休市期间，旧逻辑只看星期时段窗会误显「交易中」，这里盯住。
 */
class QuoteStatusTest {

    private fun millis(year: Int, month: Int, day: Int, h: Int, mi: Int): Long {
        val c = Calendar.getInstance(TimeZone.getTimeZone("Asia/Shanghai"))
        c.set(year, month - 1, day, h, mi, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private fun quote(hours: TradingHours, time: String, date: String, market: Market) = Quote(
        "test", "测试品种", "T", market, "🥇", PriceUnit.USD_OZ,
        100.0, 99.0, 99.5, 101.0, 98.5, time, date, "测试", hours
    )

    @Test
    fun newYearHolidayInternational() {
        val q = quote(TradingHours.INTERNATIONAL, "15:00:00", "2027-01-01", Market.SPOT)
        val now = millis(2027, 1, 1, 15, 0)
        assertEquals(MarketState.HOLIDAY, q.state(now))
    }

    @Test
    fun openWhenFreshAndInWindow() {
        val q = quote(TradingHours.INTERNATIONAL, "10:00:30", "2026-12-10", Market.SPOT)
        val now = millis(2026, 12, 10, 10, 1)
        assertEquals(MarketState.OPEN, q.state(now))
    }

    @Test
    fun staleInternationalAfter30Minutes() {
        val q = quote(TradingHours.INTERNATIONAL, "10:00:30", "2026-12-10", Market.SPOT)
        val now = millis(2026, 12, 10, 10, 40)
        assertEquals(MarketState.STALE, q.state(now))
    }

    @Test
    fun closedOutsideWindowWithFreshQuote() {
        // 周六 07:00 已过 06:00 收盘，且不是节假日
        val q = quote(TradingHours.INTERNATIONAL, "07:00:00", "2026-12-12", Market.SPOT)
        val now = millis(2026, 12, 12, 7, 0)
        assertEquals(MarketState.CLOSED, q.state(now))
    }

    @Test
    fun staleDomesticAfter20Minutes() {
        val q = quote(TradingHours.SHFE, "10:00:00", "2026-12-10", Market.CHINA)
        val now = millis(2026, 12, 10, 10, 30)
        assertEquals(MarketState.STALE, q.state(now))
    }

    @Test
    fun domesticNationalDayHoliday() {
        val q = quote(TradingHours.SHFE, "10:00:00", "2027-10-01", Market.CHINA)
        val now = millis(2027, 10, 1, 10, 0)
        assertEquals(MarketState.HOLIDAY, q.state(now))
    }
}
