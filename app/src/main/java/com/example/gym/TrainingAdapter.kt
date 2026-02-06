package com.example.gym

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.*

class TrainingAdapter(
    private var trainings: List<Training>,
    private val currentUserId: String,
    private val onBookClick: (Training) -> Unit,
    private val onCancelClick: (Training) -> Unit
) : RecyclerView.Adapter<TrainingAdapter.TrainingViewHolder>() {

    class TrainingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val titleTextView: TextView = itemView.findViewById(R.id.titleTextView)
        val trainerTextView: TextView = itemView.findViewById(R.id.trainerTextView)
        val dateTextView: TextView = itemView.findViewById(R.id.dateTextView)
        val timeTextView: TextView = itemView.findViewById(R.id.timeTextView)
        val durationTextView: TextView = itemView.findViewById(R.id.durationTextView)
        val levelTextView: TextView = itemView.findViewById(R.id.levelTextView)
        val participantsTextView: TextView = itemView.findViewById(R.id.participantsTextView)
        val bookButton: Button = itemView.findViewById(R.id.bookButton)
        val statusTextView: TextView = itemView.findViewById(R.id.statusTextView)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrainingViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_training, parent, false)
        return TrainingViewHolder(view)
    }

    override fun onBindViewHolder(holder: TrainingViewHolder, position: Int) {
        val training = trainings[position]

        // Форматирование даты
        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        holder.titleTextView.text = training.title
        holder.trainerTextView.text = "Инструктор: ${training.trainer}"
        holder.dateTextView.text = dateFormat.format(training.date.toDate())
        holder.timeTextView.text = training.time
        holder.durationTextView.text = "${training.duration} мин"
        holder.levelTextView.text = training.level

        val participantsText = "${training.currentParticipants}/${training.maxParticipants} мест"
        holder.participantsTextView.text = participantsText

        // Проверяем, записан ли пользователь
        val isUserRegistered = training.participants.contains(currentUserId)
        val isFull = training.currentParticipants >= training.maxParticipants
        val isPast = training.date.toDate().before(Date())

        if (isPast) {
            // Прошедшая тренировка
            holder.bookButton.text = "Прошедшая"
            holder.bookButton.isEnabled = false
            holder.bookButton.backgroundTintList = ContextCompat.getColorStateList(
                holder.itemView.context, R.color.goldengym_gray
            )
            holder.statusTextView.visibility = View.GONE
        } else if (isUserRegistered) {
            // Пользователь уже записан
            holder.bookButton.text = "Отменить"
            holder.bookButton.backgroundTintList = ContextCompat.getColorStateList(
                holder.itemView.context, R.color.red
            )
            holder.statusTextView.visibility = View.VISIBLE
            holder.statusTextView.text = "Записан"
            holder.statusTextView.setTextColor(
                ContextCompat.getColor(holder.itemView.context, R.color.green)
            )
        } else if (isFull) {
            // Тренировка заполнена
            holder.bookButton.text = "Нет мест"
            holder.bookButton.isEnabled = false
            holder.bookButton.backgroundTintList = ContextCompat.getColorStateList(
                holder.itemView.context, R.color.red
            )
            holder.statusTextView.visibility = View.GONE
        } else {
            // Можно записаться
            holder.bookButton.text = "Записаться"
            holder.bookButton.isEnabled = true
            holder.bookButton.backgroundTintList = ContextCompat.getColorStateList(
                holder.itemView.context, R.color.goldengym_dark
            )
            holder.statusTextView.visibility = View.GONE
        }

        // Обработка нажатия на кнопку
        holder.bookButton.setOnClickListener {
            if (isUserRegistered) {
                onCancelClick(training)
            } else {
                onBookClick(training)
            }
        }
    }

    override fun getItemCount() = trainings.size

    fun updateData(newTrainings: List<Training>) {
        trainings = newTrainings
        notifyDataSetChanged()
    }
}