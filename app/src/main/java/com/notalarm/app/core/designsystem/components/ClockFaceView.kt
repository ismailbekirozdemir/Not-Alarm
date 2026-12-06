package com.notalarm.app.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.notalarm.app.core.datastore.ClockFaceStyle
import com.notalarm.app.core.designsystem.LocalAppTokens
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberCurrentDateTime(tickEverySecond: Boolean = true): LocalDateTime {
    val lifecycleOwner = LocalLifecycleOwner.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(lifecycleOwner, tickEverySecond) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = LocalDateTime.now()
                val currentMs = System.currentTimeMillis()
                val delayMs = if (tickEverySecond) {
                    (1000L - (currentMs % 1000L)).coerceAtLeast(100L)
                } else {
                    (60_000L - (currentMs % 60_000L)).coerceAtLeast(500L)
                }
                delay(delayMs)
            }
        }
    }
    return now
}

@Composable
fun ClockFaceView(
    style: ClockFaceStyle,
    modifier: Modifier = Modifier,
    dateTime: LocalDateTime? = null,
    nextAlarmLabel: String? = null,
    compact: Boolean = false
) {
    val resolvedDateTime = dateTime ?: rememberCurrentDateTime(
        tickEverySecond = style != ClockFaceStyle.MINIMAL
    )
    val tokens = LocalAppTokens.current
    val trLocale = remember { Locale("tr", "TR") }
    val dateFormatter = remember(trLocale) {
        DateTimeFormatter.ofPattern("d MMMM EEEE", trLocale)
    }

    when (style) {
        ClockFaceStyle.DIGITAL_BOLD -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = String.format(trLocale, "%02d:%02d", resolvedDateTime.hour, resolvedDateTime.minute),
                        style = if (compact) {
                            tokens.typography.clockDisplay.copy(fontSize = 38.sp, lineHeight = 42.sp)
                        } else {
                            tokens.typography.clockDisplay
                        },
                        color = tokens.colors.inkPrimary
                    )
                    Text(
                        text = String.format(trLocale, "%02d", resolvedDateTime.second),
                        style = tokens.typography.monoMeta.copy(
                            fontSize = if (compact) 14.sp else 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = tokens.colors.accent,
                        modifier = Modifier.padding(bottom = if (compact) 6.dp else 10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = resolvedDateTime.format(dateFormatter),
                        style = tokens.typography.body,
                        color = tokens.colors.inkSecondary
                    )
                    if (!nextAlarmLabel.isNullOrBlank()) {
                        NextAlarmPill(text = nextAlarmLabel)
                    }
                }
            }
        }

        ClockFaceStyle.MINIMAL -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = resolvedDateTime.format(dateFormatter).uppercase(trLocale),
                    style = tokens.typography.label,
                    color = tokens.colors.inkMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = String.format(trLocale, "%02d:%02d", resolvedDateTime.hour, resolvedDateTime.minute),
                    style = tokens.typography.clockDisplay.copy(
                        fontSize = if (compact) 34.sp else 46.sp,
                        lineHeight = if (compact) 38.sp else 50.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-1.0).sp
                    ),
                    color = tokens.colors.inkPrimary
                )
                if (!nextAlarmLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    NextAlarmPill(text = nextAlarmLabel)
                }
            }
        }

        ClockFaceStyle.ANALOG -> {
            val dialSize = if (compact) 104.dp else 148.dp
            Row(
                modifier = modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                BraunAnalogClock(
                    hour = resolvedDateTime.hour,
                    minute = resolvedDateTime.minute,
                    second = resolvedDateTime.second,
                    dialSize = dialSize
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = String.format(trLocale, "%02d:%02d", resolvedDateTime.hour, resolvedDateTime.minute),
                        style = tokens.typography.headline.copy(fontFeatureSettings = "tnum"),
                        color = tokens.colors.inkPrimary
                    )
                    Text(
                        text = resolvedDateTime.format(dateFormatter),
                        style = tokens.typography.body,
                        color = tokens.colors.inkSecondary
                    )
                    if (!nextAlarmLabel.isNullOrBlank()) {
                        NextAlarmPill(text = nextAlarmLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun NextAlarmPill(text: String) {
    val tokens = LocalAppTokens.current
    val shape = RoundedCornerShape(tokens.shapes.pillRadius)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(tokens.colors.surfaceSubtle)
            .then(
                if (tokens.shapes.usesBorders) {
                    Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = tokens.typography.monoMeta,
            color = tokens.colors.inkPrimary
        )
    }
}

@Composable
fun BraunAnalogClock(
    hour: Int,
    minute: Int,
    second: Int,
    dialSize: Dp = 148.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val dialBg = tokens.colors.surfaceSubtle
    val ringColor = tokens.colors.border
    val majorTickColor = tokens.colors.inkPrimary
    val minorTickColor = tokens.colors.inkMuted.copy(alpha = 0.6f)
    val handColor = tokens.colors.inkPrimary
    val secondHandColor = tokens.colors.accent

    Canvas(modifier = modifier.size(dialSize)) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            color = dialBg,
            radius = radius,
            center = center
        )
        drawCircle(
            color = ringColor,
            radius = radius - 1.dp.toPx(),
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
        )

        // 60 minute ticks with emphasized 12 hour markers
        for (i in 0 until 60) {
            val angleRad = (i * 6.0 - 90.0) * PI / 180.0
            val isHour = i % 5 == 0
            val innerR = radius * if (isHour) 0.80f else 0.88f
            val outerR = radius * 0.93f
            val start = Offset(
                x = center.x + (innerR * cos(angleRad)).toFloat(),
                y = center.y + (innerR * sin(angleRad)).toFloat()
            )
            val end = Offset(
                x = center.x + (outerR * cos(angleRad)).toFloat(),
                y = center.y + (outerR * sin(angleRad)).toFloat()
            )
            drawLine(
                color = if (isHour) majorTickColor else minorTickColor,
                start = start,
                end = end,
                strokeWidth = if (isHour) 2.2.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Hour hand
        val hourAngle = (((hour % 12) + minute / 60f) * 30f - 90f) * PI / 180.0
        val hourEnd = Offset(
            x = center.x + (radius * 0.48f * cos(hourAngle)).toFloat(),
            y = center.y + (radius * 0.48f * sin(hourAngle)).toFloat()
        )
        drawLine(
            color = handColor,
            start = center,
            end = hourEnd,
            strokeWidth = 3.8.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Minute hand
        val minuteAngle = ((minute + second / 60f) * 6f - 90f) * PI / 180.0
        val minuteEnd = Offset(
            x = center.x + (radius * 0.72f * cos(minuteAngle)).toFloat(),
            y = center.y + (radius * 0.72f * sin(minuteAngle)).toFloat()
        )
        drawLine(
            color = handColor,
            start = center,
            end = minuteEnd,
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Second hand with subtle counterweight tail
        val secAngle = (second * 6f - 90f) * PI / 180.0
        val secTail = Offset(
            x = center.x - (radius * 0.16f * cos(secAngle)).toFloat(),
            y = center.y - (radius * 0.16f * sin(secAngle)).toFloat()
        )
        val secTip = Offset(
            x = center.x + (radius * 0.80f * cos(secAngle)).toFloat(),
            y = center.y + (radius * 0.80f * sin(secAngle)).toFloat()
        )
        drawLine(
            color = secondHandColor,
            start = secTail,
            end = secTip,
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawCircle(
            color = secondHandColor,
            radius = 3.2.dp.toPx(),
            center = center
        )
    }
}
