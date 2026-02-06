package com.example.gym

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.text.SimpleDateFormat
import java.util.*

class PersonalTrainingActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var trainingsRecyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyTextView: TextView
    private lateinit var adapter: PersonalTrainingAdapter

    private val trainingsList = mutableListOf<PersonalTraining>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_personal_training)

        // Настройка ActionBar
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        supportActionBar?.title = "Персональные тренировки"

        // Инициализация кнопки назад (если она есть в layout)
        val backButton = findViewById<MaterialButton>(R.id.backButton)
        backButton?.setOnClickListener {
            onBackPressed()
        }

        auth = FirebaseAuth.getInstance()
        firestore = Firebase.firestore

        initViews()
        setupRecyclerView()
        loadPersonalTrainings()
    }

    private fun initViews() {
        trainingsRecyclerView = findViewById(R.id.trainingsRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyTextView = findViewById(R.id.emptyTextView)
    }

    private fun setupRecyclerView() {
        adapter = PersonalTrainingAdapter(trainingsList) { training ->
            showTrainingDetails(training)
        }

        trainingsRecyclerView.layoutManager = LinearLayoutManager(this)
        trainingsRecyclerView.adapter = adapter
    }

    private fun loadPersonalTrainings() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            progressBar.visibility = View.GONE
            emptyTextView.visibility = View.VISIBLE
            emptyTextView.text = "Для просмотра тренировок войдите в аккаунт"
            return
        }

        progressBar.visibility = View.VISIBLE
        emptyTextView.visibility = View.GONE

        // Загружаем тренировки текущего пользователя
        firestore.collection("personal_trainings")
            .whereEqualTo("userId", currentUser.uid)
            .get()
            .addOnSuccessListener { documents ->
                trainingsList.clear()

                if (documents.isEmpty) {
                    progressBar.visibility = View.GONE
                    emptyTextView.visibility = View.VISIBLE
                    emptyTextView.text = "У вас пока нет индивидуальных тренировок"
                    return@addOnSuccessListener
                }

                for (document in documents.documents) {
                    try {
                        val training = document.toObject(PersonalTraining::class.java)
                        if (training != null) {
                            training.id = document.id
                            trainingsList.add(training)
                        }
                    } catch (e: Exception) {
                        Log.e("PersonalTraining", "Ошибка преобразования документа: ${e.message}")
                    }
                }

                // Сортируем по дате (новые первыми)
                trainingsList.sortByDescending { it.date.seconds }

                progressBar.visibility = View.GONE

                if (trainingsList.isEmpty()) {
                    emptyTextView.visibility = View.VISIBLE
                    emptyTextView.text = "У вас пока нет индивидуальных тренировок"
                } else {
                    emptyTextView.visibility = View.GONE
                    adapter.updateData(trainingsList)
                }
            }
            .addOnFailureListener { e ->
                progressBar.visibility = View.GONE
                emptyTextView.visibility = View.VISIBLE
                emptyTextView.text = "Ошибка загрузки тренировок"

                Log.e("PersonalTraining", "Ошибка загрузки: ${e.message}")
                e.printStackTrace()

                // Проверка на ошибку индекса Firestore
                if (e.message?.contains("index") == true) {
                    emptyTextView.text = "Ошибка базы данных. Пожалуйста, попробуйте позже"
                }
            }
    }

    private fun showTrainingDetails(training: PersonalTraining) {
        val exercisesText = StringBuilder()
        training.exercises.forEachIndexed { index, exercise ->
            exercisesText.append("${index + 1}. ${exercise.name}\n")
            exercisesText.append("   Подходы: ${exercise.sets} × ${exercise.reps}")
            if (exercise.weight > 0) {
                exercisesText.append(" (${exercise.weight} кг)")
            }
            exercisesText.append("\n   Группа мышц: ${exercise.muscleGroup}\n\n")
        }

        val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        val dateStr = dateFormat.format(training.date.toDate())

        val message = """
            Дата: $dateStr
            Название: ${training.title}
            
            ${training.description}
            
            Упражнения:
            ${exercisesText.toString()}
            
            Всего упражнений: ${training.exercises.size}
        """.trimIndent()

        android.app.AlertDialog.Builder(this)
            .setTitle("Детали тренировки")
            .setMessage(message)
            .setPositiveButton("Закрыть", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    override fun onBackPressed() {
        super.onBackPressed()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    override fun onResume() {
        super.onResume()
        loadPersonalTrainings()
    }
}