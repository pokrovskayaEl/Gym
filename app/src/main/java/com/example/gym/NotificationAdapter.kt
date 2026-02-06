package com.example.gym

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class NotificationAdapter(
    private var notifications: List<Notification>,
    private val onItemClick: (Notification) -> Unit
) : RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    class NotificationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val iconCard: CardView = itemView.findViewById(R.id.iconCard)
        val iconImageView: ImageView = itemView.findViewById(R.id.iconImageView)
        val titleTextView: TextView = itemView.findViewById(R.id.titleTextView)
        val messageTextView: TextView = itemView.findViewById(R.id.messageTextView)
        val timeTextView: TextView = itemView.findViewById(R.id.timeTextView)
        val unreadIndicator: View = itemView.findViewById(R.id.unreadIndicator)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notification, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        val notification = notifications[position]
        val dateFormat = SimpleDateFormat("HH:mm, dd MMM", Locale.getDefault())
        val timeAgoFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

        // Определяем отображение времени
        val calendar = Calendar.getInstance()
        val notificationCalendar = Calendar.getInstance().apply { time = notification.timestamp }

        val timeText = if (calendar.get(Calendar.DAY_OF_YEAR) == notificationCalendar.get(Calendar.DAY_OF_YEAR)) {
            "Сегодня, ${timeAgoFormat.format(notification.timestamp)}"
        } else if (calendar.get(Calendar.DAY_OF_YEAR) - notificationCalendar.get(Calendar.DAY_OF_YEAR) == 1) {
            "Вчера, ${timeAgoFormat.format(notification.timestamp)}"
        } else {
            dateFormat.format(notification.timestamp)
        }

        holder.titleTextView.text = notification.title
        holder.messageTextView.text = notification.message
        holder.timeTextView.text = timeText

        // Настройка иконки
        holder.iconCard.setCardBackgroundColor(notification.iconColor)
        holder.iconImageView.setImageResource(notification.iconRes)

        // Индикатор непрочитанного
        holder.unreadIndicator.visibility = if (notification.isRead) View.GONE else View.VISIBLE

        // Полупрозрачность для прочитанных
        holder.itemView.alpha = if (notification.isRead) 0.7f else 1.0f

        // Обработка клика
        holder.itemView.setOnClickListener {
            onItemClick(notification)
        }
    }

    override fun getItemCount() = notifications.size

    fun updateData(newNotifications: List<Notification>) {
        notifications = newNotifications
        notifyDataSetChanged()
    }
}