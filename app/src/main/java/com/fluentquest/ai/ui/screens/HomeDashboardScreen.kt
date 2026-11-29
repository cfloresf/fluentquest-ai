package com.fluentquest.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fluentquest.ai.data.local.SecurityUtils
import com.fluentquest.ai.ui.MainViewModel
import com.fluentquest.ai.ui.theme.FQColors
import com.fluentquest.ai.ui.theme.GlassCard
import com.fluentquest.ai.ui.theme.NeonGradientButton

@Composable
fun HomeDashboardScreen(
    vm: MainViewModel,
    onStartPlacement: () -> Unit,
    onOpenSpeakingArena: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onLogout: () -> Unit
) {
    val user by vm.activeUser.collectAsState()
    val plan by vm.studyPlan.collectAsState()
    val progress by vm.skillProgress.collectAsState()
    val progressMap = remember(progress) { progress.associateBy { it.skillId } }

    val u = user ?: return
    val (xpInLevel, xpNeeded) = SecurityUtils.xpProgressInCurrentLevel(u.xp)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(FQColors.Obsidian)
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Player RPG HUD Header
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = FQColors.ElectricCyan.copy(alpha = 0.45f)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Hola, ${u.name}", color = FQColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Nivel ${u.appLevel} • Rango CEFR ${u.cefrLevel}", color = FQColors.ElectricCyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = FQColors.AmberGold.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    "🔥 ${u.streakDays}d",
                                    color = FQColors.AmberGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(onClick = onLogout) {
                                Icon(Icons.Rounded.Logout, "Salir", tint = FQColors.TextSecondary)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { xpInLevel.toFloat() / xpNeeded.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = FQColors.NeonEmerald,
                        trackColor = FQColors.GlassBorder
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "$xpInLevel / $xpNeeded XP para Nivel ${u.appLevel + 1}  •  Total: ${u.xp} XP",
                        color = FQColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Mandatory Speaking Arena Card
        item {
            NeonGradientButton(
                onClick = onOpenSpeakingArena,
                modifier = Modifier.fillMaxWidth(),
                gradient = Brush.horizontalGradient(listOf(FQColors.VividViolet, FQColors.ElectricCyan))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Mic, null, tint = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "ARENA DE CONVERSACIÓN IA (HABLAR)",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Placement Test CTA if not completed or retake
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStartPlacement() },
                borderColor = if (!u.placementCompleted) FQColors.AmberGold else FQColors.GlassBorder
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            null,
                            tint = if (!u.placementCompleted) FQColors.AmberGold else FQColors.ElectricCyan
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                if (!u.placementCompleted) "Evaluación Inicial Dinámica (20 Preguntas)"
                                else "Re-evaluar Nivel con Nuevo Test IA",
                                color = FQColors.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Siempre diferente • Listening, comprensión y gramática",
                                color = FQColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = FQColors.TextSecondary)
                }
            }
        }

        // Personalized Study Plan Section
        item {
            Text(
                "TU PLAN DE ESTUDIOS PERSONALIZADO",
                color = FQColors.ElectricCyan,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                letterSpacing = 1.2.sp
            )
        }

        if (plan.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Completa la Evaluación Inicial de 20 preguntas para que Gemini genere tu ruta personalizada.",
                        color = FQColors.TextSecondary,
                        modifier = Modifier.padding(18.dp),
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            items(plan) { item ->
                val skillPair = vm.curriculum.findSkill(item.skillId)
                val skill = skillPair?.second
                val prog = progressMap[item.skillId]
                val badgeColor = when (item.focusType) {
                    "REINFORCE" -> FQColors.AmberGold
                    "SPEAKING_BOOST" -> FQColors.VividViolet
                    else -> FQColors.NeonEmerald
                }

                if (skill != null) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenLesson(skill.id) },
                        borderColor = if (item.completed) FQColors.NeonEmerald.copy(alpha = 0.6f) else FQColors.GlassBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    skillPair.first,
                                    color = badgeColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        skill.name,
                                        color = FQColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    if (item.completed) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.Rounded.CheckCircle, null, tint = FQColors.NeonEmerald, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(item.reason, color = FQColors.TextSecondary, fontSize = 12.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${item.focusType} • Dominio: ${prog?.masteryScore ?: 0}% • +${skill.xpReward} XP",
                                    color = badgeColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, null, tint = FQColors.ElectricCyan)
                        }
                    }
                }
            }
        }
    }
}
