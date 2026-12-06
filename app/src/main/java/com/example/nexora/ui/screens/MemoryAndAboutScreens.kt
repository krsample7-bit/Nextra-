package com.example.nexora.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.nexora.data.local.MemoryCategory
import com.example.nexora.data.local.MemoryEntity
import com.example.nexora.ui.NexoraViewModel
import com.example.nexora.ui.components.NexoraBackdrop
import com.example.nexora.ui.components.NexoraCard
import com.example.nexora.ui.components.NexoraScreenHeader
import com.example.ui.theme.NexoraAlertRed
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraOnlineGreen
import com.example.ui.theme.NexoraSpaceBg
import com.example.ui.theme.NexoraSurfaceElevated
import com.example.ui.theme.NexoraTextSecondary

@Composable
fun MemorySettingsScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val statusBanner by viewModel.lastStatusBanner.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(MemoryCategory.NOTE) }
    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }
    var editingMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "লোকাল মেমোরি ব্যাংক",
                subtitleEn = "PRIVATE ROOM STORAGE (${memories.size})",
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
                                Text(
                                    text = "নতুন ব্যক্তিগত তথ্য সংরক্ষণ করুন",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexoraCyan
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MemoryCategory.entries.take(3).forEach { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(cat.labelBn) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = newTitle,
                                    onValueChange = { newTitle = it },
                                    label = { Text("শিরোনাম") },
                                    modifier = Modifier.fillMaxWidth().testTag("memory_title_input")
                                )
                                OutlinedTextField(
                                    value = newContent,
                                    onValueChange = { newContent = it },
                                    label = { Text("তথ্য বা পছন্দ") },
                                    modifier = Modifier.fillMaxWidth().testTag("memory_content_input")
                                )
                                Button(
                                    onClick = {
                                        viewModel.addMemory(selectedCategory, newTitle, newContent)
                                        newTitle = ""
                                        newContent = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NexoraCyan, contentColor = NexoraSpaceBg),
                                    modifier = Modifier.fillMaxWidth().testTag("save_memory_btn")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("মেমোরিতে সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = { showClearAllConfirm = true },
                                    modifier = Modifier.fillMaxWidth().testTag("clear_all_local_data_btn")
                                ) {
                                    Text("সব লোকাল মেমোরি ও চ্যাট ডেটা মুছুন", color = NexoraAlertRed)
                                }
                            }
                        }
                    }

                    if (memories.isEmpty()) {
                        item {
                            NexoraCard {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Memory, contentDescription = null, tint = NexoraTextSecondary)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "এখনো কোনো ব্যক্তিগত মেমোরি বা কমান্ড সংরক্ষিত হয়নি।",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NexoraTextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(memories, key = { it.id }) { mem ->
                            NexoraCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "${mem.category} • ব্যবহার: ${mem.usageCount}x",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NexoraCyan
                                        )
                                        Text(
                                            text = mem.title,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = mem.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NexoraTextSecondary
                                        )
                                    }
                                    IconButton(onClick = { editingMemory = mem }) {
                                        Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা", tint = NexoraCyan)
                                    }
                                    IconButton(onClick = { viewModel.deleteMemory(mem.id) }) {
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

    editingMemory?.let { current ->
        var editTitle by remember(current.id) { mutableStateOf(current.title) }
        var editContent by remember(current.id) { mutableStateOf(current.content) }
        AlertDialog(
            onDismissRequest = { editingMemory = null },
            containerColor = NexoraSurfaceElevated,
            title = { Text("মেমোরি সম্পাদনা") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("শিরোনাম") }
                    )
                    OutlinedTextField(
                        value = editContent,
                        onValueChange = { editContent = it },
                        label = { Text("বিবরণ") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateMemory(current.copy(title = editTitle, content = editContent))
                    editingMemory = null
                }) { Text("আপডেট") }
            },
            dismissButton = {
                TextButton(onClick = { editingMemory = null }) { Text("বাতিল") }
            }
        )
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            containerColor = NexoraSurfaceElevated,
            title = { Text("সকল লোকাল ডেটা মুছবেন?", color = NexoraAlertRed) },
            text = {
                Text(
                    "এতে আপনার সংরক্ষিত মেমোরি, চ্যাট ইতিহাস এবং নোটিফিকেশন লগ স্থায়ীভাবে মুছে যাবে। আপনি কি নিশ্চিত?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllConfirm = false
                        viewModel.clearAllLocalAssistantData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NexoraAlertRed),
                    modifier = Modifier.testTag("confirm_clear_all_btn")
                ) { Text("হ্যাঁ, মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
fun AboutScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "NEXORA AI সম্পর্কে",
                subtitleEn = "ARCHITECTURE & PRIVACY",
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
                    item {
                        NexoraCard(borderColor = NexoraCyan.copy(alpha = 0.45f)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_nexora_orb_art_1796546353106),
                                    contentDescription = "NEXORA AI লোগো",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(110.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, NexoraCyan, CircleShape)
                                )
                                Text(
                                    text = "NEXORA AI",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = NexoraCyan
                                )
                                Text(
                                    text = "সংস্করণ ${BuildConfig.VERSION_NAME} • একক মালিকানাধীন ব্যক্তিগত বাংলা সহকারী",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraTextSecondary
                                )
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
                                    Icon(Icons.Default.Security, contentDescription = null, tint = NexoraOnlineGreen)
                                    Spacer(Modifier.width(8.dp))
                                    Text("গোপনীয়তা ও নিরাপত্তা প্রতিশ্রুতি", style = MaterialTheme.typography.titleMedium, color = NexoraOnlineGreen)
                                }
                                Text(
                                    text = "• সকল ব্যক্তিগত মেমোরি, রিমাইন্ডার ও চ্যাট ইতিহাস আপনার ডিভাইসের Room ডেটাবেসে সংরক্ষিত থাকে।\n" +
                                        "• কখনোই ব্যাংক পাসওয়ার্ড, OTP, PIN বা পেমেন্ট তথ্য সংরক্ষণ করা হয় না।\n" +
                                        "• আপনার স্পষ্ট নিশ্চিতকরণ ছাড়া কোনো SMS, WhatsApp বার্তা বা ফোন কল করা হয় না।\n" +
                                        "• অনলাইনে Firebase AI Logic (Gemini) এবং অফলাইনে স্থানীয় কমান্ড ইঞ্জিন কাজ করে।",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
