package com.igold.app.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.igold.app.data.Candle
import com.igold.app.data.ChartPoint
import com.igold.app.data.PriceUnit
import java.util.Locale

private fun decimalsFor(unit: PriceUnit): Int =
    if (unit == PriceUnit.CNY_KG) 0 else 2

/** 坐标轴 / 极值统一按当前计价单位格式化 */
private fun fmtUnit(v: Double, unit: PriceUnit): String =
    String.format(Locale.US, "%,.${decimalsFor(unit)}f", v)

private fun shortDate(d: String): String = when {
    d.length >= 10 -> d.substring(5, 10)
    else -> d
}

/**
 * 极值标签：放在数据区之外的留白里，用小三角指回对应价位，
 * 不会被折线或 K 线压住。
 */
private fun DrawScope.drawExtremeTag(
    paint: Paint,
    text: String,
    xCenter: Float,
    lineY: Float,
    above: Boolean,
    plotW: Float,
    plotH: Float
) {
    paint.textSize = 8.5.dp.toPx()
    paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    paint.color = GoldColors.AmberDeep.toArgb()
    paint.textAlign = Paint.Align.LEFT

    val tw = paint.measureText(text)
    val padH = 4.5.dp.toPx()
    val w = tw + padH * 2
    val h = 14.dp.toPx()
    val left = (xCenter - w / 2f).coerceIn(
        1.5.dp.toPx(),
        (plotW - w - 1.5.dp.toPx()).coerceAtLeast(1.5.dp.toPx())
    )
    val top = if (above) lineY - h - 6.dp.toPx() else lineY + 6.dp.toPx()
    val t = top.coerceIn(0f, (plotH - h).coerceAtLeast(0f))

    drawRoundRect(
        color = GoldColors.Card,
        topLeft = Offset(left, t),
        size = Size(w, h),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
    )
    drawRoundRect(
        color = GoldColors.Amber.copy(alpha = 0.30f),
        topLeft = Offset(left, t),
        size = Size(w, h),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        style = Stroke(width = 0.6.dp.toPx())
    )
    drawContext.canvas.nativeCanvas.drawText(
        text,
        left + padH,
        t + h / 2f + paint.textSize * 0.36f,
        paint
    )

    // 指向价位的小三角
    val tipX = xCenter.coerceIn(left + 7.dp.toPx(), left + w - 7.dp.toPx())
    val baseY = if (above) t + h else t
    val tipY = if (above) lineY - 1.dp.toPx() else lineY + 1.dp.toPx()
    val halfW = 3.dp.toPx()
    val arrow = Path().apply {
        moveTo(tipX - halfW, baseY)
        lineTo(tipX + halfW, baseY)
        lineTo(tipX, tipY)
        close()
    }
    drawPath(arrow, color = GoldColors.Amber.copy(alpha = 0.75f))
}

/**
 * 带坐标轴的折线图：右侧价格刻度（跟随计价单位）+ 底部时间刻度 + 高低价标签
 */
