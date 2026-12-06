package com.example.nexora.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.NexoraBackdrop
import com.example.nexora.ui.components.NexoraCard
import com.example.nexora.ui.components.NexoraScreenHeader
import com.example.ui.theme.NexoraAlertRed
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraOnlineGreen
import com.example.ui.theme.NexoraSpaceBg
import com.example.ui.theme.NexoraTextSecondary
import com.example.ui.theme.NexoraWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AutomationScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val statusBanner by viewModel.lastStatusBanner.collectAsStateWithLifecycle()

    var reminderTitle by remember { mutableStateOf("") }
    var reminderMessage by remember { mutableStateOf("") }
    var reminderDelayMin by remember { mutableStateOf("10") }
    var speakAloud by remember { mutableStateOf(true) }

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "অটোমেশন ও রিমাইন্ডার",
                subtitleEn = "ONLINE/OFFLINE & WORKMANAGER",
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

                    // Connectivity Automation Card
                    item {
                        NexoraCard(
                            borderColor = (if (isOnline) NexoraOnlineGreen else NexoraWarningAmber).copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "অনলাইন / অফলাইন অটোমেশন ইঞ্জিন",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexoraCyan
                                )
                                Text(
                                    text = if (isOnline) {
                                        "ইন্টারনেট সংযোগ সক্রিয়। অনলাইন Gemini AI এবং সিস্টেম কমান্ড উভয়ই প্রস্তুত।"
                                    } else {
                                        "অফলাইন মোড সক্রিয়। ইন্টারনেট ফিরে এলে NEXORA স্বয়ংক্রিয়ভাবে বাংলা স্বাগত বার্তা জানাবে।"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraTextSecondary
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("অনলাইনে ফিরলে নোটিফিকেশন", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = settings.onlineNotificationsEnabled,
                                        onCheckedChange = { viewModel.setOnlineNotificationsEnabled(it) }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("অনলাইনে ফিরলে বাংলায় শুভেচ্ছা বলা", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = settings.spokenOnlineGreetingEnabled,
                                        onCheckedChange = { viewModel.setSpokenOnlineGreetingEnabled(it) }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("সময়সূচি অনুযায়ী ঘোষণা (প্রতি ৬ ঘণ্টা)", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = settings.scheduledAnnouncementsEnabled,
                                        onCheckedChange = { viewModel.setScheduledAnnouncementsEnabled(it) }
                                    )
                                }

                                OutlinedButton(
                                    onClick = { viewModel.triggerTestOnlineGreetingNotification() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("test_online_greeting_btn")
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = NexoraCyan)
                                    Spacer(Modifier.width(8.dp))
                                    Text("অনলাইন স্বাগত নোটিফিকেশন পরীক্ষা করুন", color = NexoraCyan)
                                }
                            }
                        }
                    }

                    // New Reminder Form
                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "নতুন রিমাইন্ডার যোগ করুন",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexoraCyan
                                )
                                OutlinedTextField(
                                    value = reminderTitle,
                                    onValueChange = { reminderTitle = it },
                                    label = { Text("রিমাইন্ডার শিরোনাম") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reminder_title_input")
                                )
                                OutlinedTextField(
                                    value = reminderMessage,
                                    onValueChange = { reminderMessage = it },
                                    label = { Text("বিস্তারিত বার্তা (ঐচ্ছিক)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = reminderDelayMin,
                                    onValueChange = { reminderDelayMin = it.filter(Char::isDigit) },
                                    label = { Text("কত মিনিট পর অ্যালার্ট হবে") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = speakAloud, onCheckedChange = { speakAloud = it })
                                    Text("রিমাইন্ডার ভয়েসে শোনাবে", style = MaterialTheme.typography.bodyMedium)
                                }
                                Button(
                                    onClick = {
                                        val mins = reminderDelayMin.toLongOrNull() ?: 10L
                                        if (reminderTitle.isNotBlank()) {
                                            viewModel.addReminder(reminderTitle, reminderMessage, mins, speakAloud)
                                            reminderTitle = ""
                                            reminderMessage = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NexoraCyan,
                                        contentColor = NexoraSpaceBg
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("add_reminder_btn")
                                ) {
                                    Icon(Icons.Default.AddAlert, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("রিমাইন্ডার সেট করুন", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "সক্রিয় রিমাইন্ডার তালিকা (${reminders.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = NexoraCyan
                        )
                    }

                    if (reminders.isEmpty()) {
                        item {
                            NexoraCard {
                                Text(
                                    text = "এখনো কোনো রিমাইন্ডার সেট করা হয়নি।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraTextSecondary,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(reminders, key = { it.id }) { reminder ->
                            val timeStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                .format(Date(reminder.triggerAtMillis))
                            NexoraCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { viewModel.toggleReminderCompleted(reminder) }) {
                                        Icon(
                                            imageVector = if (reminder.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = "সম্পন্ন চিহ্নিত করুন",
                                            tint = if (reminder.isCompleted) NexoraOnlineGreen else NexoraCyan
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = reminder.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = "${reminder.message} • $timeStr",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NexoraTextSecondary
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteReminder(reminder.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "মুছুন",
                                            tint = NexoraAlertRed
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
}

@Composable
fun NotificationCenterScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val logs by viewModel.notificationLogs.collectAsStateWithLifecycle()

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "নোটিফিকেশন সেন্টার",
                subtitleEn = "SYSTEM ALERTS (${logs.size})",
                isOnline = isOnline,
                onBack = onBack,
                trailing = {
                    Row {
                        IconButton(
                            onClick = { viewModel.markAllNotificationsRead() },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("mark_all_read_btn")
                        ) {
                            Icon(Icons.Default.DoneAll, contentDescription = "সব পঠিত চিহ্নিত করুন", tint = NexoraCyan)
                        }
                        IconButton(
                            onClick = { viewModel.clearNotificationLogs() },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_notifications_btn")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "সব মুছুন", tint = NexoraAlertRed)
                        }
                    }
                }
            )

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                if (logs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "কোনো নোটিফিকেশন লগ নেই।",
                            style = MaterialTheme.typography.bodyLarge,
                            color = NexoraTextSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(logs, key = { it.id }) { item ->
                            val timeStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                .format(Date(item.timestamp))
                            NexoraCard(
                                borderColor = if (!item.isRead) NexoraCyan.copy(alpha = 0.55f) else NexoraTextSecondary.copy(alpha = 0.25f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "${item.type} • $timeStr",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NexoraCyan
                                        )
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = item.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NexoraTextSecondary
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteNotificationLog(item.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "মুছুন", tint = NexoraAlertRed)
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
