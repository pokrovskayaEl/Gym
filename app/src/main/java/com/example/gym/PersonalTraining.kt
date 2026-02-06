package com.example.gym


import com.google.firebase.Timestamp

data class Exercise(
    val name: String = "",
    val sets: Int = 0,
    val reps: Int = 0,
    val weight: Int = 0, // вес в кг
    val muscleGroup: String = ""
)

data class PersonalTraining(
    var id: String = "",
    val userId: String = "",
    val date: Timestamp = Timestamp.now(),
    val title: String = "",
    val description: String = "",
    val exercises: List<Exercise> = emptyList(),
    val createdAt: Timestamp = Timestamp.now()
)