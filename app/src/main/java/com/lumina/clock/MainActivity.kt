package com.lumina.clock

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lumina.clock.model.AlarmItem
import com.lumina.clock.ui.ClockTab
import com.lumina.clock.ui.ClockViewModel
import com.lumina.clock.ui.alarm.AlarmScreen
import com.lumina.clock.ui.clock.ClockScreen
import com.lumina.clock.ui.stopwatch.StopwatchScreen
import com.lumina.clock.ui.theme.GlassDockFill
import com.lumina.clock.ui.theme.LiquidGlassIconButton
import com.lumina.clock.ui.theme.LuminaClockTheme
import com.lumina.clock.ui.theme.OledBlack
import com.lumina.clock.ui.theme.TextMuted
import com.lumina.clock.ui.theme.TextPrimary
import com.lumina.clock.ui.theme.liquidGlassRim
import com.lumina.clock.ui.timer.TimerScreen

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Granted or denied gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        requestNotificationPermissionIfNeeded()

        setContent {
            LuminaClockTheme {
                LuminaClockRoot()
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun LuminaClockRoot(viewModel: ClockViewModel = viewModel()) {
    var selectedTab by remember { mutableStateOf(ClockTab.CLOCK) }
    var showCityPicker by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var creatingNewAlarm by remember { mutableStateOf(false) }
    var showCreateTimer by remember { mutableStateOf(false) }

    val now by viewModel.now.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val worldCities by viewModel.worldCities.collectAsStateWithLifecycle()
    val timers by viewModel.timers.collectAsStateWithLifecycle()
    val stopwatch by viewModel.stopwatch.collectAsStateWithLifecycle()
    val stopwatchElapsed by viewModel.stopwatchDisplayMillis.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Pin 2 minimal 3-slot Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidGlassIconButton(
                    onClick = {
                        when (selectedTab) {
                            ClockTab.CLOCK -> showCityPicker = true
                            else -> selectedTab = ClockTab.CLOCK
                        }
                    },
                    size = 42.dp
                ) {
                    Icon(
                        imageVector = if (selectedTab == ClockTab.CLOCK) Icons.Rounded.Public else Icons.Rounded.Schedule,
                        contentDescription = "Relógio Mundial",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = selectedTab.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )

                LiquidGlassIconButton(
                    onClick = { selectedTab = ClockTab.ALARM },
                    size = 42.dp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = "Despertadores",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Tab Content
            Box(modifier = Modifier.weight(1f)) {
                Crossfade(targetState = selectedTab, label = "tab_crossfade") { tab ->
                    when (tab) {
                        ClockTab.CLOCK -> ClockScreen(
                            now = now,
                            alarms = alarms,
                            worldCities = worldCities,
                            showCityPicker = showCityPicker,
                            onDismissCityPicker = { showCityPicker = false },
                            onOpenCityPicker = { showCityPicker = true },
                            onAddCity = viewModel::addWorldCity,
                            onRemoveCity = viewModel::removeWorldCity,
                            onNavigateToAlarms = { selectedTab = ClockTab.ALARM }
                        )

                        ClockTab.ALARM -> AlarmScreen(
                            now = now,
                            alarms = alarms,
                            showEditorFor = editingAlarm,
                            creatingNew = creatingNewAlarm,
                            onDismissEditor = {
                                editingAlarm = null
                                creatingNewAlarm = false
                            },
                            onEditAlarm = { editingAlarm = it },
                            onToggleAlarm = viewModel::toggleAlarm,
                            onSaveAlarm = viewModel::saveAlarm,
                            onDeleteAlarm = viewModel::deleteAlarm
                        )

                        ClockTab.TIMER -> TimerScreen(
                            timers = timers,
                            showCreateDialog = showCreateTimer,
                            onDismissCreateDialog = { showCreateTimer = false },
                            onStartTimer = viewModel::startNewTimer,
                            onToggleTimer = viewModel::toggleTimer,
                            onAddOneMinute = viewModel::addOneMinuteToTimer,
                            onResetTimer = viewModel::resetTimer,
                            onDeleteTimer = viewModel::deleteTimer
                        )

                        ClockTab.STOPWATCH -> StopwatchScreen(
                            state = stopwatch,
                            elapsedMillis = stopwatchElapsed,
                            onToggle = viewModel::toggleStopwatch,
                            onLap = viewModel::recordLap,
                            onReset = viewModel::resetStopwatch
                        )
                    }
                }
            }
        }

        // Pin 2 Floating Liquid Glass Bottom Dock with Solid White Primary Action Button
        FloatingLiquidGlassDock(
            selectedTab = selectedTab,
            stopwatchRunning = stopwatch.isRunning,
            onSelectTab = { selectedTab = it },
            onPrimaryAction = {
                when (selectedTab) {
                    ClockTab.CLOCK -> showCityPicker = true
                    ClockTab.ALARM -> creatingNewAlarm = true
                    ClockTab.TIMER -> showCreateTimer = true
                    ClockTab.STOPWATCH -> {
                        if (stopwatch.isRunning) viewModel.recordLap() else viewModel.toggleStopwatch()
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        )
    }
}

@Composable
private fun FloatingLiquidGlassDock(
    selectedTab: ClockTab,
    stopwatchRunning: Boolean,
    onSelectTab: (ClockTab) -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dockItems: List<Pair<ClockTab, ImageVector>> = listOf(
        ClockTab.CLOCK to Icons.Rounded.Schedule,
        ClockTab.ALARM to Icons.Rounded.Alarm,
        ClockTab.TIMER to Icons.Rounded.HourglassBottom,
        ClockTab.STOPWATCH to Icons.Rounded.Timer
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(GlassDockFill)
            .liquidGlassRim(
                cornerRadius = 50.dp,
                strokeWidth = 1.dp,
                topHighlight = Color(0x52FFFFFF),
                midHighlight = Color(0x20FFFFFF),
                bottomFade = Color(0x14FFFFFF)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        dockItems.forEach { (tab, icon) ->
            val isSelected = tab == selectedTab
            LiquidGlassIconButton(
                onClick = { onSelectTab(tab) },
                size = 48.dp,
                selected = isSelected,
                fillColor = if (isSelected) Color(0x2EFFFFFF) else Color.Transparent
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.title,
                    tint = if (isSelected) TextPrimary else TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Pin 2 signature solid white circular '+' button
        val actionIcon = when {
            selectedTab == ClockTab.STOPWATCH && stopwatchRunning -> Icons.Rounded.Flag
            selectedTab == ClockTab.STOPWATCH -> Icons.Rounded.PlayArrow
            else -> Icons.Rounded.Add
        }
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onPrimaryAction),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = actionIcon,
                contentDescription = "Ação principal",
                tint = OledBlack,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
