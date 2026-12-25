package dev.sayed.mehrabalmomen.domain.model

data class ReminderNotification(
    val id: Int,
    val title: String,
    val body: String,
    val soundName: String? = null
)
