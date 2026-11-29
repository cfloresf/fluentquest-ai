package com.fluentquest.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fluentquest.ai.data.remote.SpeakingScenario
import com.fluentquest.ai.ui.MainViewModel
import com.fluentquest.ai.ui.theme.FQColors
import com.fluentquest.ai.ui.theme.GlassCard

@Composable
fun SpeakingArenaScreen(
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val scenarios = vm.availableScenarios
    var selectedScenario by remember { mutableStateOf(scenarios.first()) }
    val messages by vm.chatMessages.collectAsState()
    val loading by vm.speakingLoading.collectAsState()
    val error by vm.speakingError.collectAsState()
    val isListening by vm.voice.isListening.collectAsState()
    val liveTranscript by vm.voice.liveTranscript.collectAsState()

    LaunchedEffect(selectedScenario.id) {
        vm.startSpeakingScenario(selectedScenario)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FQColors.Obsidian)
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, "Volver", tint = FQColors.TextPrimary)
                }
                Column {
                    Text("Speaking Arena IA", color = FQColors.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    Text("Conversación real adaptada a tu nivel", color = FQColors.ElectricCyan, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Scenario selector
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(scenarios) { sc ->
                val active = sc.id == selectedScenario.id
                Surface(
                    modifier = Modifier.clickable { selectedScenario = sc },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) FQColors.VividViolet else FQColors.GlassCard
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text("${sc.cefr} • ${sc.titleEs}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Chat stream
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                ) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(0.88f),
                        borderColor = if (msg.isUser) FQColors.ElectricCyan.copy(alpha = 0.6f) else FQColors.VividViolet.copy(alpha = 0.6f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (msg.isUser) "Tú" else selectedScenario.roleAi,
                                    color = if (msg.isUser) FQColors.ElectricCyan else FQColors.VividViolet,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                                if (!msg.isUser) {
                                    IconButton(
                                        onClick = { vm.voice.speakEnglish(msg.textEn) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Rounded.VolumeUp, null, tint = FQColors.ElectricCyan, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(msg.textEn, color = FQColors.TextPrimary, fontSize = 15.sp)
                            if (!msg.translationEs.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(msg.translationEs, color = FQColors.TextSecondary, fontSize = 12.sp)
                            }
                            msg.feedback?.let { fb ->
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = FQColors.GlassBorder)
                                Text(
                                    "Score: ${fb.score}/100 (+${fb.xpEarned} XP)",
                                    color = FQColors.NeonEmerald,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                                Text("Pronunciación: ${fb.pronunciationNoteEs}", color = FQColors.TextSecondary, fontSize = 12.sp)
                                Text("Gramática: ${fb.grammarCorrectionEs}", color = FQColors.AmberGold, fontSize = 12.sp)
                                Text("Mejor forma: \"${fb.betterWayToSayEn}\"", color = FQColors.ElectricCyan, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        if (error != null) {
            Text(error!!, color = FQColors.CoralRed, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
        }

        if (isListening && liveTranscript.isNotBlank()) {
            Text("Detectado: \"$liveTranscript\"", color = FQColors.NeonEmerald, fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))
        }

        // Mic Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading) {
                CircularProgressIndicator(color = FQColors.ElectricCyan)
                Spacer(Modifier.width(12.dp))
                Text("Evaluando tu inglés...", color = FQColors.TextSecondary)
            } else {
                FloatingActionButton(
                    onClick = {
                        if (isListening) {
                            val transcript = vm.voice.stopListeningAndGetTranscript()
                            val wav = vm.voice.stopWavRecordingBase64()
                            vm.sendSpeakingTurn(selectedScenario, transcript, wav)
                        } else {
                            vm.voice.startListening()
                            vm.voice.startWavRecording()
                        }
                    },
                    containerColor = if (isListening) FQColors.CoralRed else FQColors.ElectricCyan,
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                ) {
                    Icon(
                        if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = "Hablar",
                        tint = FQColors.Obsidian,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    if (isListening) "Habla ahora... Toca para enviar" else "Toca para hablar",
                    color = FQColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }
    }
}
