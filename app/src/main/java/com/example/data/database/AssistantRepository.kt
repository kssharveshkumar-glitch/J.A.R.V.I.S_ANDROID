package com.example.data.database

import kotlinx.coroutines.flow.Flow

class AssistantRepository(private val db: AppDatabase) {
    val chatDao = db.chatDao()
    val noteDao = db.noteDao()
    val taskDao = db.taskDao()
    val reminderDao = db.reminderDao()
    val preferenceDao = db.preferenceDao()

    // Chats
    val allMessages: Flow<List<ChatMessage>> = chatDao.getAllMessages()
    suspend fun insertMessage(message: ChatMessage) = chatDao.insertMessage(message)
    suspend fun clearChatHistory() = chatDao.clearHistory()

    // Notes
    val allNotes: Flow<List<Note>> = noteDao.getAllNotes()
    suspend fun insertNote(note: Note) = noteDao.insertNote(note)
    suspend fun deleteNote(note: Note) = noteDao.deleteNote(note)
    suspend fun deleteNoteById(id: Long) = noteDao.deleteNoteById(id)

    // Tasks
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()
    suspend fun insertTask(task: Task) = taskDao.insertTask(task)
    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)
    suspend fun updateTaskStatus(id: Long, isCompleted: Boolean) = taskDao.updateTaskStatus(id, isCompleted)

    // Reminders
    val allReminders: Flow<List<Reminder>> = reminderDao.getAllReminders()
    suspend fun insertReminder(reminder: Reminder) = reminderDao.insertReminder(reminder)
    suspend fun deleteReminder(reminder: Reminder) = reminderDao.deleteReminder(reminder)
    suspend fun updateReminderStatus(id: Long, isEnabled: Boolean) = reminderDao.updateReminderStatus(id, isEnabled)

    // Preferences
    val allPreferences: Flow<List<UserPreference>> = preferenceDao.getAllPreferences()
    suspend fun getPreference(key: String): String? = preferenceDao.getPreference(key)?.value
    suspend fun setPreference(key: String, value: String) = preferenceDao.insertPreference(UserPreference(key, value))

    // Voice Command Logs
    val voiceCommandLogDao = db.voiceCommandLogDao()
    val lastFiveVoiceCommandLogs: Flow<List<VoiceCommandLog>> = voiceCommandLogDao.getLastFiveLogs()
    suspend fun insertVoiceCommandLog(log: VoiceCommandLog): Long = voiceCommandLogDao.insertLog(log)
    suspend fun updateVoiceCommandLogStatus(id: Long, status: String) = voiceCommandLogDao.updateLogStatus(id, status)
    suspend fun clearVoiceCommandLogs() = voiceCommandLogDao.clearLogs()
}
