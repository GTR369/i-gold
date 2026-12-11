package com.igold.app.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igold.app.data.PriceUnit
import com.igold.app.data.Quote
import java.util.Locale

/** 圆润白色卡片，带暖色柔和阴影 */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    radius: Int = 28,
    color: Color = GoldColors.Card,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius.dp)
    Column(
        modifier = modifier
            .shadow(
                elevation = 9.dp,
                shape = shape,
                clip = false,
                ambientColor = GoldColors.Shadow,
                spotColor = GoldColors.Shadow
            )
            .clip(shape)
            .background(color)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        content = content
    )
}

@Composable
fun Tag(
    text: String,
    bg: Color = GoldColors.TintPeach,
    fg: Color = GoldColors.AmberDeep,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        color = fg,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/** 呼吸感的实时小圆点 */
@Composable
fun LiveDot(color: Color = GoldColors.Up, size: Int = 8) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val scale by transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val fade by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fade"
    )
    Box(
        Modifier
            .size(size.dp)
            .scale(scale)
            .alpha(fade)
            .clip(CircleShape)
            .background(color)
    )
}

/** 迷你走势线 */
@Composable
fun Sparkline(
    values: List<Double>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minV = values.min()
        val maxV = values.max()
        val range = (maxV - minV).let { if (it < 1e-9) 1.0 else it }
        val stepX = size.width / (values.size - 1).toFloat()
        val topPad = size.height * 0.10f
        val usable = size.height * 0.80f

        val path = Path()
        values.forEachIndexed { index, value ->
            val x = stepX * index
            val ratio = ((value - minV) / range).toFloat()
            val y = topPad + usable - ratio * usable
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        val fillPath = Path().apply {
            addPath(path)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0f))
            )
        )
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        val lastRatio = ((values.last() - minV) / range).toFloat()
        val lastPoint = Offset(size.width, topPad + usable - lastRatio * usable)
        drawCircle(color = color.copy(alpha = 0.18f), radius = 6.dp.toPx(), center = lastPoint)
        drawCircle(color = color, radius = 2.6.dp.toPx(), center = lastPoint)
    }
}

/** 涨跌胶囊 */
@Composable
fun ChangeBadge(
    quote: Quote,
    change: Double? = null,
    unit: PriceUnit = quote.rawUnit,
    modifier: Modifier = Modifier
) {
    if (quote.prevClose <= 0.0) {
        Tag(text = "实时", bg = GoldColors.TintMint, fg = GoldColors.Down, modifier = modifier)
        return
    }
    val shownChange = change ?: quote.change
    val up = shownChange >= 0
    val c = if (up) GoldColors.Up else GoldColors.Down
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(c.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(if (up) "▲" else "▼", fontSize = 9.sp, color = c, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(4.dp))
        Text(
            text = if (unit == PriceUnit.CNY_KG) String.format(Locale.US, "%+,.0f", shownChange)
                   else String.format(Locale.US, "%+,.2f", shownChange),
            style = numStyle(12, FontWeight.Bold, c)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = String.format(Locale.US, "%+.2f%%", quote.changePct),
            style = numStyle(12, FontWeight.SemiBold, c)
        )
    }
}

/** iOS 风格分段控件 */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GoldColors.SegBg)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .then(
                        if (selected) Modifier.shadow(
                            3.dp,
                            RoundedCornerShape(13.dp),
                            false,
                            GoldColors.Shadow,
                            GoldColors.Shadow
                        ) else Modifier
                    )
                    .background(if (selected) GoldColors.Thumb else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) GoldColors.AmberDeep else GoldColors.InkSoft
                )
            }
        }
    }
}

/** 过滤胶囊 */
@Composable
fun FilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (selected) {
                    Modifier.background(
                        Brush.linearGradient(listOf(Color(0xFFFFC071), Color(0xFFF0923E)))
                    )
                } else {
                    Modifier
                        .background(GoldColors.Card)
                        .border(1.dp, GoldColors.Border, RoundedCornerShape(50))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFF4A2A0C) else GoldColors.InkSoft
        )
    }
}

/** 卡片内的小字段 */
@Composable
fun MiniField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, fontSize = 10.sp, color = GoldColors.InkFaint)
        Spacer(Modifier.height(2.dp))
        Text(value, style = numStyle(12, FontWeight.SemiBold, GoldColors.Ink))
    }
}

/** 指标小方卡 */
@Composable
fun MetricCard(
    emoji: String,
    label: String,
    value: String,
    sub: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .shadow(7.dp, shape, false, GoldColors.Shadow, GoldColors.Shadow)
            .clip(shape)
            .background(tint)
            .padding(horizontal = 13.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 13.sp)
            Spacer(Modifier.width(5.dp))
            Text(label, fontSize = 10.sp, color = GoldColors.InkSoft, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(7.dp))
        Text(value, style = numStyle(17, FontWeight.Bold, GoldColors.Ink), maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(sub, fontSize = 9.sp, color = GoldColors.InkFaint, maxLines = 1)
    }
}

/** 背景装饰：暖色光斑 */
@Composable
fun AmbientBackground() {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GoldColors.Glow[0].copy(alpha = 0.55f), Color.Transparent),
                center = Offset(size.width * 0.95f, size.height * 0.02f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.95f, size.height * 0.02f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GoldColors.Glow[1].copy(alpha = 0.45f), Color.Transparent),
                center = Offset(size.width * 0.02f, size.height * 0.42f),
                radius = size.width * 0.75f
            ),
            radius = size.width * 0.75f,
            center = Offset(size.width * 0.02f, size.height * 0.42f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GoldColors.Glow[2].copy(alpha = 0.35f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.95f),
                radius = size.width * 0.8f
            ),
            radius = size.width * 0.8f,
            center = Offset(size.width * 0.85f, size.height * 0.95f)
        )
    }
}

/** 细分割线 */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(GoldColors.HairLine)
    )
}

@Composable
fun RowSpace(height: Int) {
    Spacer(Modifier.height(height.dp))
}

@Composable
fun ColSpace(width: Int) {
    Spacer(Modifier.width(width.dp))
}