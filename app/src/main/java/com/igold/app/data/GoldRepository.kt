package com.igold.app.data

import org.json.JSONObject

/**
 * 行情数据源：
 * 1) 新浪财经行情接口（伦敦金现、COMEX 黄金/白银、沪金主连、黄金 T+D、沪金 99.99、主要货币对人民币汇率）
 * 2) api.gold-api.com 作为国际金价备用源
 *
 * 全部在 IO 线程调用，不依赖第三方网络库。
 */
object GoldRepository {

    const val ID_XAU = "hf_XAU"
    const val ID_GC = "hf_GC"
    const val ID_XAG = "hf_SI"
    const val ID_AU0 = "nf_AU0"
    const val ID_AUTD = "gds_AUTD"
    const val ID_AU9999 = "gds_AU9999"

    private val GOLD_IDS = "hf_XAU,hf_GC,hf_SI,nf_AU0,gds_AUTD,gds_AU9999"

    private val META = listOf(
        Meta(ID_XAU, "伦敦金现", "XAU/USD", Market.SPOT, "🥇", PriceUnit.USD_OZ, "新浪财经", TradingHours.INTERNATIONAL),
        Meta(ID_GC, "COMEX 黄金", "GC", Market.FUTURES, "📈", PriceUnit.USD_OZ, "新浪财经", TradingHours.INTERNATIONAL),
        Meta(ID_XAG, "COMEX 白银", "SI", Market.FUTURES, "🥈", PriceUnit.USD_OZ, "新浪财经", TradingHours.INTERNATIONAL),
        Meta(ID_AU0, "沪金主连", "AU0", Market.CHINA, "🏮", PriceUnit.CNY_G, "上海期货交易所", TradingHours.SHFE),
        Meta(ID_AUTD, "黄金 T+D", "AUTD", Market.CHINA, "🇨🇳", PriceUnit.CNY_G, "上海黄金交易所", TradingHours.SGE_TD),
        Meta(ID_AU9999, "沪金 99.99", "AU9999", Market.CHINA, "💍", PriceUnit.CNY_G, "上海黄金交易所", TradingHours.SGE_SPOT)
    )

    private data class Meta(
        val id: String,
        val name: String,
        val code: String,
        val market: Market,
        val emoji: String,
        val unit: PriceUnit,
        val source: String,
        val hours: TradingHours
    )

    private data class Raw(
        val price: Double,
        val prev: Double,
        val open: Double,
        val high: Double,
        val low: Double,
        val time: String,
        val date: String
    )

    fun fetch(): MarketSnapshot {
        val now = System.currentTimeMillis()
        return try {
            val map = parseSina(Http.get("https://hq.sinajs.cn/list=$GOLD_IDS"))
            val quotes = META.mapNotNull { meta ->
                map[meta.id]?.let { raw ->
                    Quote(
                        id = meta.id,
                        name = meta.name,
                        code = meta.code,
                        market = meta.market,
                        emoji = meta.emoji,
                        rawUnit = meta.unit,
                        price = raw.price,
                        prevClose = raw.prev,
                        open = raw.open,
                        high = raw.high,
                        low = raw.low,
                        sourceTime = raw.time,
                        sourceDate = raw.date,
                        source = meta.source,
                        hours = meta.hours
                    )
                }
            }

            val fx = fetchFx()
            var finalQuotes = quotes
            var error: String? = null

            if (finalQuotes.none { it.id == ID_XAU }) {
                val fallback = fetchGoldApi()
                if (fallback != null) {
                    finalQuotes = finalQuotes + fallback
                } else if (finalQuotes.isEmpty()) {
                    error = "暂时取不到行情，请检查网络"
                }
            }
            if (fx.rates.size <= 1) error = error ?: "汇率暂缺，人民币换算可能暂不可用"

            if (finalQuotes.isEmpty()) {
                MarketSnapshot(emptyList(), fx.usd, fx.rates, fx.time, now, false, error ?: "数据获取失败")
            } else {
                MarketSnapshot(finalQuotes, fx.usd, fx.rates, fx.time, now, true, error)
            }
        } catch (t: Throwable) {
            MarketSnapshot(emptyList(), 0.0, emptyMap(), "", now, false, t.message ?: "数据获取失败")
        }
    }

    // ---------------- 汇率 ----------------

    private data class FxResult(val rates: Map<String, Double>, val usd: Double, val time: String)

