package com.igold.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igold.app.BuildConfig

/** 页面路由 */
sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    data class Doc(val title: String, val body: String) : Screen
}

object Docs {
    const val GUIDE = "使用指南"
    const val PERMISSION = "权限说明"
    const val PRIVACY = "隐私政策"
    const val TERMS = "用户协议"
    const val ABOUT_APP = "APP 简介"

    fun body(title: String): String = when (title) {
        GUIDE -> GUIDE_TEXT
        PERMISSION -> PERMISSION_TEXT
        PRIVACY -> PRIVACY_TEXT
        TERMS -> TERMS_TEXT
        else -> ABOUT_TEXT
    }

    private val GUIDE_TEXT = """
i黄金只做一件事：把国际金价和人民币金价用秒级数据讲清楚。

一、顶部实时栏
· 绿色圆点表示数据在线，灰色表示离线；
· 大号时间是本机时间，每秒跳动；
· 右侧「行情时间」是数据源返回的秒级时间；
· 刷新间隔可选 1s / 3s / 5s / 10s，也可点「立即刷新」；默认 1 秒，重新打开 App 会回到 1 秒。

二、主图卡片
· 大号价格是当前主品种最新价，下面是涨跌额与涨跌幅；
· 图表默认打开分时；另有秒时 / 日K / 周K 三个标签可切换，秒时是逐笔跳动的实时曲线。每次彻底关闭再打开都回到分时；
· 图表右侧价格刻度跟随计价单位（切到元/克就是元/克的刻度），底部是时间刻度；
· 秒时 / 分时整条走势线只用一个颜色：最新价高于今开为红、低于今开为绿，填充色与最新价圆点同色，不逐段跳色；图中灰色细点线就是今开位置；K 线本身红涨绿跌；
· 图内用「高 / 低」小标签标出当前区间的最高价与最低价，并附上出现的时间点（K 线为日期），标签画在走势之外、用小箭头指回价位；
· 图下方再给一次区间最低 / 最高的具体数值（分时写「今日」、秒时写「近段」，都是曲线上的采样极值），颜色以「今日开盘价」为基准：高于今开是涨（红），低于今开是跌（绿），所以最低价也可能显示红色；
· 「今开 / 最高 / 最低 / 昨收」为该品种当日数据；
· 卡片顶部标注该品种的交易时段与实时开关盘状态。

三、计价单位
美元/盎司、元/克、元/千克三档切换，换算使用实时在岸人民币汇率；默认元/克，重新打开 App 回到元/克。切换后大号价格、图表价格轴、开高低收一起换算，刻度单位始终与所选单位一致。

四、可收纳的三个板块
主图下面的「交易时段」「行情列表」「汇率换算」做成了可收纳的大选项：默认收起，只显示标题和一行摘要（如当前几个品种在交易、共几个品种、基准货币）；点一下标题卡片即展开对应内容，箭头会转 90°，再点收起。同一时间只展开一个，页面始终不会太长。

五、汇率换算（页面底部独立板块）
不塞在行情列表里，滑到页面最下方单独一块：默认 100 元人民币（重新打开 App 也回到 100 元），先输入金额、点币种胶囊换基准货币，下面一次列出 17 种货币的换算结果，覆盖美元、欧元、日元、英镑、港元、澳元、加元、瑞士法郎、新加坡元、韩元、新西兰元、林吉特、新台币、卢布、印度卢比、土耳其里拉等常见币种。

六、冷启动默认值
彻底关闭（从后台划掉）再打开，固定为：刷新 1 秒、图表分时、计价 元/克、汇率金额 100 元人民币。过程中的临时改动只对本次运行有效；只有「主界面风格」会被记住。

七、图内「高 / 低」与下方「最高 / 最低」为何不一样
两个数字口径不同，都是对的：

· 图内的「今日最低 / 今日最高」取自图表曲线上的采样点——分时是每 1 分钟一个价格，秒时是每秒一个点，只包含采样那一刻的价格；
· 卡片下方的「今开 / 最高 / 最低 / 昨收」是数据源的逐笔统计，一分钟之内的瞬时冲高、插针下探都会算进去；
· 因此图内极值通常落在快照高低之间、范围更窄。例如快照是 最低 805.93 / 最高 824.91，图上可能显示 最低 806.48 / 最高 824.40，差的那几毛钱就是采样间隙里的瞬时价格，不是数据错误；
· 想知道当天真实高低点，看下方「最高 / 最低」；想知道当前相对今开是涨是跌，看线条颜色和今开参考点线。

八、设置
右上角滑杆按钮进入。通用分组里可改主界面风格（浅色 / 深色 / 跟随系统）、刷新频率、计价单位，另有使用指南、恢复默认设置。
""".trimIndent()

