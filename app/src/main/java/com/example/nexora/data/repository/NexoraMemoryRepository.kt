package com.example.nexora.data.repository

import com.example.nexora.data.local.ChatMessageEntity
import com.example.nexora.data.local.MemoryCategory
import com.example.nexora.data.local.MemoryEntity
import com.example.nexora.data.local.NexoraDao
import com.example.nexora.data.local.NotificationLogEntity
import com.example.nexora.data.local.ReminderEntity
import kotlinx.coroutines.flow.Flow

class NexoraMemoryRepository(private val dao: NexoraDao) {
    val memories: Flow<List<MemoryEntity>> = dao.observeMemories()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()
    val chatMessages: Flow<List<ChatMessageEntity>> = dao.observeChatMessages()
    val notificationLogs: Flow<List<NotificationLogEntity>> = dao.observeNotificationLogs()

    suspend fun saveMemory(
        category: MemoryCategory,
        title: String,
        content: String,
        isPinned: Boolean = false
    ): Long {
        return dao.upsertMemory(
            MemoryEntity(
                category = category.name,
                title = title.trim(),
                content = content.trim(),
                isPinned = isPinned,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateMemory(memory: MemoryEntity) {
        dao.updateMemory(memory.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun recordCommandUsage(commandText: String) {
        val trimmed = commandText.trim()
        if (trimmed.isBlank()) return
        val top = dao.getTopCommands()
        val existing = top.firstOrNull { it.title.equals(trimmed, ignoreCase = true) }
        if (existing != null) {
            dao.updateMemory(
                existing.copy(
                    usageCount = existing.usageCount + 1,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            dao.upsertMemory(
                MemoryEntity(
                    category = MemoryCategory.VOICE_COMMAND.name,
                    title = trimmed,
                    content = "ভয়েস বা টেক্সট কমান্ড",
                    usageCount = 1,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteMemory(id: Long) = dao.deleteMemoryById(id)

    suspend fun clearAllMemories() = dao.clearAllMemories()

    suspend fun addReminder(title: String, message: String, triggerAtMillis: Long, speakAloud: Boolean): Long {
        return dao.insertReminder(
            ReminderEntity(
                title = title.trim(),
                message = message.trim(),
                triggerAtMillis = triggerAtMillis,
                speakAloud = speakAloud
            )
        )
    }

    suspend fun setReminderCompleted(id: Long, completed: Boolean) = dao.setReminderCompleted(id, completed)

    suspend fun deleteReminder(id: Long) = dao.deleteReminderById(id)

    suspend fun appendChatMessage(
        role: String,
        text: String,
        isOfflineFallback: Boolean = false,
        isPlaceholderAi: Boolean = false,
        actionSummary: String? = null
    ): Long {
        return dao.insertChatMessage(
            ChatMessageEntity(
                role = role,
                text = text,
                isOfflineFallback = isOfflineFallback,
                isPlaceholderAi = isPlaceholderAi,
                actionSummary = actionSummary
            )
        )
    }

    suspend fun getRecentChatHistory(limit: Int = 10): List<ChatMessageEntity> =
        dao.getRecentChatMessages(limit).reversed()

    suspend fun clearChatHistory() = dao.clearChatHistory()

    suspend fun logNotification(title: String, body: String, type: String): Long {
        return dao.insertNotificationLog(
            NotificationLogEntity(
                title = title,
                body = body,
                type = type
            )
        )
    }

    suspend fun markAllNotificationsRead() = dao.markAllNotificationsRead()

    suspend fun deleteNotificationLog(id: Long) = dao.deleteNotificationLog(id)

    suspend fun clearNotificationLogs() = dao.clearNotificationLogs()
}
