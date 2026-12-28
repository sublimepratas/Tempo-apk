package com.tempo.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tempo.app.ui.TempoVisual
import kotlin.math.roundToInt

val tempoGoalOptions = listOf(
    "Estudar melhor e aprender mais",
    "Ter mais saúde e disposição",
    "Treinar e manter constância",
    "Organizar meu trabalho e minhas tarefas",
    "Ter mais equilíbrio e tempo para mim"
)

@Composable
fun TempoGoalDialog(
    selectedGoal: String,
    onGoalSelected: (String) -> Unit,
    onContinue: () -> Unit
) {
    val (feedback, feedbackView) = rememberTempoFeedback()
    AlertDialog(
        onDismissRequest = {},
        containerColor = Color(0xFF17271D),
        shape = RoundedCornerShape(28.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Antes de começar.", color = TempoVisual.text, fontSize = 22.sp)
                Text("PRIMEIRO PASSO • SEU OBJETIVO", color = TempoVisual.accent, fontSize = 9.sp, letterSpacing = 1.2.sp)
                Text("O que fez você querer organizar sua rotina?", color = TempoVisual.muted, fontSize = 13.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                tempoGoalOptions.forEach { option ->
                    Surface(
                        onClick = { feedback.play(TempoSoundCue.CLICK, feedbackView); onGoalSelected(option) },
                        color = if (selectedGoal == option) Color(0xFF294630) else Color.Transparent,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedGoal == option, onClick = { feedback.play(TempoSoundCue.CLICK, feedbackView); onGoalSelected(option) })
                            Spacer(Modifier.width(5.dp))
                            Text(option, color = TempoVisual.text, fontSize = 12.sp)
                        }
                    }
                }
                Text("Vamos adaptar as mensagens do Tempo ao que você quer conquistar.", color = TempoVisual.muted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            Button(onClick = { feedback.play(TempoSoundCue.SUCCESS, feedbackView); onContinue() }, enabled = selectedGoal in tempoGoalOptions) {
                Text("Continuar")
            }
        }
    )
}

@Composable
fun TempoTutorialOverlay(
    stepNumber: Int,
    totalSteps: Int,
    title: String,
    description: String,
    targetBounds: Rect?,
    primaryLabel: String,
    secondaryLabel: String = "Pular tutorial",
    onPrimary: () -> Unit,
    onSkip: () -> Unit,
    onTargetClick: () -> Unit = {}
) {
    val (feedback, feedbackView) = rememberTempoFeedback()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val heightPx = with(density) { maxHeight.toPx() }
        var cardHeightPx by remember { mutableFloatStateOf(with(density) { 244.dp.toPx() }) }
        val margin = with(density) { 18.dp.toPx() }
        val cardTopPx = when {
            targetBounds == null -> ((heightPx - cardHeightPx) / 2f).coerceAtLeast(margin)
            targetBounds.bottom + cardHeightPx + margin < heightPx ->
                targetBounds.bottom + margin
            else -> (targetBounds.top - cardHeightPx - margin).coerceAtLeast(margin)
        }

        Canvas(
            Modifier.fillMaxSize().pointerInput(targetBounds) {
                detectTapGestures { tap ->
                    if (targetBounds?.contains(tap) == true) {
                        feedback.play(TempoSoundCue.NAVIGATION, feedbackView)
                        onTargetClick()
                    }
                }
            }
        ) {
            drawContext.canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
            drawRect(Color(0xB8000000))
            targetBounds?.let { bounds ->
                val padding = 9.dp.toPx()
                val left = (bounds.left - padding).coerceAtLeast(0f)
                val top = (bounds.top - padding).coerceAtLeast(0f)
                val right = (bounds.right + padding).coerceAtMost(size.width)
                val bottom = (bounds.bottom + padding).coerceAtMost(size.height)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = androidx.compose.ui.geometry.Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    blendMode = BlendMode.Clear
                )
                drawRoundRect(
                    color = TempoVisual.accentBright,
                    topLeft = androidx.compose.ui.geometry.Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
            drawContext.canvas.restore()
        }

        Card(
            modifier = Modifier
                .offset { IntOffset(with(density) { 18.dp.roundToPx() }, cardTopPx.roundToInt()) }
                .width(maxWidth - 36.dp)
                .onGloballyPositioned { cardHeightPx = it.size.height.toFloat() },
            shape = RoundedCornerShape(25.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF17271D)),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x447DAB7A)),
            elevation = CardDefaults.cardElevation(defaultElevation = 18.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("TEMPO • SEU GUIA", color = TempoVisual.accent, fontSize = 9.sp, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
                    Text("$stepNumber de $totalSteps", color = TempoVisual.muted, fontSize = 10.sp)
                }
                LinearProgressIndicator(
                    progress = { stepNumber.toFloat() / totalSteps.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth(),
                    color = TempoVisual.accent,
                    trackColor = Color(0xFF314536)
                )
                Text(title, color = TempoVisual.text, fontSize = 20.sp)
                Text(description, color = TempoVisual.muted, fontSize = 13.sp, lineHeight = 19.sp)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { feedback.play(TempoSoundCue.BACK, feedbackView); onSkip() }) { Text(secondaryLabel, color = TempoVisual.muted, fontSize = 11.sp) }
                    Button(onClick = { feedback.play(TempoSoundCue.NAVIGATION, feedbackView); onPrimary() }) { Text(primaryLabel) }
                }
            }
        }
    }
}
