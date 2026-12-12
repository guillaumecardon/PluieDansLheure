package com.nautilus.pluiedansheure

import android.content.Context
import androidx.annotation.Keep
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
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
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ---------- Couleurs ----------
private val WidgetBackground = Color(0xFF003399)
private val NoRainColor = Color.White.copy(alpha = 0.9f)
private val LightRainColor = Color(0xFF007AD3)
private val MediumRainColor = Color(0xFFFF7400)
private val HeavyRainColor = Color(0xFFAD0000)

@Keep
class RainWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RainWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        RainUpdateWorker.enqueuePeriodicWork(context.applicationContext)
    }

    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        RainUpdateWorker.enqueuePeriodicWork(context.applicationContext)
    }
}

private fun parseTimestamp(value: String): Instant {
    val epoch = value.toLongOrNull() ?: 0L
    return Instant.ofEpochSecond(epoch)
}

@Keep
class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        RainWidget().update(context, glanceId)
    }
}

@Keep
class RainWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val rainData = RainRepository.fetchRainData(context)

        provideContent {
            val forecast = rainData?.forecast ?: emptyList()
            val timezone = rainData?.timezone ?: "Europe/Paris"

            val zoneId = try { ZoneId.of(timezone) } catch (_: Exception) { ZoneId.systemDefault() }
            val timeFormatter = DateTimeFormatter.ofPattern("HH'h'mm")
            val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM HH'h'mm")

            val updateTimeStr = try {
                if (!rainData?.updateTime.isNullOrEmpty()) {
                    parseTimestamp(rainData.updateTime).atZone(zoneId).format(dateTimeFormatter)
                } else ""
            } catch (_: Exception) {
                rainData?.updateTime ?: ""
            }
            val localRefreshTimeStr = LocalDateTime.now().format(dateTimeFormatter)

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetBackground)
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .clickable(actionRunCallback<RefreshAction>())
            ) {
                // ---------- Titre ----------
                Text(
                    text = "PRÉCIPITATIONS DANS L'HEURE",
                    modifier = GlanceModifier.fillMaxWidth(),
                    maxLines = 1,
                    style = TextStyle(
                        color = white(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                )

                Spacer(modifier = GlanceModifier.height(10.dp))

                // ---------- Timeline : occupe tout l'espace restant ----------
                Row(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    verticalAlignment = Alignment.Vertical.Top
                ) {
                    if (forecast.isEmpty()) {
                        repeat(9) {
                            RainSlot(color = NoRainColor, symbol = "?", time = "--h--")
                        }
                    } else {
                        forecast.forEach { item ->
                            val (color, symbol) = when (item.rainIntensity) {
                                2 -> LightRainColor to ""
                                3 -> MediumRainColor to ""
                                4 -> HeavyRainColor to ""
                                else -> NoRainColor to "∅"
                            }
                            val itemTimeStr = try {
                                parseTimestamp(item.time).atZone(zoneId).format(timeFormatter)
                            } catch (_: Exception) { item.time }

                            RainSlot(color = color, symbol = symbol, time = itemTimeStr)
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(12.dp))

                // ---------- Légende ----------
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    LegendItem(NoRainColor, "Pas de pluie", symbol = "∅")
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    LegendItem(LightRainColor, "Faibles")
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    LegendItem(MediumRainColor, "Modérées")
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    LegendItem(HeavyRainColor, "Fortes")
                }

                Spacer(modifier = GlanceModifier.height(12.dp))

                // ---------- Heures de mise à jour ----------
                val combinedText =
                    if (updateTimeStr.isNotEmpty()) "API $updateTimeStr  |  Widget $localRefreshTimeStr"
                    else "Widget $localRefreshTimeStr"

                Text(
                    text = combinedText,
                    modifier = GlanceModifier.fillMaxWidth(),
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(
                            day = Color.White.copy(alpha = 0.7f),
                            night = Color.White.copy(alpha = 0.7f)
                        ),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}

/** Une colonne de la timeline : case colorée (qui s'étire en hauteur) + heure. */
@Composable
private fun RowScope.RainSlot(color: Color, symbol: String, time: String) {
    Column(
        modifier = GlanceModifier
            .fillMaxHeight()
            .defaultWeight()
            .padding(horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .background(color),
            contentAlignment = Alignment.Center
        ) {
            if (symbol.isNotEmpty()) {
                Text(
                    text = symbol,
                    style = TextStyle(
                        color = ColorProvider(day = Color.Gray, night = Color.Gray),
                        fontSize = 18.sp
                    )
                )
            }
        }
        Spacer(modifier = GlanceModifier.height(3.dp))
        Text(
            text = time,
            maxLines = 1,
            style = TextStyle(
                color = white(),
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        )
    }
}

/** Pastille de couleur + libellé. */
@Composable
fun LegendItem(color: Color, label: String, symbol: String = "") {
    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
        Box(
            modifier = GlanceModifier
                .size(16.dp)
                .background(Color.White.copy(alpha = 0.9f))
                .padding(1.dp)
        ) {
            Box(
                modifier = GlanceModifier.fillMaxSize().background(color),
                contentAlignment = Alignment.Center
            ) {
                if (symbol.isNotEmpty()) {
                    Text(
                        text = symbol,
                        style = TextStyle(
                            color = ColorProvider(day = Color.Gray, night = Color.Gray),
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
        Spacer(modifier = GlanceModifier.width(4.dp))
        Text(text = label, maxLines = 1, style = TextStyle(color = white(), fontSize = 12.sp))
    }
}

private fun white() = ColorProvider(day = Color.White, night = Color.White)
