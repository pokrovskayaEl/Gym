package com.example.gym

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.text.SimpleDateFormat
import java.util.*

class ProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    // UI элементы
    private lateinit var userNameTextView: TextView
    private lateinit var userEmailTextView: TextView
    private lateinit var memberSinceTextView: TextView
    private lateinit var trainingsCountTextView: TextView
    private lateinit var visitsCountTextView: TextView
    private lateinit var daysLeftTextView: TextView
    private lateinit var profileImageView: de.hdodenhof.circleimageview.CircleImageView

    // Карточки
    private lateinit var infoCard: CardView
    private lateinit var settingsCard: CardView
    private lateinit var helpCard: CardView
    private lateinit var actionCard: CardView // Общая карточка для входа/выхода
    private lateinit var editProfileButton: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        // Установка статус-бара
        window.statusBarColor = ContextCompat.getColor(this, R.color.primary_dark)

        // Инициализация Firebase
        auth = FirebaseAuth.getInstance()
        firestore = Firebase.firestore

        // Инициализация UI элементов
        initViews()

        // Загрузка данных пользователя (без автоматического перехода на логин)
        loadUserData()

        // Настройка слушателей
        setupListeners()

        // Настройка нижней навигации
        setupBottomNavigation()
    }

    private fun initViews() {
        userNameTextView = findViewById(R.id.userNameTextView)
        userEmailTextView = findViewById(R.id.userEmailTextView)
        memberSinceTextView = findViewById(R.id.memberSinceTextView)
        trainingsCountTextView = findViewById(R.id.trainingsCountTextView)
        visitsCountTextView = findViewById(R.id.visitsCountTextView)
        daysLeftTextView = findViewById(R.id.daysLeftTextView)
        profileImageView = findViewById(R.id.profileImageView)

        infoCard = findViewById(R.id.infoCard)
        settingsCard = findViewById(R.id.settingsCard)
        helpCard = findViewById(R.id.helpCard)
        actionCard = findViewById(R.id.logoutCard) // Переименуем в actionCard
        editProfileButton = findViewById(R.id.editProfileButton)
    }

    private fun loadUserData() {
        val currentUser = auth.currentUser

        if (currentUser == null) {
            // Гостевой режим
            showGuestMode()
            return
        }

        // Пользователь авторизован
        showUserMode(currentUser)
    }

    private fun showGuestMode() {
        // Показываем данные для гостя
        userNameTextView.text = "Гость"
        userEmailTextView.text = "Войдите в аккаунт"
        memberSinceTextView.text = "Не авторизован"

        trainingsCountTextView.text = "0"
        visitsCountTextView.text = "0"
        daysLeftTextView.text = "0"

        // Настройка кнопки действия (Войти вместо Выйти)
        val actionCardLayout = actionCard.getChildAt(0) as? androidx.constraintlayout.widget.ConstraintLayout
            ?: return

        val icon = actionCardLayout.findViewById<ImageView>(R.id.actionIcon)
        val text = actionCardLayout.findViewById<TextView>(R.id.actionText)

        icon?.setImageResource(R.drawable.ic_profile) // Иконка входа
        icon?.setColorFilter(ContextCompat.getColor(this, R.color.text_white))
        text?.text = "Войти в аккаунт"

        // Изменяем цвет карточки на зеленый (для входа)
        actionCard.setCardBackgroundColor(ContextCompat.getColor(this, R.color.success))

        // Скрываем кнопку редактирования профиля
        editProfileButton.visibility = View.GONE

        // Настройка функциональности карточек для гостя
        setupGuestCardListeners()
    }

    private fun showUserMode(user: com.google.firebase.auth.FirebaseUser) {
        // Основная информация из Firebase Auth
        userNameTextView.text = user.displayName ?: "Пользователь"
        userEmailTextView.text = user.email ?: "Email не указан"

        // Дата регистрации
        val creationTime = user.metadata?.creationTimestamp
        if (creationTime != null) {
            val dateFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            val date = Date(creationTime)
            memberSinceTextView.text = "Участник с ${dateFormat.format(date)}"
        } else {
            memberSinceTextView.text = "Участник"
        }

        // Настройка кнопки действия (Выйти)
        val actionCardLayout = actionCard.getChildAt(0) as? androidx.constraintlayout.widget.ConstraintLayout
            ?: return

        val icon = actionCardLayout.findViewById<ImageView>(R.id.actionIcon)
        val text = actionCardLayout.findViewById<TextView>(R.id.actionText)

        icon?.setImageResource(R.drawable.ic_profile) // Иконка выхода
        icon?.setColorFilter(ContextCompat.getColor(this, R.color.text_white))
        text?.text = "Выйти из аккаунта"

        // Изменяем цвет карточки на красный (для выхода)
        actionCard.setCardBackgroundColor(ContextCompat.getColor(this, R.color.error))

        // Показываем кнопку редактирования профиля
        editProfileButton.visibility = View.VISIBLE

        // Загружаем дополнительную статистику
        loadUserStats(user.uid)

        // Настройка функциональности карточек для пользователя
        setupUserCardListeners()
    }

    private fun setupGuestCardListeners() {
        // Личная информация - предлагаем войти
        infoCard.setOnClickListener {
            showLoginPrompt("Для просмотра личной информации войдите в аккаунт")
        }

        // Настройки - предлагаем войти
        settingsCard.setOnClickListener {
            showLoginPrompt("Для доступа к настройкам войдите в аккаунт")
        }

        // Помощь - доступна всем
        helpCard.setOnClickListener {
            navigateToHelp()
        }

        // Действие - войти в аккаунт
        actionCard.setOnClickListener {
            navigateToLogin()
        }

        // Редактирование профиля - скрыто
        editProfileButton.setOnClickListener {
            showLoginPrompt("Для редактирования профиля войдите в аккаунт")
        }
    }

    private fun setupUserCardListeners() {
        // Личная информация
        infoCard.setOnClickListener {
            navigateToPersonalInfo()
        }

        // Настройки
        settingsCard.setOnClickListener {
            navigateToSettings()
        }

        // Помощь
        helpCard.setOnClickListener {
            navigateToHelp()
        }

        // Действие - выход из аккаунта
        actionCard.setOnClickListener {
            showLogoutConfirmationDialog()
        }

        // Редактирование профиля
        editProfileButton.setOnClickListener {
            navigateToEditProfile()
        }
    }

    private fun loadUserStats(userId: String) {
        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Статистика тренировок
                    val trainingsCount = document.getLong("trainingsCount") ?: 0
                    trainingsCountTextView.text = trainingsCount.toString()

                    // Количество посещений
                    val visitsCount = document.getLong("visitsCount") ?: 0
                    visitsCountTextView.text = visitsCount.toString()

                    // Дней до конца абонемента
                    val daysLeft = document.getLong("daysLeft") ?: 0
                    daysLeftTextView.text = daysLeft.toString()

                    if (daysLeft <= 7) {
                        daysLeftTextView.setTextColor(ContextCompat.getColor(this, R.color.error))
                    } else if (daysLeft <= 30) {
                        daysLeftTextView.setTextColor(ContextCompat.getColor(this, R.color.warning))
                    }
                }
            }
            .addOnFailureListener { e ->
                // Используем значения по умолчанию
                trainingsCountTextView.text = "0"
                visitsCountTextView.text = "0"
                daysLeftTextView.text = "0"
            }
    }

    private fun setupListeners() {
        // Слушатели будут установлены в зависимости от режима (гость/пользователь)
        // Они устанавливаются в setupGuestCardListeners() или setupUserCardListeners()
    }

    private fun setupBottomNavigation() {
        val mainBtn = findViewById<View>(R.id.mainBtn)
        val trainingBtn = findViewById<View>(R.id.trainingBtn)
        val planBtn = findViewById<View>(R.id.planBtn)
        val chatBtn = findViewById<View>(R.id.chatBtn)
        val profileBtn = findViewById<View>(R.id.profileBtn)

        mainBtn.setOnClickListener {
            navigateToMain()
        }

        trainingBtn.setOnClickListener {
            navigateToTraining()
        }

        planBtn.setOnClickListener {
            navigateToPlan()
        }

        chatBtn.setOnClickListener {
            navigateToChat()
        }

        profileBtn.setOnClickListener {
            // Уже на странице профиля
        }
    }

    private fun showLoginPrompt(message: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Требуется вход")
            .setMessage(message)
            .setPositiveButton("Войти") { dialog, _ ->
                navigateToLogin()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(true)
            .show()
    }

    private fun navigateToPersonalInfo() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            val intent = Intent(this, ProfInfoActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        } else {
            showLoginPrompt("Для просмотра личной информации войдите в аккаунт")
        }
    }

    private fun navigateToSettings() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            Toast.makeText(this, "Настройки (в разработке)", Toast.LENGTH_SHORT).show()
            // val intent = Intent(this, SettingsActivity::class.java)
            // startActivity(intent)
        } else {
            showLoginPrompt("Для доступа к настройкам войдите в аккаунт")
        }
    }

    private fun navigateToHelp() {
        Toast.makeText(this, "Помощь (в разработке)", Toast.LENGTH_SHORT).show()
        // val intent = Intent(this, HelpActivity::class.java)
        // startActivity(intent)
    }

    private fun navigateToEditProfile() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            Toast.makeText(this, "Редактирование профиля (в разработке)", Toast.LENGTH_SHORT).show()
            // val intent = Intent(this, EditProfileActivity::class.java)
            // startActivity(intent)
        }
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun navigateToTraining() {
        val intent = Intent(this, TrainingActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun navigateToPlan() {
        val intent = Intent(this, PlanActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun navigateToChat() {
        val intent = Intent(this, ChatsActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun showLogoutConfirmationDialog() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Выход из аккаунта")
            .setMessage("Вы уверены, что хотите выйти?")
            .setPositiveButton("Выйти") { dialog, _ ->
                logoutUser()
                dialog.dismiss()
            }
            .setNegativeButton("Отмена") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(true)
            .show()
    }

    private fun logoutUser() {
        try {
            auth.signOut()
            Toast.makeText(this, "Вы успешно вышли из аккаунта", Toast.LENGTH_SHORT).show()

            // Обновляем UI для гостевого режима
            loadUserData()

        } catch (e: Exception) {
            Toast.makeText(this, "Ошибка при выходе: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        // Обновляем данные при возвращении на экран
        loadUserData()
    }
}