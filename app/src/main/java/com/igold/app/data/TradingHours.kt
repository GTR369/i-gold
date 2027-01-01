package com.igold.app.data

import java.util.Calendar

/**
 * 交易时段。用「周内每天的可交易分钟区间」精确表达，跨零点区间直接拆成两天。
 */
data class TradingHours(
    val display: String,
    val week: Map<Int, List<Pair<Int, Int>>>,
    val region: MarketRegion,
    val note: String = ""
) {
    fun isHoliday(cal: Calendar): Boolean = MarketCalendar.isHoliday(region, cal)

    private fun inWindow(cal: Calendar): Boolean {
        val day = cal.get(Calendar.DAY_OF_WEEK)
        val minute = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val windows = week[day] ?: return false
        return windows.any { minute >= it.first && minute < it.second }
    }

    /** 节假日休市优先于时段判断 */
    fun isOpen(cal: Calendar): Boolean = !isHoliday(cal) && inWindow(cal)

    /** 徽标文案：休市 / 交易中 / 已停盘 */
    fun statusText(cal: Calendar): String = when {
        isHoliday(cal) -> "休市"
        inWindow(cal) -> "交易中"
        else -> "已停盘"
    }

    /**
     * 当前（或下一场）交易的具体开盘 / 停盘时间，例如
     * 「今日 10:30 开盘 · 今日 11:30 停盘」「下一场：周一 09:00 开盘 · 10:15 停盘」
     */
    fun sessionText(cal: Calendar): String {
        if (isHoliday(cal)) return "今日休市"
        val now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val windows = mergedWindows(cal)
        if (windows.isEmpty()) return "长期休市"
        val target = windows.firstOrNull { it.second > now }
            ?: return "今日已收盘，明日再看"
        val openLabel = dayLabel(cal, target.first)
        val closeLabel = dayLabel(cal, target.second)
        val body = "$openLabel ${hhmm(target.first)} 开盘 · $closeLabel ${hhmm(target.second)} 停盘"
        return if (target.first <= now && now < target.second) body else "下一场：$body"
    }

    /** 把相邻窗口合并（例如 24:00 接次日 00:00），并展开为「今天起 ±1 天」的绝对分钟 */
    private fun mergedWindows(cal: Calendar): List<Pair<Int, Int>> {
        val today = cal.get(Calendar.DAY_OF_WEEK)
        val raw = ArrayList<Pair<Int, Int>>()
        for (from in -1..8) {
            val dow = ((today - 1 + from) % 7 + 7) % 7 + 1
            val base = from * 1440
            week[dow]?.forEach { raw.add((base + it.first) to (base + it.second)) }
        }
        if (raw.isEmpty()) return emptyList()
        raw.sortBy { it.first }
        val out = ArrayList<Pair<Int, Int>>()
        for (w in raw) {
            val last = out.lastOrNull()
            if (last != null && w.first <= last.second) {
                out[out.lastIndex] = last.first to maxOf(last.second, w.second)
            } else {
                out.add(w)
            }
        }
        return out
    }

    private val WEEK_CN = arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")

    private fun dayLabel(cal: Calendar, absMinute: Int): String {
        val offset = Math.floorDiv(absMinute, 1440)
        return when {
            offset <= -1 -> "昨日"
            offset == 0 -> "今日"
            offset == 1 -> "次日"
            else -> {
                val c = cal.clone() as Calendar
                c.add(Calendar.DAY_OF_MONTH, offset)
                WEEK_CN[c.get(Calendar.DAY_OF_WEEK) - 1]
            }
        }
    }

    private fun hhmm(m: Int): String {
        val v = ((m % 1440) + 1440) % 1440
        return String.format(java.util.Locale.US, "%02d:%02d", v / 60, v % 60)
    }

    companion object {
        private const val MON = Calendar.MONDAY
        private const val TUE = Calendar.TUESDAY
        private const val WED = Calendar.WEDNESDAY
        private const val THU = Calendar.THURSDAY
        private const val FRI = Calendar.FRIDAY
        private const val SAT = Calendar.SATURDAY
        private const val SUN = Calendar.SUNDAY

        private fun hm(h: Int, m: Int = 0) = h * 60 + m

        /** 国际盘：周一 07:00 开盘 → 周六 06:00 收盘（北京时间，夏令时顺延一小时） */
        val INTERNATIONAL = TradingHours(
            display = "周一 07:00 – 周六 06:00（连续交易）",
            week = mapOf(
                MON to listOf(hm(7) to hm(24)),
                TUE to listOf(hm(0) to hm(6), hm(7) to hm(24)),
                WED to listOf(hm(0) to hm(6), hm(7) to hm(24)),
                THU to listOf(hm(0) to hm(6), hm(7) to hm(24)),
                FRI to listOf(hm(0) to hm(6), hm(7) to hm(24)),
                SAT to listOf(hm(0) to hm(6))
            ),
            region = MarketRegion.INTERNATIONAL,
            note = "美盘夏令时提前 1 小时"
        )

        /** 上海期货交易所 沪金：日盘 + 夜盘 */
        val SHFE = TradingHours(
            display = "09:00–10:15 · 10:30–11:30 · 13:30–15:00 · 夜盘 21:00–次日 02:30",
            week = domesticWeek(
                listOf(hm(9) to hm(10, 15), hm(10, 30) to hm(11, 30), hm(13, 30) to hm(15)),
                listOf(hm(21) to hm(24)),
                listOf(hm(0) to hm(2, 30))
            ),
            region = MarketRegion.DOMESTIC,
            note = "周一至周五，法定节假日休市"
        )

        /** 上海黄金交易所 黄金 T+D：日盘 + 夜盘 */
        val SGE_TD = TradingHours(
            display = "09:00–11:30 · 13:30–15:30 · 夜盘 20:00–次日 02:30",
            week = domesticWeek(
                listOf(hm(9) to hm(11, 30), hm(13, 30) to hm(15, 30)),
                listOf(hm(20) to hm(24)),
                listOf(hm(0) to hm(2, 30))
            ),
            region = MarketRegion.DOMESTIC,
            note = "周一至周五，法定节假日休市"
        )

        /** 上海黄金交易所 沪金 99.99：仅日盘 */
        val SGE_SPOT = TradingHours(
            display = "09:00–11:30 · 13:30–15:30",
            week = domesticWeek(
                listOf(hm(9) to hm(11, 30), hm(13, 30) to hm(15, 30)),
                emptyList(),
                emptyList()
            ),
            region = MarketRegion.DOMESTIC,
            note = "周一至周五，法定节假日休市"
        )

        /** 在岸人民币即期 */
        val CNH = TradingHours(
            display = "09:30–23:30（周一至周五）",
            week = mapOf(
                MON to listOf(hm(9, 30) to hm(23, 30)),
                TUE to listOf(hm(9, 30) to hm(23, 30)),
                WED to listOf(hm(9, 30) to hm(23, 30)),
                THU to listOf(hm(9, 30) to hm(23, 30)),
                FRI to listOf(hm(9, 30) to hm(23, 30))
            ),
            region = MarketRegion.DOMESTIC,
            note = "周末休市"
        )

        /** 银行间外汇（本 App 的汇率卡片跟随在岸报价） */
        val FX = CNH

        private fun domesticWeek(
            day: List<Pair<Int, Int>>,
            nightEvening: List<Pair<Int, Int>>,
            nightMorning: List<Pair<Int, Int>>
        ): Map<Int, List<Pair<Int, Int>>> {
            val map = HashMap<Int, MutableList<Pair<Int, Int>>>()
            fun add(d: Int, list: List<Pair<Int, Int>>) {
                if (list.isEmpty()) return
                map.getOrPut(d) { mutableListOf() }.addAll(list)
            }
            for (d in listOf(MON, TUE, WED, THU, FRI)) {
                add(d, day)
                add(d, nightEvening)
            }
            // 夜盘延续到次日凌晨：周二至周六 00:00–02:30
            for (d in listOf(TUE, WED, THU, FRI, SAT)) {
                add(d, nightMorning)
            }
            return map
        }
    }
}
