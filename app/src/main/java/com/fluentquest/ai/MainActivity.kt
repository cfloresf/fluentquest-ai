package com.fluentquest.ai

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.fluentquest.ai.ui.MainViewModel
import com.fluentquest.ai.ui.screens.*
import com.fluentquest.ai.ui.theme.FluentQuestTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FluentQuestApp

        setContent {
            FluentQuestTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.container))
                val activeUserId by vm.activeUserId.collectAsState()
                val context = LocalContext.current

                val micPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) {}

                LaunchedEffect(Unit) {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                        != PackageManager.PERMISSION_GRANTED
                    ) {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }

                Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                    if (activeUserId == null) {
                        AuthScreen(vm)
                    } else {
                        val navController = rememberNavController()
                        NavHost(navController = navController, startDestination = "home") {
                            composable("home") {
                                HomeDashboardScreen(
                                    vm = vm,
                                    onStartPlacement = { navController.navigate("placement") },
                                    onOpenSpeakingArena = { navController.navigate("speaking") },
                                    onOpenLesson = { skillId -> navController.navigate("lesson/$skillId") },
                                    onLogout = { vm.logout() }
                                )
                            }
                            composable("placement") {
                                PlacementTestScreen(
                                    vm = vm,
                                    onCompleted = {
                                        navController.popBackStack("home", inclusive = false)
                                    }
                                )
                            }
                            composable("speaking") {
                                SpeakingArenaScreen(
                                    vm = vm,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("lesson/{skillId}") { backStack ->
                                val skillId = backStack.arguments?.getString("skillId") ?: ""
                                LessonScreen(
                                    vm = vm,
                                    skillId = skillId,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