    private val PERMISSION_TEXT = """
本应用只申请两项权限：

· 网络访问（INTERNET）：获取公开行情数据；
· 网络状态（ACCESS_NETWORK_STATE）：判断当前是否联网，用于显示在线 / 离线状态。

不申请定位、通讯录、相册、麦克风、通知等任何其他权限；不读取设备标识码；不在后台常驻，不驻留通知。
""".trimIndent()

    private val PRIVACY_TEXT = """
i黄金不收集、不上传任何个人数据。

· 应用内没有账号体系，无需注册或登录；
· 不申请定位、通讯录、短信、相册等敏感权限；
· 行情与汇率来自公开接口，请求中只包含品种代码，不含任何用户信息；
· 应用不做本地埋点，不集成第三方统计 SDK；
· 全部数据仅保存在运行内存中，卸载应用即清除。

如果未来版本的数据处理方式有调整，会在应用内明确告知。
""".trimIndent()

    private val TERMS_TEXT = """
1. 本应用为行情查看工具，仅供个人参考，不构成任何投资建议、要约或收益承诺。

2. 行情数据来自第三方公开接口，可能存在延迟、中断、错漏，请以交易所、银行官方报价为准。

3. 用户依据本应用信息做出的任何决策及其后果，由用户自行承担。

4. 应用内涉及的品种名称、商标、标识归各自权利人所有。

5. 继续使用本应用即表示已阅读并接受本协议。
""".trimIndent()

