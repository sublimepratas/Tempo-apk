package com.tempo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tempo.app.ui.TempoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TempoTheme { TempoHome() } }
    }
}

@Composable
private fun TempoHome() {
    var selected by remember { mutableStateOf("Hoje") }
    val tabs = listOf("Hoje", "Rotina", "Foco", "Água", "Progresso")
    Scaffold(
        containerColor = Color(0xFF101319),
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF191F29)) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selected == tab,
                        onClick = { selected = tab },
                        icon = { Text(when(tab) {
                            "Hoje" -> "◷"; "Rotina" -> "▦"; "Foco" -> "◎"
                            "Água" -> "◉"; else -> "▥"
                        }) },
                        label = { Text(tab) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF9ABEFF),
                            selectedTextColor = Color(0xFF9ABEFF),
                            indicatorColor = Color(0xFF26364F),
                            unselectedTextColor = Color(0xFF9AA4B4)
                        )
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(Modifier.height(22.dp))
                Text("tempo.", color = Color.White, fontSize = 29.sp)
                Text("SEU DIA, NO SEU RITMO.", color = Color(0xFF8792A3), fontSize = 10.sp)
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2330)),
                    shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        Text("PRÓXIMA ETAPA", color = Color(0xFF9AA9BF), fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Construa sua rotina", color = Color.White, fontSize = 22.sp)
                        Text("Adicione atividades, horários, dias e sessões de foco.",
                            color = Color(0xFFADB7C6), fontSize = 13.sp)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { selected = "Rotina" }) { Text("Começar a organizar") }
                    }
                }
            }
            item { Text("Seu dia", color = Color.White, fontSize = 18.sp) }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF191F29))) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("Nenhuma atividade cadastrada", color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text("Sua agenda aparecerá aqui quando você criar sua primeira atividade.",
                            color = Color(0xFF929EAF), fontSize = 12.sp)
                    }
                }
            }
            item { Text("Acesso rápido", color = Color.White, fontSize = 18.sp) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Card(modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2330))) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Foco", color = Color.White)
                            Text("Pomodoro", color = Color(0xFF929EAF), fontSize = 11.sp)
                        }
                    }
                    Card(modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2330))) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Água", color = Color.White)
                            Text("Hidratação", color = Color(0xFF929EAF), fontSize = 11.sp)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
