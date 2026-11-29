package com.fluentquest.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fluentquest.ai.ui.MainViewModel
import com.fluentquest.ai.ui.theme.FQColors
import com.fluentquest.ai.ui.theme.GlassCard
import com.fluentquest.ai.ui.theme.NeonGradientButton

@Composable
fun AuthScreen(vm: MainViewModel) {
    val users by vm.allUsers.collectAsState()
    val apiKey by vm.geminiApiKey.collectAsState()
    val authError by vm.authError.collectAsState()

    var isRegister by remember { mutableStateOf(users.isEmpty()) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var keyInput by remember(apiKey) { mutableStateOf(apiKey) }
    var showKeyDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(FQColors.Obsidian, Color(0xFF0D1426), FQColors.Obsidian)
                )
            )
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(FQColors.ElectricCyan, FQColors.VividViolet))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "FLUENTQUEST AI",
                color = FQColors.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )
            Text(
                text = "Domina el inglés hablando con IA adaptativa",
                color = FQColors.TextSecondary,
                fontSize = 14.sp
            )

            Spacer(Modifier.height(22.dp))

            if (users.isNotEmpty()) {
                Text(
                    "Perfiles en este teléfono",
                    color = FQColors.ElectricCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(users) { user ->
                        GlassCard(
                            modifier = Modifier.clickable { vm.quickSwitchUser(user) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Person, null, tint = FQColors.ElectricCyan)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(user.name, color = FQColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Nv.${user.appLevel} • ${user.cefrLevel}", color = FQColors.NeonEmerald, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { isRegister = false }) {
                            Text(
                                "Iniciar Sesión",
                                color = if (!isRegister) FQColors.ElectricCyan else FQColors.TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = { isRegister = true }) {
                            Text(
                                "Crear Cuenta",
                                color = if (isRegister) FQColors.ElectricCyan else FQColors.TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    if (isRegister) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Tu nombre") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Contraseña") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (authError != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(authError!!, color = FQColors.CoralRed, fontSize = 13.sp)
                    }

                    Spacer(Modifier.height(18.dp))

                    NeonGradientButton(
                        onClick = {
                            if (isRegister) vm.register(name, email, password)
                            else vm.login(email, password)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (isRegister) "EMPEZAR AVENTURA" else "ENTRAR",
                            color = FQColors.Obsidian,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedButton(
                onClick = { showKeyDialog = true },
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Key, null, tint = if (apiKey.isBlank()) FQColors.AmberGold else FQColors.NeonEmerald)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (apiKey.isBlank()) "Configurar Google Gemini API Key (Gratis)"
                    else "Gemini API Key Configurada ✓",
                    color = FQColors.TextPrimary
                )
            }
        }
    }

    if (showKeyDialog) {
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = { Text("Google Gemini API Key") },
            text = {
                Column {
                    Text(
                        "Tu llave se guarda solo en tu teléfono. Consíguela gratis en aistudio.google.com.",
                        fontSize = 13.sp,
                        color = FQColors.TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("AIza...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.saveApiKey(keyInput)
                    showKeyDialog = false
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showKeyDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
