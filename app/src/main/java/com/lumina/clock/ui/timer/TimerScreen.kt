package com.lumina.clock.ui.timer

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumina.clock.model.TimeFormatter
import com.lumina.clock.model.TimerItem
import com.lumina.clock.ui.theme.AccentCoral
import com.lumina.clock.ui.theme.AccentMint
import com.lumina.clock.ui.theme.BentoEmeraldGlow
import com.lumina.clock.ui.theme.BentoMagentaGlow
import com.lumina.clock.ui.theme.BentoTealGlow
import com.lumina.clock.ui.theme.BentoTerracottaGlow
import com.lumina.clock.ui.theme.DotMatrixVisualizer
import com.lumina.clock.ui.theme.LiquidGlassBentoCard
import com.lumina.clock.ui.theme.LiquidGlassHeroCard
import com.lumina.clock.ui.theme.LiquidGlassIconButton
import com.lumina.clock.ui.theme.LiquidGlassPill
import com.lumina.clock.ui.theme.SurfaceElevated
import com.lumina.clock.ui.theme.TextMuted
import com.lumina.clock.ui.theme.TextPrimary
import com.lumina.clock.ui.theme.TextSecondary
import com.lumina.clock.ui.theme.liquidGlassRim
import java.util.Locale

private data class TimerPreset(
    val title: String,
    val subtitle: String,
    val durationMillis: Long,
    val glow: Color
)

private val quickPresets = listOf(
    TimerPreset("1 min", "Rápido", 60_000L, BentoTealGlow),
    TimerPreset("5 min", "Chá / Pausa", 5 * 60_000L, BentoEmeraldGlow),
    TimerPreset("15 min", "Foco curto", 15 * 60_000L, BentoMagentaGlow),
    TimerPreset("25 min", "Pomodoro", 25 * 60_000L, BentoTerracottaGlow)
)

@Composable
fun TimerScreen(
    timers: List<TimerItem>,
    showCreateDialog: Boolean,
    onDismissCreateDialog: () -> Unit,
    onStartTimer: (durationMillis: Long, label: String) -> Unit,
    onToggleTimer: (Long) -> Unit,
    onAddOneMinute: (Long) -> Unit,
    onResetTimer: (Long) -> Unit,
    onDeleteTimer: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (timers.isNotEmpty()) {
            val primary = timers.first()
            item(key = "hero_${primary.id}") {
                LiquidGlassHeroCard(
                    topColor = Color(0xFF1A2D3D),
                    midColor = Color(0xFF3E5E70),
                    bottomWarmColor = Color(0xFF8B6F68),
                    hotspotColor = if (primary.isFinished) AccentCoral else Color(0xFFE07A48),
                    showStackedDeck = timers.size > 1
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = primary.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remover timer",
                                tint = TextSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onDeleteTimer(primary.id) }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (primary.isFinished) "Concluído!" else TimeFormatter.formatCountdown(primary.remainingMillis),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        DotMatrixVisualizer(
                            progress = 1f - primary.progress,
                            activeColor = if (primary.isFinished) AccentMint else Color.White
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassPill(onClick = { onAddOneMinute(primary.id) }) {
                                Text("+1 min", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            LiquidGlassPill(onClick = { onToggleTimer(primary.id) }) {
                                Icon(
                                    imageVector = if (primary.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (primary.isRunning) "Pausar" else "Iniciar",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        primary.isFinished -> "Reiniciar"
                                        primary.isRunning -> "Pausar"
                                        else -> "Continuar"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            LiquidGlassIconButton(onClick = { onResetTimer(primary.id) }, size = 44.dp) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Resetar",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Additional concurrent timers
            items(timers.drop(1), key = { it.id }) { timer ->
                SecondaryTimerCard(
                    timer = timer,
                    onToggle = { onToggleTimer(timer.id) },
                    onAddOneMinute = { onAddOneMinute(timer.id) },
                    onDelete = { onDeleteTimer(timer.id) }
                )
            }
        }

        item {
            Text(
                text = "Atalhos rápidos",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp)
            )
        }

        // 2x2 Bento preset grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                quickPresets.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            LiquidGlassBentoCard(
                                glowColor = preset.glow,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(118.dp),
                                onClick = { onStartTimer(preset.durationMillis, preset.subtitle) }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTimerDialog(
            onDismiss = onDismissCreateDialog,
            onStart = { millis, label ->
                onStartTimer(millis, label)
                onDismissCreateDialog()
            }
        )
    }
}

@Composable
private fun SecondaryTimerCard(
    timer: TimerItem,
    onToggle: () -> Unit,
    onAddOneMinute: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF101016))
            .liquidGlassRim(cornerRadius = 26.dp, strokeWidth = 0.9.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(timer.label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text(
                    text = if (timer.isFinished) "Concluído!" else TimeFormatter.formatCountdown(timer.remainingMillis),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x1CFFFFFF))
                        .clickable(onClick = onAddOneMinute)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("+1m", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
                LiquidGlassIconButton(onClick = onToggle, size = 38.dp) {
                    Icon(
                        imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                LiquidGlassIconButton(onClick = onDelete, size = 38.dp) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remover",
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { timer.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(50)),
            color = AccentCoral,
            trackColor = Color(0x22FFFFFF)
        )
    }
}

@Composable
private fun CreateTimerDialog(
    onDismiss: () -> Unit,
    onStart: (Long, String) -> Unit
) {
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(5) }
    var seconds by remember { mutableIntStateOf(0) }
    var label by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = {
            Text("Novo Timer", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UnitStepper("h", hours, { hours = (hours + 1) % 24 }, { hours = (hours + 23) % 24 })
                    UnitStepper("m", minutes, { minutes = (minutes + 1) % 60 }, { minutes = (minutes + 59) % 60 })
                    UnitStepper("s", seconds, { seconds = (seconds + 5) % 60 }, { seconds = (seconds + 55) % 60 })
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nome (ex: Café, Treino)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentCoral,
                        unfocusedBorderColor = Color(0x38FFFFFF),
                        focusedLabelColor = AccentCoral,
                        unfocusedLabelColor = TextMuted
                    )
                )
            }
        },
        confirmButton = {
            val totalMillis = ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L
            TextButton(
                enabled = totalMillis > 0L,
                onClick = { onStart(totalMillis, label.ifBlank { "Timer" }) }
            ) {
                Text("Iniciar", color = AccentCoral, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun UnitStepper(
    suffix: String,
    value: Int,
    onUp: () -> Unit,
    onDown: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LiquidGlassIconButton(onClick = onUp, size = 36.dp) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = String.format(Locale.getDefault(), "%02d%s", value, suffix),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        LiquidGlassIconButton(onClick = onDown, size = 36.dp) {
            Icon(Icons.Rounded.Remove, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
        }
    }
}
