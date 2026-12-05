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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.monitortemblores.model.TremorEvent
import com.example.monitortemblores.model.TremorFilter
import com.example.monitortemblores.model.TremorIntensity
import com.example.monitortemblores.ui.theme.SageTealPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistorialSection(
    historyList: List<TremorEvent>,
    filteredHistoryList: List<TremorEvent>,
    selectedFilter: TremorFilter,
    onSelectFilter: (TremorFilter) -> Unit,
    onClearHistory: () -> Unit,
    onRemoveItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val countTodos = historyList.size
    val countLeve = historyList.count { it.intensity == TremorIntensity.LEVE }
    val countModerado = historyList.count { it.intensity == TremorIntensity.MODERADO }
    val countFuerte = historyList.count { it.intensity == TremorIntensity.FUERTE }

    val groupedEvents = filteredHistoryList.groupBy { getDateGroupKey(it.timestampEpoch) }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // Section Title & Actions Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "Historial",
                    tint = SageTealPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Historial de Temblores",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.width(8.dp))
                Badge(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        text = "$countTodos",
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row {
                if (historyList.isNotEmpty()) {
                    IconButton(
                        onClick = onClearHistory
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Limpiar Historial",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Filter Chips Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = selectedFilter == TremorFilter.TODOS,
                    onClick = { onSelectFilter(TremorFilter.TODOS) },
                    label = { Text("Todos ($countTodos)", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SageTealPrimary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
            item {
                FilterChip(
                    selected = selectedFilter == TremorFilter.LEVE,
                    onClick = { onSelectFilter(TremorFilter.LEVE) },
                    label = { Text("Leve ($countLeve)", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TremorIntensity.LEVE.color,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
            item {
                FilterChip(
                    selected = selectedFilter == TremorFilter.MODERADO,
                    onClick = { onSelectFilter(TremorFilter.MODERADO) },
                    label = { Text("Moderado ($countModerado)", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TremorIntensity.MODERADO.color,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
            item {
                FilterChip(
                    selected = selectedFilter == TremorFilter.FUERTE,
                    onClick = { onSelectFilter(TremorFilter.FUERTE) },
                    label = { Text("Fuerte ($countFuerte)", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TremorIntensity.FUERTE.color,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // History Content
        if (filteredHistoryList.isEmpty()) {
            EmptyHistorialCard()
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                groupedEvents.forEach { (dateKey, eventsInDay) ->
                    item(key = "header_$dateKey") {
                        val headerTitle = getFormattedHeaderDate(eventsInDay.first().timestampEpoch)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = headerTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    items(
                        items = eventsInDay,
                        key = { it.id }
                    ) { event ->
                        TremorCardItem(
                            event = event,
                            onDelete = { onRemoveItem(event.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TremorCardItem(
    event: TremorEvent,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val intensity = event.intensity
    val formattedValue = String.format(Locale.US, "%.2f", event.magnitude)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Magnitude Badge Box (e.g., 0.28 g)
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(intensity.backgroundColor),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formattedValue,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = intensity.color
                    )
                    Text(
                        text = "g",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = intensity.color.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Main Info Column
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Intensity Label Chip
                    Text(
                        text = "Nivel ${intensity.label}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = intensity.color
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Date & Time
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = event.timestamp,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Sensor Tag & Duration
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Sensors,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = event.sensorId,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }

                    Text(
                        text = "Duración: ${event.durationSeconds}s",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }

            // Delete item button
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Eliminar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyHistorialCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SpoonHeadLogo(size = 56.dp, animateWaves = false)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Sin temblores registrados",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Conecta tu dispositivo estabilizador para monitorear temblores en tiempo real.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

private fun getDateGroupKey(epoch: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return sdf.format(Date(epoch))
}

private fun getFormattedHeaderDate(epoch: Long): String {
    val dateKey = getDateGroupKey(epoch)
    val todayKey = getDateGroupKey(System.currentTimeMillis())
    val yesterdayKey = getDateGroupKey(System.currentTimeMillis() - 86400000L)

    val displayDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(epoch))

    return when (dateKey) {
        todayKey -> "Hoy · $displayDate"
        yesterdayKey -> "Ayer · $displayDate"
        else -> displayDate
    }
}
