package com.fluentquest.ai.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fluentquest.ai.data.remote.PlacementAnswerRecord
import com.fluentquest.ai.ui.MainViewModel
import com.fluentquest.ai.ui.theme.FQColors
import com.fluentquest.ai.ui.theme.GlassCard
import com.fluentquest.ai.ui.theme.NeonGradientButton

@Composable
fun PlacementTestScreen(
    vm: MainViewModel,
    onCompleted: () -> Unit
) {
    val questions by vm.placementQuestions.collectAsState()
    val theme by vm.placementTheme.collectAsState()
    val loading by vm.placementLoading.collectAsState()
    val error by vm.placementError.collectAsState()
    val summaryEs by vm.placementSummaryEs.collectAsState()
    val user by vm.activeUser.collectAsState()

    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var revealed by remember { mutableStateOf(false) }
    var combo by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateListOf<PlacementAnswerRecord>() }

    LaunchedEffect(Unit) {
        if (questions.isEmpty() && !loading) {
            vm.startFreshPlacementTest()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FQColors.Obsidian)
            .padding(20.dp)
    ) {
        if (summaryEs != null) {
            // Result & Plan Reveal
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.Psychology, null, tint = FQColors.ElectricCyan, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(12.dp))
                Text("¡NIVEL DETECTADO!", color = FQColors.TextSecondary, fontSize = 13.sp, letterSpacing = 2.sp)
                Text(
                    user?.cefrLevel ?: "B1",
                    color = FQColors.NeonEmerald,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.height(14.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Diagnóstico IA", color = FQColors.ElectricCyan, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(summaryEs!!, color = FQColors.TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }
                Spacer(Modifier.height(22.dp))
                NeonGradientButton(
                    onClick = onCompleted,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("VER MI PLAN DE ESTUDIO", color = FQColors.Obsidian, fontWeight = FontWeight.ExtraBold)
                }
            }
            return
        }

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = FQColors.ElectricCyan)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        if (questions.isEmpty()) "Gemini está creando una evaluación única de 20 preguntas..."
                        else "Analizando tus respuestas y diseñando tu plan de estudio...",
                        color = FQColors.TextPrimary,
                        fontSize = 15.sp
                    )
                }
            }
            return
        }

        if (error != null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No se pudo cargar el test", color = FQColors.CoralRed, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(error!!, color = FQColors.TextSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { vm.startFreshPlacementTest() }) {
                            Text("Reintentar")
                        }
                    }
                }
            }
            return
        }

        if (questions.isEmpty()) return

        val q = questions[currentIndex]
        val progress = (currentIndex + 1f) / questions.size.toFloat()

        // Top HUD
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Pregunta ${currentIndex + 1}/${questions.size}",
                color = FQColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {},
                    label = { Text(q.cefr, color = FQColors.ElectricCyan, fontWeight = FontWeight.Bold) }
                )
                if (combo >= 2) {
                    AssistChip(
                        onClick = {},
                        label = { Text("🔥 x$combo", color = FQColors.AmberGold, fontWeight = FontWeight.Bold) }
                    )
                }
            }
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .padding(vertical = 2.dp),
            color = FQColors.ElectricCyan,
            trackColor = FQColors.GlassBorder
        )

        if (theme.isNotBlank()) {
            Text("Tema dinámico: $theme", color = FQColors.TextSecondary, fontSize = 11.sp)
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            // Type Badge
            Text(
                q.type,
                color = FQColors.VividViolet,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(8.dp))

            // Listening Audio Card
            if (!q.audioScript.isNullOrBlank()) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = FQColors.ElectricCyan.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = FQColors.ElectricCyan)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Audio de Comprensión", color = FQColors.TextPrimary, fontWeight = FontWeight.Bold)
                                Text("Escucha con atención", color = FQColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
                        Row {
                            IconButton(onClick = { vm.voice.speakEnglish(q.audioScript, slow = false) }) {
                                Icon(Icons.Rounded.VolumeUp, "Play", tint = FQColors.ElectricCyan)
                            }
                            TextButton(onClick = { vm.voice.speakEnglish(q.audioScript, slow = true) }) {
                                Text("0.8x", color = FQColors.AmberGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // Reading Passage Card
            if (!q.passage.isNullOrBlank()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = q.passage,
                        color = FQColors.TextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            Text(
                text = q.question,
                color = FQColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 25.sp
            )

            Spacer(Modifier.height(16.dp))

            q.options.forEachIndexed { idx, opt ->
                val isSelected = selectedOption == idx
                val isCorrect = idx == q.correctIndex
                val borderColor by animateColorAsState(
                    when {
                        revealed && isCorrect -> FQColors.NeonEmerald
                        revealed && isSelected && !isCorrect -> FQColors.CoralRed
                        isSelected -> FQColors.ElectricCyan
                        else -> FQColors.GlassBorder
                    },
                    label = "optBorder"
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clickable(enabled = !revealed) {
                            selectedOption = idx
                            revealed = true
                            val ok = idx == q.correctIndex
                            combo = if (ok) combo + 1 else 0
                            answers.add(
                                PlacementAnswerRecord(
                                    questionId = q.id,
                                    cefr = q.cefr,
                                    type = q.type,
                                    targetSkillId = q.targetSkillId,
                                    isCorrect = ok
                                )
                            )
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = FQColors.GlassCard,
                    border = BorderStroke(1.5.dp, borderColor)
                ) {
                    Text(
                        text = "${('A' + idx)}. $opt",
                        color = FQColors.TextPrimary,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            if (revealed) {
                Spacer(Modifier.height(12.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (selectedOption == q.correctIndex) FQColors.NeonEmerald else FQColors.AmberGold
                ) {
                    Text(
                        text = q.explanationEs,
                        color = FQColors.TextPrimary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        NeonGradientButton(
            enabled = revealed,
            onClick = {
                if (currentIndex < questions.lastIndex) {
                    currentIndex++
                    selectedOption = null
                    revealed = false
                } else {
                    vm.submitPlacementTest(answers.toList())
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (currentIndex < questions.lastIndex) "SIGUIENTE" else "FINALIZAR Y CREAR MI PLAN",
                color = FQColors.Obsidian,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
