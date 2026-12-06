package com.example.nexora.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.SecurityConfirmationDialog
import com.example.nexora.ui.screens.AboutScreen
import com.example.nexora.ui.screens.AiChatScreen
import com.example.nexora.ui.screens.AiSettingsScreen
import com.example.nexora.ui.screens.AppManagerScreen
import com.example.nexora.ui.screens.AutomationScreen
import com.example.nexora.ui.screens.CallingManagerScreen
import com.example.nexora.ui.screens.DashboardScreen
import com.example.nexora.ui.screens.FloatingOrbScreen
import com.example.nexora.ui.screens.MemorySettingsScreen
import com.example.nexora.ui.screens.MessagingManagerScreen
import com.example.nexora.ui.screens.NotificationCenterScreen
import com.example.nexora.ui.screens.PermissionManagerScreen
import com.example.nexora.ui.screens.PhoneControlScreen
import com.example.nexora.ui.screens.SplashScreen
import com.example.nexora.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.NexoraSpaceBg

@Composable
fun NexoraNavGraph(viewModel: NexoraViewModel) {
    val navController = rememberNavController()
    val pendingSecurityAction by viewModel.pendingSecurityAction.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = NexoraSpaceBg,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NexoraRoute.SPLASH,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(NexoraRoute.SPLASH) {
                SplashScreen(
                    onSplashFinished = {
                        navController.navigate(NexoraRoute.DASHBOARD) {
                            popUpTo(NexoraRoute.SPLASH) { inclusive = true }
                        }
                    }
                )
            }
            composable(NexoraRoute.DASHBOARD) {
                DashboardScreen(
                    viewModel = viewModel,
                    onNavigate = { route -> navController.navigate(route) }
                )
            }
            composable(NexoraRoute.FLOATING_ORB) {
                FloatingOrbScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.VOICE_ASSISTANT) {
                VoiceAssistantScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.AI_CHAT) {
                AiChatScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.PHONE_CONTROL) {
                PhoneControlScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.APP_MANAGER) {
                AppManagerScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.MESSAGING_MANAGER) {
                MessagingManagerScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.CALLING_MANAGER) {
                CallingManagerScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.AUTOMATION) {
                AutomationScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.NOTIFICATIONS) {
                NotificationCenterScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.PERMISSIONS) {
                PermissionManagerScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.AI_SETTINGS) {
                AiSettingsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.MEMORY_SETTINGS) {
                MemorySettingsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(NexoraRoute.ABOUT) {
                AboutScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
        }
    }

    pendingSecurityAction?.let { pending ->
        SecurityConfirmationDialog(
            pendingAction = pending,
            onReadBack = { viewModel.readBackPendingAction() },
            onConfirm = { viewModel.confirmPendingSecurityAction() },
            onDismiss = { viewModel.cancelPendingSecurityAction() }
        )
    }
}
