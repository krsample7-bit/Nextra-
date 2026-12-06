package com.example.nexora.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.data.local.ChatMessageEntity
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.FirebaseNoticeBanner
import com.example.nexora.ui.components.MicActionButton
import com.example.nexora.ui.components.NexoraAnimatedOrb
import com.example.nexora.ui.components.NexoraBackdrop
import com.example.nexora.ui.components.NexoraCard
import com.example.nexora.ui.components.NexoraScreenHeader
import com.example.nexora.voice.VoiceUiState
import com.example.ui.theme.NexoraAlertRed
import com.example.ui.theme.NexoraBlue
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraOnlineGreen
import com.example.ui.theme.NexoraSpaceBg
import com.example.ui.theme.NexoraSurfaceBorder
import com.example.ui.theme.NexoraSurfaceElevated
import com.example.ui.theme.NexoraTextSecondary
import com.example.ui.theme.NexoraWarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAssistantScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val lastBanner by viewModel.lastStatusBanner.collectAsStateWithLifecycle()
    val isTtsReady by viewModel.isTtsReady.collectAsStateWithLifecycle()
    val srAvailable by viewModel.speechRecognitionAvailable.collectAsStateWithLifecycle()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) viewModel.startVoiceListening()
    }

    val fallbackSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = matches?.firstOrNull().orEmpty().trim()
            if (text.isNotBlank()) {
                viewModel.submitCommand(text, fromVoice = true)
            }
        }
    }

    val startVoice = {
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

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "ভয়েস সহকারী",
                subtitleEn = "BENGALI VOICE ENGINE",
                isOnline = isOnline,
                onBack = onBack
            )

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        NexoraCard(borderColor = NexoraCyan.copy(alpha = 0.4f)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                NexoraAnimatedOrb(
                                    voiceState = voiceState,
                                    size = 220.dp,
                                    onClick = startVoice
                                )

                                Text(
                                    text = when (val vs = voiceState) {
                                        is VoiceUiState.Listening ->
                                            vs.partialText.ifBlank { "আপনার বাংলা কমান্ড শুনছি..." }
                                        is VoiceUiState.Processing -> "প্রক্রিয়াকরণ: ${vs.transcript}"
                                        is VoiceUiState.Speaking -> "বলছি: ${vs.text}"
                                        is VoiceUiState.Paused -> "ভয়েস শোনা বিরতিতে আছে"
                                        is VoiceUiState.Muted -> "মাইক্রোফোন মিউট করা আছে"
                                        is VoiceUiState.Error -> vs.messageBn
                                        VoiceUiState.Idle -> lastBanner ?: "কথা বলতে নিচের বাটনে চাপ দিন"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (voiceState is VoiceUiState.Error) NexoraAlertRed else MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center
                                )

                                MicActionButton(
                                    voiceState = voiceState,
                                    onStartListening = startVoice,
                                    onStopListening = { viewModel.stopVoiceListening() },
                                    onStopSpeaking = { viewModel.stopSpeaking() },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (viewModel.isPaused.value) viewModel.resumeVoiceListening()
                                            else viewModel.pauseVoiceListening()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (viewModel.isPaused.value) "শোনা চালু" else "বিরতি দিন", color = NexoraCyan)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.toggleMicrophoneMute() },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (viewModel.isMuted.value) "আনমিউট" else "মিউট করুন", color = NexoraWarningAmber)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("স্বয়ংক্রিয় ভয়েস অ্যাক্টিভেশন", style = MaterialTheme.typography.bodyMedium)
                                    androidx.compose.material3.Switch(
                                        checked = settings.autoListeningEnabled,
                                        onCheckedChange = { viewModel.setAutoListeningEnabled(it) }
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        try {
                                            fallbackSpeechLauncher.launch(viewModel.voiceEngine.buildRecognizerIntent())
                                        } catch (_: Exception) {
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("system_speech_fallback_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RecordVoiceOver,
                                        contentDescription = "সিস্টেম ভয়েস ডায়ালগ",
                                        tint = NexoraCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("সিস্টেম ভয়েস ডায়ালগ ব্যবহার করুন (Fallback)", color = NexoraCyan)
                                }
                            }
                        }
                    }

                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "ভয়েস ইঞ্জিন স্ট্যাটাস",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexoraCyan
                                )
                                Text(
                                    text = "• বাংলা TTS: ${if (isTtsReady) "প্রস্তুত" else "লোড হচ্ছে / অনুপলব্ধ"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isTtsReady) NexoraOnlineGreen else NexoraWarningAmber
                                )
                                Text(
                                    text = "• SpeechRecognizer: ${if (srAvailable) "সক্রিয় (bn-BD)" else "ডিভাইসে সার্ভিস নেই"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (srAvailable) NexoraOnlineGreen else NexoraWarningAmber
                                )
                                Text(
                                    text = "• ওয়েক ওয়ার্ড: ${if (settings.wakeWordEnabled) "চালু (\"${settings.wakeWordPhrase}\")" else "বন্ধ (ম্যানুয়াল মাইক চালু)"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraTextSecondary
                                )
                            }
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "নমুনা বাংলা ভয়েস কমান্ড",
                                style = MaterialTheme.typography.titleMedium,
                                color = NexoraCyan
                            )
                            val samples = listOf(
                                "হ্যালো নেক্সোরা",
                                "ফ্ল্যাশলাইট জ্বালাও",
                                "ভলিউম ৭০% করো",
                                "ইউটিউব খোলো",
                                "মনে রাখো আগামীকাল মিটিং আছে",
                                "১০ মিনিট পর রিমাইন্ডার দাও"
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                samples.forEach { sample ->
                                    AssistChip(
                                        onClick = { viewModel.submitCommand(sample) },
                                        label = { Text(sample) },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = NexoraSurfaceElevated,
                                            labelColor = MaterialTheme.colorScheme.onBackground
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiChatScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) viewModel.startVoiceListening()
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "AI কথোপকথন",
                subtitleEn = "CONTEXTUAL BENGALI CHAT",
                isOnline = isOnline,
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = { viewModel.clearChatHistory() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "চ্যাট ইতিহাস মুছুন",
                            tint = NexoraTextSecondary
                        )
                    }
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                ) {
                    if (!viewModel.isLiveCloudAiConnected) {
                        FirebaseNoticeBanner(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                    }

                    if (messages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "NEXORA AI-কে বাংলায় যেকোনো প্রশ্ন বা ডিভাইস কমান্ড লিখুন অথবা মাইক্রোফোন ব্যবহার করুন।",
                                style = MaterialTheme.typography.bodyLarge,
                                color = NexoraTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                ChatBubbleItem(
                                    message = msg,
                                    onSpeak = { viewModel.voiceEngine.speak(msg.text) }
                                )
                            }
                        }
                    }

                    // Bottom input bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    if (voiceState is VoiceUiState.Listening) {
                                        viewModel.stopVoiceListening()
                                    } else {
                                        viewModel.startVoiceListening()
                                    }
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "ভয়েস ইনপুট",
                                tint = if (voiceState is VoiceUiState.Listening) NexoraAlertRed else NexoraCyan
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("বাংলায় লিখুন...") },
                            singleLine = false,
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NexoraCyan,
                                unfocusedBorderColor = NexoraSurfaceBorder,
                                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                            ),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field")
                        )

                        IconButton(
                            onClick = {
                                if (inputText.isNotBlank()) {
                                    viewModel.submitCommand(inputText)
                                    inputText = ""
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "পাঠান",
                                tint = NexoraCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessageEntity,
    onSpeak: () -> Unit
) {
    val isUser = message.role == "USER"
    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleColor = when (message.role) {
        "USER" -> NexoraBlue.copy(alpha = 0.28f)
        "SYSTEM" -> NexoraWarningAmber.copy(alpha = 0.14f)
        else -> NexoraSurfaceElevated
    }
    val borderColor = when (message.role) {
        "USER" -> NexoraCyan.copy(alpha = 0.55f)
        "SYSTEM" -> NexoraWarningAmber.copy(alpha = 0.45f)
        else -> NexoraSurfaceBorder
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = alignment) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = bubbleColor,
            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!message.actionSummary.isNullOrBlank()) {
                    Text(
                        text = message.actionSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isOfflineFallback) NexoraOnlineGreen else NexoraCyan
                    )
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "উত্তরটি শুনুন",
                                tint = NexoraCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
