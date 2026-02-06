package com.example.gym

import com.google.firebase.Timestamp

data class Training(
    var id: String = "",
    val title: String = "",
    val description: String = "",
    val trainer: String = "",
    val date: Timestamp = Timestamp.now(),
    val time: String = "",
    val duration: Int = 60,
    val maxParticipants: Int = 20,
    val currentParticipants: Int = 0,
    val price: Int = 0,
    val level: String = "Начальный",
    val type: String = "Групповая",
    val location: String = "Зал 1",
    val participants: List<String> = emptyList(),
    val active: Boolean = true  // ИСПРАВЛЕНО: было isActive, стало active
)