package com.example.gym

import android.os.Bundle
import android.content.Intent
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var userNameTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Установка статус-бара
        window.statusBarColor = ContextCompat.getColor(this, R.color.primary_dark)

        auth = FirebaseAuth.getInstance()
        userNameTextView = findViewById(R.id.userNameTextView)

        // Загружаем имя пользователя
        loadUserName()

        // Инициализация кнопок
        setupCards()
        setupBottomNavigation()
    }

    private fun loadUserName() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            val displayName = currentUser.displayName ?: currentUser.email?.split("@")?.first()
            userNameTextView.text = displayName ?: "Пользователь"
        } else {
            userNameTextView.text = "Гость"
        }
    }

    private fun setupCards() {
        val qrCard = findViewById<CardView>(R.id.qrCard)
        val trainingCard = findViewById<CardView>(R.id.trainingCard)
        val planCard = findViewById<CardView>(R.id.planCard)
        val notifBtn = findViewById<CardView>(R.id.notifBtn)

        qrCard.setOnClickListener {
            handleQrCodeAccess()
        }

        trainingCard.setOnClickListener {
            navigateToGroupTrainings()
        }

        planCard.setOnClickListener {
            navigateToPersonalTrainings()
        }

        notifBtn.setOnClickListener {
            navigateToNotifications()
        }
    }

    private fun setupBottomNavigation() {
        val trainingBtn = findViewById<android.widget.LinearLayout>(R.id.trainingBtn)

        val planBtn = findViewById<android.widget.LinearLayout>(R.id.planBtn)
        val profileBtn = findViewById<android.widget.LinearLayout>(R.id.profileBtn)

        trainingBtn.setOnClickListener {
            navigateToGroupTrainings()
        }



        planBtn.setOnClickListener {
            navigateToPersonalTrainings()
        }

        profileBtn.setOnClickListener {
            navigateToProfile()
        }
    }

    private fun handleQrCodeAccess() {
        val currentUser = FirebaseAuth.getInstance().currentUser

        if (currentUser != null) {
            val intent = Intent(this, QRCodeActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        } else {
            Toast.makeText(this, "Сначала войдите в аккаунт", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }
    }

    private fun navigateToGroupTrainings() {
        val intent = Intent(this, TrainingActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun navigateToPersonalTrainings() {
        val intent = Intent(this, PersonalTrainingActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun navigateToProfile() {
        val intent = Intent(this, ProfileActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    private fun navigateToNotifications() {
        val intent = Intent(this, NotificationActivity::class.java)
        startActivity(intent)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    override fun onResume() {
        super.onResume()
        loadUserName()
    }
}