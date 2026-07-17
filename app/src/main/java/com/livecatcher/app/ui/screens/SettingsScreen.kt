package com.livecatcher.app.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen() {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0xFF7C3FE0), Color(0xFFE0397A))))
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Text(
                "Impostazioni",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Permessi necessari",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Vanno attivati una sola volta, manualmente: sono protezioni di sistema Android che nessuna app può abilitare da sola.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )

            SettingRow(
                icon = Icons.Filled.NotificationsActive,
                title = "Accesso alle notifiche",
                description = "Necessario per rilevare quando un creator monitorato va in diretta.",
                buttonLabel = "Apri impostazioni"
            ) {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }

            SettingRow(
                icon = Icons.Filled.Brightness6,
                title = "Modifica impostazioni di sistema",
                description = "Necessario per abbassare automaticamente la luminosità durante la registrazione.",
                buttonLabel = "Apri impostazioni"
            ) {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        android.net.Uri.parse("package:${context.packageName}")
                    )
                )
            }

            SettingRow(
                icon = Icons.Filled.VolumeOff,
                title = "Registrazione schermo",
                description = "Ogni sessione di registrazione richiede una conferma esplicita tramite il dialog di sistema Android. Non è possibile saltare questo passaggio: è una protezione per la tua privacy.",
                buttonLabel = null,
                onClick = null
            )
        }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    description: String,
    buttonLabel: String?,
    onClick: (() -> Unit)?
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(title, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            if (buttonLabel != null && onClick != null) {
                Spacer(Modifier.height(12.dp))
                Button(onClick = onClick, shape = RoundedCornerShape(14.dp)) {
                    Text(buttonLabel)
                }
            }
        }
    }
}
