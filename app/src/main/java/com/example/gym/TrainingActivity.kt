package com.example.gym

import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.Chip
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.text.SimpleDateFormat
import java.util.*

class TrainingActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var trainingsRecyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var emptyTextView: TextView
    private lateinit var adapter: TrainingAdapter



    private var currentFilter = "all"
    private val trainingsList = mutableListOf<Training>()

    // Для отладки
    private val TAG = "TrainingActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_training)


        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)


        toolbar.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }


        Log.d(TAG, "=== TrainingActivity Создан ===")

        // Инициализация Firebase
        auth = FirebaseAuth.getInstance()
        firestore = Firebase.firestore

        // Инициализация Views
        initViews()

        // Настройка RecyclerView
        setupRecyclerView()

        // Настройка фильтров
        setupFilters()

        // Загрузка тренировок
        loadTrainings()

        // Для отладки - проверка подключения
        checkFirestoreConnection()
    }

    private fun initViews() {
        trainingsRecyclerView = findViewById(R.id.trainingsRecyclerView)
        progressBar = findViewById(R.id.progressBar)
        emptyTextView = findViewById(R.id.emptyTextView)

        Log.d(TAG, "Views инициализированы")
    }

    private fun setupRecyclerView() {
        val currentUserId = auth.currentUser?.uid ?: ""
        Log.d(TAG, "Текущий пользователь ID: $currentUserId")

        adapter = TrainingAdapter(
            trainingsList,
            currentUserId,
            onBookClick = { training -> bookTraining(training) },
            onCancelClick = { training -> cancelTraining(training) }
        )

        trainingsRecyclerView.layoutManager = LinearLayoutManager(this)
        trainingsRecyclerView.adapter = adapter

        Log.d(TAG, "RecyclerView настроен")
    }

    private fun setupFilters() {
        val filterAll = findViewById<Chip>(R.id.filterAll)
        val filterToday = findViewById<Chip>(R.id.filterToday)
        val filterTomorrow = findViewById<Chip>(R.id.filterTomorrow)
        val filterBeginner = findViewById<Chip>(R.id.filterBeginner)
        val filterAdvanced = findViewById<Chip>(R.id.filterAdvanced)

        // Обработчики кликов
        filterAll.setOnClickListener {
            currentFilter = "all"
            Log.d(TAG, "Фильтр: Все")
            filterTrainings()
            updateFilterSelection(filterAll, filterToday, filterTomorrow, filterBeginner, filterAdvanced)
        }

        filterToday.setOnClickListener {
            currentFilter = "today"
            Log.d(TAG, "Фильтр: Сегодня")
            filterTrainings()
            updateFilterSelection(filterToday, filterAll, filterTomorrow, filterBeginner, filterAdvanced)
        }

        filterTomorrow.setOnClickListener {
            currentFilter = "tomorrow"
            Log.d(TAG, "Фильтр: Завтра")
            filterTrainings()
            updateFilterSelection(filterTomorrow, filterAll, filterToday, filterBeginner, filterAdvanced)
        }

        filterBeginner.setOnClickListener {
            currentFilter = "beginner"
            Log.d(TAG, "Фильтр: Начинающий")
            filterTrainings()
            updateFilterSelection(filterBeginner, filterAll, filterToday, filterTomorrow, filterAdvanced)
        }

        filterAdvanced.setOnClickListener {
            currentFilter = "advanced"
            Log.d(TAG, "Фильтр: Продвинутый")
            filterTrainings()
            updateFilterSelection(filterAdvanced, filterAll, filterToday, filterTomorrow, filterBeginner)
        }

        Log.d(TAG, "Фильтры настроены")
    }

    private fun updateFilterSelection(selectedChip: Chip, vararg otherChips: Chip) {
        selectedChip.isChecked = true
        otherChips.forEach { it.isChecked = false }
    }

    private fun checkFirestoreConnection() {
        // Проверяем доступность Firestore
        firestore.collection("trainings").limit(1)
            .get()
            .addOnSuccessListener {
                Log.d(TAG, "Firestore подключен успешно, коллекция существует")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Ошибка подключения к Firestore: ${e.message}")
                Toast.makeText(this, "Ошибка подключения к базе данных", Toast.LENGTH_LONG).show()
            }
    }

    private fun loadTrainings() {
        Log.d(TAG, "=== НАЧАЛО ЗАГРУЗКИ ТРЕНИРОВОК ===")

        progressBar.visibility = View.VISIBLE
        emptyTextView.visibility = View.GONE
        emptyTextView.text = ""

        // Пробуем основной запрос с полем "active" (с маленькой буквы)
        firestore.collection("trainings")
            .whereEqualTo("active", true)  // ИСПРАВЛЕНО: было "isActive", стало "active"
            .orderBy("date", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener { documents ->
                Log.d(TAG, "УСПЕХ: Получено ${documents.size()} документов с active=true")

                trainingsList.clear()

                if (documents.isEmpty()) {
                    Log.d(TAG, "ВНИМАНИЕ: Нет документов с active=true")
                    Log.d(TAG, "Проверяем все документы для отладки...")

                    // Показываем сообщение и предлагаем добавить данные
                    progressBar.visibility = View.GONE
                    emptyTextView.visibility = View.VISIBLE
                    emptyTextView.text = "Нет доступных тренировок\n\nНажмите для просмотра всех записей"

                    // Для отладки показываем все документы
                    emptyTextView.setOnClickListener {
                        loadAllTrainingsForDebug()
                    }
                    return@addOnSuccessListener
                }

                for (document in documents.documents) {
                    try {
                        Log.d(TAG, "Обработка документа ID: ${document.id}")

                        // Преобразуем в объект
                        val training = document.toObject(Training::class.java)
                        if (training != null) {
                            training.id = document.id

                            // Для отладки проверяем поле active
                            val activeField = document.getBoolean("active")
                            Log.d(TAG, "Тренировка: ${training.title}, Active: $activeField, Дата: ${training.date}")

                            trainingsList.add(training)
                        }

                    } catch (e: Exception) {
                        Log.e(TAG, "ОШИБКА при обработке документа ${document.id}: ${e.message}")
                        Log.e(TAG, "Данные документа: ${document.data}")
                    }
                }

                Log.d(TAG, "Итого загружено тренировок: ${trainingsList.size}")

                // Обновляем UI
                runOnUiThread {
                    filterTrainings()
                    progressBar.visibility = View.GONE

                    if (trainingsList.isEmpty()) {
                        emptyTextView.visibility = View.VISIBLE
                        emptyTextView.text = "Нет доступных тренировок"
                    } else {
                        Toast.makeText(this, "Загружено ${trainingsList.size} тренировок", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "ОШИБКА запроса: ${e.message}")

                // Проверяем, если это ошибка индекса
                if (e.message?.contains("index") == true || e.message?.contains("FAILED_PRECONDITION") == true) {
                    Log.d(TAG, "Требуется индекс. Пробуем загрузить без индекса...")

                    runOnUiThread {
                        emptyTextView.visibility = View.VISIBLE
                        emptyTextView.text = "Создается индекс...\nЗагружаем данные временным способом"
                    }

                    // Используем временное решение
                    loadTrainingsWithoutIndex()
                } else {
                    runOnUiThread {
                        progressBar.visibility = View.GONE
                        emptyTextView.visibility = View.VISIBLE
                        emptyTextView.text = "Ошибка загрузки\n${e.message?.substring(0, 50)}..."

                        // Пробуем альтернативный метод
                        loadAllTrainingsSimple()
                    }
                }
            }
    }

    private fun loadTrainingsWithoutIndex() {
        Log.d(TAG, "Загрузка без использования индекса")

        firestore.collection("trainings")
            .get()
            .addOnSuccessListener { documents ->
                Log.d(TAG, "Загружено ${documents.size()} документов (без индекса)")

                trainingsList.clear()

                var activeCount = 0
                for (document in documents.documents) {
                    try {
                        val training = document.toObject(Training::class.java)
                        if (training != null) {
                            training.id = document.id

                            // Проверяем поле active (с маленькой буквы)
                            val isActive = document.getBoolean("active") ?: false
                            if (isActive) {
                                trainingsList.add(training)
                                activeCount++
                                Log.d(TAG, "Активная тренировка: ${training.title}")
                            } else {
                                Log.d(TAG, "НЕ активная тренировка: ${training.title}")
                            }
                        }

                    } catch (e: Exception) {
                        Log.e(TAG, "Ошибка обработки: ${e.message}")
                    }
                }

                Log.d(TAG, "Найдено активных: $activeCount из ${documents.size()}")

                // Сортируем вручную по дате
                trainingsList.sortBy { it.date.seconds }

                runOnUiThread {
                    filterTrainings()
                    progressBar.visibility = View.GONE

                    if (trainingsList.isEmpty()) {
                        emptyTextView.visibility = View.VISIBLE
                        emptyTextView.text = "Нет активных тренировок\n(загружено ${documents.size()}, активных: 0)"
                    } else {
                        emptyTextView.visibility = View.GONE
                        Toast.makeText(this, "Загружено $activeCount активных тренировок", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Ошибка загрузки без индекса: ${e.message}")

                runOnUiThread {
                    progressBar.visibility = View.GONE
                    emptyTextView.visibility = View.VISIBLE
                    emptyTextView.text = "Не удалось загрузить данные\n${e.message}"
                }
            }
    }

    private fun loadAllTrainingsForDebug() {
        Log.d(TAG, "=== ОТЛАДОЧНАЯ ЗАГРУЗКА ВСЕХ ДАННЫХ ===")

        progressBar.visibility = View.VISIBLE
        emptyTextView.visibility = View.GONE

        firestore.collection("trainings")
            .limit(20)
            .get()
            .addOnSuccessListener { documents ->
                Log.d(TAG, "Отладка: Всего документов в коллекции 'trainings': ${documents.size()}")

                if (documents.isEmpty()) {
                    Log.d(TAG, "КОЛЛЕКЦИЯ 'trainings' ПУСТАЯ!")

                    runOnUiThread {
                        progressBar.visibility = View.GONE
                        emptyTextView.text = "Коллекция 'trainings' пустая!\n\nНажмите для добавления тестовых данных"
                        emptyTextView.setOnClickListener {
                            addTestTrainings()
                        }
                    }
                    return@addOnSuccessListener
                }

                // Анализируем каждый документ
                var activeCount = 0
                var inactiveCount = 0

                for (document in documents.documents) {
                    Log.d(TAG, "\n=== Документ ${document.id} ===")

                    val data = document.data
                    if (data == null || data.isEmpty()) {
                        Log.d(TAG, "Документ пустой")
                        continue
                    }

                    // Выводим все поля
                    data.forEach { (key, value) ->
                        val type = value?.javaClass?.simpleName ?: "null"
                        Log.d(TAG, "Поле '$key' = '$value' (тип: $type)")
                    }

                    // Проверяем поле active
                    val activeValue = document.getBoolean("active")
                    val activeString = document.getString("active")
                    val date = document.getTimestamp("date")
                    val title = document.getString("title") ?: "Без названия"

                    Log.d(TAG, "АНАЛИЗ:")
                    Log.d(TAG, "- title: '$title'")
                    Log.d(TAG, "- active (Boolean): $activeValue")
                    Log.d(TAG, "- active (String): $activeString")
                    Log.d(TAG, "- date (Timestamp): $date")

                    if (activeValue == true) {
                        activeCount++
                        Log.d(TAG, "✓ АКТИВНАЯ тренировка")
                    } else if (activeValue == false) {
                        inactiveCount++
                        Log.d(TAG, "✗ НЕ активная тренировка")
                    } else if (activeString != null) {
                        // Если active сохранен как строка
                        if (activeString.equals("true", ignoreCase = true)) {
                            activeCount++
                            Log.d(TAG, "✓ АКТИВНАЯ (строка 'true')")
                        } else {
                            inactiveCount++
                            Log.d(TAG, "✗ НЕ активная (строка)")
                        }
                    } else {
                        inactiveCount++
                        Log.d(TAG, "✗ Поле 'active' отсутствует или null")
                    }

                    if (date == null) {
                        Log.d(TAG, "ВНИМАНИЕ: поле 'date' отсутствует или не Timestamp!")
                    }
                }

                // Предлагаем добавить тестовые данные
                runOnUiThread {
                    progressBar.visibility = View.GONE

                    val message = """
                        Анализ завершен:
                        Всего: ${documents.size()}
                        Активных: $activeCount
                        Неактивных: $inactiveCount
                        
                        ${if (activeCount == 0) "ВНИМАНИЕ: Нет активных тренировок!\nУстановите поле 'active' = true" else "Есть активные тренировки"}
                        
                        Нажмите для добавления тестовых данных
                    """.trimIndent()

                    emptyTextView.text = message

                    // Добавляем кнопку для тестовых данных
                    emptyTextView.setOnClickListener {
                        addTestTrainings()
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Ошибка отладочной загрузки: ${e.message}")

                runOnUiThread {
                    progressBar.visibility = View.GONE
                    emptyTextView.text = "Ошибка загрузки данных\n${e.message}"
                }
            }
    }

    private fun loadAllTrainingsSimple() {
        // Максимально простой запрос
        progressBar.visibility = View.VISIBLE

        firestore.collection("trainings")
            .limit(10)
            .get()
            .addOnSuccessListener { documents ->
                Log.d(TAG, "Простой запрос: загружено ${documents.size()}")

                runOnUiThread {
                    progressBar.visibility = View.GONE

                    if (documents.isEmpty()) {
                        emptyTextView.text = "Нет данных в коллекции 'trainings'"
                    } else {
                        emptyTextView.text = "Есть ${documents.size()} документов,\nно ошибка фильтрации"

                        // Показываем первый документ для анализа
                        if (!documents.isEmpty()) {
                            val firstDoc = documents.documents[0]
                            val data = firstDoc.data
                            val title = data?.get("title") ?: "Без названия"
                            val active = data?.get("active") ?: "не установлено"

                            emptyTextView.append("\n\nПример документа:\n")
                            emptyTextView.append("ID: ${firstDoc.id}\n")
                            emptyTextView.append("Title: $title\n")
                            emptyTextView.append("Active: $active\n")
                            emptyTextView.append("\nНажмите для подробного анализа")
                        }

                        emptyTextView.setOnClickListener {
                            loadAllTrainingsForDebug()
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Ошибка простой загрузки: ${e.message}")

                runOnUiThread {
                    progressBar.visibility = View.GONE
                    emptyTextView.text = "Ошибка: ${e.message}"
                }
            }
    }

    private fun addTestTrainings() {
        Log.d(TAG, "Добавление тестовых тренировок")

        progressBar.visibility = View.VISIBLE
        emptyTextView.visibility = View.GONE
        emptyTextView.text = "Добавление тестовых данных..."

        val calendar = Calendar.getInstance()

        // Тренировка на сегодня
        calendar.set(Calendar.HOUR_OF_DAY, 19)
        calendar.set(Calendar.MINUTE, 0)
        val todayTimestamp = com.google.firebase.Timestamp(calendar.time)

        // Тренировка на завтра
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 10)
        val tomorrowTimestamp = com.google.firebase.Timestamp(calendar.time)

        // Тренировка на послезавтра
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val dayAfterTomorrowTimestamp = com.google.firebase.Timestamp(calendar.time)

        val testTrainings = listOf(
            hashMapOf(
                "title" to "Утренняя йога",
                "description" to "Расслабляющая йога для всех уровней",
                "trainer" to "Анна Петрова",
                "date" to todayTimestamp,
                "time" to "08:00",
                "duration" to 60,
                "maxParticipants" to 15,
                "currentParticipants" to 5,
                "price" to 500,
                "level" to "Начальный",
                "type" to "Групповая",
                "location" to "Зал 1",
                "participants" to listOf<String>(),
                "active" to true  // ИСПРАВЛЕНО: было "isActive", стало "active"
            ),
            hashMapOf(
                "title" to "Силовая тренировка",
                "description" to "Интенсивная силовая тренировка",
                "trainer" to "Иван Сидоров",
                "date" to todayTimestamp,
                "time" to "19:00",
                "duration" to 90,
                "maxParticipants" to 20,
                "currentParticipants" to 12,
                "price" to 700,
                "level" to "Продвинутый",
                "type" to "Групповая",
                "location" to "Зал 2",
                "participants" to listOf<String>(),
                "active" to true  // ИСПРАВЛЕНО
            ),
            hashMapOf(
                "title" to "Функциональный тренинг",
                "description" to "Развитие всех групп мышц",
                "trainer" to "Мария Иванова",
                "date" to tomorrowTimestamp,
                "time" to "17:00",
                "duration" to 60,
                "maxParticipants" to 25,
                "currentParticipants" to 18,
                "price" to 600,
                "level" to "Средний",
                "type" to "Групповая",
                "location" to "Зал 3",
                "participants" to listOf<String>(),
                "active" to true  // ИСПРАВЛЕНО
            ),
            hashMapOf(
                "title" to "Стретчинг",
                "description" to "Растяжка и гибкость",
                "trainer" to "Ольга Сергеева",
                "date" to dayAfterTomorrowTimestamp,
                "time" to "09:00",
                "duration" to 45,
                "maxParticipants" to 12,
                "currentParticipants" to 8,
                "price" to 400,
                "level" to "Начальный",
                "type" to "Групповая",
                "location" to "Зал 1",
                "participants" to listOf<String>(),
                "active" to true  // ИСПРАВЛЕНО
            )
        )

        var addedCount = 0
        val totalCount = testTrainings.size

        testTrainings.forEachIndexed { index, trainingData ->
            firestore.collection("trainings")
                .add(trainingData)
                .addOnSuccessListener {
                    addedCount++
                    val title = trainingData["title"] as? String ?: "Без названия"
                    Log.d(TAG, "Добавлена тренировка ($addedCount/$totalCount): $title")

                    runOnUiThread {
                        emptyTextView.text = "Добавлено $addedCount из $totalCount тренировок..."
                    }

                    if (addedCount == totalCount) {
                        Log.d(TAG, "Все тестовые тренировки добавлены")

                        runOnUiThread {
                            progressBar.visibility = View.GONE
                            emptyTextView.text = "Тестовые данные добавлены!\nЗагружаем тренировки..."
                            Toast.makeText(this, "Добавлено $addedCount тестовых тренировок", Toast.LENGTH_LONG).show()

                            // Перезагружаем через 2 секунды
                            emptyTextView.postDelayed({
                                loadTrainings()
                            }, 2000)
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Ошибка добавления тренировки: ${e.message}")

                    runOnUiThread {
                        progressBar.visibility = View.GONE
                        emptyTextView.text = "Ошибка добавления тренировки\n${e.message}"
                    }
                }
        }
    }

    private fun filterTrainings() {
        Log.d(TAG, "Применение фильтра: $currentFilter")

        val calendar = Calendar.getInstance()
        val today = calendar.time

        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val tomorrow = calendar.time

        val filteredList = when (currentFilter) {
            "today" -> {
                val list = trainingsList.filter {
                    val trainingDate = it.date.toDate()
                    isSameDay(trainingDate, today)
                }
                Log.d(TAG, "Фильтр 'today': ${list.size} из ${trainingsList.size}")
                list
            }
            "tomorrow" -> {
                val list = trainingsList.filter {
                    val trainingDate = it.date.toDate()
                    isSameDay(trainingDate, tomorrow)
                }
                Log.d(TAG, "Фильтр 'tomorrow': ${list.size} из ${trainingsList.size}")
                list
            }
            "beginner" -> {
                val list = trainingsList.filter {
                    it.level.equals("Начальный", ignoreCase = true)
                }
                Log.d(TAG, "Фильтр 'beginner': ${list.size} из ${trainingsList.size}")
                list
            }
            "advanced" -> {
                val list = trainingsList.filter {
                    it.level.equals("Продвинутый", ignoreCase = true)
                }
                Log.d(TAG, "Фильтр 'advanced': ${list.size} из ${trainingsList.size}")
                list
            }
            else -> {
                Log.d(TAG, "Фильтр 'all': ${trainingsList.size}")
                trainingsList
            }
        }

        adapter.updateData(filteredList)

        if (filteredList.isEmpty()) {
            emptyTextView.visibility = View.VISIBLE
            emptyTextView.text = "Нет тренировок по выбранному фильтру"
        } else {
            emptyTextView.visibility = View.GONE
        }

        Log.d(TAG, "Отображено тренировок: ${filteredList.size}")
    }

    private fun isSameDay(date1: Date, date2: Date): Boolean {
        val cal1 = Calendar.getInstance().apply { time = date1 }
        val cal2 = Calendar.getInstance().apply { time = date2 }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH) &&
                cal1.get(Calendar.DAY_OF_MONTH) == cal2.get(Calendar.DAY_OF_MONTH)
    }

    private fun bookTraining(training: Training) {
        Log.d(TAG, "Запись на тренировку: ${training.title}")

        val currentUser = auth.currentUser
        if (currentUser == null) {
            showErrorDialog("Для записи необходимо войти в аккаунт")
            return
        }

        val progressDialog = ProgressDialog(this).apply {
            setMessage("Запись на тренировку...")
            setCancelable(false)
            show()
        }

        if (training.currentParticipants >= training.maxParticipants) {
            progressDialog.dismiss()
            showErrorDialog("Извините, все места заняты")
            return
        }

        // Обновляем тренировку
        val updatedParticipants = training.participants + currentUser.uid
        val updatedTraining = training.copy(
            currentParticipants = training.currentParticipants + 1,
            participants = updatedParticipants
        )

        firestore.collection("trainings").document(training.id)
            .set(updatedTraining)
            .addOnSuccessListener {
                // Создаем запись в bookings
                val bookingData = hashMapOf(
                    "userId" to currentUser.uid,
                    "trainingId" to training.id,
                    "trainingTitle" to training.title,
                    "trainingDate" to training.date,
                    "trainingTime" to training.time,
                    "bookedAt" to com.google.firebase.Timestamp.now(),
                    "status" to "confirmed"
                )

                firestore.collection("bookings").add(bookingData)
                    .addOnSuccessListener {
                        progressDialog.dismiss()
                        showSuccessDialog("Вы успешно записаны на тренировку!")
                        loadTrainings()
                    }
                    .addOnFailureListener { e ->
                        progressDialog.dismiss()
                        showErrorDialog("Ошибка создания записи: ${e.message}")
                    }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                showErrorDialog("Ошибка записи: ${e.message}")
            }
    }

    private fun cancelTraining(training: Training) {
        Log.d(TAG, "Отмена записи на тренировку: ${training.title}")

        val currentUser = auth.currentUser ?: return

        val progressDialog = ProgressDialog(this).apply {
            setMessage("Отмена записи...")
            setCancelable(false)
            show()
        }

        val updatedParticipants = training.participants.filter { it != currentUser.uid }
        val updatedTraining = training.copy(
            currentParticipants = training.currentParticipants - 1,
            participants = updatedParticipants
        )

        firestore.collection("trainings").document(training.id)
            .set(updatedTraining)
            .addOnSuccessListener {
                // Удаляем запись из bookings
                firestore.collection("bookings")
                    .whereEqualTo("userId", currentUser.uid)
                    .whereEqualTo("trainingId", training.id)
                    .get()
                    .addOnSuccessListener { documents ->
                        if (!documents.isEmpty()) {
                            documents.documents[0].reference.delete()
                                .addOnSuccessListener {
                                    progressDialog.dismiss()
                                    showSuccessDialog("Запись отменена")
                                    loadTrainings()
                                }
                                .addOnFailureListener { e ->
                                    progressDialog.dismiss()
                                    showErrorDialog("Ошибка отмены: ${e.message}")
                                }
                        } else {
                            progressDialog.dismiss()
                            showErrorDialog("Запись не найдена")
                        }
                    }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                showErrorDialog("Ошибка отмены: ${e.message}")
            }
    }

    private fun showSuccessDialog(message: String) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Успешно")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showErrorDialog(message: String) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Ошибка")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume - обновление данных")
        // Обновляем данные при возвращении на экран
        loadTrainings()
    }
}