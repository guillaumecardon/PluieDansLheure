package com.example.nemopluie

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.compose.ui.graphics.Color
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class RainWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RainWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RainUpdateWorker.enqueuePeriodicWork(context.applicationContext)
    }
}

class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        RainWidget().update(context, glanceId)
    }
}

class RainWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val rainData = RainRepository.fetchRainData(context)

        provideContent {
            val forecast = rainData?.forecast ?: emptyList()
            val timezone = rainData?.timezone ?: "Europe/Paris"

            val zoneId = try { ZoneId.of(timezone) } catch (_: Exception) { ZoneId.systemDefault() }
            val timeFormatter = DateTimeFormatter.ofPattern("HH'h'mm")

            val updateTimeStr = try {
                if (!rainData?.updateTime.isNullOrEmpty()) {
                    Instant.parse(rainData.updateTime).atZone(zoneId).format(DateTimeFormatter.ofPattern("dd/MM/yyyy à HH'h'mm"))
                } else {
                    ""
                }
            } catch (_: Exception) {
                rainData?.updateTime ?: ""
            }

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFF003399))
                    .padding(10.dp)
            ) {
                // Title and Refresh Button
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = "PRÉCIPITATIONS DANS L'HEURE",
                        style = TextStyle(
                            color = ColorProvider(day = Color.White, night = Color.White),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Box(
                        modifier = GlanceModifier
                            .background(Color.White.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .clickable(actionRunCallback<RefreshAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "↻ Actualiser",
                            style = TextStyle(
                                color = ColorProvider(day = Color.White, night = Color.White),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                // Forecast timeline items
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.Vertical.Top
                ) {
                    if (forecast.isEmpty()) {
                        repeat(6) {
                            Column(
                                modifier = GlanceModifier.defaultWeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = GlanceModifier
                                        .fillMaxWidth()
                                        .height(20.dp)
                                        .background(Color.White.copy(alpha = 0.9f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "∅", style = TextStyle(color = ColorProvider(day = Color.Gray, night = Color.Gray), fontSize = 10.sp))
                                }
                                Spacer(modifier = GlanceModifier.height(2.dp))
                                Text(
                                    text = "--h--",
                                    style = TextStyle(color = ColorProvider(day = Color.White, night = Color.White), fontSize = 8.sp)
                                )
                            }
                        }
                    } else {
                        forecast.forEach { item ->
                            val (bgColor, textColor, label) = when (item.rainIntensity) {
                                2 -> Triple(Color(0xFF80EAEB), Color.Black, "")
                                3 -> Triple(Color(0xFF00B4D8), Color.White, "")
                                4 -> Triple(Color(0xFF03045E), Color.White, "")
                                else -> Triple(Color.White.copy(alpha = 0.9f), Color.Gray, "∅")
                            }

                            val itemTimeStr = try {
                                Instant.parse(item.time).atZone(zoneId).format(timeFormatter)
                            } catch (_: Exception) {
                                ""
                            }

                            Column(
                                modifier = GlanceModifier.defaultWeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = GlanceModifier
                                        .fillMaxWidth()
                                        .height(20.dp)
                                        .background(bgColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (label.isNotEmpty()) {
                                        Text(text = label, style = TextStyle(color = ColorProvider(day = textColor, night = textColor), fontSize = 9.sp))
                                    }
                                }
                                Spacer(modifier = GlanceModifier.height(2.dp))
                                Text(
                                    text = itemTimeStr,
                                    style = TextStyle(color = ColorProvider(day = Color.White, night = Color.White), fontSize = 8.sp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                // Legend at bottom
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    LegendItem("∅", "Pas de pluie", Color.White)
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    LegendItem("💧", "Faibles", Color(0xFF80EAEB))
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    LegendItem("💧", "Modérées", Color(0xFF00B4D8))
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    LegendItem("💧", "Fortes", Color(0xFF03045E))
                }

                if (updateTimeStr.isNotEmpty()) {
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Mis à jour le $updateTimeStr",
                            style = TextStyle(
                                color = ColorProvider(day = Color.White.copy(alpha = 0.7f), night = Color.White.copy(alpha = 0.7f)),
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
fun LegendItem(symbol: String, label: String, badgeColor: Color) {
    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
        Text(text = symbol, style = TextStyle(color = ColorProvider(day = badgeColor, night = badgeColor), fontSize = 9.sp))
        Spacer(modifier = GlanceModifier.width(2.dp))
        Text(text = label, style = TextStyle(color = ColorProvider(day = Color.White, night = Color.White), fontSize = 8.sp))
    }
}
