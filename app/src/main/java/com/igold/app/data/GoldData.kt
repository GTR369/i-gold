package com.igold.app.data

/** 所有数据模型 */
enum class Market(val label: String, val emoji: String) {
    SPOT("国际现货", "🌏"),
    FUTURES("国际期货", "📈"),
    CHINA("中国市场", "🇨🇳"),
    FX("汇率", "💱")
}

enum class PriceUnit(val label: String, val shortLabel: String) {
    USD_OZ("美元/盎司", "美元/盎司"),
    CNY_G("元/克", "元/克"),
    CNY_KG("元/千克", "元/千克")
}

/** 单条行情。原始单位：美元品种为 USD/盎司，国内品种为 元/克 */
data class Quote(
    val id: String,
    val name: String,
    val code: String,
    val market: Market,
    val emoji: String,
    val rawUnit: PriceUnit,
    val price: Double,
    val prevClose: Double,
    val open: Double,
    val high: Double,
    val low: Double,
    val sourceTime: String,
    val sourceDate: String,
    val source: String,
    val hours: TradingHours
) {
    val change: Double get() = if (prevClose > 0) price - prevClose else 0.0
    val changePct: Double get() = if (prevClose > 0) (price - prevClose) / prevClose * 100 else 0.0
    val isUp: Boolean get() = change >= 0
}

/** 一次抓取的完整快照 */
data class MarketSnapshot(
    val quotes: List<Quote>,
    val usdcny: Double,
    val fxRates: Map<String, Double>,
    val fxTime: String,
    val deviceTimeMillis: Long,
    val online: Boolean,
    val error: String? = null
) {
    fun byId(id: String): Quote? = quotes.firstOrNull { it.id == id }

    val xau: Quote? get() = byId(GoldRepository.ID_XAU)
    val xag: Quote? get() = byId(GoldRepository.ID_XAG)
    val cnyGold: Quote? get() = byId(GoldRepository.ID_AU9999) ?: byId(GoldRepository.ID_AUTD)

    val xauInCnyPerGram: Double?
        get() {
            val p = xau?.price ?: return null
            if (usdcny <= 0) return null
            return p * usdcny / OZ_TO_GRAM
        }

    val domesticPremium: Double?
        get() {
            val domestic = cnyGold?.price ?: return null
            val converted = xauInCnyPerGram ?: return null
            return domestic - converted
        }

    val goldSilverRatio: Double?
        get() {
            val g = xau?.price ?: return null
            val s = xag?.price ?: return null
            if (s <= 0) return null
            return g / s
        }

    /** 1 单位外币 = 多少人民币 */
    fun cnyPerUnit(code: String): Double? = fxRates[code]

    companion object {
        const val OZ_TO_GRAM = 31.1035
    }
}

/** 币种表：与主流手机计算器的汇率换算一致 */
data class Currency(
    val code: String,
    val name: String,
    val flag: String,
    val symbol: String,
    val unitScale: Int = 1
)

object Currencies {
    val list = listOf(
        Currency("CNY", "人民币", "🇨🇳", "¥"),
        Currency("USD", "美元", "🇺🇸", "$"),
        Currency("EUR", "欧元", "🇪🇺", "€"),
        Currency("GBP", "英镑", "🇬🇧", "£"),
        Currency("JPY", "日元", "🇯🇵", "¥", 100),
        Currency("HKD", "港元", "🇭🇰", "HK$"),
        Currency("AUD", "澳元", "🇦🇺", "A$"),
        Currency("CAD", "加元", "🇨🇦", "C$"),
        Currency("CHF", "瑞士法郎", "🇨🇭", "CHF"),
        Currency("SGD", "新加坡元", "🇸🇬", "S$"),
        Currency("KRW", "韩元", "🇰🇷", "₩", 100),
        Currency("NZD", "新西兰元", "🇳🇿", "NZ$"),
        Currency("MYR", "林吉特", "🇲🇾", "RM"),
        Currency("TWD", "新台币", "🇹🇼", "NT$"),
        Currency("RUB", "卢布", "🇷🇺", "₽"),
        Currency("INR", "印度卢比", "🇮🇳", "₹"),
        Currency("TRY", "土耳其里拉", "🇹🇷", "₺")
    )

    fun byCode(code: String): Currency? = list.firstOrNull { it.code == code }

    fun sinaSymbol(code: String): String = "fx_s" + code.lowercase() + "cny"
}