package com.example.nexora.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MemoryCategory(val labelBn: String) {
    PREFERENCE("পছন্দ ও সেটিংস"),
    VOICE_COMMAND("নিয়মিত কমান্ড"),
    NOTE("ব্যক্তিগত নোট"),
    CONTACT_ALIAS("ডাকনাম ও তথ্য")
}

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val title: String,
    val content: String,
    val usageCount: Int = 1,
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val triggerAtMillis: Long,
    val isCompleted: Boolean = false,
    val speakAloud: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // USER, ASSISTANT, SYSTEM
    val text: String,
    val isOfflineFallback: Boolean = false,
    val isPlaceholderAi: Boolean = false,
    val actionSummary: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "notification_logs")
data class NotificationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val type: String, // CONNECTIVITY, REMINDER, SECURITY, ANNOUNCEMENT
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
