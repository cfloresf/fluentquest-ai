package com.fluentquest.ai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fluentquest.ai.ui.MainViewModel
import com.fluentquest.ai.ui.theme.FQColors
import com.fluentquest.ai.ui.theme.GlassCard
import com.fluentquest.ai.ui.theme.NeonGradientButton

@Composable
fun LessonScreen(
    vm: MainViewModel,
    skillId: String,
    onBack: () -> Unit
) {
    val skillPair = remember(skillId) { vm.curriculum.findSkill(skillId) }
    val drill by vm.currentDrill.collectAsState()
    val loading by vm.lessonLoading.collectAsState()
    val isListening by vm.voice.isListening.collectAsState()
    val liveTranscript by vm.voice.liveTranscript.collectAsState()

    var exIndex by remember { mutableIntStateOf(0) }
    var selectedOpt by remember { mutableStateOf<Int?>(null) }
    var revealed by remember { mutableStateOf(false) }
    var mistakes by remember { mutableIntStateOf(0) }
    var inSpeakingCheck by remember { mutableStateOf(false) }
    var spokenText by remember { mutableStateOf("") }

    LaunchedEffect(skillId) {
        skillPair?.second?.let { vm.loadLessonDrill(it) }
    }

    if (skillPair == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Skill no encontrada", color = FQColors.CoralRed)
        }
        return
    }

    val (cefr, skill) = skillPair

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FQColors.Obsidian)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, "Volver", tint = FQColors.TextPrimary)
            }
            Column {
                Text(skill.name, color = FQColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Nivel $cefr • +${skill.xpReward} XP", color = FQColors.ElectricCyan, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (loading || drill == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = FQColors.ElectricCyan)
                    Spacer(Modifier.height(12.dp))
                    Text("Generando práctica personalizada con Gemini...", color = FQColors.TextSecondary)
                }
            }
            return
        }

        val currentDrill = drill!!

        if (!inSpeakingCheck) {
            val ex = currentDrill.exercises[exIndex]

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    currentDrill.introTipEs,
                    color = FQColors.ElectricCyan,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Text("Ejercicio ${exIndex + 1}/${currentDrill.exercises.size}", color = FQColors.VividViolet, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))

                if (!ex.audioScript.isNullOrBlank()) {
                    OutlinedButton(onClick = { vm.voice.speakEnglish(ex.audioScript) }) {
                        Icon(Icons.Rounded.VolumeUp, null, tint = FQColors.ElectricCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Escuchar Audio", color = FQColors.TextPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Text(ex.prompt, color = FQColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))

                ex.options.forEachIndexed { idx, opt ->
                    val isSel = selectedOpt == idx
                    val isOk = idx == ex.correctIndex
                    val border = when {
                        revealed && isOk -> FQColors.NeonEmerald
                        revealed && isSel && !isOk -> FQColors.CoralRed
                        isSel -> FQColors.ElectricCyan
                        else -> FQColors.GlassBorder
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clickable(enabled = !revealed) {
                                selectedOpt = idx
                                revealed = true
                                if (idx != ex.correctIndex) mistakes++
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = FQColors.GlassCard,
                        border = BorderStroke(1.5.dp, border)
                    ) {
                        Text(opt, color = FQColors.TextPrimary, modifier = Modifier.padding(16.dp))
                    }
                }

                if (revealed) {
                    Spacer(Modifier.height(10.dp))
                    Text(ex.tipEs, color = FQColors.AmberGold, fontSize = 13.sp)
                }
            }

            NeonGradientButton(
                enabled = revealed,
                onClick = {
                    if (exIndex < currentDrill.exercises.lastIndex) {
                        exIndex++
                        selectedOpt = null
                        revealed = false
                    } else {
                        inSpeakingCheck = true
                        vm.voice.speakEnglish(currentDrill.speakingChallengePromptEn)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (exIndex < currentDrill.exercises.lastIndex) "CONTINUAR" else "RETO FINAL: HABLAR",
                    color = FQColors.Obsidian,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        } else {
            // Mandatory Speaking Check to finish any lesson
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = FQColors.VividViolet) {
                    Column(Modifier.padding(18.dp)) {
                        Text("PRÁCTICA ORAL OBLIGATORIA", color = FQColors.VividViolet, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(currentDrill.speakingChallengePromptEn, color = FQColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Tip: ${currentDrill.speakingChallengeHintEs}", color = FQColors.TextSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { vm.voice.speakEnglish(currentDrill.speakingChallengePromptEn) }) {
                            Icon(Icons.Rounded.VolumeUp, null, tint = FQColors.ElectricCyan)
                            Spacer(Modifier.width(6.dp))
                            Text("Repetir pregunta", color = FQColors.ElectricCyan)
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val displayTranscript = if (isListening) liveTranscript else spokenText
                    if (displayTranscript.isNotBlank()) {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                            Text(
                                "\"$displayTranscript\"",
                                color = FQColors.NeonEmerald,
                                modifier = Modifier.padding(14.dp),
                                fontSize = 15.sp
                            )
                        }
                    }

                    FloatingActionButton(
                        onClick = {
                            if (isListening) {
                                spokenText = vm.voice.stopListeningAndGetTranscript()
                            } else {
                                vm.voice.startListening()
                            }
                        },
                        containerColor = if (isListening) FQColors.CoralRed else FQColors.ElectricCyan,
                        modifier = Modifier.size(76.dp)
                    ) {
                        Icon(
                            if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = "Hablar",
                            tint = FQColors.Obsidian,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (isListening) "Escuchando en inglés... Toca para detener" else "Toca el micrófono y responde en inglés",
                        color = FQColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                NeonGradientButton(
                    enabled = spokenText.isNotBlank(),
                    onClick = {
                        vm.completeLessonWithSpeaking(skill, cefr, mistakes, speakingScore = 88)
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("COMPLETAR LECCIÓN (+${skill.xpReward} XP)", color = FQColors.Obsidian, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
