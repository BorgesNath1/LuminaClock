package com.lumina.clock.ui.clock

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumina.clock.model.AlarmItem
import com.lumina.clock.model.TimeFormatter
import com.lumina.clock.model.WorldCity
import com.lumina.clock.model.WorldCityCatalog
import com.lumina.clock.ui.theme.BentoMagentaGlow
import com.lumina.clock.ui.theme.BentoTerracottaGlow
import com.lumina.clock.ui.theme.DotMatrixVisualizer
import com.lumina.clock.ui.theme.LiquidGlassBentoCard
import com.lumina.clock.ui.theme.LiquidGlassHeroCard
import com.lumina.clock.ui.theme.LiquidGlassPill
import com.lumina.clock.ui.theme.SurfaceElevated
import com.lumina.clock.ui.theme.TextMuted
import com.lumina.clock.ui.theme.TextPrimary
import com.lumina.clock.ui.theme.TextSecondary
import com.lumina.clock.ui.theme.liquidGlassRim
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormatterHm = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
private val timeFormatterSec = DateTimeFormatter.ofPattern("ss", Locale.getDefault())
private val dateFormatterShort = DateTimeFormatter.ofPattern("d MMM", Locale("pt", "BR"))

@Composable
fun ClockScreen(
    now: ZonedDateTime,
    alarms: List<AlarmItem>,
    worldCities: List<WorldCity>,
    showCityPicker: Boolean,
    onDismissCityPicker: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onAddCity: (WorldCity) -> Unit,
    onRemoveCity: (String) -> Unit,
    onNavigateToAlarms: () -> Unit
) {
    val activeAlarms = alarms.filter { it.enabled }
    val nextAlarm = activeAlarms.minByOrNull { it.nextTriggerMillis(now) }
    val secondsProgress = now.second / 60f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Pin 2 Hero Stacked Liquid Glass Card
        item {
            LiquidGlassHeroCard(showStackedDeck = true) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Horário Local",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = now.format(timeFormatterHm),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 66.sp,
                                fontWeight = FontWeight.Light
                            ),
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = now.format(timeFormatterSec),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    Text(
                        text = "${TimeFormatter.dayOfWeekShortPt(now.dayOfWeek)}  |  ${now.format(dateFormatterShort)}  •  ${now.zone.id.substringAfter('/')}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Pin 2 Dot-matrix visualizer synced to live seconds
                    DotMatrixVisualizer(progress = secondsProgress)

                    Spacer(modifier = Modifier.height(18.dp))

                    // Centered Floating Liquid Glass Pill (Next alarm status)
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        LiquidGlassPill(onClick = onNavigateToAlarms) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (nextAlarm != null) {
                                    "Próximo ${nextAlarm.formattedTime()}"
                                } else {
                                    "Sem alarmes ativos"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Subtle pagination indicator dots (Pin 2 signature detail)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(TextMuted)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(TextPrimary)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(TextMuted)
                )
            }
        }

        // Pin 2 2-Column Bento Row (Magenta & Terracotta bottom glows)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassBentoCard(
                    glowColor = BentoMagentaGlow,
                    modifier = Modifier
                        .weight(1f)
                        .height(138.dp),
                    onClick = onNavigateToAlarms
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Alarmes Ativos",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = activeAlarms.size.toString(),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 42.sp
                            ),
                            color = TextPrimary
                        )
                        Text(
                            text = nextAlarm?.formattedTime() ?: "Toque para criar",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                LiquidGlassBentoCard(
                    glowColor = BentoTerracottaGlow,
                    modifier = Modifier
                        .weight(1f)
                        .height(138.dp),
                    onClick = onOpenCityPicker
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Relógio Mundial",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "${worldCities.size} cidades",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // World Cities list
        if (worldCities.isNotEmpty()) {
            item {
                Text(
                    text = "Cidades acompanhadas",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                )
            }
            items(worldCities, key = { it.zoneId }) { city ->
                val cityNow = now.withZoneSameInstant(ZoneId.of(city.zoneId))
                val offsetLabel = WorldCityCatalog.formatOffsetFromLocal(city.zoneId, now)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF0E0E13))
                        .liquidGlassRim(
                            cornerRadius = 24.dp,
                            strokeWidth = 0.9.dp,
                            topHighlight = Color(0x38FFFFFF),
                            midHighlight = Color(0x16FFFFFF),
                            bottomFade = Color(0x0AFFFFFF)
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = city.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = offsetLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = cityNow.format(timeFormatterHm),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remover ${city.name}",
                            tint = TextMuted,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onRemoveCity(city.zoneId) }
                        )
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        val available = WorldCityCatalog.allCities.filter { candidate ->
            worldCities.none { it.zoneId == candidate.zoneId }
        }
        AlertDialog(
            onDismissRequest = onDismissCityPicker,
            containerColor = SurfaceElevated,
            title = {
                Text("Adicionar cidade", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
            },
            text = {
                if (available.isEmpty()) {
                    Text("Todas as cidades disponíveis já foram adicionadas.", color = TextSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(available, key = { it.zoneId }) { city ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0x16FFFFFF))
                                    .clickable {
                                        onAddCity(city)
                                        onDismissCityPicker()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(city.name, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                                    Text(city.country, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                                }
                                Text(
                                    text = now.withZoneSameInstant(ZoneId.of(city.zoneId)).format(timeFormatterHm),
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissCityPicker) {
                    Text("Fechar", color = TextPrimary)
                }
            }
        )
    }
}
