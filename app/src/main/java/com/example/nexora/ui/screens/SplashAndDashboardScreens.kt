package com.example.nexora.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.nexora.data.local.MemoryCategory
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.ConnectivityPill
import com.example.nexora.ui.components.FirebaseNoticeBanner
import com.example.nexora.ui.components.MicActionButton
import com.example.nexora.ui.components.NexoraAnimatedOrb
import com.example.nexora.ui.components.NexoraBackdrop
import com.example.nexora.ui.components.NexoraCard
import com.example.nexora.ui.navigation.NexoraRoute
import com.example.nexora.voice.VoiceUiState
import com.example.ui.theme.NexoraAlertRed
import com.example.ui.theme.NexoraBlue
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraOnlineGreen
import com.example.ui.theme.NexoraSurfaceBorder
import com.example.ui.theme.NexoraSurfaceElevated
import com.example.ui.theme.NexoraTextSecondary
import com.example.ui.theme.NexoraWarningAmber
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onSplashFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1200L)
        onSplashFinished()
    }

    NexoraBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .clip(CircleShape)
                    .border(2.dp, NexoraCyan.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_nexora_orb_art_1796546353106),
                    contentDescription = "NEXORA AI",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "NEXORA AI",
                style = MaterialTheme.typography.displaySmall,
                color = NexoraCyan
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "আপনার ব্যক্তিগত বাংলা ভয়েস ও স্মার্ট সহকারী",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "JARVIS CORE • PRIVATE • SECURE",
                style = MaterialTheme.typography.labelSmall,
                color = NexoraTextSecondary
            )
        }
    }
}

