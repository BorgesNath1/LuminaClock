package com.lumina.clock.ui.alarm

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.lumina.clock.model.AlarmItem
import com.lumina.clock.ui.theme.AccentCoral
import com.lumina.clock.ui.theme.BentoMagentaGlow
import com.lumina.clock.ui.theme.LiquidGlassHeroCard
import com.lumina.clock.ui.theme.LiquidGlassIconButton
import com.lumina.clock.ui.theme.SurfaceElevated
import com.lumina.clock.ui.theme.TextMuted
import com.lumina.clock.ui.theme.TextPrimary
import com.lumina.clock.ui.theme.TextSecondary
import com.lumina.clock.ui.theme.liquidGlassRim
import java.time.ZonedDateTime
import java.util.Locale

@Composable
fun AlarmScreen(
    now: ZonedDateTime,
    alarms: List<AlarmItem>,
    showEditorFor: AlarmItem?,
    creatingNew: Boolean,
    onDismissEditor: () -> Unit,
    onEditAlarm: (AlarmItem) -> Unit,
    onToggleAlarm: (AlarmItem, Boolean) -> Unit,
    onSaveAlarm: (
        existingId: Int?,
        hour: Int,
        minute: Int,
        label: String,
        repeatDays: Set<Int>,
        vibrate: Boolean,
        snoozeMinutes: Int
    ) -> Unit,
    onDeleteAlarm: (Int) -> Unit
) {
    val activeAlarms = alarms.filter { it.enabled }
    val nextAlarm = activeAlarms.minByOrNull { it.nextTriggerMillis(now) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Next Alarm Card
        item {
            LiquidGlassHeroCard(
                topColor = Color(0xFF232B42),
                midColor = Color(0xFF5D466E),
                bottomWarmColor = Color(0xFF9D3B82),
                hotspotColor = Color(0xFFE05263),
                showStackedDeck = false
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Próximo Despertador",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (nextAlarm != null) {
                        val diffMin = ((nextAlarm.nextTriggerMillis(now) - now.toInstant().toEpochMilli()) / 60_000L)
                            .coerceAtLeast(1L)
                        val hours = diffMin / 60
                        val mins = diffMin % 60
                        val countdownText = when {
                            hours > 0 && mins > 0 -> "Toca em ${hours}h ${mins}min"
                            hours > 0 -> "Toca em ${hours}h"
                            else -> "Toca em ${mins}min"
                        }
                        Text(
                            text = nextAlarm.formattedTime(),
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 52.sp),
                            color = TextPrimary
                        )
                        Text(
                            text = "$countdownText  •  ${nextAlarm.label.ifBlank { nextAlarm.repeatSummary() }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        Text(
                            text = "Desativado",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Toque no botão + para agendar um alarme",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        items(alarms, key = { it.id }) { alarm ->
            AlarmCard(
                alarm = alarm,
                onClick = { onEditAlarm(alarm) },
                onToggle = { onToggleAlarm(alarm, it) },
                onDelete = { onDeleteAlarm(alarm.id) }
            )
        }
    }

    if (creatingNew || showEditorFor != null) {
        AlarmEditorDialog(
            initial = showEditorFor,
            onDismiss = onDismissEditor,
            onSave = { h, m, label, days, vibrate, snooze ->
                onSaveAlarm(showEditorFor?.id, h, m, label, days, vibrate, snooze)
                onDismissEditor()
            }
        )
    }
}

@Composable
private fun AlarmCard(
    alarm: AlarmItem,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val contentAlpha = if (alarm.enabled) 1f else 0.52f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(if (alarm.enabled) Color(0xFF13131A) else Color(0xFF0B0B0F))
            .liquidGlassRim(
                cornerRadius = 28.dp,
                strokeWidth = 1.dp,
                topHighlight = if (alarm.enabled) Color(0x55FFFFFF) else Color(0x22FFFFFF),
                midHighlight = Color(0x18FFFFFF),
                bottomFade = if (alarm.enabled) BentoMagentaGlow.copy(alpha = 0.25f) else Color(0x0AFFFFFF)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = alarm.formattedTime(),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Light
                ),
                color = TextPrimary.copy(alpha = contentAlpha)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = buildString {
                    if (alarm.label.isNotBlank()) {
                        append(alarm.label)
                        append("  •  ")
                    }
                    append(alarm.repeatSummary())
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary.copy(alpha = contentAlpha)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Excluir alarme",
                tint = TextMuted,
                modifier = Modifier
                    .size(22.dp)
                    .clickable(onClick = onDelete)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = alarm.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = AccentCoral,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = Color(0x28FFFFFF),
                    uncheckedBorderColor = Color(0x35FFFFFF)
                )
            )
        }
    }
}

@Composable
private fun AlarmEditorDialog(
    initial: AlarmItem?,
    onDismiss: () -> Unit,
    onSave: (Int, Int, String, Set<Int>, Boolean, Int) -> Unit
) {
    var hour by remember { mutableIntStateOf(initial?.hour ?: 7) }
    var minute by remember { mutableIntStateOf(initial?.minute ?: 0) }
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var repeatDays by remember { mutableStateOf(initial?.repeatDays ?: emptySet()) }
    var vibrate by remember { mutableStateOf(initial?.vibrate ?: true) }
    var snoozeMinutes by remember { mutableIntStateOf(initial?.snoozeMinutes ?: 5) }

    val dayChips = listOf(1 to "S", 2 to "T", 3 to "Q", 4 to "Q", 5 to "S", 6 to "S", 7 to "D")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = {
            Text(
                text = if (initial == null) "Novo Alarme" else "Editar Alarme",
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Time stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeNumberColumn(
                        value = hour,
                        onIncrement = { hour = (hour + 1) % 24 },
                        onDecrement = { hour = (hour + 23) % 24 }
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    TimeNumberColumn(
                        value = minute,
                        onIncrement = { minute = (minute + 1) % 60 },
                        onDecrement = { minute = (minute + 59) % 60 }
                    )
                }

                // Label
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Etiqueta (opcional)") },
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

                // Repeat days
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Repetir", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dayChips.forEach { (dayVal, letter) ->
                            val selected = dayVal in repeatDays
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) AccentCoral else Color(0x18FFFFFF))
                                    .clickable {
                                        repeatDays = if (selected) repeatDays - dayVal else repeatDays + dayVal
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.Black else TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Snooze duration
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Soneca", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15).forEach { mins ->
                            val selected = snoozeMinutes == mins
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) AccentCoral else Color(0x1AFFFFFF))
                                    .clickable { snoozeMinutes = mins }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${mins}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.Black else TextPrimary
                                )
                            }
                        }
                    }
                }

                // Vibrate toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibrar", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Switch(
                        checked = vibrate,
                        onCheckedChange = { vibrate = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AccentCoral
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(hour, minute, label, repeatDays, vibrate, snoozeMinutes) }) {
                Text("Salvar", color = AccentCoral, fontWeight = FontWeight.SemiBold)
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
private fun TimeNumberColumn(
    value: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        LiquidGlassIconButton(onClick = onIncrement, size = 38.dp) {
            Icon(Icons.Rounded.Add, contentDescription = "Aumentar", tint = TextPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = String.format(Locale.getDefault(), "%02d", value),
            style = MaterialTheme.typography.displayMedium,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        LiquidGlassIconButton(onClick = onDecrement, size = 38.dp) {
            Icon(Icons.Rounded.Remove, contentDescription = "Diminuir", tint = TextPrimary, modifier = Modifier.size(18.dp))
        }
    }
}
