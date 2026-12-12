package com.lumina.clock.widget

import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.lumina.clock.LuminaClockApp
import com.lumina.clock.MainActivity
import com.lumina.clock.R
import com.lumina.clock.model.WorldCity
import com.lumina.clock.model.WorldCityCatalog
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime

private data class WidgetUiData(
    val packageName: String,
    val nextAlarmTime: String,
    val subtitle: String,
    val activeAlarmCount: Int,
    val worldCities: List<Pair<WorldCity, String>>
)

class LuminaClockWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            SIZE_COMPACT_2X2,
            SIZE_WIDE_4X2,
            SIZE_CLASSIC_4X3,
            SIZE_DASHBOARD_5X3
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? LuminaClockApp
        val alarms = runCatching { app?.repository?.getAlarmsSnapshot().orEmpty() }.getOrDefault(emptyList())
        val cities = runCatching { app?.repository?.worldCitiesFlow?.first().orEmpty() }.getOrDefault(emptyList())

        val now = ZonedDateTime.now()
        val activeAlarms = alarms.filter { it.enabled }
        val nextAlarm = activeAlarms.minByOrNull { it.nextTriggerMillis(now) }
        val nextAlarmText = nextAlarm?.formattedTime() ?: "Sem alarme"
        val nextAlarmLabel = nextAlarm?.label?.ifBlank { "Próximo alarme" } ?: "Lumina Relógio"

        val cityPairs = cities.take(2).map { city ->
            city to WorldCityCatalog.formatOffsetFromLocal(city.zoneId, now)
        }

        val data = WidgetUiData(
            packageName = context.packageName,
            nextAlarmTime = nextAlarmText,
            subtitle = nextAlarmLabel,
            activeAlarmCount = activeAlarms.size,
            worldCities = cityPairs
        )

        provideContent {
            ResponsiveLiquidGlassWidget(data)
        }
    }

    companion object {
        val SIZE_COMPACT_2X2 = DpSize(110.dp, 110.dp)
        val SIZE_WIDE_4X2 = DpSize(240.dp, 110.dp)
        val SIZE_CLASSIC_4X3 = DpSize(240.dp, 180.dp)
        val SIZE_DASHBOARD_5X3 = DpSize(310.dp, 180.dp)
    }
}

@Composable
private fun ResponsiveLiquidGlassWidget(data: WidgetUiData) {
    val size = LocalSize.current
    val isTall = size.height >= 175.dp
    val isExtraWide = size.width >= 305.dp
    val isWide = size.width >= 220.dp

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.bg_widget_liquid_glass))
            .clickable(actionStartActivity<MainActivity>())
            .padding(if (!isWide && !isTall) 12.dp else 16.dp)
    ) {
        when {
            !isWide && !isTall -> Compact2x2Content(data)
            isWide && !isTall -> Wide4x2Content(data)
            isExtraWide && isTall -> Dashboard5x3Content(data)
            else -> Classic4x3Content(data)
        }
    }
}

/**
 * 2x2 Compact Liquid Glass Squircle
 */
@Composable
private fun Compact2x2Content(data: WidgetUiData) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_lumina_orb),
                contentDescription = "Lumina",
                modifier = GlanceModifier.size(26.dp)
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.bg_widget_inner_pill))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (data.activeAlarmCount > 0) data.nextAlarmTime else "Lumina",
                    style = TextStyle(
                        color = ColorProvider(Color(0xE6FFFFFF)),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Column(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AndroidRemoteViews(
                remoteViews = RemoteViews(data.packageName, R.layout.widget_live_time_compact)
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            AndroidRemoteViews(
                remoteViews = RemoteViews(data.packageName, R.layout.widget_live_date)
            )
        }

        Spacer(modifier = GlanceModifier.defaultWeight())
    }
}

/**
 * 3x2 / 4x2 Horizontal Liquid Glass Bar
 */