    private fun fetchFx(): FxResult {
        val codes = Currencies.list.map { it.code }.filter { it != "CNY" }
        val symbols = codes.joinToString(",") { Currencies.sinaSymbol(it) }
        val rates = HashMap<String, Double>()
        var time = ""
        try {
            val body = Http.get("https://hq.sinajs.cn/list=$symbols")
            val regex = Regex("""var hq_str_fx_s(\w+?cny)="([^"]*)"""")
            for (m in regex.findAll(body)) {
                val code = m.groupValues[1].removeSuffix("cny").uppercase()
                val f = m.groupValues[2].split(",")
                val a = f.getOrNull(1)?.toDoubleOrNull()
                val b = f.getOrNull(2)?.toDoubleOrNull()
                val mid = when {
                    a != null && b != null && a > 0 && b > 0 -> (a + b) / 2.0
                    a != null && a > 0 -> a
                    b != null && b > 0 -> b
                    else -> null
                }
                if (mid != null && mid > 0.000001 && mid < 10000) {
                    rates[code] = mid
                    if (code == "USD" && time.isBlank()) time = f.getOrNull(0).orEmpty()
                }
            }
        } catch (_: Throwable) {
        }
        rates["CNY"] = 1.0
        return FxResult(rates, rates["USD"] ?: 0.0, time)
    }

    // ---------------- 解析 ----------------

    private fun parseSina(body: String): Map<String, Raw> {
        val out = HashMap<String, Raw>()
        val lineRegex = Regex("""var hq_str_(\w+)="([^"]*)";?""")
        for (match in lineRegex.findAll(body)) {
            val id = match.groupValues[1]
            val payload = match.groupValues[2]
            if (payload.isBlank()) continue
            val f = payload.split(",")
            val raw = when {
                id.startsWith("hf_") -> parseHf(f)
                id.startsWith("nf_") -> parseNf(f)
                id.startsWith("gds_") -> parseGds(f)
                else -> null
            }
            if (raw != null) out[id] = raw
        }
        return out
    }

    /** 外盘：现价,空,买价,卖价,最高,最低,时间,昨收,今开,...,日期,名称 */
    private fun parseHf(f: List<String>): Raw? {
        val price = f.getOrNull(0)?.toDoubleOrNull() ?: return null
        val prev = f.getOrNull(7)?.toDoubleOrNull() ?: 0.0
        val open = f.getOrNull(8)?.toDoubleOrNull() ?: 0.0
        val high = f.getOrNull(4)?.toDoubleOrNull() ?: 0.0
        val low = f.getOrNull(5)?.toDoubleOrNull() ?: 0.0
        val time = f.getOrNull(6) ?: ""
        val date = f.lastOrNull { it.length == 10 && it.contains("-") } ?: ""
        if (price <= 0) return null
        return Raw(price, prev, open, high, low, time, date)
    }

    /** 内盘期货：名称,时间,开,高,低,?,买,卖,最新,?,昨结,... */
    private fun parseNf(f: List<String>): Raw? {
        val price = f.getOrNull(8)?.toDoubleOrNull() ?: return null
        val prev = f.getOrNull(10)?.toDoubleOrNull() ?: 0.0
        val open = f.getOrNull(2)?.toDoubleOrNull() ?: 0.0
        val high = f.getOrNull(3)?.toDoubleOrNull() ?: 0.0
        val low = f.getOrNull(4)?.toDoubleOrNull() ?: 0.0
        val t = f.getOrNull(1) ?: ""
        val time = if (t.length == 6) "${t.substring(0, 2)}:${t.substring(2, 4)}:${t.substring(4, 6)}" else t
        val date = f.firstOrNull { it.length == 10 && it.contains("-") } ?: ""
        if (price <= 0) return null
        return Raw(price, prev, open, high, low, time, date)
    }

    /** 上金所：现价,?,买价,卖价,最高,最低,时间,昨收,今开,...,日期,名称 */
    private fun parseGds(f: List<String>): Raw? {
        val price = f.getOrNull(0)?.toDoubleOrNull() ?: return null
        val prev = f.getOrNull(7)?.toDoubleOrNull() ?: 0.0
        val open = f.getOrNull(8)?.toDoubleOrNull() ?: 0.0
        val high = f.getOrNull(4)?.toDoubleOrNull() ?: 0.0
        val low = f.getOrNull(5)?.toDoubleOrNull() ?: 0.0
        val time = f.getOrNull(6) ?: ""
        val date = f.lastOrNull { it.length == 10 && it.contains("-") } ?: ""
        if (price <= 0) return null
        return Raw(price, prev, open, high, low, time, date)
    }

    // ---------------- 备用源 ----------------

    private fun fetchGoldApi(): Quote? {
        return try {
            val obj = JSONObject(Http.get("https://api.gold-api.com/price/XAU"))
            val price = obj.optDouble("price", 0.0)
            if (price <= 0.0) return null
            val updated = obj.optString("updatedAt", "")
            val hhmmss = if (updated.length >= 19) updated.substring(11, 19) else ""
            val date = if (updated.length >= 10) updated.substring(0, 10) else ""
            Quote(
                id = ID_XAU,
                name = "伦敦金现",
                code = "XAU/USD",
                market = Market.SPOT,
                emoji = "🥇",
                rawUnit = PriceUnit.USD_OZ,
                price = price,
                prevClose = 0.0,
                open = 0.0,
                high = 0.0,
                low = 0.0,
                sourceTime = hhmmss,
                sourceDate = date,
                source = "gold-api",
                hours = TradingHours.INTERNATIONAL
            )
        } catch (t: Throwable) {
            null
        }
    }
}