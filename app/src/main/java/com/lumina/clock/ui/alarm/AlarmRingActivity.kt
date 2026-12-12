package com.lumina.clock.ui.alarm

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumina.clock.service.AlarmScheduler
import com.lumina.clock.service.AlarmService
import com.lumina.clock.ui.theme.HeroCoralHotspot
import com.lumina.clock.ui.theme.HeroLavenderMid
import com.lumina.clock.ui.theme.HeroSlateTop
import com.lumina.clock.ui.theme.HeroWarmPeach
import com.lumina.clock.ui.theme.LiquidGlassPill
import com.lumina.clock.ui.theme.LuminaClockTheme
import com.lumina.clock.ui.theme.OledBlack
import com.lumina.clock.ui.theme.TextPrimary
import com.lumina.clock.ui.theme.TextSecondary
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class AlarmRingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL).orEmpty()
        val snoozeMin = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_SNOOZE_MIN, 5)
        val currentTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

        setContent {
            LuminaClockTheme {
                AlarmRingContent(
                    timeText = currentTime,
                    label = label.ifBlank { "Despertador" },
                    snoozeMinutes = snoozeMin,
                    onSnooze = {
                        sendAlarmAction(AlarmService.ACTION_SNOOZE)
                        finish()
                    },
                    onDismiss = {
                        sendAlarmAction(AlarmService.ACTION_DISMISS)
                        finish()
                    }
                )
            }
        }
    }

    private fun sendAlarmAction(action: String) {
        val intent = Intent(this, AlarmService::class.java).apply { this.action = action }
        startService(intent)
    }
}

@Composable
private fun AlarmRingContent(
    timeText: String,
    label: String,
    snoozeMinutes: Int,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(HeroSlateTop, HeroLavenderMid, HeroWarmPeach, HeroCoralHotspot)
                )
            )
            .padding(horizontal = 28.dp, vertical = 56.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(32.dp))
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextSecondary
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LiquidGlassPill(
                    onClick = onSnooze,
                    modifier = Modifier.fillMaxWidth(0.75f)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.layout.Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Snooze, contentDescription = null, tint = TextPrimary)
                            Text(
                                text = "Soneca ($snoozeMinutes min)",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Descartar",
                        style = MaterialTheme.typography.titleLarge,
                        color = OledBlack,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
