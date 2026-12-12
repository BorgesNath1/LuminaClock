package com.lumina.clock.ui.stopwatch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumina.clock.model.StopwatchState
import com.lumina.clock.model.TimeFormatter
import com.lumina.clock.ui.theme.AccentCoral
import com.lumina.clock.ui.theme.AccentMint
import com.lumina.clock.ui.theme.DotMatrixVisualizer
import com.lumina.clock.ui.theme.LiquidGlassHeroCard
import com.lumina.clock.ui.theme.LiquidGlassIconButton
import com.lumina.clock.ui.theme.LiquidGlassPill
import com.lumina.clock.ui.theme.TextMuted
import com.lumina.clock.ui.theme.TextPrimary
import com.lumina.clock.ui.theme.TextSecondary
import com.lumina.clock.ui.theme.liquidGlassRim

@Composable
fun StopwatchScreen(
    state: StopwatchState,
    elapsedMillis: Long,
    onToggle: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit
) {
    val fastestLap = if (state.laps.size >= 2) state.laps.minByOrNull { it.lapMillis }?.number else null
    val slowestLap = if (state.laps.size >= 2) state.laps.maxByOrNull { it.lapMillis }?.number else null
    val minuteProgress = ((elapsedMillis % 60_000L) / 60_000f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassHeroCard(
                topColor = Color(0xFF1F2A3E),
                midColor = Color(0xFF4C5570),
                bottomWarmColor = Color(0xFFB46952),
                hotspotColor = Color(0xFFF06024),
                showStackedDeck = false
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (state.isRunning) "Em andamento" else if (elapsedMillis > 0L) "Pausado" else "Pronto",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = TimeFormatter.formatStopwatch(elapsedMillis),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Light
                        ),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    DotMatrixVisualizer(progress = minuteProgress)
                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (elapsedMillis > 0L) {
                            LiquidGlassIconButton(onClick = onReset, size = 46.dp) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Zerar",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        LiquidGlassPill(onClick = onToggle) {
                            Icon(
                                imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isRunning) "Pausar" else "Iniciar",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.isRunning) "Pausar" else if (elapsedMillis > 0L) "Continuar" else "Iniciar",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }

                        if (state.isRunning || elapsedMillis > 0L) {
                            LiquidGlassIconButton(onClick = onLap, size = 46.dp) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = "Volta",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.laps.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Volta", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("Parcial", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("Total", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }

            items(state.laps, key = { it.number }) { lap ->
                val accent = when (lap.number) {
                    fastestLap -> AccentMint
                    slowestLap -> AccentCoral
                    else -> TextPrimary
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0E0E13))
                        .liquidGlassRim(
                            cornerRadius = 22.dp,
                            strokeWidth = 0.8.dp,
                            topHighlight = Color(0x30FFFFFF),
                            midHighlight = Color(0x14FFFFFF),
                            bottomFade = Color(0x0AFFFFFF)
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${lap.number}",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = TimeFormatter.formatStopwatch(lap.lapMillis),
                        style = MaterialTheme.typography.titleMedium,
                        color = accent
                    )
                    Text(
                        text = TimeFormatter.formatStopwatch(lap.totalMillis),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