@Composable
fun AxisLineChart(
    points: List<ChartPoint>,
    color: Color,
    unit: PriceUnit = PriceUnit.USD_OZ,
    openValue: Double? = null,
    modifier: Modifier = Modifier
) {
    val paint = remember {
        Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
    }
    Canvas(modifier) {
        if (points.size < 2) return@Canvas
        val rightPad = 54.dp.toPx()
        val bottomPad = 17.dp.toPx()
        val plotW = size.width - rightPad
        val plotH = size.height - bottomPad
        if (plotW <= 0 || plotH <= 0) return@Canvas

        val values = points.map { it.value }
        var rawMax = values.max()
        var rawMin = values.min()
        // 先记住真实极值的位置，再决定要不要人为拉开区间
        val trueMax = rawMax
        val trueMin = rawMin
        val maxIndex = values.indexOf(rawMax).coerceAtLeast(0)
        val minIndex = values.indexOf(rawMin).coerceAtLeast(0)
        if (rawMax - rawMin < 1e-9) {
            rawMax += 0.5
            rawMin -= 0.5
        }

        // 上下各留出标签高度，数据不贴边，标签永远在走势之外
        val margin = 24.dp.toPx()
        val usable = (plotH - margin * 2f).coerceAtLeast(1f)
        val scale = usable / (rawMax - rawMin)
        fun yOf(v: Double): Float = (margin + ((rawMax - v) * scale)).toFloat()
        val dispMax = rawMax + margin / scale
        val dispMin = rawMin - margin / scale

        paint.textSize = 9.5.dp.toPx()
        paint.color = GoldColors.AxisText.toArgb()
        paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()), 0f)

        // 网格 + 右侧价格刻度
        for (i in 0..3) {
            val ratio = i / 3f
            val y = plotH * ratio
            drawLine(
                color = GoldColors.Grid,
                start = Offset(0f, y),
                end = Offset(plotW, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )
            paint.textAlign = Paint.Align.LEFT
            drawContext.canvas.nativeCanvas.drawText(
                fmtUnit(dispMax - (dispMax - dispMin) * ratio, unit),
                plotW + 7.dp.toPx(),
                y + 3.6.dp.toPx(),
                paint
            )
        }

        drawLine(
            color = GoldColors.Axis,
            start = Offset(plotW, 0f),
            end = Offset(plotW, plotH),
            strokeWidth = 1.2.dp.toPx()
        )
        drawLine(
            color = GoldColors.Axis,
            start = Offset(0f, plotH),
            end = Offset(plotW, plotH),
            strokeWidth = 1.2.dp.toPx()
        )

        // 高低位参考虚线
        val stepX = plotW / (points.size - 1).toFloat()
        val extremeDash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()), 0f)
        listOf(yOf(rawMax), yOf(rawMin)).forEach { y ->
            drawLine(
                color = GoldColors.Amber.copy(alpha = 0.45f),
                start = Offset(0f, y),
                end = Offset(plotW, y),
                strokeWidth = 0.9.dp.toPx(),
                pathEffect = extremeDash
            )
        }

        // 走势方向：相对今开（没有今开就用区间起点）判断红涨绿跌
        val basis = openValue ?: points.first().value
        val dirColor = if (points.last().value >= basis) GoldColors.Up else GoldColors.Down

        // 填充（按整体方向染色）
        val fill = Path().apply {
            moveTo(0f, yOf(points.first().value))
            points.forEachIndexed { index, p -> lineTo(stepX * index, yOf(p.value)) }
            lineTo(plotW, plotH)
            lineTo(0f, plotH)
            close()
        }
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(dirColor.copy(alpha = 0.16f), dirColor.copy(alpha = 0f)),
                startY = 0f,
                endY = plotH
            )
        )

        // 折线：单一颜色（按当日整体涨跌），避免逐段跳色造成视觉杂乱
        val linePath = Path()
        points.forEachIndexed { index, p ->
            val x = stepX * index
            val y = yOf(p.value)
            if (index == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
        }
        drawPath(
            path = linePath,
            color = dirColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 今开参考线：走势在它上方即涨、下方即跌
        if (openValue != null && openValue in rawMin..rawMax) {
            val oy = yOf(openValue)
            drawLine(
                color = GoldColors.AxisText.copy(alpha = 0.55f),
                start = Offset(0f, oy),
                end = Offset(plotW, oy),
                strokeWidth = 0.9.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5.dp.toPx(), 4.dp.toPx()), 0f)
            )
            drawCircle(
                color = GoldColors.AxisText.copy(alpha = 0.7f),
                radius = 1.6.dp.toPx(),
                center = Offset(2.5.dp.toPx(), oy)
            )
        }

        // 最高 / 最低标签（在走势带之外的留白里）
        drawExtremeTag(
            paint,
            "高 ${fmtUnit(trueMax, unit)} · ${points[maxIndex].label}",
            stepX * maxIndex, yOf(rawMax), true, plotW, plotH
        )
        drawExtremeTag(
            paint,
            "低 ${fmtUnit(trueMin, unit)} · ${points[minIndex].label}",
            stepX * minIndex, yOf(rawMin), false, plotW, plotH
        )

        // 最新价位置（只留圆点，避免多条虚线打架）
        val lastY = yOf(points.last().value)
        drawCircle(color = dirColor.copy(alpha = 0.16f), radius = 5.dp.toPx(), center = Offset(plotW, lastY))
        drawCircle(color = dirColor, radius = 2.2.dp.toPx(), center = Offset(plotW, lastY))

        // 底部时间刻度
        val first = points.first().label
        val mid = points[points.size / 2].label
        val last = points.last().label
        val yText = size.height - 3.dp.toPx()
        paint.color = GoldColors.AxisText.toArgb()
        paint.textSize = 9.5.dp.toPx()
        paint.textAlign = Paint.Align.LEFT
        drawContext.canvas.nativeCanvas.drawText(first, 0f, yText, paint)
        paint.textAlign = Paint.Align.CENTER
        drawContext.canvas.nativeCanvas.drawText(mid, plotW / 2f, yText, paint)
        paint.textAlign = Paint.Align.RIGHT
        drawContext.canvas.nativeCanvas.drawText(last, plotW, yText, paint)
    }
}

/**
 * 带坐标轴的 K 线图：右侧价格刻度（跟随计价单位）+ 底部日期刻度 + 高低价标签
 */
