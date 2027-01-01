package com.igold.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igold.app.BuildConfig
import com.igold.app.data.Candle
import com.igold.app.data.ChartPoint
import com.igold.app.data.ChartRange
import com.igold.app.data.ChartRepository
import com.igold.app.data.Currencies
import com.igold.app.data.Currency
import com.igold.app.data.GoldRepository
import com.igold.app.data.Market
import com.igold.app.data.MarketSnapshot
import com.igold.app.data.MarketState
import com.igold.app.data.PriceUnit
import com.igold.app.data.Quote
import com.igold.app.data.TradingHours
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val OZ_TO_GRAM = 31.1035

@Composable
fun HomeScreen(
    initial: MarketSnapshot? = null,
    initialHistory: Map<String, List<Pair<Long, Double>>> = emptyMap(),
    previewMode: Boolean = false,
    previewFirstItem: Int = 0,
    previewRange: ChartRange = ChartRange.MINUTE,
    previewMinute: List<ChartPoint> = emptyList(),
    previewCandles: List<Candle> = emptyList(),
    previewFilter: Market? = null,
    previewOpenSection: Int = -1,
    initialIntervalSec: Int = 1,
    initialUnitIndex: Int = 1,
    initialFxBase: String = "CNY",
    onIntervalChange: (Int) -> Unit = {},
    onUnitChange: (Int) -> Unit = {},
    onFxBaseChange: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    var snapshot by remember { mutableStateOf(initial) }
    var loading by remember { mutableStateOf(initial == null) }
    var intervalSec by remember { mutableIntStateOf(initialIntervalSec) }
    var heroId by remember { mutableStateOf(GoldRepository.ID_XAU) }
    var unitIndex by remember { mutableIntStateOf(initialUnitIndex) }
    var filter by remember { mutableStateOf(previewFilter) }
    var clock by remember { mutableStateOf(initial?.deviceTimeMillis ?: System.currentTimeMillis()) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var fxAmountText by remember { mutableStateOf("100") }
    var fxBase by remember { mutableStateOf(initialFxBase) }

    var openSection by remember { mutableIntStateOf(previewOpenSection) }
    var range by remember { mutableStateOf(previewRange) }
    var minutePoints by remember { mutableStateOf(previewMinute) }
    var dayCandles by remember { mutableStateOf(if (previewRange == ChartRange.DAY) previewCandles else emptyList()) }
    var weekCandles by remember { mutableStateOf(if (previewRange == ChartRange.WEEK) previewCandles else emptyList()) }
    var chartLoading by remember { mutableStateOf(false) }
    var chartNote by remember { mutableStateOf<String?>(null) }

    val history = remember {
        mutableStateMapOf<String, List<Pair<Long, Double>>>().apply { putAll(initialHistory) }
    }

    LaunchedEffect(intervalSec, refreshTick) {
        if (previewMode) return@LaunchedEffect
        while (true) {
            val result = withContext(Dispatchers.IO) { GoldRepository.fetch() }
            snapshot = result
            if (result.quotes.isNotEmpty()) {
                result.quotes.forEach { q ->
                    val cur = history[q.id] ?: emptyList()
                    val list = cur + (result.deviceTimeMillis to q.price)
                    history[q.id] = if (list.size > 180) list.takeLast(180) else list
                }
            }
            loading = false
            delay(intervalSec * 1000L)
        }
    }

    LaunchedEffect(Unit) {
        if (previewMode) return@LaunchedEffect
        while (true) {
            clock = System.currentTimeMillis()
            delay(1000)
        }
    }

    LaunchedEffect(heroId, range, refreshTick) {
        if (previewMode) return@LaunchedEffect
        if (range == ChartRange.SECOND) return@LaunchedEffect
        chartLoading = true
        val data = withContext(Dispatchers.IO) { ChartRepository.load(heroId, range) }
        when (range) {
            ChartRange.MINUTE -> minutePoints = data.points
            ChartRange.DAY -> dayCandles = data.candles
            ChartRange.WEEK -> weekCandles = data.candles
            else -> Unit
        }
        chartNote = data.note
        chartLoading = false
    }

    val snap = snapshot
    val units = listOf(PriceUnit.USD_OZ, PriceUnit.CNY_G, PriceUnit.CNY_KG)
    val unit = units[unitIndex.coerceIn(0, units.lastIndex)]
    val heroQuote = snap?.byId(heroId) ?: snap?.xau
    val cal = remember(clock) { Calendar.getInstance().apply { timeInMillis = clock } }
    val listQuotes = snap?.quotes?.filter { filter == null || it.market == filter } ?: emptyList()
    val marketQuotes = snap?.quotes?.filter { it.market != Market.FX } ?: emptyList()
    val marketCount = marketQuotes.size
    val openCount = marketQuotes.count { it.state(cal.timeInMillis) == MarketState.OPEN }
    val hoursSummary = if (snap == null) {
        "各品种今日开盘 / 停盘时间"
    } else {
        "当前 $openCount 个品种在交易 · 北京时间口径"
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.CHINA) }

    val heroHistory = history[heroId] ?: emptyList()
    val secondPoints = remember(heroHistory) {
        heroHistory.map { ChartPoint(timeFmt.format(Date(it.first)), it.second) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(GoldColors.CreamTop, GoldColors.CreamMid, GoldColors.CreamBottom)
                )
            )
    ) {
        AmbientBackground()
        LazyColumn(
            state = rememberLazyListState(initialFirstVisibleItemIndex = previewFirstItem),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            item { BrandHeader(onOpenSettings) }

            item {
                LiveStrip(
                    clock = clock,
                    online = snap?.online == true,
                    loading = loading,
                    intervalSec = intervalSec,
                    sourceTime = heroQuote?.sourceTime ?: "--:--:--",
                    onInterval = { intervalSec = it; onIntervalChange(it) },
                    onRefresh = { refreshTick += 1 }
                )
            }

            item {
                HeroCard(
                    quote = heroQuote,
                    usdcny = snap?.usdcny ?: 0.0,
                    unit = unit,
                    range = range,
                    onRange = { range = it },
                    secondPoints = secondPoints,
                    minutePoints = minutePoints,
                    dayCandles = dayCandles,
                    weekCandles = weekCandles,
                    chartLoading = chartLoading,
                    chartNote = chartNote,
                    cal = cal
                )
            }

            item {
                Column {
                    Text("计价单位", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GoldColors.InkSoft)
                    Spacer(Modifier.height(7.dp))
                    SegmentedControl(
                        options = units.map { it.label },
                        selectedIndex = unitIndex,
                        onSelect = { unitIndex = it; onUnitChange(it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item { MetricsGrid(snap) }

            item {
                CollapsibleSection(
                    title = "交易时段",
                    subtitle = hoursSummary,
                    glyph = "◷",
                    glyphBg = GoldColors.TintButter,
                    open = openSection == 0,
                    onToggle = { openSection = if (openSection == 0) -1 else 0 }
                ) { TradingHoursCard(cal) }
            }

            item {
                CollapsibleSection(
                    title = "行情列表",
                    subtitle = "共 $marketCount 个品种 · 点卡片可切换主图",
                    glyph = "☰",
                    glyphBg = GoldColors.TintSky,
                    open = openSection == 1,
                    onToggle = { openSection = if (openSection == 1) -1 else 1 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(text = "全部", selected = filter == null, onClick = { filter = null })
                            }
                            items(Market.entries.filter { it != Market.FX }) { market ->
                                FilterChip(
                                    text = "${market.emoji} ${market.label}",
                                    selected = filter == market,
                                    onClick = { filter = if (filter == market) null else market }
                                )
                            }
                        }

                        if (snap == null) {
                            SoftCard {
                                Text("正在连接行情源…", fontSize = 12.sp, color = GoldColors.InkSoft)
                                Spacer(Modifier.height(4.dp))
                                Text("首次加载通常 1–2 秒完成", fontSize = 10.sp, color = GoldColors.InkFaint)
                            }
                        } else if (listQuotes.isEmpty()) {
                            SoftCard {
                                Text(snap.error ?: "当前分组暂无数据", fontSize = 12.sp, color = GoldColors.InkSoft)
                            }
                        } else {
                            val usdcny = snap.usdcny
                            listQuotes.forEach { quote ->
                                QuoteCard(
                                    quote = quote,
                                    usdcny = usdcny,
                                    selected = quote.id == heroId,
                                    cal = cal,
                                    onClick = { heroId = quote.id }
                                )
                            }
                        }
                    }
                }
            }

            item {
                CollapsibleSection(
                    title = "汇率换算",
                    subtitle = "17 种货币互算 · 基准 $fxBase · 金额可改",
                    glyph = "¥",
                    glyphBg = GoldColors.TintMint,
                    open = openSection == 2,
                    onToggle = { openSection = if (openSection == 2) -1 else 2 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FxAmountCard(
                            snap = snap,
                            amountText = fxAmountText,
                            base = fxBase,
                            onAmount = { fxAmountText = it },
                            onBase = { fxBase = it; onFxBaseChange(it) }
                        )
                        FxRateCard(snap, fxAmountText.toDoubleOrNull() ?: 0.0, fxBase)
                    }
                }
            }

            item {
                Text(
                    "数据来源：新浪财经（伦敦金现 / COMEX / 上期所 / 上金所 / 在岸汇率），备用 gold-api.com。" +
                        "行情可能延迟或中断，仅供参考，不构成投资建议。",
                    fontSize = 9.sp,
                    color = GoldColors.InkFaint,
                    lineHeight = 13.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

/**
 * 可收纳板块：标题卡片 + 展开内容（弹簧展开，箭头旋转 90°）
 */
@Composable
private fun CollapsibleSection(
    title: String,
    subtitle: String,
    glyph: String,
    glyphBg: Color,
    open: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val arrow by animateFloatAsState(
        targetValue = if (open) 90f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 800f),
        label = "arrow"
    )
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(6.dp, shape, false, GoldColors.Shadow, GoldColors.Shadow)
                .clip(shape)
                .background(GoldColors.Card)
                .clickable { onToggle() }
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(glyphBg),
                contentAlignment = Alignment.Center
            ) {
                Text(glyph, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GoldColors.AmberDeep)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = GoldColors.Ink)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 9.5.sp, color = GoldColors.InkFaint, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(GoldColors.SegBg),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.size(9.dp)) {
                    rotate(arrow) {
                        val w = size.width
                        val h = size.height
                        val sw = h * 0.18f
                        drawLine(
                            color = GoldColors.AmberDeep,
                            start = Offset(w * 0.30f, h * 0.14f),
                            end = Offset(w * 0.74f, h * 0.5f),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = GoldColors.AmberDeep,
                            start = Offset(w * 0.74f, h * 0.5f),
                            end = Offset(w * 0.30f, h * 0.86f),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 480f)
            ) + fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(140))
        ) {
            Column(Modifier.padding(top = 11.dp)) { content() }
        }
    }
}

// ---------------------------------------------------------------- 顶部

@Composable
private fun BrandHeader(onOpenSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.igold.app.R.drawable.ic_app_mark),
            contentDescription = "i黄金",
            modifier = Modifier
                .size(38.dp)
                .shadow(6.dp, RoundedCornerShape(13.dp), false, GoldColors.Shadow, GoldColors.Shadow)
                .clip(RoundedCornerShape(13.dp))
        )
        Spacer(Modifier.width(9.dp))
        Column {
            Text("黄金", fontSize = 20.sp, fontWeight = FontWeight.Black, color = GoldColors.Ink, letterSpacing = 1.sp)
            Text("人民币金价 · 国际金价", fontSize = 9.5.sp, color = GoldColors.InkSoft)
        }
        Spacer(Modifier.weight(1f))
        Tag(text = "v${BuildConfig.VERSION_NAME}", bg = GoldColors.TintPeach, fg = GoldColors.AmberDeep)
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .shadow(5.dp, RoundedCornerShape(12.dp), false, GoldColors.Shadow, GoldColors.Shadow)
                .clip(RoundedCornerShape(12.dp))
                .background(GoldColors.Card)
                .clickable { onOpenSettings() },
            contentAlignment = Alignment.Center
        ) {
            SettingsGlyph(Modifier.size(16.dp))
        }
    }
}

