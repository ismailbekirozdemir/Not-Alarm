package com.notalarm.app.feature.routines

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineRunnerScreen(
    onBack: () -> Unit,
    viewModel: RoutineRunnerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalAppTokens.current
    val haptic = LocalHapticFeedback.current

    Scaffold(
        containerColor = tokens.colors.canvas,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.colors.canvas,
                    titleContentColor = tokens.colors.inkPrimary,
                    navigationIconContentColor = tokens.colors.inkPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kapat")
                    }
                },
                title = {
                    Text(
                        text = state.routineName.ifBlank { "Rutin" },
                        style = tokens.typography.headline
                    )
                }
            )
        }
    ) { innerPadding ->
        if (!state.isLoaded) return@Scaffold

        if (state.isFinished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                NotAlarmCard(contentPadding = PaddingValues(24.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = tokens.colors.success,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Rutin Tamamlandı",
                            style = tokens.typography.headline,
                            color = tokens.colors.inkPrimary
                        )
                        Text(
                            text = "${state.completedStepsCount} / ${state.steps.size} adım tamamlandı ve bugünkü kayda işlendi.",
                            style = tokens.typography.body,
                            color = tokens.colors.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(tokens.shapes.controlRadius),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.colors.accent,
                                contentColor = tokens.colors.onAccent
                            )
                        ) {
                            Text("Bitir", style = tokens.typography.title)
                        }
                    }
                }
            }
            return@Scaffold
        }

        val step = state.currentStep ?: return@Scaffold
        val stepProgress = if (state.steps.isEmpty()) 0f else {
            (state.currentStepIndex + 1).toFloat() / state.steps.size.toFloat()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ADIM ${state.currentStepIndex + 1} / ${state.steps.size}",
                        style = tokens.typography.monoMeta,
                        color = tokens.colors.inkMuted
                    )
                    Text(
                        text = "${state.completedStepsCount} tamamlandı",
                        style = tokens.typography.monoMeta,
                        color = tokens.colors.inkSecondary
                    )
                }
                LinearProgressIndicator(
                    progress = { stepProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(tokens.shapes.pillRadius)),
                    color = tokens.colors.accent,
                    trackColor = tokens.colors.surfaceSubtle
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = step.title,
                    style = tokens.typography.headline.copy(fontSize = 28.sp, lineHeight = 34.sp),
                    color = tokens.colors.inkPrimary,
                    textAlign = TextAlign.Center
                )

                if (state.stepTotalSeconds > 0) {
                    val ratio by animateFloatAsState(
                        targetValue = (state.remainingSeconds.toFloat() / state.stepTotalSeconds.toFloat()).coerceIn(0f, 1f),
                        label = "step_timer"
                    )
                    Box(
                        modifier = Modifier.size(196.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val trackColor = tokens.colors.surfaceSubtle
                        val ringColor = if (state.remainingSeconds == 0) tokens.colors.success else tokens.colors.accent
                        Canvas(modifier = Modifier.size(196.dp)) {
                            val stroke = 10.dp.toPx()
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * ratio,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = String.format(
                                Locale.US,
                                "%02d:%02d",
                                state.remainingSeconds / 60,
                                state.remainingSeconds % 60
                            ),
                            style = tokens.typography.clockDisplay.copy(fontSize = 40.sp),
                            color = tokens.colors.inkPrimary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = viewModel::toggleTimer,
                            shape = RoundedCornerShape(tokens.shapes.controlRadius)
                        ) {
                            Icon(
                                imageVector = if (state.isTimerRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                tint = tokens.colors.inkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isTimerRunning) "Duraklat" else "Devam Et",
                                color = tokens.colors.inkPrimary
                            )
                        }
                        OutlinedButton(
                            onClick = viewModel::addOneMinute,
                            shape = RoundedCornerShape(tokens.shapes.controlRadius)
                        ) {
                            Text("+1 dk", color = tokens.colors.inkPrimary)
                        }
                    }
                } else {
                    NotAlarmCard(contentPadding = PaddingValues(18.dp)) {
                        Text(
                            text = "Bu adım için süre sınırı yok. Hazır olduğunuzda tamamlayın.",
                            style = tokens.typography.body,
                            color = tokens.colors.inkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                state.nextStep?.let { next ->
                    Text(
                        text = "Sıradaki: ${next.title}",
                        style = tokens.typography.monoMeta,
                        color = tokens.colors.inkMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.skipCurrentStep()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(tokens.shapes.controlRadius)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SkipNext,
                        contentDescription = null,
                        tint = tokens.colors.inkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Atla", color = tokens.colors.inkSecondary)
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.completeCurrentStep()
                    },
                    modifier = Modifier
                        .weight(2f)
                        .height(50.dp),
                    shape = RoundedCornerShape(tokens.shapes.controlRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.colors.accent,
                        contentColor = tokens.colors.onAccent
                    )
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.nextStep == null) "Rutini Bitir" else "Adımı Tamamla",
                        style = tokens.typography.title
                    )
                }
            }
        }
    }
}
