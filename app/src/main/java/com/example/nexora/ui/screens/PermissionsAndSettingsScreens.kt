package com.example.nexora.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.device.SettingsDestination
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.NexoraBackdrop
import com.example.nexora.ui.components.NexoraCard
import com.example.nexora.ui.components.NexoraScreenHeader
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraOnlineGreen
import com.example.ui.theme.NexoraSpaceBg
import com.example.ui.theme.NexoraTextSecondary
import com.example.ui.theme.NexoraWarningAmber

@Composable
fun PermissionManagerScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val snapshot by viewModel.permissionSnapshot.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshPermissions()
    }

    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissions() }

    val contactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissions() }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissions() }

    val callPhoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissions() }

    val answerCallsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissions() }

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "পারমিশন ও সুরক্ষা ম্যানেজার",
                subtitleEn = "PERMISSIONS & PRIVACY",
                isOnline = isOnline,
                onBack = onBack
            )

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        NexoraCard(borderColor = NexoraOnlineGreen.copy(alpha = 0.45f)) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Shield, contentDescription = null, tint = NexoraOnlineGreen)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "নিরাপত্তা নীতি: মেসেজ, কল বা যেকোনো সংবেদনশীল কাজের আগে মালিকের স্পষ্ট নিশ্চিতকরণ বাধ্যতামূলক। ব্যাংক পাসওয়ার্ড, OTP বা PIN কখনোই সংরক্ষণ করা হয় না।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }

                    item {
                        PermissionCard(
                            icon = Icons.Default.Mic,
                            title = "মাইক্রোফোন (RECORD_AUDIO)",
                            description = "বাংলা ভয়েস কমান্ড শুনতে এবং কথোপকথনের জন্য।",
                            granted = snapshot.recordAudioGranted,
                            actionLabel = "অনুমতি দিন",
                            tag = "perm_mic_btn",
                            onAction = { audioLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                        )
                    }

                    item {
                        PermissionCard(
                            icon = Icons.Default.Contacts,
                            title = "কন্টাক্ট (READ_CONTACTS)",
                            description = "নাম বলে কল ডায়ালার বা SMS/WhatsApp প্রাপক খুঁজে বের করতে।",
                            granted = snapshot.readContactsGranted,
                            actionLabel = "অনুমতি দিন",
                            tag = "perm_contacts_btn",
                            onAction = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) }
                        )
                    }

                    item {
                        PermissionCard(
                            icon = Icons.Default.Notifications,
                            title = "নোটিফিকেশন (POST_NOTIFICATIONS)",
                            description = "অনলাইন অ্যালার্ট ও রিমাইন্ডার নোটিফিকেশন প্রদর্শনের জন্য।",
                            granted = snapshot.postNotificationsGranted,
                            actionLabel = "অনুমতি দিন",
                            tag = "perm_notif_btn",
                            onAction = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.openSettings(SettingsDestination.APP_DETAILS)
                                }
                            }
                        )
                    }

                    item {
                        PermissionCard(
                            icon = Icons.Default.Notifications,
                            title = "ফ্লোটিং ওভারলে (SYSTEM_ALERT_WINDOW)",
                            description = "অন্যান্য অ্যাপের ওপর ভাসমান JARVIS অরব প্রদর্শনের জন্য।",
                            granted = snapshot.overlayGranted,
                            actionLabel = "Overlay অনুমতি দিন",
                            tag = "perm_overlay_btn",
                            onAction = { viewModel.openOverlayPermissionSettings() }
                        )
                    }

                    item {
                        PermissionCard(
                            icon = Icons.Default.Contacts,
                            title = "সরাসরি কল (CALL_PHONE)",
                            description = "নিশ্চিতকৃত ফোন কল সরাসরি শুরু করার জন্য (না দিলে ডায়ালার খোলে)।",
                            granted = snapshot.callPhoneGranted,
                            actionLabel = "অনুমতি দিন",
                            tag = "perm_call_phone_btn",
                            onAction = { callPhoneLauncher.launch(Manifest.permission.CALL_PHONE) }
                        )
                    }

                    item {
                        PermissionCard(
                            icon = Icons.Default.Contacts,
                            title = "কল রিসিভ ও কাটা (ANSWER_PHONE_CALLS)",
                            description = "Android 9/10+ এ ভয়েসের মাধ্যমে কল ধরা বা কাটার জন্য।",
                            granted = snapshot.answerCallsGranted,
                            actionLabel = "অনুমতি দিন",
                            tag = "perm_answer_calls_btn",
                            onAction = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    answerCallsLauncher.launch(Manifest.permission.ANSWER_PHONE_CALLS)
                                }
                            }
                        )
                    }

                    item {
                        PermissionCard(
                            icon = Icons.Default.AccessibilityNew,
                            title = "অ্যাক্সেসিবিলিটি সার্ভিস (ঐচ্ছিক)",
                            description = "হোম/ব্যাক/রিসেন্ট অ্যাপস নেভিগেশন ও অনুমোদিত UI অটোমেশনের জন্য।",
                            granted = snapshot.accessibilityEnabled,
                            actionLabel = "সিস্টেম সেটিংস খুলুন",
                            tag = "perm_accessibility_btn",
                            onAction = { viewModel.openSettings(SettingsDestination.ACCESSIBILITY) }
                        )
                    }

                    item {
                        OutlinedButton(
                            onClick = { viewModel.openSettings(SettingsDestination.APP_DETAILS) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("অ্যান্ড্রয়েড অ্যাপ পারমিশন সেটিংস খুলুন", color = NexoraCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    tag: String,
    onAction: () -> Unit
) {
    NexoraCard(
        borderColor = (if (granted) NexoraOnlineGreen else NexoraWarningAmber).copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(icon, contentDescription = null, tint = NexoraCyan)
                    Spacer(Modifier.width(10.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                Icon(
                    imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = if (granted) "অনুমোদিত" else "অনুমোদিত নয়",
                    tint = if (granted) NexoraOnlineGreen else NexoraWarningAmber
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = NexoraTextSecondary
            )
            if (!granted) {
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = NexoraCyan, contentColor = NexoraSpaceBg),
                    modifier = Modifier.testTag(tag)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun AiSettingsScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voices by viewModel.availableVoices.collectAsStateWithLifecycle()

    var ownerNameInput by remember(settings.ownerName) { mutableStateOf(settings.ownerName) }
    var wakePhraseInput by remember(settings.wakeWordPhrase) { mutableStateOf(settings.wakeWordPhrase) }
    var rateSlider by remember(settings.ttsSpeechRate) { mutableFloatStateOf(settings.ttsSpeechRate) }
    var pitchSlider by remember(settings.ttsPitch) { mutableFloatStateOf(settings.ttsPitch) }

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "AI ও ভয়েস সেটিংস",
                subtitleEn = "VOICE, WAKE WORD & ENGINE",
                isOnline = isOnline,
                onBack = onBack
            )

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Owner Profile & Engine
                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("মালিকের তথ্য ও AI ইঞ্জিন", style = MaterialTheme.typography.titleMedium, color = NexoraCyan)
                                OutlinedTextField(
                                    value = ownerNameInput,
                                    onValueChange = { ownerNameInput = it },
                                    label = { Text("আপনার নাম (মালিক)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { viewModel.updateOwnerName(ownerNameInput) },
                                    modifier = Modifier.testTag("save_owner_name_btn")
                                ) {
                                    Text("নাম সংরক্ষণ করুন")
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("অনলাইন Gemini AI অগ্রাধিকার", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = settings.onlineAiPreferred,
                                        onCheckedChange = { viewModel.setOnlineAiPreferred(it) }
                                    )
                                }
                            }
                        }
                    }

                    // Wake Word & Voice Controls
                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("ভয়েস অ্যাক্টিভেশন ও ওয়েক ওয়ার্ড", style = MaterialTheme.typography.titleMedium, color = NexoraCyan)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("স্বয়ংক্রিয় ভয়েস অ্যাক্টিভেশন (Auto-Listen)", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = settings.autoListeningEnabled,
                                        onCheckedChange = { viewModel.setAutoListeningEnabled(it) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("স্বয়ংক্রিয় ভয়েস উত্তর (TTS)", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = settings.autoSpeakResponses,
                                        onCheckedChange = { viewModel.setAutoSpeakResponses(it) }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("ওয়েক ওয়ার্ড সক্রিয় করুন", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = settings.wakeWordEnabled,
                                        onCheckedChange = { viewModel.setWakeWordEnabled(it) }
                                    )
                                }
                                OutlinedTextField(
                                    value = wakePhraseInput,
                                    onValueChange = { wakePhraseInput = it },
                                    label = { Text("ওয়েক ওয়ার্ড বাক্যাংশ") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { viewModel.updateWakeWordPhrase(wakePhraseInput) }) {
                                        Text("ওয়েক ওয়ার্ড সেভ")
                                    }
                                    OutlinedButton(onClick = {
                                        viewModel.voiceEngine.speak("হ্যালো ${settings.ownerName}, আমি NEXORA AI, আপনার বাংলা ভয়েস সহকারী।")
                                    }) {
                                        Text("ভয়েস টেস্ট করুন")
                                    }
                                }
                            }
                        }
                    }

                    // TTS Rate & Pitch + Preferred Voice
                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("ভয়েস গতি ও পিচ", style = MaterialTheme.typography.titleMedium, color = NexoraCyan)
                                Text("কথার গতি: ${String.format("%.2fx", rateSlider)}", style = MaterialTheme.typography.bodyMedium)
                                Slider(
                                    value = rateSlider,
                                    onValueChange = { rateSlider = it },
                                    onValueChangeFinished = { viewModel.updateSpeechRate(rateSlider) },
                                    valueRange = 0.6f..1.5f,
                                    colors = SliderDefaults.colors(thumbColor = NexoraCyan, activeTrackColor = NexoraCyan)
                                )
                                Text("কণ্ঠের পিচ: ${String.format("%.2fx", pitchSlider)}", style = MaterialTheme.typography.bodyMedium)
                                Slider(
                                    value = pitchSlider,
                                    onValueChange = { pitchSlider = it },
                                    onValueChangeFinished = { viewModel.updatePitch(pitchSlider) },
                                    valueRange = 0.6f..1.5f,
                                    colors = SliderDefaults.colors(thumbColor = NexoraCyan, activeTrackColor = NexoraCyan)
                                )

                                Text("পছন্দের বাংলা ভয়েস (${voices.size})", style = MaterialTheme.typography.titleMedium, color = NexoraCyan)
                                if (voices.isEmpty()) {
                                    Text(
                                        text = "ডিফল্ট সিস্টেম বাংলা ভয়েস ব্যবহৃত হচ্ছে।",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NexoraTextSecondary
                                    )
                                } else {
                                    voices.take(8).forEach { voice ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { viewModel.updatePreferredVoice(voice.name) }
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = settings.preferredVoiceName == voice.name,
                                                onClick = { viewModel.updatePreferredVoice(voice.name) }
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(voice.displayLabel, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
