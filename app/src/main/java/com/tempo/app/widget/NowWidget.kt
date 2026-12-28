package com.tempo.app.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tempo.app.MainActivity

class NowWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            Column(
                modifier = GlanceModifier.fillMaxSize()
                    .background(ColorProvider(Color(0xFF102117)))
                    .clickable(actionStartActivity(Intent(context, MainActivity::class.java)))
                    .padding(16.dp),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Box(GlanceModifier.size(7.dp).background(ColorProvider(Color(0xFFB4F47C)))) {}
                    Spacer(GlanceModifier.width(7.dp))
                    Text("TEMPO  /  AGORA", style = TextStyle(color = ColorProvider(Color(0xFFA8C3AC)), fontSize = 10.sp))
                    Spacer(GlanceModifier.defaultWeight())
                    Text("↗", style = TextStyle(color = ColorProvider(Color(0xFFB4F47C)), fontSize = 16.sp))
                }
                Spacer(GlanceModifier.height(12.dp))
                Text("Seu próximo passo", style = TextStyle(color = ColorProvider(Color(0xFFF0F5EF)), fontSize = 18.sp))
                Spacer(GlanceModifier.height(4.dp))
                Text("Abra o Tempo e continue no seu ritmo.", style = TextStyle(color = ColorProvider(Color(0xFF9CAD9F)), fontSize = 11.sp))
                Spacer(GlanceModifier.height(12.dp))
                Row(
                    modifier = GlanceModifier.fillMaxWidth()
                        .background(ColorProvider(Color(0xFF29442E)))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text("ABRIR TEMPO", style = TextStyle(color = ColorProvider(Color(0xFFBDF88B)), fontSize = 10.sp))
                    Spacer(GlanceModifier.defaultWeight())
                    Text("●", style = TextStyle(color = ColorProvider(Color(0xFFBDF88B)), fontSize = 9.sp))
                }
            }
        }
    }
}

class NowWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NowWidget()
}
