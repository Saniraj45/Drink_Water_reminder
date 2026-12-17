package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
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
import com.example.MainActivity
import com.example.R
import com.example.data.WaterRepository
import java.util.Locale

class WaterWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = WaterRepository(context.applicationContext)
        val todayMl = repository.getTodayTotal()
        val goalMl = repository.getSettings().dailyGoalMl

        provideContent {
            GlanceTheme {
                WaterWidgetContent(todayMl = todayMl, goalMl = goalMl)
            }
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            try {
                WaterWidget().updateAll(context.applicationContext)
            } catch (_: Exception) {
                // Ignore when no widget host is active (e.g., unit tests)
            }
        }

        fun formatLiters(ml: Int): String {
            val liters = ml / 1000.0
            val formatted = String.format(Locale.US, "%.2f", liters)
                .trimEnd('0')
                .trimEnd('.')
            return "$formatted L"
        }
    }
}

@Composable
private fun WaterWidgetContent(todayMl: Int, goalMl: Int) {
    val safeGoal = goalMl.coerceAtLeast(1)
    val progress = (todayMl.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val percent = ((todayMl.toFloat() / safeGoal.toFloat()) * 100f).toInt().coerceAtLeast(0)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFFF0F9FF)))
            .cornerRadius(20.dp)
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_water_drop),
                contentDescription = "Water drop",
                colorFilter = ColorFilter.tint(ColorProvider(Color(0xFF0284C7))),
                modifier = GlanceModifier.size(18.dp),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = "HydroDrop",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF0C4A6E)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "$percent%",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF0284C7)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Text(
            text = "${WaterWidget.formatLiters(todayMl)} / ${WaterWidget.formatLiters(safeGoal)}",
            style = TextStyle(
                color = ColorProvider(Color(0xFF0F172A)),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        Spacer(modifier = GlanceModifier.height(8.dp))

        LinearProgressIndicator(
            progress = progress,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(8.dp)
                .cornerRadius(4.dp),
            color = ColorProvider(Color(0xFF0284C7)),
            backgroundColor = ColorProvider(Color(0xFFBAE6FD)),
        )

        Spacer(modifier = GlanceModifier.height(10.dp))

        Button(
            text = "+250 ml",
            onClick = actionRunCallback<AddWaterWidgetAction>(),
            modifier = GlanceModifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                backgroundColor = ColorProvider(Color(0xFF0284C7)),
                contentColor = ColorProvider(Color.White),
            ),
        )
    }
}

class AddWaterWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val repository = WaterRepository(context.applicationContext)
        repository.logWater(250)
        WaterWidget().update(context, glanceId)
    }
}

class WaterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WaterWidget()
}
