package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.notifications.HydrationNotificationHelper
import com.example.ui.theme.BgSkySoft
import com.example.ui.theme.BorderSky
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.RoseError
import com.example.ui.theme.Slate600

@Composable
fun ReminderPreferencesCard(modifier: Modifier = Modifier) {
    AguaCard(modifier = modifier) {
        ReminderPreferencesContent(showHeader = true)
    }
}

@Composable
fun NotificationSettingsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = CyanPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Recordatorios Agua Cristalina")
            }
        },
        text = {
            ReminderPreferencesContent(showHeader = false)
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Listo")
            }
        }
    )
}

@Composable
private fun ReminderPreferencesContent(showHeader: Boolean) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(HydrationNotificationHelper.isEnabled(context)) }
    var intervalHours by remember { mutableLongStateOf(HydrationNotificationHelper.getIntervalHours(context)) }
    var hasPermission by remember { mutableStateOf(HydrationNotificationHelper.hasNotificationPermission(context)) }
    var statusFeedback by remember { mutableStateOf<String?>(null) }
    var pendingSendTest by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        HydrationNotificationHelper.markPermissionAsked(context)
        if (granted) {
            enabled = true
            HydrationNotificationHelper.setEnabled(context, true)
            if (pendingSendTest) {
                val sent = HydrationNotificationHelper.showPlayfulNotification(context, isTest = true)
                statusFeedback = sent?.let { "Notificación enviada: \"${it.body}\"" }
                    ?: "Permiso concedido. Recordatorios activados."
            } else {
                statusFeedback = "Permiso concedido. Recibirás recordatorios amigables."
            }
        } else {
            statusFeedback = "Activa el permiso de notificaciones en Ajustes del celular para recibir los mensajes."
        }
        pendingSendTest = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showHeader) {
            SectionHeader(
                title = "Recordatorios Divertidos",
                subtitle = "Mensajes tipo alerta para no quedarte sin agua",
                icon = Icons.Default.NotificationsActive,
                trailing = {
                    StatusBadge(
                        text = when {
                            !hasPermission -> "SIN PERMISO"
                            enabled -> "ACTIVOS"
                            else -> "PAUSADOS"
                        },
                        tone = when {
                            !hasPermission -> BadgeTone.WARNING
                            enabled -> BadgeTone.SUCCESS
                            else -> BadgeTone.NEUTRAL
                        }
                    )
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mensajes automáticos",
                    style = MaterialTheme.typography.titleSmall,
                    color = IndigoNavy,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Frases alegres en el día para pedir tu agua o hielo",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            }
            Switch(
                checked = enabled && hasPermission,
                onCheckedChange = { wantEnable ->
                    if (wantEnable && !hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pendingSendTest = false
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        enabled = wantEnable
                        HydrationNotificationHelper.setEnabled(context, wantEnable)
                        statusFeedback = if (wantEnable) {
                            "Recordatorios activados cada $intervalHours h."
                        } else {
                            "Recordatorios pausados."
                        }
                    }
                },
                modifier = Modifier.testTag("notifications_enable_switch")
            )
        }

        Text(
            text = "Frecuencia del recordatorio:",
            style = MaterialTheme.typography.labelLarge,
            color = IndigoNavy
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HydrationNotificationHelper.AVAILABLE_INTERVALS_HOURS.forEach { hours ->
                FilterChip(
                    selected = intervalHours == hours,
                    onClick = {
                        intervalHours = hours
                        HydrationNotificationHelper.setIntervalHours(context, hours)
                        statusFeedback = "Frecuencia actualizada: cada $hours horas."
                    },
                    label = {
                        Text(if (hours == 24L) "Diario" else "Cada ${hours}h")
                    },
                    modifier = Modifier.testTag("notifications_interval_${hours}h")
                )
            }
        }

        Surface(
            color = BgSkySoft,
            shape = MaterialTheme.shapes.small,
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderSky),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Ejemplo de notificación:",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanDark,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "\"¡El calor está muy áspero como para no tener una gotita de agua! Es un bonito día para pedir un poco de agua.\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = IndigoNavy
                )
            }
        }

        Button(
            onClick = {
                if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pendingSendTest = true
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val sent = HydrationNotificationHelper.showPlayfulNotification(context, isTest = true)
                    statusFeedback = sent?.let { "Notificación enviada: \"${it.body}\"" }
                        ?: "No se pudo mostrar la notificación."
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("test_notification_button")
        ) {
            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Probar Notificación Ahora", fontWeight = FontWeight.Bold)
        }

        statusFeedback?.let { feedback ->
            Text(
                text = feedback,
                style = MaterialTheme.typography.bodySmall,
                color = if (hasPermission) EmeraldOk else RoseError
            )
        }
    }
}