private data class DashboardModule(
    val titleBn: String,
    val subtitleEn: String,
    val icon: ImageVector,
    val accent: Color,
    val route: String,
    val tag: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: NexoraViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val lastBanner by viewModel.lastStatusBanner.collectAsStateWithLifecycle()
    val notificationLogs by viewModel.notificationLogs.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val isPaused by viewModel.isPaused.collectAsStateWithLifecycle()
    val isOrbRunning by viewModel.isFloatingOrbRunning.collectAsStateWithLifecycle()

    val unreadCount = notificationLogs.count { !it.isRead }
    val recentCommands = memories
        .filter { it.category == MemoryCategory.VOICE_COMMAND.name }
        .take(5)

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) {
            viewModel.startVoiceListening()
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.onDashboardReadyForAutoListen()
        } else if (settings.autoListeningEnabled) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val startVoiceWithPermissionCheck = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startVoiceListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val modules = listOf(
        DashboardModule("ফ্লোটিং অরব", if (isOrbRunning) "Orb Active" else "Floating Orb", Icons.Default.BlurOn, NexoraCyan, NexoraRoute.FLOATING_ORB, "nav_floating_orb"),
        DashboardModule("ভয়েস সহকারী", "Voice Hub", Icons.Default.GraphicEq, NexoraBlue, NexoraRoute.VOICE_ASSISTANT, "nav_voice"),
        DashboardModule("AI চ্যাট", "Bengali Chat", Icons.AutoMirrored.Filled.Chat, NexoraCyan, NexoraRoute.AI_CHAT, "nav_chat"),
        DashboardModule("ফোন কন্ট্রোল", "Nav & Device", Icons.Default.PhoneAndroid, NexoraOnlineGreen, NexoraRoute.PHONE_CONTROL, "nav_phone"),
        DashboardModule("মেসেজিং ম্যানেজার", "SMS/WA/MSG", Icons.AutoMirrored.Filled.Message, NexoraCyan, NexoraRoute.MESSAGING_MANAGER, "nav_messaging"),
        DashboardModule("কলিং ম্যানেজার", "Smart Calling", Icons.Default.Call, NexoraOnlineGreen, NexoraRoute.CALLING_MANAGER, "nav_calling"),
        DashboardModule("অ্যাপ ম্যানেজার", "App Launcher", Icons.Default.Apps, NexoraBlue, NexoraRoute.APP_MANAGER, "nav_apps"),
        DashboardModule("অটোমেশন", "Net & Remind", Icons.Default.Schedule, NexoraWarningAmber, NexoraRoute.AUTOMATION, "nav_automation"),
        DashboardModule("নোটিফিকেশন", "Alerts ($unreadCount)", Icons.Default.Notifications, NexoraCyan, NexoraRoute.NOTIFICATIONS, "nav_notifications"),
        DashboardModule("পারমিশন ও সুরক্ষা", "Security", Icons.Default.Security, NexoraOnlineGreen, NexoraRoute.PERMISSIONS, "nav_permissions"),
        DashboardModule("AI সেটিংস", "Voice & Auto", Icons.Default.Settings, NexoraBlue, NexoraRoute.AI_SETTINGS, "nav_settings"),
        DashboardModule("মেমোরি ম্যানেজার", "Local Memory", Icons.Default.Memory, NexoraCyan, NexoraRoute.MEMORY_SETTINGS, "nav_memory"),
        DashboardModule("NEXORA সম্পর্কে", "About System", Icons.Default.Info, NexoraTextSecondary, NexoraRoute.ABOUT, "nav_about")
    )

    NexoraBackdrop {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "NEXORA AI",
                                style = MaterialTheme.typography.headlineMedium,
                                color = NexoraCyan
                            )
                            Text(
                                text = "স্বাগতম, ${settings.ownerName} • ${if (settings.autoListeningEnabled) "অটো-ভয়েস চালু" else "ম্যানুয়াল ভয়েস"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NexoraTextSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ConnectivityPill(isOnline = isOnline)
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = { onNavigate(NexoraRoute.AI_SETTINGS) },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("dashboard_settings_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "সেটিংস",
                                    tint = NexoraCyan
                                )
                            }
                        }
                    }
                }

                if (!viewModel.isLiveCloudAiConnected) {
                    item { FirebaseNoticeBanner() }
                }

                // Hero JARVIS Core Orb + Auto-Listening & Mute/Pause Controls
                item {
                    NexoraCard(borderColor = NexoraCyan.copy(alpha = 0.35f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(NexoraBlue.copy(alpha = 0.16f), Color.Transparent)
                                    )
                                )
                                .padding(vertical = 20.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NexoraAnimatedOrb(
                                voiceState = voiceState,
                                size = 196.dp,
                                onClick = { onNavigate(NexoraRoute.VOICE_ASSISTANT) }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = when (val vs = voiceState) {
                                    is VoiceUiState.Listening -> vs.partialText.ifBlank { "শুনছি... বাংলায় কমান্ড বলুন" }
                                    is VoiceUiState.Processing -> "প্রক্রিয়াকরণ চলছে: ${vs.transcript}"
                                    is VoiceUiState.Speaking -> "NEXORA: ${vs.text}"
                                    is VoiceUiState.Paused -> "ভয়েস শোনা বিরতিতে আছে"
                                    is VoiceUiState.Muted -> "মাইক্রোফোন মিউট করা আছে"
                                    is VoiceUiState.Error -> vs.messageBn
                                    VoiceUiState.Idle -> "প্রস্তুত — বাংলায় কথা বলুন"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            MicActionButton(
                                voiceState = voiceState,
                                onStartListening = startVoiceWithPermissionCheck,
                                onStopListening = { viewModel.stopVoiceListening() },
                                onStopSpeaking = { viewModel.stopSpeaking() },
                                modifier = Modifier.fillMaxWidth(0.88f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (isPaused) viewModel.resumeVoiceListening()
                                        else viewModel.pauseVoiceListening()
                                    },
                                    modifier = Modifier.weight(1f).testTag("dashboard_pause_resume_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                        contentDescription = null,
                                        tint = NexoraCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isPaused) "চালু" else "বিরতি", color = NexoraCyan)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.toggleMicrophoneMute() },
                                    modifier = Modifier.weight(1f).testTag("dashboard_mute_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MicOff,
                                        contentDescription = null,
                                        tint = if (isMuted) NexoraAlertRed else NexoraTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (isMuted) "আনমিউট" else "মিউট",
                                        color = if (isMuted) NexoraAlertRed else NexoraTextSecondary
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onNavigate(NexoraRoute.FLOATING_ORB) },
                                    modifier = Modifier.weight(1f).testTag("dashboard_orb_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BlurOn,
                                        contentDescription = null,
                                        tint = if (isOrbRunning) NexoraOnlineGreen else NexoraCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("অরব", color = if (isOrbRunning) NexoraOnlineGreen else NexoraCyan)
                                }
                            }
                        }
                    }
                }

                // Live Result Banner
                item {
                    AnimatedVisibility(
                        visible = !lastBanner.isNullOrBlank(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        NexoraCard(borderColor = NexoraCyan.copy(alpha = 0.5f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "সর্বশেষ উত্তর", tint = NexoraCyan, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = lastBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.dismissBanner() }) {
                                    Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন", tint = NexoraTextSecondary)
                                }
                            }
                        }
                    }
                }

                // Recent Commands (from Room) + Quick Voice Prompts
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (recentCommands.isNotEmpty()) "সাম্প্রতিক ও দ্রুত কমান্ড" else "দ্রুত বাংলা কমান্ড",
                            style = MaterialTheme.typography.titleMedium,
                            color = NexoraCyan
                        )
                        val displayChips = if (recentCommands.isNotEmpty()) {
                            recentCommands.map { it.title }
                        } else {
                            listOf(
                                "YouTube খোলো",
                                "Messenger খোলো",
                                "টর্চ জ্বালাও",
                                "ভলিউম বাড়াও",
                                "Wi-Fi Settings খোলো",
                                "এখন কয়টা বাজে"
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            displayChips.forEach { cmd ->
                                AssistChip(
                                    onClick = { viewModel.submitCommand(cmd) },
                                    label = { Text(cmd, style = MaterialTheme.typography.bodyMedium) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = NexoraSurfaceElevated,
                                        labelColor = MaterialTheme.colorScheme.onBackground
                                    ),
                                    border = AssistChipDefaults.assistChipBorder(
                                        enabled = true,
                                        borderColor = NexoraSurfaceBorder
                                    )
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "NEXORA মডিউলসমূহ",
                        style = MaterialTheme.typography.titleMedium,
                        color = NexoraCyan
                    )
                }

                val rows = modules.chunked(2)
                items(rows.size) { rowIndex ->
                    val pair = rows[rowIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { mod ->
                            ModuleTileCard(
                                module = mod,
                                onClick = { onNavigate(mod.route) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun ModuleTileCard(
    module: DashboardModule,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NexoraCard(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(module.tag),
        borderColor = module.accent.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = module.icon,
                contentDescription = module.titleBn,
                tint = module.accent,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = module.titleBn,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = module.subtitleEn,
                style = MaterialTheme.typography.labelSmall,
                color = NexoraTextSecondary
            )
        }
    }
}
