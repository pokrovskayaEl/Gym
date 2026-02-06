package com.example.gym

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.text.SimpleDateFormat
import java.util.*

class NotificationActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private lateinit var notificationsRecyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var clearAllButton: CardView
    private lateinit var filterChipGroup: ChipGroup
    private lateinit var backButton: ImageButton

    private val notificationsList = mutableListOf<Notification>()
    private lateinit var adapter: NotificationAdapter

    private var currentFilter = "all"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notification)

        // Установка статус-бара
        window.statusBarColor = ContextCompat.getColor(this, R.color.primary_dark)

        // Инициализация Firebase
        auth = FirebaseAuth.getInstance()
        firestore = Firebase.firestore

        // Инициализация UI элементов
        initViews()

        // Настройка RecyclerView
        setupRecyclerView()

        // Настройка фильтров
        setupFilters()

        // Настройка кнопки "Назад"
        setupBackButton()

        // Загрузка уведомлений
        loadNotifications()
    }

    private fun initViews() {
        notificationsRecyclerView = findViewById(R.id.notificationsRecyclerView)
        emptyState = findViewById(R.id.emptyState)
        clearAllButton = findViewById(R.id.clearAllButton)
        filterChipGroup = findViewById(R.id.filterChipGroup)
        backButton = findViewById(R.id.backButton)
    }

    private fun setupRecyclerView() {
        adapter = NotificationAdapter(notificationsList) { notification ->
            // Обработка клика на уведомление
            handleNotificationClick(notification)
        }

        notificationsRecyclerView.layoutManager = LinearLayoutManager(this)
        notificationsRecyclerView.adapter = adapter
    }

    private fun setupFilters() {
        val filterAll = findViewById<Chip>(R.id.filterAll)
        val filterUnread = findViewById<Chip>(R.id.filterUnread)
        val filterSystem = findViewById<Chip>(R.id.filterSystem)
        val filterTrainings = findViewById<Chip>(R.id.filterTrainings)

        filterAll.setOnClickListener {
            currentFilter = "all"
            filterNotifications()
        }

        filterUnread.setOnClickListener {
            currentFilter = "unread"
            filterNotifications()
        }

        filterSystem.setOnClickListener {
            currentFilter = "system"
            filterNotifications()
        }

        filterTrainings.setOnClickListener {
            currentFilter = "trainings"
            filterNotifications()
        }

        // Кнопка "Очистить все"
        clearAllButton.setOnClickListener {
            showClearAllConfirmation()
        }
    }

    private fun setupBackButton() {
        backButton.setOnClickListener {
            finish()
        }
    }

    private fun loadNotifications() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            showEmptyState("Войдите в аккаунт, чтобы видеть уведомления")
            return
        }

        // В реальном приложении здесь была бы загрузка из Firestore
        // Для демонстрации создадим тестовые данные

        val calendar = Calendar.getInstance()

        // Добавляем уведомления только если их нет
        if (notificationsList.isEmpty()) {
            val sampleNotifications = listOf(
                Notification(
                    id = "1",
                    title = "Запись подтверждена",
                    message = "Вы записаны на тренировку «Силовая» на завтра в 19:00",
                    type = "training",
                    isRead = false,
                    timestamp = calendar.time,
                    iconColor = Color.parseColor("#4CAF50"),
                    iconRes = android.R.drawable.ic_menu_my_calendar, // Календарь
                    action = "open_training"
                ),
                Notification(
                    id = "2",
                    title = "Напоминание о тренировке",
                    message = "Через 2 часа начинается ваша групповая тренировка по йоге",
                    type = "training",
                    isRead = true,
                    timestamp = calendar.apply { add(Calendar.HOUR, -2) }.time,
                    iconColor = Color.parseColor("#FF9800"),
                    iconRes = android.R.drawable.ic_lock_idle_alarm, // Альтернатива напоминанию
                    action = "open_training"
                ),
                Notification(
                    id = "3",
                    title = "Новое сообщение от тренера",
                    message = "Алексей оставил вам комментарий к тренировочному плану",
                    type = "chat",
                    isRead = false,
                    timestamp = calendar.apply { add(Calendar.DAY_OF_YEAR, -1) }.time,
                    iconColor = Color.parseColor("#2196F3"),
                    iconRes = android.R.drawable.ic_dialog_email, // Сообщение
                    action = "open_chat"
                ),
                Notification(
                    id = "4",
                    title = "Обновление системы",
                    message = "Добавлены новые функции в мобильном приложении",
                    type = "system",
                    isRead = true,
                    timestamp = calendar.apply { add(Calendar.DAY_OF_YEAR, -2) }.time,
                    iconColor = Color.parseColor("#9C27B0"),
                    iconRes = android.R.drawable.ic_menu_info_details, // Информация
                    action = null
                ),
                Notification(
                    id = "5",
                    title = "Абонемент истекает",
                    message = "До конца вашего абонемента осталось 5 дней",
                    type = "system",
                    isRead = true,
                    timestamp = calendar.apply { add(Calendar.DAY_OF_YEAR, -3) }.time,
                    iconColor = Color.parseColor("#F44336"),
                    iconRes = android.R.drawable.ic_dialog_alert, // Предупреждение
                    action = "open_profile"
                )
            )

            notificationsList.clear()
            notificationsList.addAll(sampleNotifications)

            // Сортируем по времени (новые сверху)
            notificationsList.sortByDescending { it.timestamp.time }
        }

        updateUI()
    }

    private fun updateUI() {
        if (notificationsList.isEmpty()) {
            showEmptyState("Уведомлений пока нет")
        } else {
            showNotificationsList()
            filterNotifications()
        }
    }

    private fun showEmptyState(message: String) {
        notificationsRecyclerView.visibility = View.GONE
        emptyState.visibility = View.VISIBLE
        clearAllButton.visibility = View.GONE

        // Находим TextView для сообщения в emptyState
        // Предполагаем, что в LinearLayout emptyState есть TextView на позиции 2
        if (emptyState.childCount > 2) {
            val textView = emptyState.getChildAt(2) as? TextView
            textView?.text = message
        }
    }

    private fun showNotificationsList() {
        notificationsRecyclerView.visibility = View.VISIBLE
        emptyState.visibility = View.GONE
        clearAllButton.visibility = View.VISIBLE
    }

    private fun filterNotifications() {
        val filteredList = when (currentFilter) {
            "unread" -> notificationsList.filter { !it.isRead }
            "system" -> notificationsList.filter { it.type == "system" }
            "trainings" -> notificationsList.filter { it.type == "training" }
            else -> notificationsList
        }

        adapter.updateData(filteredList)

        // Показываем/скрываем кнопку "Очистить все" в зависимости от фильтра
        if (filteredList.isNotEmpty()) {
            clearAllButton.visibility = View.VISIBLE
        } else {
            clearAllButton.visibility = View.GONE
        }
    }

    private fun handleNotificationClick(notification: Notification) {
        // Помечаем как прочитанное
        val index = notificationsList.indexOfFirst { it.id == notification.id }
        if (index != -1) {
            notificationsList[index].isRead = true
            adapter.notifyItemChanged(index)
        }

        // Выполняем действие в зависимости от типа уведомления
        when (notification.action) {
            "open_training" -> {
                navigateToTraining()
            }
            "open_chat" -> {
                navigateToChat()
            }
            "open_profile" -> {
                navigateToProfile()
            }
            else -> {
                // Просто показываем детали уведомления
                showNotificationDetails(notification)
            }
        }
    }

    private fun showNotificationDetails(notification: Notification) {
        val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        val timeStr = dateFormat.format(notification.timestamp)

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(notification.title)
            .setMessage("${notification.message}\n\nВремя: $timeStr")
            .setPositiveButton("Закрыть") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(true)
            .show()
    }

    private fun showClearAllConfirmation() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Очистить все уведомления")
            .setMessage("Вы уверены, что хотите удалить все уведомления?")
            .setPositiveButton("Очистить") { dialog, _ ->
                clearAllNotifications()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(true)
            .show()
    }

    private fun clearAllNotifications() {
        notificationsList.clear()
        updateUI()
        Toast.makeText(this, "Все уведомления удалены", Toast.LENGTH_SHORT).show()
    }

    private fun navigateToTraining() {
        val intent = Intent(this, TrainingActivity::class.java)
        startActivity(intent)
    }

    private fun navigateToChat() {
        val intent = Intent(this, ChatsActivity::class.java)
        startActivity(intent)
    }

    private fun navigateToProfile() {
        val intent = Intent(this, ProfileActivity::class.java)
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        // Можно обновить данные при возвращении
    }
}

// Модель данных уведомления
data class Notification(
    val id: String,
    val title: String,
    val message: String,
    val type: String, // "training", "system", "chat"
    var isRead: Boolean,
    val timestamp: Date,
    val iconColor: Int,
    val iconRes: Int,
    val action: String? // Действие при клике
)