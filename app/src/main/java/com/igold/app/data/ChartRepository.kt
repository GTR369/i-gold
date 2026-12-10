package com.igold.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class ChartRange(val label: String) {
    SECOND("秒时"),
    MINUTE("分时"),
    DAY("日K"),
    WEEK("周K")
}

/** 折线上的一个点 */
data class ChartPoint(val label: String, val value: Double)

/** 一根 K 线 */
data class Candle(
    val date: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double
) {
    val isUp: Boolean get() = close >= open
}

data class ChartData(
    val points: List<ChartPoint> = emptyList(),
    val candles: List<Candle> = emptyList(),
    val note: String? = null,
    val ok: Boolean = true
)

/**
 * K 线 / 分时数据：新浪财经期货行情接口。
 * - 外盘（XAU / GC / SI）：GlobalFuturesService
 * - 内盘（AU0）：InnerFuturesNewService
 * - 上金所现货（AUTD / AU9999）无独立 K 线，回退到沪金主连并给出提示
 */
object ChartRepository {

    private const val BASE = "https://stock2.finance.sina.com.cn/futures/api/jsonp.php/var%20_"

    private fun api(symbol: String, path: String) = "$BASE$symbol=/$path"

    /** 简单内存缓存：同一品种同一周期 3 分钟内不重复下载（内盘日K 单次约 500KB） */
    private val cache = HashMap<String, Pair<Long, ChartData>>()
    private const val TTL_MS = 3 * 60 * 1000L

    fun load(quoteId: String, range: ChartRange): ChartData {
        val key = quoteId + "#" + range.name
        cache[key]?.let { (at, data) ->
            if (System.currentTimeMillis() - at < TTL_MS) return data
        }
        val fresh = fetch(quoteId, range)
        if (fresh.ok) cache[key] = System.currentTimeMillis() to fresh
        return fresh
    }

    private fun fetch(quoteId: String, range: ChartRange): ChartData {
        return try {
            val (symbol, service, fallbackNote) = resolve(quoteId)
            when (range) {
                ChartRange.SECOND -> ChartData(ok = true)
                ChartRange.MINUTE -> ChartData(points = minuteLine(symbol, service), note = fallbackNote)
                ChartRange.DAY -> ChartData(candles = daily(symbol, service).takeLast(48), note = fallbackNote)
                ChartRange.WEEK -> ChartData(candles = weekly(daily(symbol, service)).takeLast(28), note = fallbackNote)
            }
        } catch (t: Throwable) {
            ChartData(ok = false, note = "K 线数据加载失败")
        }
    }

    private data class Source(val symbol: String, val service: String, val note: String?)

    private fun resolve(quoteId: String): Source = when (quoteId) {
        GoldRepository.ID_XAU -> Source("XAU", "global", null)
        GoldRepository.ID_GC -> Source("GC", "global", null)
        GoldRepository.ID_XAG -> Source("SI", "global", null)
        GoldRepository.ID_AU0 -> Source("AU0", "inner", null)
        GoldRepository.ID_AUTD, GoldRepository.ID_AU9999 ->
            Source("AU0", "inner", "该品种暂无独立 K 线，图表参考沪金主连")
        else -> Source("AU0", "inner", null)
    }

    // ---------------- 抓取 ----------------

    private fun minuteLine(symbol: String, api: String): List<ChartPoint> {
        return if (api == "global") {
            val body = Http.get(
                api(symbol, "GlobalFuturesService.getGlobalFuturesMinLine?symbol=$symbol")
            )
            val json = JSONObject(jsonOf(body))
            val arr = json.optJSONArray("minLine_1d") ?: JSONArray()
            val out = ArrayList<ChartPoint>()
            for (i in 0 until arr.length()) {
                val row = arr.optJSONArray(i) ?: continue
                val head = row.optString(0)
                val time = if (head.length <= 5) head else row.optString(4)
                val price = row.optString(1).toDoubleOrNull() ?: continue
                if (price > 0) out.add(ChartPoint(time, price))
            }
            out
        } else {
            val body = Http.get(
                api(symbol, "InnerFuturesNewService.getFewMinLine?symbol=$symbol&type=1")
            )
            val arr = JSONArray(jsonOf(body))
            val out = ArrayList<ChartPoint>()
            val start = maxOf(0, arr.length() - 300)
            for (i in start until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val d = o.optString("d")
                val c = o.optString("c").toDoubleOrNull() ?: continue
                val time = if (d.length >= 16) d.substring(11, 16) else d
                if (c > 0) out.add(ChartPoint(time, c))
            }
            out
        }
    }

    private fun daily(symbol: String, api: String): List<Candle> {
        val body = if (api == "global") {
            Http.get(api(symbol, "GlobalFuturesService.getGlobalFuturesDailyKLine?symbol=$symbol"))
        } else {
            Http.get(api(symbol, "InnerFuturesNewService.getDailyKLine?symbol=$symbol"))
        }
        val arr = JSONArray(jsonOf(body))
        val out = ArrayList<Candle>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val close = o.optString("close").ifBlank { o.optString("c") }.toDoubleOrNull() ?: continue
            val open = o.optString("open").ifBlank { o.optString("o") }.toDoubleOrNull() ?: close
            val high = o.optString("high").ifBlank { o.optString("h") }.toDoubleOrNull() ?: close
            val low = o.optString("low").ifBlank { o.optString("l") }.toDoubleOrNull() ?: close
            val date = o.optString("date").ifBlank { o.optString("d") }
            if (close > 0) out.add(Candle(date, open, high, low, close))
        }
        return out
    }

    /** 日 K 聚合为周 K */
    private fun weekly(daily: List<Candle>): List<Candle> {
        if (daily.isEmpty()) return emptyList()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val groups = LinkedHashMap<Int, MutableList<Candle>>()
        daily.forEach { c ->
            val key = try {
                cal.time = fmt.parse(c.date.take(10))!!
                cal.get(Calendar.YEAR) * 100 + cal.get(Calendar.WEEK_OF_YEAR)
            } catch (e: Exception) {
                return@forEach
            }
            groups.getOrPut(key) { mutableListOf() }.add(c)
        }
        return groups.map { (_, list) ->
            Candle(
                date = list.first().date,
                open = list.first().open,
                close = list.last().close,
                high = list.maxOf { it.high },
                low = list.minOf { it.low }
            )
        }
    }

    /** 从 JSONP 里取出 JSON 主体 */
    private fun jsonOf(body: String): String {
        val varIdx = body.indexOf("var ")
        val eq = if (varIdx >= 0) body.indexOf('=', varIdx) else body.indexOf('=')
        if (eq < 0) throw RuntimeException("bad jsonp")
        var s = body.substring(eq + 1).trim()
        if (s.startsWith("(")) s = s.substring(1).trim()
        val lastObj = s.lastIndexOf('}')
        val lastArr = s.lastIndexOf(']')
        val end = maxOf(lastObj, lastArr)
        if (end >= 0) s = s.substring(0, end + 1)
        return s
    }
}