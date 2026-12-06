package com.notalarm.app.feature.alarms.ring

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import com.notalarm.app.domain.alarm.MathProblem
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun SwipeDismissChallenge(
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val thumbSize = 56.dp
    val trackPadding = 5.dp
    val offsetX = remember { Animatable(0f) }
    var triggered by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .clip(RoundedCornerShape(tokens.shapes.pillRadius))
            .background(tokens.colors.surface)
            .border(tokens.shapes.borderWidth, tokens.colors.border, RoundedCornerShape(tokens.shapes.pillRadius))
            .padding(trackPadding)
    ) {
        val maxSlidePx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(1f) }
        val progress = (offsetX.value / maxSlidePx).coerceIn(0f, 1f)

        Text(
            text = "Kapatmak için kaydır",
            style = tokens.typography.title,
            color = tokens.colors.inkSecondary.copy(alpha = (1f - progress * 1.4f).coerceIn(0f, 1f)),
            modifier = Modifier.align(Alignment.Center)
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(tokens.colors.accent)
                .draggable(
                    orientation = Orientation.Horizontal,
                    enabled = !triggered,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val next = (offsetX.value + delta).coerceIn(0f, maxSlidePx)
                            offsetX.snapTo(next)
                        }
                    },
                    onDragStopped = {
                        if (offsetX.value >= maxSlidePx * 0.84f) {
                            triggered = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                offsetX.animateTo(maxSlidePx, spring())
                                onSuccess()
                            }
                        } else {
                            scope.launch {
                                offsetX.animateTo(0f, spring())
                            }
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = "Kaydır",
                tint = tokens.colors.onAccent,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun MathDismissChallenge(
    problems: List<MathProblem>,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var currentIndex by remember { mutableIntStateOf(0) }
    var inputText by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    val problem = problems.getOrNull(currentIndex) ?: return

    val submitAnswer: () -> Unit = {
        val entered = inputText.toIntOrNull()
        if (entered == problem.answer) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            inputText = ""
            isError = false
            if (currentIndex + 1 >= problems.size) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSuccess()
            } else {
                currentIndex++
            }
        } else {
            isError = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            inputText = ""
            scope.launch {
                shakeOffset.snapTo(-18f)
                shakeOffset.animateTo(18f, spring(stiffness = 900f))
                shakeOffset.animateTo(0f, spring(stiffness = 900f))
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            problems.indices.forEach { idx ->
                val done = idx < currentIndex
                val active = idx == currentIndex
                Box(
                    modifier = Modifier
                        .size(if (active) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                done -> tokens.colors.success
                                active -> tokens.colors.accent
                                else -> tokens.colors.surfaceHighlight
                            }
                        )
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Soru ${currentIndex + 1} / ${problems.size}",
                style = tokens.typography.monoMeta,
                color = tokens.colors.inkSecondary
            )
        }

        NotAlarmCard(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            borderColor = if (isError) tokens.colors.danger else tokens.colors.border,
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = "${problem.expression} = ${inputText.ifEmpty { "?" }}",
                style = tokens.typography.headline.copy(
                    fontSize = 28.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isError) tokens.colors.danger else tokens.colors.inkPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("BACK", "0", "OK")
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        val isOk = key == "OK"
                        val isBack = key == "BACK"
                        val keyShape = RoundedCornerShape(tokens.shapes.controlRadius)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(keyShape)
                                .background(
                                    when {
                                        isOk -> tokens.colors.accent
                                        else -> tokens.colors.surface
                                    }
                                )
                                .then(
                                    if (!isOk && tokens.shapes.usesBorders) {
                                        Modifier.border(tokens.shapes.borderWidth, tokens.colors.border, keyShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when {
                                        isOk -> submitAnswer()
                                        isBack -> {
                                            isError = false
                                            if (inputText.isNotEmpty()) inputText = inputText.dropLast(1)
                                        }
                                        else -> {
                                            isError = false
                                            if (inputText.length < 5) inputText += key
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isOk -> Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Onayla",
                                    tint = tokens.colors.onAccent
                                )
                                isBack -> Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                    contentDescription = "Sil",
                                    tint = tokens.colors.inkPrimary
                                )
                                else -> Text(
                                    text = key,
                                    style = tokens.typography.title.copy(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = tokens.colors.inkPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TypingDismissChallenge(
    promptText: String,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current
    var typed by remember { mutableStateOf("") }

    val normalizedPrompt = remember(promptText) { promptText.trim() }
    val normalizedTyped = typed.trim()
    val matches = normalizedTyped.equals(normalizedPrompt, ignoreCase = true)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
            Text(
                text = "Aşağıdaki metni yazarak alarmı kapatın:",
                style = tokens.typography.label,
                color = tokens.colors.inkMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = normalizedPrompt,
                style = tokens.typography.title,
                color = tokens.colors.inkPrimary
            )
        }

        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            singleLine = false,
            minLines = 2,
            placeholder = { Text("Metni buraya yazın...") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.shapes.controlRadius)
        )

        val progress = if (normalizedPrompt.isEmpty()) 0f else {
            (normalizedTyped.length.toFloat() / normalizedPrompt.length.toFloat()).coerceIn(0f, 1f)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(tokens.shapes.pillRadius)),
            color = if (matches) tokens.colors.success else tokens.colors.accent,
            trackColor = tokens.colors.surfaceSubtle
        )

        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onSuccess()
            },
            enabled = matches,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(tokens.shapes.controlRadius),
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.colors.accent,
                contentColor = tokens.colors.onAccent
            )
        ) {
            Text(
                text = "Alarmı Kapat",
                style = tokens.typography.title
            )
        }
    }
}

@Composable
fun ShakeDismissChallenge(
    requiredShakes: Int,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAppTokens.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var shakeCount by remember { mutableIntStateOf(0) }
    var sensorAvailable by remember { mutableStateOf(true) }

    DisposableEffect(context, requiredShakes) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accel == null) {
            sensorAvailable = false
            return@DisposableEffect onDispose {}
        }

        var lastShakeMs = 0L
        var completed = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (completed) return
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val magnitude = sqrt((x * x + y * y + z * z).toDouble())
                val deltaFromGravity = abs(magnitude - SensorManager.GRAVITY_EARTH)
                val now = System.currentTimeMillis()
                if (deltaFromGravity > 12.5 && now - lastShakeMs > 300L) {
                    lastShakeMs = now
                    val next = shakeCount + 1
                    shakeCount = next
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (next >= requiredShakes) {
                        completed = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSuccess()
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (shakeCount.toFloat() / requiredShakes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        label = "shake_progress"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(152.dp),
            contentAlignment = Alignment.Center
        ) {
            val trackColor = tokens.colors.surfaceSubtle
            val activeColor = tokens.colors.accent
            Canvas(modifier = Modifier.size(152.dp)) {
                val stroke = 10.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.Vibration,
                    contentDescription = null,
                    tint = tokens.colors.accent,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$shakeCount / $requiredShakes",
                    style = tokens.typography.headline.copy(fontFeatureSettings = "tnum"),
                    color = tokens.colors.inkPrimary
                )
            }
        }
        Text(
            text = if (sensorAvailable) {
                "Alarmı kapatmak için telefonu sallayın"
            } else {
                "İvmeölçer sensörü bulunamadı; aşağıdaki düğmeyle kapatabilirsiniz."
            },
            style = tokens.typography.body,
            color = tokens.colors.inkSecondary,
            textAlign = TextAlign.Center
        )
        if (!sensorAvailable) {
            TextButton(onClick = onSuccess) {
                Text("Alarmı Kapat", color = tokens.colors.accent)
            }
        }
    }
}
