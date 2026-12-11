package com.igold.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.igold.app.data.Candle
import com.igold.app.data.ChartPoint
import com.igold.app.data.ChartRange
import com.igold.app.data.Market
import com.igold.app.data.MarketSnapshot
import com.igold.app.data.PriceUnit
import com.igold.app.data.Quote
import com.igold.app.data.TradingHours
import org.junit.Rule
import org.junit.Test

class HomeScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.Light.NoActionBar"
    )

    private val fxRates = mapOf(
        "USD" to 6.6751, "EUR" to 7.2608, "GBP" to 8.6994, "JPY" to 0.04147,
        "HKD" to 0.8522, "AUD" to 4.3956, "CAD" to 4.6685, "CHF" to 7.8284,
        "SGD" to 5.1653, "KRW" to 0.005053, "NZD" to 3.6212, "MYR" to 1.6189,
        "TWD" to 0.2022, "RUB" to 0.08116, "INR" to 0.07217, "TRY" to 0.1306
    )

    private fun q(
        id: String,
        name: String,
        code: String,
        market: Market,
        emoji: String,
        unit: PriceUnit,
        price: Double,
        prev: Double,
        open: Double,
        high: Double,
        low: Double,
        time: String,
        source: String,
        hours: TradingHours
    ) = Quote(id, name, code, market, emoji, unit, price, prev, open, high, low, time, "2026-12-10", source, hours)

    private fun snapshot(): MarketSnapshot {
        val quotes = listOf(
            q("hf_XAU", "伦敦金现", "XAU/USD", Market.SPOT, "🥇", PriceUnit.USD_OZ,
                3814.85, 3832.58, 3834.67, 3842.70, 3812.82, "09:04:21", "新浪财经", TradingHours.INTERNATIONAL),
            q("hf_GC", "COMEX 黄金", "GC", Market.FUTURES, "📈", PriceUnit.USD_OZ,
                3838.50, 3801.80, 3812.40, 3867.10, 3836.20, "09:04:19", "新浪财经", TradingHours.INTERNATIONAL),
            q("hf_SI", "COMEX 白银", "SI", Market.FUTURES, "🥈", PriceUnit.USD_OZ,
                46.712, 45.892, 45.960, 47.265, 46.685, "09:04:16", "新浪财经", TradingHours.INTERNATIONAL),
            q("nf_AU0", "沪金主连", "AU0", Market.CHINA, "🏮", PriceUnit.CNY_G,
                813.24, 810.58, 813.00, 821.64, 811.26, "09:04:02", "上海期货交易所", TradingHours.SHFE),
            q("gds_AUTD", "黄金 T+D", "AUTD", Market.CHINA, "🇨🇳", PriceUnit.CNY_G,
                810.52, 807.24, 810.00, 819.00, 808.47, "02:28:43", "上海黄金交易所", TradingHours.SGE_TD),
            q("gds_AU9999", "沪金 99.99", "AU9999", Market.CHINA, "💍", PriceUnit.CNY_G,
                812.00, 807.40, 811.00, 818.00, 809.00, "02:08:07", "上海黄金交易所", TradingHours.SGE_SPOT)
        )
        return MarketSnapshot(
            quotes = quotes,
            usdcny = 6.6751,
            fxRates = fxRates,
            fxTime = "09:04:15",
            deviceTimeMillis = 1796864661000L,
            online = true,
            error = null
        )
    }

    private fun history(base: Double): List<Pair<Long, Double>> {
        val out = ArrayList<Pair<Long, Double>>()
        val start = 1796864661000L - 60_000L
        for (i in 0 until 60) {
            val wave = kotlin.math.sin(i / 5.0) * base * 0.0016
            val drift = base * 0.0012 * (i / 60.0)
            out.add((start + i * 1000L) to (base - wave - drift))
        }
        out[out.lastIndex] = (start + 59_000L) to base
        return out
    }

    private fun minutePoints(base: Double): List<ChartPoint> {
        val out = ArrayList<ChartPoint>()
        for (i in 0 until 240) {
            val wave = kotlin.math.sin(i / 18.0) * base * 0.004
            val drift = base * 0.0025 * (i / 240.0)
            out.add(ChartPoint(String.format("%02d:%02d", 9 + (i * 1) / 60 % 12, i % 60), base - wave + drift))
        }
        return out
    }

    private fun candles(base: Double, n: Int): List<Candle> {
        val out = ArrayList<Candle>()
        for (i in 0 until n) {
            val open = base * (1 + kotlin.math.cos(i / 3.0) * 0.006)
            val close = base * (1 + kotlin.math.sin(i / 4.0) * 0.006)
            val high = maxOf(open, close) * 1.003
            val low = minOf(open, close) * 0.997
            out.add(Candle(String.format("2026-%02d-%02d", 1 + i / 28, 1 + i % 28), open, high, low, close))
        }
        return out
    }

    private val allHistory = mapOf(
        "hf_XAU" to history(3814.85),
        "hf_GC" to history(3838.50),
        "hf_SI" to history(46.712),
        "nf_AU0" to history(813.24),
        "gds_AUTD" to history(810.52),
        "gds_AU9999" to history(812.00)
    )

    @Test
    fun home() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewMinute = minutePoints(3814.85)
                )
            }
        }
    }

    @Test
    fun homeMinute() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewRange = ChartRange.MINUTE,
                    previewMinute = minutePoints(3814.85)
                )
            }
        }
    }

    @Test
    fun homeDayK() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewRange = ChartRange.DAY,
                    previewCandles = candles(3814.85, 48)
                )
            }
        }
    }

    @Test
    fun homeWeekK() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewRange = ChartRange.WEEK,
                    previewCandles = candles(3814.85, 26)
                )
            }
        }
    }

    @Test
    fun homeList() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewFirstItem = 7
                )
            }
        }
    }

    @Test
    fun homeCollapsed() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewFirstItem = 2,
                    previewMinute = minutePoints(3814.85)
                )
            }
        }
    }

    @Test
    fun homeSectionList() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewFirstItem = 5,
                    previewOpenSection = 1,
                    previewMinute = minutePoints(3814.85)
                )
            }
        }
    }

    @Test
    fun homeSectionHours() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewFirstItem = 5,
                    previewOpenSection = 0,
                    previewMinute = minutePoints(3814.85)
                )
            }
        }
    }

    @Test
    fun homeHours() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewFirstItem = 4
                )
            }
        }
    }

    @Test
    fun homeFx() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewFirstItem = 6,
                    previewOpenSection = 2
                )
            }
        }
    }

    @Test
    fun docAbout() {
        paparazzi.snapshot {
            IGoldTheme {
                DocScreen(title = Docs.ABOUT_APP, body = Docs.body(Docs.ABOUT_APP), onBack = {})
            }
        }
    }

    @Test
    fun homeSecond() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewRange = ChartRange.SECOND
                )
            }
        }
    }

    @Test
    fun homeKg() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewMinute = minutePoints(3814.85),
                    initialUnitIndex = 2
                )
            }
        }
    }

    @Test
    fun homeUsd() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewMinute = minutePoints(3814.85),
                    initialUnitIndex = 0
                )
            }
        }
    }

    @Test
    fun settings() {
        paparazzi.snapshot {
            IGoldTheme {
                SettingsScreen(onBack = {}, onOpenDoc = {}, themeMode = 0, intervalSec = 1, unitIndex = 1)
            }
        }
    }

    @Test
    fun docSheet() {
        paparazzi.snapshot {
            IGoldTheme {
                SettingsScreenShell {
                    DocSheetCard(
                        title = Docs.GUIDE,
                        body = Docs.body(Docs.GUIDE),
                        maxHeight = it * 0.72f,
                        onClose = {}
                    )
                }
            }
        }
    }

    @Test
    fun docSheetDark() {
        paparazzi.snapshot {
            IGoldTheme(dark = true) {
                SettingsScreenShell {
                    DocSheetCard(
                        title = Docs.PRIVACY,
                        body = Docs.body(Docs.PRIVACY),
                        maxHeight = it * 0.72f,
                        onClose = {}
                    )
                }
            }
        }
    }

    @Test
    fun settingsDark() {
        paparazzi.snapshot {
            IGoldTheme(dark = true) {
                SettingsScreen(onBack = {}, onOpenDoc = {}, themeMode = 1, intervalSec = 1, unitIndex = 1)
            }
        }
    }

    @Test
    fun homeDark() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme(dark = true) {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewMinute = minutePoints(3814.85)
                )
            }
        }
    }

    @Test
    fun homeDarkDayK() {
        val snap = snapshot()
        paparazzi.snapshot {
            IGoldTheme(dark = true) {
                HomeScreen(
                    initial = snap,
                    initialHistory = allHistory,
                    previewMode = true,
                    previewRange = ChartRange.DAY,
                    previewCandles = candles(3814.85, 48)
                )
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun SettingsScreenShell(content: @androidx.compose.runtime.Composable (androidx.compose.ui.unit.Dp) -> Unit) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(GoldColors.CreamTop, GoldColors.CreamMid, GoldColors.CreamBottom)
                    )
                )
        ) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                content(maxHeight)
            }
        }
    }
}