@Composable
fun AxisCandleChart(
    candles: List<Candle>,
    unit: PriceUnit = PriceUnit.USD_OZ,
    modifier: Modifier = Modifier
) {
    val paint = remember {
        Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
    }
    Canvas(modifier) {
        if (candles.isEmpty()) return@Canvas
        val rightPad = 54.dp.toPx()
        val bottomPad = 17.dp.toPx()
        val plotW = size.width - rightPad
        val plotH = size.height - bottomPad
        if (plotW <= 0 || plotH <= 0) return@Canvas

        var rawMax = candles.maxOf { it.high }
        var rawMin = candles.minOf { it.low }
        val trueMax = rawMax
        val trueMin = rawMin
        if (rawMax - rawMin < 1e-9) {
            rawMax += 0.5
            rawMin -= 0.5
        }

        val margin = 24.dp.toPx()
        val usable = (plotH - margin * 2f).coerceAtLeast(1f)
        val scale = usable / (rawMax - rawMin)
        fun yOf(v: Double): Float = (margin + ((rawMax - v) * scale)).toFloat()
        val dispMax = rawMax + margin / scale
        val dispMin = rawMin - margin / scale

        paint.textSize = 9.5.dp.toPx()
        paint.color = GoldColors.AxisText.toArgb()
        paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()), 0f)

        for (i in 0..3) {
            val ratio = i / 3f
            val y = plotH * ratio
            drawLine(
                color = GoldColors.Grid,
                start = Offset(0f, y),
                end = Offset(plotW, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )
            paint.textAlign = Paint.Align.LEFT
            drawContext.canvas.nativeCanvas.drawText(
                fmtUnit(dispMax - (dispMax - dispMin) * ratio, unit),
                plotW + 7.dp.toPx(),
                y + 3.6.dp.toPx(),
                paint
            )
        }

        drawLine(
            color = GoldColors.Axis,
            start = Offset(plotW, 0f),
            end = Offset(plotW, plotH),
            strokeWidth = 1.2.dp.toPx()
        )
        drawLine(
            color = GoldColors.Axis,
            start = Offset(0f, plotH),
            end = Offset(plotW, plotH),
            strokeWidth = 1.2.dp.toPx()
        )

        val slot = plotW / candles.size.toFloat()
        val bodyW = (slot * 0.62f).coerceAtLeast(1.5f)

        // K 线
        candles.forEachIndexed { index, c ->
            val cx = slot * index + slot / 2f
            val color = if (c.isUp) GoldColors.Up else GoldColors.Down
            drawLine(
                color = color.copy(alpha = 0.85f),
                start = Offset(cx, yOf(c.high)),
                end = Offset(cx, yOf(c.low)),
                strokeWidth = 1f
            )
            val openY = yOf(c.open)
            val closeY = yOf(c.close)
            val top = minOf(openY, closeY)
            val h = maxOf(1.5f, kotlin.math.abs(closeY - openY))
            drawRect(
                color = color.copy(alpha = 0.85f),
                topLeft = Offset(cx - bodyW / 2f, top),
                size = Size(bodyW, h)
            )
        }

        // 高低位参考虚线与标签
        val maxIndex = candles.indexOfFirst { it.high == rawMax }.coerceAtLeast(0)
        val minIndex = candles.indexOfFirst { it.low == rawMin }.coerceAtLeast(0)
        val extremeDash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()), 0f)
        listOf(yOf(rawMax), yOf(rawMin)).forEach { y ->
            drawLine(
                color = GoldColors.Amber.copy(alpha = 0.45f),
                start = Offset(0f, y),
                end = Offset(plotW, y),
                strokeWidth = 0.9.dp.toPx(),
                pathEffect = extremeDash
            )
        }
        val maxDate = shortDate(candles[maxIndex].date)
        val minDate = shortDate(candles[minIndex].date)
        drawExtremeTag(
            paint, "高 ${fmtUnit(trueMax, unit)} · $maxDate",
            slot * maxIndex + slot / 2f, yOf(rawMax), true, plotW, plotH
        )
        drawExtremeTag(
            paint, "低 ${fmtUnit(trueMin, unit)} · $minDate",
            slot * minIndex + slot / 2f, yOf(rawMin), false, plotW, plotH
        )

        // 底部日期刻度
        val first = shortDate(candles.first().date)
        val mid = shortDate(candles[candles.size / 2].date)
        val last = shortDate(candles.last().date)
        val yText = size.height - 3.dp.toPx()
        paint.color = GoldColors.AxisText.toArgb()
        paint.textSize = 9.5.dp.toPx()
        paint.textAlign = Paint.Align.LEFT
        drawContext.canvas.nativeCanvas.drawText(first, 0f, yText, paint)
        paint.textAlign = Paint.Align.CENTER
        drawContext.canvas.nativeCanvas.drawText(mid, plotW / 2f, yText, paint)
        paint.textAlign = Paint.Align.RIGHT
        drawContext.canvas.nativeCanvas.drawText(last, plotW, yText, paint)
    }
}