@Composable
private fun Wide4x2Content(data: WidgetUiData) {
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_lumina_orb),
            contentDescription = "Lumina",
            modifier = GlanceModifier.size(38.dp)
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            AndroidRemoteViews(
                remoteViews = RemoteViews(data.packageName, R.layout.widget_live_time_wide)
            )
            Text(
                text = data.subtitle,
                style = TextStyle(
                    color = ColorProvider(Color(0xB8FFFFFF)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Column(
            modifier = GlanceModifier
                .background(ImageProvider(R.drawable.bg_widget_inner_pill))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = data.nextAlarmTime,
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            AndroidRemoteViews(
                remoteViews = RemoteViews(data.packageName, R.layout.widget_live_date)
            )
        }
    }
}

/**
 * 4x3 Classic Pin 1 Balanced Liquid Glass Card (Centered Hero Clock)
 */
@Composable
private fun Classic4x3Content(data: WidgetUiData) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_lumina_orb),
                contentDescription = "Lumina",
                modifier = GlanceModifier.size(44.dp)
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Column(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.bg_widget_inner_pill))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = data.nextAlarmTime,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                AndroidRemoteViews(
                    remoteViews = RemoteViews(data.packageName, R.layout.widget_live_date)
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Column(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AndroidRemoteViews(
                remoteViews = RemoteViews(data.packageName, R.layout.widget_live_time)
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = data.subtitle,
                style = TextStyle(
                    color = ColorProvider(Color(0xCCFFFFFF)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.defaultWeight())
    }
}

/**
 * 5x3 Full Liquid Glass Dashboard with Centered Hero Clock, Next Alarm, and Live World Clocks
 */
@Composable
private fun Dashboard5x3Content(data: WidgetUiData) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Hero Row with centered clock
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_lumina_orb),
                contentDescription = "Lumina",
                modifier = GlanceModifier.size(42.dp)
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AndroidRemoteViews(
                    remoteViews = RemoteViews(data.packageName, R.layout.widget_live_time_wide)
                )
                AndroidRemoteViews(
                    remoteViews = RemoteViews(data.packageName, R.layout.widget_live_date)
                )
            }
            Spacer(modifier = GlanceModifier.defaultWeight())
            Column(
                modifier = GlanceModifier
                    .background(ImageProvider(R.drawable.bg_widget_inner_pill))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Alarme",
                    style = TextStyle(
                        color = ColorProvider(Color(0xB3FFFFFF)),
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = data.nextAlarmTime,
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        // Bottom Nested Frosted Glass Bento Strip (World Clocks)
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (data.worldCities.isNotEmpty()) {
                data.worldCities.forEachIndexed { index, (city, offsetLabel) ->
                    if (index > 0) {
                        Spacer(modifier = GlanceModifier.width(10.dp))
                    }
                    WorldCityGlassTile(
                        packageName = data.packageName,
                        city = city,
                        offsetLabel = offsetLabel,
                        modifier = GlanceModifier.defaultWeight()
                    )
                }
            } else {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ImageProvider(R.drawable.bg_widget_inner_pill))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "${data.activeAlarmCount} alarme(s) ativo(s)  •  ${data.subtitle}",
                        style = TextStyle(
                            color = ColorProvider(Color(0xD9FFFFFF)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun WorldCityGlassTile(
    packageName: String,
    city: WorldCity,
    offsetLabel: String,
    modifier: GlanceModifier = GlanceModifier
) {
    val cityRemoteViews = RemoteViews(packageName, R.layout.widget_world_city_time).apply {
        setString(R.id.widget_city_time, "setTimeZone", city.zoneId)
    }

    Row(
        modifier = modifier
            .background(ImageProvider(R.drawable.bg_widget_inner_pill))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = city.name,
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            Text(
                text = offsetLabel,
                style = TextStyle(
                    color = ColorProvider(Color(0xA6FFFFFF)),
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
        AndroidRemoteViews(remoteViews = cityRemoteViews)
    }
}

class LuminaWidget2x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LuminaClockWidget()
}

class LuminaWidget4x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LuminaClockWidget()
}

class LuminaClockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LuminaClockWidget()
}

class LuminaWidget5x3Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LuminaClockWidget()
}

object LuminaClockWidgetUpdater {
    suspend fun refresh(context: Context) {
        runCatching {
            LuminaClockWidget().updateAll(context)
        }
    }
}
