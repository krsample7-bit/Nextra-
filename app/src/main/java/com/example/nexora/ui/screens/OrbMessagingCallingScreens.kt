package com.example.nexora.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nexora.messaging.MessagingChannel
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.NexoraAnimatedOrb
import com.example.nexora.ui.components.NexoraBackdrop
import com.example.nexora.ui.components.NexoraCard
import com.example.nexora.ui.components.NexoraScreenHeader
import com.example.ui.theme.NexoraAlertRed
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraOnlineGreen
import com.example.ui.theme.NexoraSpaceBg
import com.example.ui.theme.NexoraTextSecondary
import com.example.ui.theme.NexoraWarningAmber

@Composable
fun FloatingOrbScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isOrbRunning by viewModel.isFloatingOrbRunning.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionSnapshot.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.lastStatusBanner.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshPermissions()
    }

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "ফ্লোটিং AI অরব",
                subtitleEn = "JARVIS FLOATING OVERLAY",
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
                    if (!statusBanner.isNullOrBlank()) {
                        item {
                            NexoraCard(borderColor = NexoraCyan.copy(alpha = 0.45f)) {
                                Text(
                                    text = statusBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraCyan,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    item {
                        NexoraCard(borderColor = NexoraCyan.copy(alpha = 0.4f)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                NexoraAnimatedOrb(
                                    voiceState = voiceState,
                                    size = 150.dp,
                                    onClick = { viewModel.startVoiceListening() }
                                )
                                Text(
                                    text = if (isOrbRunning) {
                                        "ফ্লোটিং JARVIS অরব অন্যান্য অ্যাপের ওপর সক্রিয় আছে।"
                                    } else {
                                        "ফ্লোটিং অরব এখন বন্ধ আছে।"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isOrbRunning) NexoraOnlineGreen else NexoraTextSecondary
                                )

                                if (!permissions.overlayGranted) {
                                    Button(
                                        onClick = { viewModel.openOverlayPermissionSettings() },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NexoraWarningAmber,
                                            contentColor = NexoraSpaceBg
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("grant_overlay_btn")
                                    ) {
                                        Icon(Icons.Default.Layers, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Overlay অনুমতি দিন (Display over other apps)", fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            if (isOrbRunning) viewModel.stopFloatingOrb()
                                            else viewModel.startFloatingOrb()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isOrbRunning) NexoraAlertRed else NexoraCyan,
                                            contentColor = NexoraSpaceBg
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("toggle_floating_orb_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isOrbRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                            contentDescription = null
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isOrbRunning) "ফ্লোটিং অরব বন্ধ করুন" else "ফ্লোটিং অরব চালু করুন",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.BlurOn, contentDescription = null, tint = NexoraCyan)
                                    Spacer(Modifier.width(8.dp))
                                    Text("অরব ভিজ্যুয়াল স্টেটস", style = MaterialTheme.typography.titleMedium, color = NexoraCyan)
                                }
                                Text("• IDLE: মৃদু নীল গ্লোয়িং অ্যানিমেশন", style = MaterialTheme.typography.bodyMedium)
                                Text("• LISTENING: সক্রিয় সায়ান ওয়েভফর্ম অ্যানিমেশন", style = MaterialTheme.typography.bodyMedium)
                                Text("• PROCESSING: ঘূর্ণায়মান হলোগ্রাফিক রিং", style = MaterialTheme.typography.bodyMedium)
                                Text("• SPEAKING: পালসিং নীল আলো", style = MaterialTheme.typography.bodyMedium)
                                Text("• ERROR: লাল সতর্কতা নির্দেশক", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "টিপস: Redmi 8 (MIUI / Android 10) ডিভাইসে অ্যাপ ছেড়ে যাওয়ার পরও অরব দেখতে 'Display pop-up windows while running in the background' অনুমতিও সক্রিয় রাখুন।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MessagingManagerScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val contacts by viewModel.contactSearchResults.collectAsStateWithLifecycle()
    val statusBanner by viewModel.lastStatusBanner.collectAsStateWithLifecycle()

    var channel by remember { mutableStateOf(MessagingChannel.SMS) }
    var searchQuery by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "স্মার্ট মেসেজিং ম্যানেজার",
                subtitleEn = "SMS • WHATSAPP • MESSENGER",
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
                    if (!statusBanner.isNullOrBlank()) {
                        item {
                            NexoraCard(borderColor = NexoraCyan.copy(alpha = 0.45f)) {
                                Text(
                                    text = statusBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraCyan,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("কন্টাক্ট খুঁজুন (ডুপ্লিকেট নাম সমাধানসহ)", style = MaterialTheme.typography.titleMedium, color = NexoraCyan)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        label = { Text("প্রাপকের নাম লিখুন") },
                                        modifier = Modifier.weight(1f).testTag("msg_contact_search_input")
                                    )
                                    Button(
                                        onClick = { viewModel.searchContacts(searchQuery) },
                                        modifier = Modifier.testTag("msg_contact_search_btn")
                                    ) {
                                        Icon(Icons.Default.PersonSearch, contentDescription = "খুঁজুন")
                                    }
                                }
                            }
                        }
                    }

                    if (contacts.isNotEmpty()) {
                        items(contacts) { c ->
                            NexoraCard(
                                modifier = Modifier.clickable {
                                    recipientName = c.name
                                    phoneNumber = c.phoneNumber
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(c.name, style = MaterialTheme.typography.titleMedium)
                                        Text(c.phoneNumber, style = MaterialTheme.typography.labelSmall, color = NexoraCyan)
                                    }
                                    Text("নির্বাচন করুন", style = MaterialTheme.typography.labelLarge, color = NexoraOnlineGreen)
                                }
                            }
                        }
                    }

                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("মেসেজ প্রস্তুত ও নিশ্চিতকরণ", style = MaterialTheme.typography.titleMedium, color = NexoraCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MessagingChannel.entries.forEach { ch ->
                                        FilterChip(
                                            selected = channel == ch,
                                            onClick = { channel = ch },
                                            label = { Text(ch.labelBn) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = recipientName,
                                    onValueChange = { recipientName = it },
                                    label = { Text("প্রাপকের নাম") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (channel != MessagingChannel.MESSENGER) {
                                    OutlinedTextField(
                                        value = phoneNumber,
                                        onValueChange = { phoneNumber = it },
                                        label = { Text("ফোন নম্বর") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                OutlinedTextField(
                                    value = messageBody,
                                    onValueChange = { messageBody = it },
                                    label = { Text("বাংলা বা ইংরেজি বার্তা") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth().testTag("msg_manager_body_input")
                                )
                                Button(
                                    onClick = {
                                        val name = recipientName.ifBlank { "প্রাপক" }
                                        val body = messageBody.ifBlank { "হ্যালো, কেমন আছেন?" }
                                        when (channel) {
                                            MessagingChannel.SMS -> viewModel.requestSmsPreparation(name, phoneNumber, body)
                                            MessagingChannel.WHATSAPP -> viewModel.requestWhatsAppPreparation(name, phoneNumber, body)
                                            MessagingChannel.MESSENGER -> viewModel.requestMessengerPreparation(name, body)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NexoraCyan, contentColor = NexoraSpaceBg),
                                    modifier = Modifier.fillMaxWidth().testTag("msg_manager_prepare_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("পড়ে শোনান ও প্রস্তুত করুন", fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "নিরাপত্তা ও নীতি: WhatsApp ও Messenger সরাসরি অটো-সেন্ড API দেয় না, তাই আপনার নিশ্চিতকরণের পর সংশ্লিষ্ট অ্যাপ খুলে দেওয়া হবে।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CallingManagerScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val contacts by viewModel.contactSearchResults.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionSnapshot.collectAsStateWithLifecycle()
    val statusBanner by viewModel.lastStatusBanner.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "স্মার্ট কলিং ম্যানেজার",
                subtitleEn = "VOICE CALLS & DIALER",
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
                    if (!statusBanner.isNullOrBlank()) {
                        item {
                            NexoraCard(borderColor = NexoraCyan.copy(alpha = 0.45f)) {
                                Text(
                                    text = statusBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraCyan,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("কন্টাক্ট খুঁজুন", style = MaterialTheme.typography.titleMedium, color = NexoraCyan)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        label = { Text("নাম লিখুন") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = { viewModel.searchContacts(searchQuery) }) {
                                        Icon(Icons.Default.PersonSearch, contentDescription = "খুঁজুন")
                                    }
                                }
                            }
                        }
                    }

                    if (contacts.isNotEmpty()) {
                        items(contacts) { c ->
                            NexoraCard(
                                modifier = Modifier.clickable {
                                    recipientName = c.name
                                    phoneNumber = c.phoneNumber
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(c.name, style = MaterialTheme.typography.titleMedium)
                                        Text(c.phoneNumber, style = MaterialTheme.typography.labelSmall, color = NexoraCyan)
                                    }
                                    Text("কল নির্বাচন", style = MaterialTheme.typography.labelLarge, color = NexoraOnlineGreen)
                                }
                            }
                        }
                    }

                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("নিশ্চিতকৃত কল ও ডায়ালার", style = MaterialTheme.typography.titleMedium, color = NexoraCyan)
                                OutlinedTextField(
                                    value = recipientName,
                                    onValueChange = { recipientName = it },
                                    label = { Text("প্রাপকের নাম") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = phoneNumber,
                                    onValueChange = { phoneNumber = it },
                                    label = { Text("ফোন নম্বর") },
                                    modifier = Modifier.fillMaxWidth().testTag("call_manager_number_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.requestCallPreparation(
                                                recipientName = recipientName.ifBlank { "নির্বাচিত নম্বর" },
                                                phone = phoneNumber
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NexoraOnlineGreen, contentColor = NexoraSpaceBg),
                                        modifier = Modifier.weight(1f).testTag("call_manager_confirm_btn")
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("নিশ্চিত করে কল", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.openDialer(phoneNumber.ifBlank { null }) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Dialpad, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("ডায়ালার")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { viewModel.openContacts() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Contacts, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("সকল কন্টাক্ট দেখুন")
                                }
                            }
                        }
                    }

                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("চলমান কল নিয়ন্ত্রণ (Android 9/10+)", style = MaterialTheme.typography.titleMedium, color = NexoraCyan)
                                Text(
                                    text = if (permissions.answerCallsGranted) {
                                        "ANSWER_PHONE_CALLS অনুমতি অনুমোদিত আছে।"
                                    } else {
                                        "কল রিসিভ/কাটার জন্য Permission Manager থেকে ANSWER_PHONE_CALLS অনুমতি প্রয়োজন।"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraTextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.answerIncomingCall() },
                                        colors = ButtonDefaults.buttonColors(containerColor = NexoraOnlineGreen, contentColor = NexoraSpaceBg),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.PhoneInTalk, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("কল ধরুন")
                                    }
                                    Button(
                                        onClick = { viewModel.endActiveCall() },
                                        colors = ButtonDefaults.buttonColors(containerColor = NexoraAlertRed, contentColor = NexoraSpaceBg),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.CallEnd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("কল কাটুন")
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
