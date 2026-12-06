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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
fun PhoneControlScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isFlashOn by viewModel.isFlashlightOn.collectAsStateWithLifecycle()
    val volumePercent by viewModel.mediaVolumePercent.collectAsStateWithLifecycle()
    val permissionSnapshot by viewModel.permissionSnapshot.collectAsStateWithLifecycle()
    val statusBanner by viewModel.lastStatusBanner.collectAsStateWithLifecycle()

    var sliderVol by remember(volumePercent) { mutableFloatStateOf(volumePercent.toFloat()) }
    var alarmHour by remember { mutableStateOf("07") }
    var alarmMin by remember { mutableStateOf("00") }
    var alarmLabel by remember { mutableStateOf("NEXORA অ্যালার্ম") }

    var recipientName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "ফোন ও যোগাযোগ নিয়ন্ত্রণ",
                subtitleEn = "DEVICE & COMMUNICATION",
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

                    // Hardware: Flashlight & Media Volume
                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "হার্ডওয়্যার ও অডিও",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexoraCyan
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (isFlashOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                            contentDescription = "ফ্ল্যাশলাইট",
                                            tint = if (isFlashOn) NexoraWarningAmber else NexoraTextSecondary
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("ফ্ল্যাশলাইট", style = MaterialTheme.typography.bodyLarge)
                                            Text(
                                                text = if (viewModel.isFlashlightSupported) "সমর্থিত" else "এই ডিভাইসে হার্ডওয়্যার নেই",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NexoraTextSecondary
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = isFlashOn,
                                        onCheckedChange = { viewModel.toggleFlashlight(it) },
                                        modifier = Modifier.testTag("flashlight_switch")
                                    )
                                }

                                Text(
                                    text = "মিডিয়া ভলিউম: ${sliderVol.toInt()}%",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Slider(
                                    value = sliderVol,
                                    onValueChange = { sliderVol = it },
                                    onValueChangeFinished = { viewModel.setMediaVolume(sliderVol.toInt()) },
                                    valueRange = 0f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = NexoraCyan,
                                        activeTrackColor = NexoraCyan
                                    ),
                                    modifier = Modifier.testTag("volume_slider")
                                )
                            }
                        }
                    }

                    // Quick System Settings
                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "অ্যান্ড্রয়েড সেটিংস ও ইউটিলিটি",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexoraCyan
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.openSettings(SettingsDestination.WIFI) },
                                        modifier = Modifier.weight(1f).testTag("open_wifi_btn")
                                    ) {
                                        Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Wi-Fi")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.openSettings(SettingsDestination.BLUETOOTH) },
                                        modifier = Modifier.weight(1f).testTag("open_bt_btn")
                                    ) {
                                        Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Bluetooth")
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.openSettings(SettingsDestination.MAIN) },
                                        modifier = Modifier.weight(1f).testTag("open_settings_btn")
                                    ) {
                                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("সেটিংস")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.openContacts() },
                                        modifier = Modifier.weight(1f).testTag("open_contacts_btn")
                                    ) {
                                        Icon(Icons.Default.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("কন্টাক্ট")
                                    }
                                }
                            }
                        }
                    }

                    // Alarm Creator
                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "অ্যালার্ম সেট করুন",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexoraCyan
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = alarmHour,
                                        onValueChange = { if (it.length <= 2) alarmHour = it.filter(Char::isDigit) },
                                        label = { Text("ঘণ্টা (0-23)") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = alarmMin,
                                        onValueChange = { if (it.length <= 2) alarmMin = it.filter(Char::isDigit) },
                                        label = { Text("মিনিট (0-59)") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = alarmLabel,
                                    onValueChange = { alarmLabel = it },
                                    label = { Text("অ্যালার্মের নাম") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val h = alarmHour.toIntOrNull() ?: 7
                                        val m = alarmMin.toIntOrNull() ?: 0
                                        viewModel.createAlarm(h, m, alarmLabel)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NexoraCyan, contentColor = NexoraSpaceBg),
                                    modifier = Modifier.fillMaxWidth().testTag("create_alarm_btn")
                                ) {
                                    Icon(Icons.Default.Alarm, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("অ্যালার্ম তৈরি করুন", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Safe Communication Composer (SMS / WhatsApp / Call with Confirmation)
                    item {
                        NexoraCard(borderColor = NexoraOnlineGreen.copy(alpha = 0.4f)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "নিরাপদ কল ও মেসেজ প্রস্তুতকারক",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NexoraOnlineGreen
                                )
                                Text(
                                    text = "যেকোনো কল, SMS বা WhatsApp পাঠানোর আগে NEXORA বার্তা পড়ে শোনাবে ও আপনার নিশ্চিতকরণ চাইবে।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraTextSecondary
                                )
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
                                    modifier = Modifier.fillMaxWidth().testTag("comm_phone_input")
                                )
                                OutlinedTextField(
                                    value = messageBody,
                                    onValueChange = { messageBody = it },
                                    label = { Text("বার্তা (SMS / WhatsApp)") },
                                    modifier = Modifier.fillMaxWidth().testTag("comm_msg_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.requestSmsPreparation(
                                                recipientName = recipientName.ifBlank { "প্রাপক" },
                                                phone = phoneNumber,
                                                body = messageBody.ifBlank { "হ্যালো!" }
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("prep_sms_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("SMS")
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.requestWhatsAppPreparation(
                                                recipientName = recipientName.ifBlank { "প্রাপক" },
                                                phone = phoneNumber,
                                                body = messageBody.ifBlank { "হ্যালো!" }
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("prep_wa_btn")
                                    ) {
                                        Text("WhatsApp")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.requestCallPreparation(
                                                recipientName = recipientName.ifBlank { "প্রাপক" },
                                                phone = phoneNumber
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("prep_call_btn")
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("কল")
                                    }
                                }
                            }
                        }
                    }

                    // Opt-In Accessibility Actions
                    item {
                        NexoraCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AccessibilityNew, contentDescription = null, tint = NexoraCyan)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "অনুমোদিত অ্যাক্সেসিবিলিটি অটোমেশন",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NexoraCyan
                                    )
                                }
                                Text(
                                    text = if (permissionSnapshot.accessibilityEnabled) {
                                        "অ্যাক্সেসিবিলিটি সার্ভিস সক্রিয় আছে।"
                                    } else {
                                        "সার্ভিস নিষ্ক্রিয়। ব্যবহার করতে চাইলে সিস্টেম সেটিংস থেকে অনুমোদন দিন।"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NexoraTextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.navigateHome() },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("হোম") }
                                    OutlinedButton(
                                        onClick = { viewModel.navigateBack() },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("ব্যাক") }
                                    OutlinedButton(
                                        onClick = { viewModel.showRecentApps() },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Recent") }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.performAccessibilityAction("NOTIFICATIONS") },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("নোটিফিকেশন") }
                                    OutlinedButton(
                                        onClick = { viewModel.performAccessibilityAction("QUICK_SETTINGS") },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("কুইক সেটিংস") }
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
fun AppManagerScreen(
    viewModel: NexoraViewModel,
    onBack: () -> Unit
) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val statusBanner by viewModel.lastStatusBanner.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    val filtered = remember(installedApps, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter {
            it.appName.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    NexoraBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoraScreenHeader(
                titleBn = "অ্যাপ ম্যানেজার",
                subtitleEn = "INSTALLED APPS (${installedApps.size})",
                isOnline = isOnline,
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = { viewModel.refreshInstalledApps() },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_apps_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "রিফ্রেশ", tint = NexoraCyan)
                    }
                }
            )

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NexoraCyan) },
                        placeholder = { Text("অ্যাপ খুঁজুন...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_search_field")
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (!statusBanner.isNullOrBlank()) {
                        Text(
                            text = statusBanner.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NexoraCyan,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "কোনো মিল থাকা ইনস্টল করা অ্যাপ পাওয়া যায়নি।",
                                style = MaterialTheme.typography.bodyLarge,
                                color = NexoraTextSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.packageName }) { app ->
                                NexoraCard(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { viewModel.launchInstalledApp(app) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.appName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                            Text(
                                                text = app.packageName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NexoraTextSecondary
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Launch,
                                            contentDescription = "খুলুন",
                                            tint = NexoraCyan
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
