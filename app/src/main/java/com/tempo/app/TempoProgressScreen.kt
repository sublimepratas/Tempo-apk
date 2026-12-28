package com.tempo.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tempo.app.data.TempoDao
import com.tempo.app.ui.*

@Composable
fun TempoProgressScreen(dao: TempoDao) {
    val activities by dao.observeActivities().collectAsState(initial = emptyList())
    var period by remember { mutableStateOf("Semana") }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TempoEyebrow("SEU CAMINHO")
            Text("Sua evolução.", color = TempoVisual.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Text("Veja o que a constância está construindo.", color = TempoVisual.muted, fontSize = 12.sp)
        }
        item {
            TempoPhotoHero(
                title = "Um passo de cada vez.",
                subtitle = "Seu progresso é feito de pequenas escolhas.",
                modifier = Modifier.fillMaxWidth().height(220.dp),
                imageUrl = TempoVisual.photoForest,
                eyebrow = "OLHE O QUANTO VOCÊ JÁ AVANÇOU"
            )
        }
        item {
            TempoGlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        TempoEyebrow("TEMPO DE FOCO")
                        Text("Seu ritmo", color = TempoVisual.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Dia","Semana","Mês").forEach {
                            FilterChip(selected = period == it, onClick = { period = it }, label = { Text(it, fontSize = 10.sp) })
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("— h — min", color = TempoVisual.text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                Text("O histórico será preenchido conforme suas sessões forem concluídas.", color = TempoVisual.muted, fontSize = 11.sp)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                    listOf(34,55,42,76,51,65,88).forEachIndexed { index, h ->
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                            Box(Modifier.width(20.dp).height(h.dp).background(Brush.verticalGradient(listOf(TempoVisual.accentBright, Color(0xFF4D9B61))), RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp)))
                            Spacer(Modifier.height(5.dp))
                            Text(listOf("S","T","Q","Q","S","S","D")[index], color = TempoVisual.muted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
        item {
            TempoEyebrow("SEUS INDICADORES")
            Text("Pequenas conquistas", color = TempoVisual.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProgressMetric("Atividades", activities.size.toString(), Modifier.weight(1f))
                ProgressMetric("Hábitos", "—", Modifier.weight(1f))
            }
        }
        item {
            TempoGlassCard(Modifier.fillMaxWidth()) {
                Text("Sua consistência merece destaque", color = TempoVisual.text, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text("Conquistas e sequências aparecerão aqui conforme você utiliza o Tempo.", color = TempoVisual.muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ProgressMetric(label: String, value: String, modifier: Modifier) {
    TempoGlassCard(modifier) {
        TempoEyebrow(label.uppercase())
        Spacer(Modifier.height(8.dp))
        Text(value, color = TempoVisual.text, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
    }
}