    private val ABOUT_TEXT = """
i黄金（iGold）是一个专注于黄金价格的轻量行情应用。

· 一屏看懂：伦敦金现、COMEX 黄金与白银、沪金主连、黄金 T+D、沪金 99.99
· 秒级刷新：1 / 3 / 5 / 10 秒可选，所有时间戳精确到秒
· 双币视角：美元/盎司 与 元/克、元/千克 实时互换
· 图表齐全：默认分时，另有秒时、日K、周K，带完整坐标轴
· 冷启动固定：1 秒 · 分时 · 元/克 · 100 元，重开即复位
· 交易时段：每个品种的开盘、停盘时间与当前状态
· 汇率换算：页面底部独立板块，17 种常见货币互算
""".trimIndent()
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDoc: (String) -> Unit,
    themeMode: Int = 2,
    onThemeMode: (Int) -> Unit = {},
    intervalSec: Int = 1,
    onInterval: (Int) -> Unit = {},
    unitIndex: Int = 1,
    onUnit: (Int) -> Unit = {},
    onReset: () -> Unit = {}
) {
    val intervals = listOf(1, 3, 5, 10)
    val units = listOf("美元/盎司", "元/克", "元/千克")
    val themes = listOf("浅色", "深色", "跟随系统")

    var docTitle by remember { mutableStateOf("") }
    var originFrac by remember { mutableFloatStateOf(0.5f) }
    val docState = remember { MutableTransitionState(false) }
    val overlayOn = docState.currentState || !docState.isIdle

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(GoldColors.CreamTop, GoldColors.CreamMid, GoldColors.CreamBottom)
                )
            )
    ) {
        val rootHeight = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val openDoc: (String, Float) -> Unit = { title, y ->
            if (!docState.currentState) {
                docTitle = title
                originFrac = (y / rootHeight).coerceIn(0.10f, 0.90f)
                docState.targetState = true
                onOpenDoc(title)
            }
        }
        val closeDoc: () -> Unit = { docState.targetState = false }

        BackHandler(enabled = overlayOn) { closeDoc() }

        AmbientBackground()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BackButton(onBack)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "设置",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = GoldColors.Ink
                    )
                }
            }

            item { SectionLabel("通用") }

            item {
                ListCard {
                    SettingSection(
                        title = "主界面风格",
                        sub = "深色模式下所有卡片、图表、文字同步适配"
                    ) {
                        SegmentedControl(
                            options = themes,
                            selectedIndex = themeMode.coerceIn(0, 2),
                            onSelect = onThemeMode,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RowDivider()
                    SettingSection(title = "刷新频率", sub = "仅本次运行有效，重新打开 App 会回到 1 秒") {
                        SegmentedControl(
                            options = intervals.map { "${it}s" },
                            selectedIndex = intervals.indexOf(intervalSec).coerceAtLeast(0),
                            onSelect = { onInterval(intervals[it]) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RowDivider()
                    SettingSection(title = "计价单位", sub = "仅本次运行有效，重新打开 App 会回到 元/克") {
                        SegmentedControl(
                            options = units,
                            selectedIndex = unitIndex.coerceIn(0, 2),
                            onSelect = onUnit,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RowDivider()
                    DocRow(
                        glyph = "?",
                        glyphBg = Color(0xFF3FC1D4),
                        title = "使用指南",
                        onOpen = { y -> openDoc(Docs.GUIDE, y) }
                    )
                    RowDivider()
                    ListRow(
                        glyph = "↺",
                        glyphBg = Color(0xFF9B9B9F),
                        title = "恢复默认设置",
                        value = "重置",
                        onClick = onReset
                    )
                }
            }

            item {
                Text(
                    "冷启动默认：1 秒刷新 · 分时图 · 元/克 · 100 元人民币；" +
                        "过程中改动只在本次运行生效，主界面风格会被记住。",
                    fontSize = 9.5.sp,
                    color = GoldColors.InkFaint,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item { SectionLabel("隐私与协议") }

            item {
                ListCard {
                    DocRow(
                        glyph = "!",
                        glyphBg = Color(0xFF2E8BF0),
                        title = Docs.PERMISSION,
                        onOpen = { y -> openDoc(Docs.PERMISSION, y) }
                    )
                    RowDivider()
                    DocRow(
                        glyph = "◎",
                        glyphBg = Color(0xFF7A6BF0),
                        title = Docs.PRIVACY,
                        onOpen = { y -> openDoc(Docs.PRIVACY, y) }
                    )
                    RowDivider()
                    DocRow(
                        glyph = "≡",
                        glyphBg = Color(0xFF9B9B9F),
                        title = Docs.TERMS,
                        onOpen = { y -> openDoc(Docs.TERMS, y) }
                    )
                }
            }

            item { SectionLabel("关于") }

            item {
                ListCard {
                    DocRow(
                        glyph = "T",
                        glyphBg = Color(0xFFFF5470),
                        title = Docs.ABOUT_APP,
                        onOpen = { y -> openDoc(Docs.ABOUT_APP, y) }
                    )
                    RowDivider()
                    ListRow(
                        glyph = "●",
                        glyphBg = Color(0xFFB96CF0),
                        title = "制作者",
                        value = "JasonFreeman"
                    )
                    RowDivider()
                    ListRow(
                        glyph = "#",
                        glyphBg = Color(0xFF3FC1D4),
                        title = "版本",
                        value = BuildConfig.VERSION_NAME
                    )
                }
            }

            item {
                Text(
                    "i黄金 ${BuildConfig.VERSION_NAME} · 行情来自公开接口，仅供参考",
                    fontSize = 10.sp,
                    color = GoldColors.InkFaint,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        if (overlayOn) {
            val scrim by animateFloatAsState(
                targetValue = if (docState.targetState) 1f else 0f,
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                label = "scrim"
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(GoldColors.Ink.copy(alpha = 0.34f * scrim))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { closeDoc() }
            )
            val origin = TransformOrigin(0.5f, originFrac)
            AnimatedVisibility(
                visibleState = docState,
                enter = fadeIn(tween(150)) + scaleIn(
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
                    initialScale = 0.04f,
                    transformOrigin = origin
                ),
                exit = fadeOut(tween(140)) + scaleOut(
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                    targetScale = 0.04f,
                    transformOrigin = origin
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    DocSheetCard(
                        title = docTitle,
                        body = Docs.body(docTitle),
                        maxHeight = maxHeight * 0.72f,
                        onClose = { closeDoc() }
                    )
                }
            }
        }
    }
}

/** 带位置上报的文档行：用于让浮层从被点的这一行"长"出来 */
@Composable
private fun DocRow(glyph: String, glyphBg: Color, title: String, onOpen: (Float) -> Unit) {
    var centerY by remember { mutableFloatStateOf(0f) }
    Box(
        Modifier.onGloballyPositioned { coords ->
            centerY = coords.positionInRoot().y + coords.size.height / 2f
        }
    ) {
        ListRow(glyph = glyph, glyphBg = glyphBg, title = title, onClick = { onOpen(centerY) })
    }
}

/** 文档浮层卡片：标题 + 滚动正文 + 关闭 */
@Composable
fun DocSheetCard(
    title: String,
    body: String,
    maxHeight: Dp,
    onClose: () -> Unit
) {
    Column(
        Modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .heightIn(max = maxHeight)
            .shadow(22.dp, RoundedCornerShape(26.dp), false, GoldColors.Shadow, GoldColors.Shadow)
            .clip(RoundedCornerShape(26.dp))
            .background(GoldColors.Card)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        Row(
            Modifier.padding(start = 20.dp, end = 14.dp, top = 16.dp, bottom = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Black, color = GoldColors.Ink)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(GoldColors.SegBg)
                    .clickable { onClose() },
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.size(11.dp)) {
                    val sw = size.height * 0.16f
                    drawLine(
                        GoldColors.InkSoft,
                        Offset(0f, 0f),
                        Offset(size.width, size.height),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        GoldColors.InkSoft,
                        Offset(size.width, 0f),
                        Offset(0f, size.height),
                        strokeWidth = sw,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        Hairline()
        Box(Modifier.fillMaxWidth().weight(1f, fill = false)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp)
            ) {
                Text(
                    text = body,
                    fontSize = 12.5.sp,
                    lineHeight = 21.sp,
                    color = GoldColors.Ink.copy(alpha = 0.88f)
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(16.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(GoldColors.Card.copy(alpha = 0f), GoldColors.Card)
                        )
                    )
            )
        }
        Hairline()
        Box(
            Modifier
                .padding(14.dp)
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(GoldColors.TintPeach)
                .clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            Text("关闭", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = GoldColors.AmberDeep)
        }
    }
}

@Composable
fun DocScreen(title: String, body: String, onBack: () -> Unit) {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack)
                Spacer(Modifier.width(10.dp))
                Text(
                    title,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    color = GoldColors.Ink
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                SoftCard(radius = 24) {
                    Text(
                        text = body,
                        fontSize = 12.5.sp,
                        lineHeight = 21.sp,
                        color = GoldColors.Ink.copy(alpha = 0.82f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "i黄金 ${BuildConfig.VERSION_NAME} · 行情来自公开接口，仅供参考",
                    fontSize = 9.5.sp,
                    color = GoldColors.InkFaint,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .shadow(5.dp, RoundedCornerShape(12.dp), false, GoldColors.Shadow, GoldColors.Shadow)
            .clip(RoundedCornerShape(12.dp))
            .background(GoldColors.Card)
            .clickable { onBack() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(16.dp)) {
            val w = size.width
            val h = size.height
            val sw = h * 0.14f
            drawLine(
                GoldColors.AmberDeep,
                Offset(w * 0.62f, h * 0.20f),
                Offset(w * 0.30f, h * 0.50f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
            drawLine(
                GoldColors.AmberDeep,
                Offset(w * 0.30f, h * 0.50f),
                Offset(w * 0.62f, h * 0.80f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun SettingSection(
    title: String,
    sub: String? = null,
    content: @Composable () -> Unit
) {
    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = GoldColors.Ink)
        if (sub != null) {
            Spacer(Modifier.height(2.dp))
            Text(sub, fontSize = 9.5.sp, color = GoldColors.InkFaint)
        }
        Spacer(Modifier.height(9.dp))
        content()
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = GoldColors.InkSoft,
        modifier = Modifier.padding(start = 6.dp, top = 2.dp)
    )
}

@Composable
private fun ListCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, shape, false, GoldColors.Shadow, GoldColors.Shadow)
            .clip(shape)
            .background(GoldColors.Card)
    ) {
        content()
    }
}

@Composable
private fun RowDivider() {
    Box(
        Modifier
            .padding(start = 58.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(GoldColors.HairLine)
    )
}

@Composable
private fun ListRow(
    glyph: String,
    glyphBg: Color,
    title: String,
    value: String? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(29.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(glyphBg),
            contentAlignment = Alignment.Center
        ) {
            Text(glyph, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(Modifier.width(13.dp))
        Text(
            title,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            color = GoldColors.Ink,
            modifier = Modifier.weight(1f)
        )
        if (value != null) {
            Text(value, fontSize = 13.sp, color = GoldColors.InkFaint)
        }
        if (onClick != null) {
            Spacer(Modifier.width(6.dp))
            Text("›", fontSize = 17.sp, color = GoldColors.InkFaint.copy(alpha = 0.7f))
        }
    }
}