/** 设置图标：三段滑杆，细线 + 小圆钮 */
@Composable
fun SettingsGlyph(modifier: Modifier, tint: Color = GoldColors.Ink) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = h * 0.070f
        val knob = stroke * 1.45f
        val ys = listOf(h * 0.245f, h * 0.5f, h * 0.755f)
        val knobs = listOf(0.665f, 0.355f, 0.605f)
        ys.forEachIndexed { index, y ->
            drawLine(
                color = tint.copy(alpha = 0.85f),
                start = Offset(stroke * 0.6f, y),
                end = Offset(w - stroke * 0.6f, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            val c = Offset(w * knobs[index], y)
            drawCircle(GoldColors.Card, radius = knob + stroke * 0.55f, center = c)
            drawCircle(tint, radius = knob, center = c)
        }
    }
}

@Composable
private fun LiveStrip(
    clock: Long,
    online: Boolean,
    loading: Boolean,
    intervalSec: Int,
    sourceTime: String,
    onInterval: (Int) -> Unit,
    onRefresh: () -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.CHINA) }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.CHINA) }
    val dotColor = when {
        loading -> GoldColors.Honey
        online -> GoldColors.Down
        else -> GoldColors.InkFaint
    }

    SoftCard(radius = 24, color = GoldColors.Card) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LiveDot(color = dotColor, size = 7)
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (loading) "连接中" else if (online) "实时" else "离线",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = dotColor
            )
            Spacer(Modifier.width(9.dp))
            Text(timeFmt.format(Date(clock)), style = numStyle(20, FontWeight.Bold, GoldColors.Ink))
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(dateFmt.format(Date(clock)), fontSize = 10.sp, color = GoldColors.InkFaint)
                Text("行情时间 $sourceTime", fontSize = 10.sp, color = GoldColors.InkFaint)
            }
        }

        Spacer(Modifier.height(10.dp))
        Hairline()
        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("刷新", fontSize = 10.sp, color = GoldColors.InkFaint)
            Spacer(Modifier.width(7.dp))
            listOf(1, 3, 5, 10).forEach { sec ->
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (sec == intervalSec) Color(0xFFFCEFDA) else Color.Transparent)
                        .clickable { onInterval(sec) }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "${sec}s",
                        style = numStyle(
                            11,
                            if (sec == intervalSec) FontWeight.Bold else FontWeight.Medium,
                            if (sec == intervalSec) GoldColors.AmberDeep else GoldColors.InkFaint
                        )
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                "立即刷新",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = GoldColors.AmberDeep,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onRefresh() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
    }
}

