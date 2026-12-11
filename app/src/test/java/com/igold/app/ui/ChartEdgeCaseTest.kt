package com.igold.app.ui

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.igold.app.data.ChartRange
import com.igold.app.data.ChartPoint
import com.igold.app.data.Market
import com.igold.app.data.MarketSnapshot
import com.igold.app.data.PriceUnit
import com.igold.app.data.Quote
import com.igold.app.data.TradingHours
import org.junit.Rule
import org.junit.Test

/**
 * 图表边界数据回归测试：
 * 空序列、单点、两点、整段全平（秒时常见，同一秒价格没变）、含 0 值、180 点实时段。
 * 全平序列曾因 indexOf 取到 -1 而闪退，这里长期盯住。
 */
class ChartEdgeCaseTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.Light.NoActionBar"
    )

    private fun snap(): MarketSnapshot {
        val q = Quote(
            "hf_XAU", "伦敦金现", "XAU/USD", Market.SPOT, "🥇", PriceUnit.USD_OZ,
            3814.85, 3832.58, 3834.67, 3842.70, 3812.82, "09:04:21", "2026-12-10",
            "新浪财经", TradingHours.INTERNATIONAL
        )
        return MarketSnapshot(listOf(q), 6.6751, mapOf("USD" to 6.6751), "09:04:15", 1796864661000L, true)
    }

    private fun render(history: List<Pair<Long, Double>>, unit: Int = 1) {
        val base = 1796864661000L
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap(),
                    initialHistory = mapOf("hf_XAU" to history),
                    previewMode = true,
                    previewRange = ChartRange.SECOND,
                    previewMinute = emptyList(),
                    initialUnitIndex = unit
                )
            }
        }
    }

    @Test
    fun secondEmpty() = render(emptyList())

    @Test
    fun secondOne() = render(listOf(1796864661000L to 3814.85))

    @Test
    fun secondTwo() = render(listOf(1796864660000L to 3814.85, 1796864661000L to 3814.10))

    @Test
    fun secondFlat() = render((0 until 60).map { (1796864600000L + it * 1000L) to 3814.85 })

    @Test
    fun secondWithZero() = render((0 until 60).map { (1796864600000L + it * 1000L) to if (it == 30) 0.0 else 3814.85 })

    @Test
    fun secondLive() = render(
        (0 until 180).map { i ->
            val t = 1796864481000L + i * 1000L
            t to (3814.85 + Math.sin(i / 9.0) * 6.0)
        }
    )

    @Test
    fun secondLiveKg() = render(
        (0 until 180).map { i -> (1796864481000L + i * 1000L) to (3814.85 + Math.cos(i / 11.0) * 5.0) },
        unit = 2
    )
}