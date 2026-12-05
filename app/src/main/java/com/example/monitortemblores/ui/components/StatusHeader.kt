package com.example.monitortemblores.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.monitortemblores.model.BleConnectionState
import com.example.monitortemblores.ui.theme.ConnectedGreen
import com.example.monitortemblores.ui.theme.ConnectingOrange
import com.example.monitortemblores.ui.theme.DisconnectedGray
import com.example.monitortemblores.ui.theme.SageTealPrimary
import java.util.Locale

@Composable
fun StatusHeaderCard(
    connectionState: BleConnectionState,
    currentTremor: Float,
    batteryLevel: Int,
    onStartScan: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            // Connection & Battery Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Connection Status Chip
                ConnectionStatusChip(connectionState = connectionState)

                // Battery Gauge Chip
                BatteryLevelChip(
                    batteryLevel = batteryLevel,
                    isConnected = connectionState is BleConnectionState.Connected
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Real-time Live Sensor Gauge Box
            LiveTremorGaugeCard(
                currentTremor = currentTremor,
                isConnected = connectionState is BleConnectionState.Connected
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Connected Device Details
            if (connectionState is BleConnectionState.Connected) {
                Text(
                    text = "Dispositivo: ${connectionState.deviceName}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Dirección MAC: ${connectionState.deviceAddress}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (connectionState is BleConnectionState.Connected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BluetoothConnected,
                            contentDescription = "Desconectar",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Desconectar dispositivo")
                    }
                } else {
                    Button(
                        onClick = onStartScan,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SageTealPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (connectionState is BleConnectionState.Connecting) "Conectando..." else "Buscar Estabilizador",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveTremorGaugeCard(
    currentTremor: Float,
    isConnected: Boolean
) {
    val formattedVal = String.format(Locale.US, "%.2f", currentTremor)
    val gaugeColor = when {
        !isConnected -> DisconnectedGray
        currentTremor > 0.60f -> Color(0xFFE53935)
        currentTremor > 0.35f -> ConnectingOrange
        currentTremor >= 0.15f -> ConnectedGreen
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(gaugeColor.copy(alpha = 0.10f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Speed,
                contentDescription = null,
                tint = gaugeColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Sensor de movimiento",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isConnected) "Actividad en tiempo real" else "Esperando conexión inalámbrica",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }

        Text(
            text = "$formattedVal g",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = gaugeColor
        )
    }
}

@Composable
fun ConnectionStatusChip(
    connectionState: BleConnectionState
) {
    val (statusText, statusColor, statusBg) = when (connectionState) {
        is BleConnectionState.Connected -> Triple("Conectado", ConnectedGreen, ConnectedGreen.copy(alpha = 0.12f))
        is BleConnectionState.Connecting -> Triple("Conectando...", ConnectingOrange, ConnectingOrange.copy(alpha = 0.12f))
        is BleConnectionState.Disconnected -> Triple("Desconectado", DisconnectedGray, DisconnectedGray.copy(alpha = 0.12f))
        is BleConnectionState.Error -> Triple("Error de conexión", Color.Red, Color.Red.copy(alpha = 0.12f))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(statusBg)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(statusColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = statusText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = statusColor
        )
    }
}

@Composable
fun BatteryLevelChip(
    batteryLevel: Int,
    isConnected: Boolean
) {
    val levelText = if (isConnected) "$batteryLevel%" else "--%"
    val icon = when {
        !isConnected -> Icons.Default.BatteryStd
        batteryLevel > 80 -> Icons.Default.BatteryFull
        else -> Icons.Default.BatteryChargingFull
    }

    val batteryColor = when {
        !isConnected -> DisconnectedGray
        batteryLevel > 40 -> ConnectedGreen
        batteryLevel > 15 -> ConnectingOrange
        else -> Color.Red
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(batteryColor.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Batería",
            tint = batteryColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = levelText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = batteryColor
        )
    }
}