// ---------------------------------------------------------------- 主图

@Composable
private fun HeroCard(
    quote: Quote?,
    usdcny: Double,
    unit: PriceUnit,
    range: ChartRange,
    onRange: (ChartRange) -> Unit,
    secondPoints: List<ChartPoint>,
    minutePoints: List<ChartPoint>,
    dayCandles: List<Candle>,
    weekCandles: List<Candle>,
    chartLoading: Boolean,
    chartNote: String?,
    cal: Calendar
) {
    val priceValue = quote?.let { convert(it.price, it.rawUnit, unit, usdcny) }
    val fromUnit = quote?.rawUnit ?: PriceUnit.USD_OZ
    val heroOpen = quote?.let { convert(it.open, it.rawUnit, unit, usdcny) }
    fun convPoint(v: Double): Double? = convert(v, fromUnit, unit, usdcny)
    val secConv = remember(secondPoints, unit, usdcny, fromUnit) {
        if (unit == fromUnit) secondPoints
        else secondPoints.mapNotNull { p -> convPoint(p.value)?.let { ChartPoint(p.label, it) } }
    }
    val minConv = remember(minutePoints, unit, usdcny, fromUnit) {
        if (unit == fromUnit) minutePoints
        else minutePoints.mapNotNull { p -> convPoint(p.value)?.let { ChartPoint(p.label, it) } }
    }
    val dayConv = remember(dayCandles, unit, usdcny, fromUnit) {
        if (unit == fromUnit) dayCandles
        else dayCandles.mapNotNull { c ->
            val o = convPoint(c.open); val h = convPoint(c.high)
            val l = convPoint(c.low); val cl = convPoint(c.close)
            if (o == null || h == null || l == null || cl == null) null else Candle(c.date, o, h, l, cl)
        }
    }
    val weekConv = remember(weekCandles, unit, usdcny, fromUnit) {
        if (unit == fromUnit) weekCandles
        else weekCandles.mapNotNull { c ->
            val o = convPoint(c.open); val h = convPoint(c.high)
            val l = convPoint(c.low); val cl = convPoint(c.close)
            if (o == null || h == null || l == null || cl == null) null else Candle(c.date, o, h, l, cl)
        }
    }
    val trendColor = when {
        quote == null -> GoldColors.Amber
        quote.prevClose <= 0 -> GoldColors.Amber
        quote.change >= 0 -> GoldColors.Up
        else -> GoldColors.Down
    }
    val state = quote?.state(cal.timeInMillis)

    SoftCard(radius = 30) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        quote?.name ?: "伦敦金现",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldColors.Ink
                    )
                    Spacer(Modifier.width(6.dp))
                    Tag(text = quote?.market?.label ?: "实时行情")
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    quote?.let { "${it.code} · ${it.source}" } ?: "XAU/USD · 新浪财经",
                    fontSize = 9.5.sp,
                    color = GoldColors.InkFaint
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("行情时间", fontSize = 9.sp, color = GoldColors.InkFaint)
                Text(
                    quote?.sourceTime?.ifBlank { "--:--:--" } ?: "--:--:--",
                    style = numStyle(13, FontWeight.Bold, GoldColors.AmberDeep)
                )
            }
        }

        Spacer(Modifier.height(11.dp))

        Text(fmtNum(priceValue, unit), style = numStyle(38, FontWeight.Black, GoldColors.Ink), maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(unit.label, fontSize = 11.sp, color = GoldColors.InkSoft)
            val dateText = quote?.sourceDate.orEmpty()
            if (dateText.isNotBlank()) {
                Spacer(Modifier.width(6.dp))
                Text("· $dateText", fontSize = 10.sp, color = GoldColors.InkFaint)
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (quote != null) {
                // 涨跌额必须按当前计价单位换算，否则切到元/克还显示美元差额
                val changeConv = quote.let { q ->
                    val p = convert(q.price, q.rawUnit, unit, usdcny)
                    val pc = convert(q.prevClose, q.rawUnit, unit, usdcny)
                    if (p != null && pc != null) p - pc else null
                }
                ChangeBadge(quote, change = changeConv, unit = unit)
                Spacer(Modifier.width(7.dp))
                Text("较昨收", fontSize = 10.sp, color = GoldColors.InkFaint)
                Spacer(Modifier.width(7.dp))
            }
            StatusPill(state = state, hasData = quote != null)
        }

        Spacer(Modifier.height(10.dp))

        SegmentedControl(
            options = ChartRange.entries.map { it.label },
            selectedIndex = ChartRange.entries.indexOf(range),
            onSelect = { onRange(ChartRange.entries[it]) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            when (range) {
                ChartRange.SECOND ->
                    if (secConv.size > 1) {
                        AxisLineChart(secConv, trendColor, unit, heroOpen, Modifier.fillMaxSize())
                    } else {
                        ChartHint("正在采集秒级价格…")
                    }

                ChartRange.MINUTE ->
                    if (minConv.size > 1) {
                        AxisLineChart(minConv, trendColor, unit, heroOpen, Modifier.fillMaxSize())
                    } else {
                        ChartHint(if (chartLoading) "分时数据加载中…" else "暂无分时数据")
                    }

                ChartRange.DAY ->
                    if (dayConv.isNotEmpty()) {
                        AxisCandleChart(dayConv, unit, Modifier.fillMaxSize())
                    } else {
                        ChartHint(if (chartLoading) "日 K 加载中…" else "暂无日 K 数据")
                    }

                ChartRange.WEEK ->
                    if (weekConv.isNotEmpty()) {
                        AxisCandleChart(weekConv, unit, Modifier.fillMaxSize())
                    } else {
                        ChartHint(if (chartLoading) "周 K 加载中…" else "暂无周 K 数据")
                    }
            }
        }

        if (chartNote != null) {
            Spacer(Modifier.height(5.dp))
            Text(chartNote, fontSize = 9.sp, color = GoldColors.AmberDeep.copy(alpha = 0.85f))
        }

        val extremes: Pair<Double, Double>? = when (range) {
            ChartRange.SECOND -> if (secConv.size > 1) secConv.minOf { it.value } to secConv.maxOf { it.value } else null
            ChartRange.MINUTE -> if (minConv.size > 1) minConv.minOf { it.value } to minConv.maxOf { it.value } else null
            ChartRange.DAY -> if (dayConv.isNotEmpty()) dayConv.minOf { it.low } to dayConv.maxOf { it.high } else null
            ChartRange.WEEK -> if (weekConv.isNotEmpty()) weekConv.minOf { it.low } to weekConv.maxOf { it.high } else null
        }

        Spacer(Modifier.height(6.dp))
        if (extremes != null) {
            val basis = heroOpen
            val lowColor = if (basis != null && extremes.first >= basis) GoldColors.Up else GoldColors.Down
            val highColor = if (basis != null && extremes.second >= basis) GoldColors.Up else GoldColors.Down
            val scopeLabel = when (range) {
                ChartRange.SECOND -> "近段"
                ChartRange.MINUTE -> "今日"
                else -> "图中"
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$scopeLabel 最低 ", fontSize = 8.5.sp, color = GoldColors.InkFaint)
                Text(fmtNum(extremes.first, unit), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = lowColor)
                Text("   $scopeLabel 最高 ", fontSize = 8.5.sp, color = GoldColors.InkFaint)
                Text(fmtNum(extremes.second, unit), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = highColor)
                Text("  ${unit.label}", fontSize = 8.5.sp, color = GoldColors.InkFaint)
            }
            Spacer(Modifier.height(2.dp))
        }
        Text(
            text = "右侧为价格轴，底部为" + when (range) {
                ChartRange.SECOND -> "秒级时间轴"
                ChartRange.MINUTE -> "分时时间轴"
                else -> "交易日轴"
            } + when (range) {
                ChartRange.SECOND -> "；细点线为今开参考，图内极值为秒级采样值"
                ChartRange.MINUTE -> "；细点线为今开参考，图内极值为每分钟采样值"
                else -> ""
            },
            fontSize = 8.5.sp,
            color = GoldColors.InkFaint
        )

        Spacer(Modifier.height(10.dp))
        Hairline()
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniField("今开", fmtNum(quote?.let { convert(it.open, it.rawUnit, unit, usdcny) }, unit), Modifier.weight(1f))
            MiniField("最高", fmtNum(quote?.let { convert(it.high, it.rawUnit, unit, usdcny) }, unit), Modifier.weight(1f))
            MiniField("最低", fmtNum(quote?.let { convert(it.low, it.rawUnit, unit, usdcny) }, unit), Modifier.weight(1f))
            MiniField("昨收", fmtNum(quote?.let { convert(it.prevClose, it.rawUnit, unit, usdcny) }, unit), Modifier.weight(1f))
        }

        Spacer(Modifier.height(9.dp))
        Hairline()
        Spacer(Modifier.height(8.dp))
        val hours = quote?.hours ?: TradingHours.INTERNATIONAL
        Text(
            hours.sessionText(cal),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = GoldColors.AmberDeep,
            lineHeight = 14.sp,
            maxLines = 2
        )
    }
}

