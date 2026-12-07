package com.notalarm.app.feature.settings

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.notalarm.app.core.designsystem.LocalAppTokens
import com.notalarm.app.core.designsystem.components.NotAlarmCard
import com.notalarm.app.core.designsystem.components.SectionHeader

data class ReliabilityStatus(
    val notificationsGranted: Boolean,
    val exactAlarmsGranted: Boolean,
    val fullScreenIntentGranted: Boolean,
    val overlayGranted: Boolean,
    val batteryOptimizationIgnored: Boolean
)

@Composable
fun ReliabilitySection() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalAppTokens.current

    var status by remember { mutableStateOf(readReliabilityStatus(context)) }

    val refreshStatus = { status = readReliabilityStatus(context) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { refreshStatus() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Güvenilirlik & İzin Merkezi")
        NotAlarmCard(contentPadding = PaddingValues(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReliabilityRow(
                    title = "Bildirim İzni",
                    subtitle = "Hatırlatıcılar ve çalan alarm servisi için gereklidir",
                    granted = status.notificationsGranted,
                    onConfigure = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openAppNotificationSettings(context)
                        }
                    }
                )
                HorizontalDivider(color = tokens.colors.divider)
                ReliabilityRow(
                    title = "Tam Zamanlı Alarm",
                    subtitle = "Doze modunda saniyesi saniyesine alarm tetikleme",
                    granted = status.exactAlarmsGranted,
                    onConfigure = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    }
                )
                HorizontalDivider(color = tokens.colors.divider)
                ReliabilityRow(
                    title = "Kilit Ekranında Tam Ekran",
                    subtitle = "Telefon kilitliyken alarm kapatma ekranını otomatik açar",
                    granted = status.fullScreenIntentGranted,
                    onConfigure = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }
                        } else {
                            openAppNotificationSettings(context)
                        }
                    }
                )
                HorizontalDivider(color = tokens.colors.divider)
                ReliabilityRow(
                    title = "Üstte Gösterme (Açılır Pencere)",
                    subtitle = "Ekran açıkken veya başka uygulamadayken alarm ekranının anında açılmasını sağlar",
                    granted = status.overlayGranted,
                    onConfigure = {
                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        runCatching { context.startActivity(intent) }
                    }
                )
                HorizontalDivider(color = tokens.colors.divider)
                ReliabilityRow(
                    title = "Pil Optimizasyonu Muafiyeti",
                    subtitle = "Arka planda OEM pil yöneticilerinin alarmları durdurmasını önler",
                    granted = status.batteryOptimizationIgnored,
                    onConfigure = {
                        requestIgnoreBatteryOptimizations(context)
                    }
                )
            }
        }
    }
}

@Composable
private fun ReliabilityRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onConfigure: () -> Unit
) {
    val tokens = LocalAppTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (granted) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = if (granted) tokens.colors.success else tokens.colors.warning
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = tokens.typography.title, color = tokens.colors.inkPrimary)
            Text(text = subtitle, style = tokens.typography.body, color = tokens.colors.inkSecondary)
        }
        if (granted) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(tokens.shapes.pillRadius))
                    .background(tokens.colors.surfaceSubtle)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Hazır",
                    style = tokens.typography.monoMeta,
                    color = tokens.colors.success
                )
            }
        } else {
            TextButton(onClick = onConfigure) {
                Text(text = "İzin Ver", color = tokens.colors.accent)
            }
        }
    }
}

private fun readReliabilityStatus(context: Context): ReliabilityStatus {
    val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val exactAlarmsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
    } else {
        true
    }

    val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val fullScreenGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        notifManager.canUseFullScreenIntent()
    } else {
        true
    }

    val overlayGranted = Settings.canDrawOverlays(context)

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val batteryIgnored = powerManager.isIgnoringBatteryOptimizations(context.packageName)

    return ReliabilityStatus(
        notificationsGranted = notificationsGranted,
        exactAlarmsGranted = exactAlarmsGranted,
        fullScreenIntentGranted = fullScreenGranted,
        overlayGranted = overlayGranted,
        batteryOptimizationIgnored = batteryIgnored
    )
}

private fun openAppNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }
    runCatching { context.startActivity(intent) }
}

@SuppressLint("BatteryLife")
private fun requestIgnoreBatteryOptimizations(context: Context) {
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        runCatching { context.startActivity(fallback) }
    }
}
