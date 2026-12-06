package com.example.nexora.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.nexora.security.PendingSecurityAction
import com.example.nexora.voice.VoiceUiState
import com.example.ui.theme.NexoraAlertRed
import com.example.ui.theme.NexoraBlue
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraOnlineGreen
import com.example.ui.theme.NexoraSpaceBg
import com.example.ui.theme.NexoraSurface
import com.example.ui.theme.NexoraSurfaceBorder
import com.example.ui.theme.NexoraSurfaceElevated
import com.example.ui.theme.NexoraTextSecondary
import com.example.ui.theme.NexoraWarningAmber

@Composable
fun NexoraBackdrop(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        NexoraSpaceBg,
                        Color(0xFF071329),
                        NexoraSpaceBg
                    )
                )
            )
    ) {
        content()
    }
}

@Composable
fun NexoraScreenHeader(
    titleBn: String,
    subtitleEn: String? = null,
    isOnline: Boolean,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "পিছনে যান",
                        tint = NexoraCyan
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Column {
                Text(
                    text = titleBn,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (!subtitleEn.isNullOrBlank()) {
                    Text(
                        text = subtitleEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = NexoraCyan.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            ConnectivityPill(isOnline = isOnline)
            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }
    }
}

@Composable
fun ConnectivityPill(isOnline: Boolean) {
    val color = if (isOnline) NexoraOnlineGreen else NexoraWarningAmber
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                contentDescription = if (isOnline) "অনলাইন" else "অফলাইন",
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (isOnline) "অনলাইন" else "অফলাইন",
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
fun FirebaseNoticeBanner(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = NexoraBlue.copy(alpha = 0.14f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, NexoraCyan.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "তথ্য",
                tint = NexoraCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.firebase_notice_banner),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
fun NexoraAnimatedOrb(
    voiceState: VoiceUiState,
    size: Dp = 210.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_alpha"
    )

    val isListening = voiceState is VoiceUiState.Listening
    val isProcessing = voiceState is VoiceUiState.Processing
    val isSpeaking = voiceState is VoiceUiState.Speaking
    val rmsScale by animateFloatAsState(
        targetValue = if (voiceState is VoiceUiState.Listening) {
            1f + (voiceState.rmsDb / 45f)
        } else {
            1f
        },
        label = "rms_scale"
    )

    val glowColor = when {
        isListening -> NexoraCyan
        isProcessing -> Color(0xFF64F4FF)
        isSpeaking -> NexoraBlue
        voiceState is VoiceUiState.Paused || voiceState is VoiceUiState.Muted -> NexoraWarningAmber
        voiceState is VoiceUiState.Error -> NexoraAlertRed
        else -> NexoraBlue
    }

    Box(
        modifier = modifier
            .size(size)
            .scale(pulse * rmsScale)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("nexora_orb_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.42f * ringAlpha),
                        NexoraBlue.copy(alpha = 0.16f),
                        Color.Transparent
                    )
                ),
                radius = radius
            )
            drawCircle(
                color = glowColor.copy(alpha = ringAlpha),
                radius = radius * 0.84f,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = NexoraCyan.copy(alpha = 0.45f),
                radius = radius * 0.93f,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Image(
            painter = painterResource(id = R.drawable.img_nexora_orb_art_1796546353106),
            contentDescription = "NEXORA AI অরব",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size * 0.76f)
                .clip(CircleShape)
                .border(1.5.dp, glowColor.copy(alpha = 0.75f), CircleShape)
                .alpha(if (isListening || isSpeaking || isProcessing) 1f else 0.92f)
        )
    }
}

@Composable
fun MicActionButton(
    voiceState: VoiceUiState,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = voiceState is VoiceUiState.Listening
    val isSpeaking = voiceState is VoiceUiState.Speaking
    val isProcessing = voiceState is VoiceUiState.Processing

    val containerColor = when {
        isListening -> NexoraAlertRed
        isSpeaking -> NexoraOnlineGreen
        isProcessing -> NexoraBlue
        voiceState is VoiceUiState.Paused || voiceState is VoiceUiState.Muted -> NexoraWarningAmber
        else -> NexoraCyan
    }

    Button(
        onClick = {
            when {
                isListening -> onStopListening()
                isSpeaking -> onStopSpeaking()
                else -> onStartListening()
            }
        },
        modifier = modifier
            .height(58.dp)
            .minimumInteractiveComponentSize()
            .testTag("mic_action_button"),
        shape = RoundedCornerShape(30.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = NexoraSpaceBg
        )
    ) {
        Icon(
            imageVector = when {
                isListening || isSpeaking -> Icons.Default.Stop
                else -> Icons.Default.Mic
            },
            contentDescription = "মাইক্রোফোন",
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = when {
                isListening -> "শোনা বন্ধ করুন"
                isSpeaking -> "বলা থামান"
                isProcessing -> "প্রক্রিয়াকরণ চলছে..."
                voiceState is VoiceUiState.Muted -> "মিউট চালু — ট্যাপ করে শুনুন"
                voiceState is VoiceUiState.Paused -> "বিরতিতে — আবার শুনুন"
                else -> "বাংলায় কথা বলুন"
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun NexoraCard(
    modifier: Modifier = Modifier,
    borderColor: Color = NexoraSurfaceBorder,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NexoraSurface),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun SecurityConfirmationDialog(
    pendingAction: PendingSecurityAction,
    onReadBack: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexoraSurfaceElevated,
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = "নিরাপত্তা নিশ্চিতকরণ",
                tint = NexoraWarningAmber,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = pendingAction.titleBn,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = pendingAction.summaryBn,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "নিরাপত্তা নীতি: আপনার স্পষ্ট অনুমতি ছাড়া কোনো কল বা মেসেজ পাঠানো হবে না।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NexoraTextSecondary
                )
                OutlinedButton(
                    onClick = onReadBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("security_read_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "পড়ে শোনান",
                        tint = NexoraCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("বার্তা পড়ে শোনান", color = NexoraCyan)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NexoraCyan,
                    contentColor = NexoraSpaceBg
                ),
                modifier = Modifier.testTag("security_confirm_button")
            ) {
                Text("নিশ্চিত ও প্রস্তুত করুন", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("security_cancel_button")
            ) {
                Text("বাতিল করুন", color = NexoraAlertRed)
            }
        }
    )
}