@Composable
private fun ChartHint(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 11.sp, color = GoldColors.InkFaint)
    }
}

@Composable
private fun StatusPill(state: MarketState?, hasData: Boolean) {
    val color = when {
        !hasData -> GoldColors.InkFaint
        state == MarketState.OPEN -> GoldColors.Down
        state == MarketState.HOLIDAY -> GoldColors.AmberDeep
        else -> GoldColors.InkFaint
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(5.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = when {
                !hasData -> "等待数据"
                else -> state?.label ?: "已停盘"
            },
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

// ---------------------------------------------------------------- 交易时段

@Composable
private fun TradingHoursCard(cal: Calendar) {
    val rows = listOf(
        Triple("国际黄金 · 伦敦 / COMEX", TradingHours.INTERNATIONAL, "XAU · GC · SI"),
        Triple("上期所 · 沪金", TradingHours.SHFE, "AU0"),
        Triple("上金所 · 黄金 T+D", TradingHours.SGE_TD, "AUTD"),
        Triple("上金所 · 沪金 99.99", TradingHours.SGE_SPOT, "AU9999"),
        Triple("在岸人民币", TradingHours.CNH, "USD/CNY")
    )

    SoftCard(radius = 26) {
        rows.forEachIndexed { index, row ->
            if (index > 0) {
                Spacer(Modifier.height(9.dp))
                Hairline()
                Spacer(Modifier.height(9.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row.first,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GoldColors.Ink,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                val rowState = when {
                row.second.isHoliday(cal) -> MarketState.HOLIDAY
                row.second.isOpen(cal) -> MarketState.OPEN
                else -> MarketState.CLOSED
            }
            StatusPill(state = rowState, hasData = true)
            }
            Spacer(Modifier.height(5.dp))
            Text(
                row.second.sessionText(cal),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = GoldColors.AmberDeep,
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "周内时段 " + row.second.display,
                fontSize = 9.sp,
                color = GoldColors.InkSoft,
                lineHeight = 13.sp
            )
            if (row.second.note.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(row.second.note, fontSize = 8.5.sp, color = GoldColors.InkFaint)
            }
        }
    }
}

// ---------------------------------------------------------------- 指标

@Composable
private fun MetricsGrid(snap: MarketSnapshot?) {
    val ratio = snap?.goldSilverRatio
    val converted = snap?.xauInCnyPerGram
    val premium = snap?.domesticPremium
    val usdcny = snap?.usdcny ?: 0.0

    Row(Modifier.fillMaxWidth()) {
        MetricCard(
            emoji = "⚖️",
            label = "金银比",
            value = if (ratio != null) String.format(Locale.US, "%.1f", ratio) else "—",
            sub = "黄金 ÷ 白银",
            tint = GoldColors.TintPeach,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(11.dp))
        MetricCard(
            emoji = "🪙",
            label = "国际金价折算",
            value = if (converted != null) "${fmtNum(converted, PriceUnit.CNY_G)} 元/克" else "—",
            sub = "美元金价 × 汇率",
            tint = GoldColors.TintRose,
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(11.dp))
    Row(Modifier.fillMaxWidth()) {
        MetricCard(
            emoji = "📐",
            label = "国内溢价",
            value = if (premium != null) String.format(Locale.US, "%+.2f 元/克", premium) else "—",
            sub = "上金所价 − 国际折算",
            tint = GoldColors.TintMint,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(11.dp))
        MetricCard(
            emoji = "💱",
            label = "美元人民币",
            value = if (usdcny > 0) String.format(Locale.US, "%.4f", usdcny) else "—",
            sub = "在岸人民币 CNH",
            tint = GoldColors.TintSky,
            modifier = Modifier.weight(1f)
        )
    }
}

// ---------------------------------------------------------------- 列表卡片

@Composable
private fun QuoteCard(
    quote: Quote,
    usdcny: Double,
    selected: Boolean,
    cal: Calendar,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val tint = when (quote.market) {
        Market.SPOT -> GoldColors.TintButter
        Market.FUTURES -> GoldColors.TintSky
        Market.CHINA -> GoldColors.TintRose
        Market.FX -> GoldColors.TintMint
    }
    val secondaryUnit = if (quote.rawUnit == PriceUnit.USD_OZ) PriceUnit.CNY_G else PriceUnit.USD_OZ
    val secondary = convert(quote.price, quote.rawUnit, secondaryUnit, usdcny)
    val changeColor = when {
        quote.prevClose <= 0 -> GoldColors.InkFaint
        quote.change >= 0 -> GoldColors.Up
        else -> GoldColors.Down
    }
    val state = quote.state(cal.timeInMillis)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (selected) 11.dp else 6.dp,
                shape = shape,
                clip = false,
                ambientColor = GoldColors.Shadow,
                spotColor = GoldColors.Shadow
            )
            .clip(shape)
            .background(if (selected) GoldColors.Card else GoldColors.CardTint)
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(tint),
            contentAlignment = Alignment.Center
        ) {
            Text(quote.emoji, fontSize = 17.sp)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    quote.name,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldColors.Ink,
                    maxLines = 1
                )
                Spacer(Modifier.width(6.dp))
                Tag(text = quote.code, bg = Color(0x0F000000), fg = GoldColors.InkSoft)
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (quote.prevClose > 0) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "%s%.2f%%",
                            if (quote.change >= 0) "▲ " else "▼ ",
                            kotlin.math.abs(quote.changePct)
                        ),
                        style = numStyle(11, FontWeight.Bold, changeColor)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(quote.sourceTime.ifBlank { "--:--:--" }, style = numStyle(10, FontWeight.Medium, GoldColors.InkFaint))
                Spacer(Modifier.width(5.dp))
                Text(
                    state.label,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = when (state) {
                        MarketState.OPEN -> GoldColors.Down
                        MarketState.HOLIDAY -> GoldColors.AmberDeep
                        else -> GoldColors.InkFaint
                    }
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(fmtNum(quote.price, quote.rawUnit), style = numStyle(17, FontWeight.Bold, GoldColors.Ink))
            Spacer(Modifier.height(3.dp))
            Text(
                "≈ ${fmtNum(secondary, secondaryUnit)} ${secondaryUnit.shortLabel}",
                fontSize = 9.sp,
                color = GoldColors.InkFaint,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// ---------------------------------------------------------------- 汇率换算

@Composable
private fun FxAmountCard(
    snap: MarketSnapshot?,
    amountText: String,
    base: String,
    onAmount: (String) -> Unit,
    onBase: (String) -> Unit
) {
    val rates = snap?.fxRates ?: emptyMap()
    val baseRate = rates[base] ?: 1.0
    val baseCurrency = Currencies.byCode(base) ?: Currencies.list.first()

    SoftCard(radius = 26) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("金额", fontSize = 10.sp, color = GoldColors.InkFaint)
                BasicTextField(
                    value = amountText,
                    onValueChange = { input ->
                        onAmount(input.filter { it.isDigit() || it == '.' }.take(12))
                    },
                    singleLine = true,
                    textStyle = numStyle(28, FontWeight.Black, GoldColors.Ink),
                    cursorBrush = SolidColor(GoldColors.AmberDeep),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("基准货币", fontSize = 10.sp, color = GoldColors.InkFaint)
                Text(
                    "${baseCurrency.flag} ${baseCurrency.code}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldColors.AmberDeep
                )
                Text(
                    if (base == "CNY") "在岸人民币 · 实时" else "1 ${baseCurrency.code} = ${fmtRate(baseRate)} CNY",
                    fontSize = 9.sp,
                    color = GoldColors.InkFaint
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(Currencies.list) { c ->
                FilterChip(text = c.code, selected = c.code == base, onClick = { onBase(c.code) })
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            "行情时间 ${snap?.fxTime?.ifBlank { "--:--:--" } ?: "--:--:--"} · 在岸人民币报价",
            fontSize = 9.sp,
            color = GoldColors.InkFaint
        )
    }
}

@Composable
private fun FxRateCard(snap: MarketSnapshot?, amount: Double, base: String) {
    val baseCurrency = Currencies.byCode(base) ?: Currencies.list.first()
    val rates = snap?.fxRates ?: emptyMap()
    val baseRate = rates[base] ?: 1.0

    SoftCard(radius = 26) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("1 ${baseCurrency.code} =", fontSize = 10.sp, color = GoldColors.InkFaint)
            Spacer(Modifier.weight(1f))
            Text("基准 ${baseCurrency.code} · ${baseCurrency.name}", fontSize = 9.sp, color = GoldColors.InkFaint)
        }
        Spacer(Modifier.height(8.dp))
        Currencies.list.forEachIndexed { index, c ->
            if (index > 0) {
                Spacer(Modifier.height(8.dp))
                Hairline()
                Spacer(Modifier.height(8.dp))
            }
            val rate = if (c.code == "CNY") 1.0 else rates[c.code]
            FxRow(
                currency = c,
                baseCode = base,
                converted = if (rate != null && rate > 0) amount * baseRate / rate else null,
                unitRate = if (rate != null && rate > 0 && c.code != base) baseRate / rate else null,
                isBase = c.code == base
            )
        }
    }
}

@Composable
private fun FxRow(
    currency: Currency,
    baseCode: String,
    converted: Double?,
    unitRate: Double?,
    isBase: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(currency.flag, fontSize = 15.sp)
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                currency.name,
                fontSize = 12.5.sp,
                fontWeight = if (isBase) FontWeight.Bold else FontWeight.Medium,
                color = if (isBase) GoldColors.AmberDeep else GoldColors.Ink
            )
            Text(currency.code, fontSize = 9.sp, color = GoldColors.InkFaint)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                if (converted == null) "—" else fmtMoney(converted, currency.code),
                style = numStyle(14, FontWeight.Bold, if (isBase) GoldColors.AmberDeep else GoldColors.Ink)
            )
            if (unitRate != null) {
                Text(
                    "1 $baseCode ≈ ${fmtRate(unitRate)} ${currency.code}",
                    fontSize = 8.5.sp,
                    color = GoldColors.InkFaint
                )
            }
        }
    }
}

private fun fmtRate(v: Double): String = when {
    v >= 1000 -> String.format(Locale.US, "%,.2f", v)
    v >= 1 -> String.format(Locale.US, "%.4f", v)
    v >= 0.01 -> String.format(Locale.US, "%.4f", v)
    else -> String.format(Locale.US, "%.6f", v)
}

private fun fmtMoney(v: Double, code: String): String = when {
    kotlin.math.abs(v) >= 1_000_000 -> String.format(Locale.US, "%,.0f %s", v, code)
    kotlin.math.abs(v) >= 1000 -> String.format(Locale.US, "%,.2f %s", v, code)
    else -> String.format(Locale.US, "%.2f %s", v, code)
}

// ---------------------------------------------------------------- 工具

private fun convert(value: Double, from: PriceUnit, to: PriceUnit, usdcny: Double): Double? {
    if (value <= 0.0) return null
    if (from == to) return value
    if ((from == PriceUnit.USD_OZ || to == PriceUnit.USD_OZ) && usdcny <= 0.0) return null
    return when {
        from == PriceUnit.USD_OZ && to == PriceUnit.CNY_G -> value * usdcny / OZ_TO_GRAM
        from == PriceUnit.USD_OZ && to == PriceUnit.CNY_KG -> value * usdcny / OZ_TO_GRAM * 1000.0
        from == PriceUnit.CNY_G && to == PriceUnit.USD_OZ -> value * OZ_TO_GRAM / usdcny
        from == PriceUnit.CNY_G && to == PriceUnit.CNY_KG -> value * 1000.0
        from == PriceUnit.CNY_KG && to == PriceUnit.CNY_G -> value / 1000.0
        from == PriceUnit.CNY_KG && to == PriceUnit.USD_OZ -> value / 1000.0 * OZ_TO_GRAM / usdcny
        else -> value
    }
}

private fun fmtNum(value: Double?, unit: PriceUnit): String {
    if (value == null) return "—"
    return when (unit) {
        PriceUnit.CNY_KG -> String.format(Locale.US, "%,.0f", value)
        else -> String.format(Locale.US, "%,.2f", value)
    }
}