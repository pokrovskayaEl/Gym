package com.example.gym

import android.app.ProgressDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import java.text.SimpleDateFormat
import java.util.*

class ProfInfoActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private lateinit var storageRef: StorageReference

    // Views
    private lateinit var backButton: ImageButton
    private lateinit var profileImageView: de.hdodenhof.circleimageview.CircleImageView
    private lateinit var changePhotoText: TextView
    private lateinit var nameEditText: TextInputEditText
    private lateinit var emailEditText: TextInputEditText
    private lateinit var phoneEditText: TextInputEditText
    private lateinit var saveButton: Button
    private lateinit var changePasswordText: TextView
    private lateinit var registrationDateText: TextView
    private lateinit var statusText: TextView

    private val PICK_IMAGE_REQUEST = 1
    private var imageUri: Uri? = null
    private var userDocumentId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_prof_info)

        // Инициализация Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()
        storageRef = storage.reference

        // Инициализация Views
        initViews()

        // Загружаем данные пользователя
        loadUserData()

        // Настраиваем обработчики
        setupListeners()
    }

    private fun initViews() {
        backButton = findViewById(R.id.backButton)
        profileImageView = findViewById(R.id.profileImageView)
        changePhotoText = findViewById(R.id.changePhotoText)
        nameEditText = findViewById(R.id.nameEditText)
        emailEditText = findViewById(R.id.emailEditText)
        phoneEditText = findViewById(R.id.phoneEditText)
        saveButton = findViewById(R.id.saveButton)
        changePasswordText = findViewById(R.id.changePasswordText)
        registrationDateText = findViewById(R.id.registrationDateText)
        statusText = findViewById(R.id.statusText)
    }

    private fun loadUserData() {
        val currentUser = auth.currentUser

        if (currentUser != null) {
            // Основная информация из Firebase
            nameEditText.setText(currentUser.displayName ?: "")
            emailEditText.setText(currentUser.email ?: "")

            // Проверяем верификацию email
            if (currentUser.isEmailVerified) {
                statusText.text = "Активный"
                statusText.setTextColor(ContextCompat.getColor(this, R.color.green))
            } else {
                statusText.text = "Требуется подтверждение"
                statusText.setTextColor(ContextCompat.getColor(this, R.color.red))
            }

            // Загружаем аватар, если есть
            currentUser.photoUrl?.let { photoUrl ->
                Glide.with(this)
                    .load(photoUrl)
                    .placeholder(R.drawable.ic_profile_placeholder)
                    .into(profileImageView)
            }

            // Дата регистрации
            val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val creationTimestamp = currentUser.metadata?.creationTimestamp ?: System.currentTimeMillis()
            registrationDateText.text = dateFormat.format(Date(creationTimestamp))

            // Загружаем дополнительные данные из Firestore
            loadAdditionalUserData(currentUser.uid)
        } else {
            Toast.makeText(this, "Пользователь не авторизован", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun loadAdditionalUserData(userId: String) {
        firestore.collection("users")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    val document = documents.documents[0]
                    userDocumentId = document.id

                    // Загружаем телефон
                    document.getString("phone")?.let { phone ->
                        phoneEditText.setText(phone)
                    }
                } else {
                    // Создаем новый документ для пользователя
                    createUserDocument(userId)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Ошибка загрузки данных: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun createUserDocument(userId: String) {
        val userData = hashMapOf(
            "userId" to userId,
            "phone" to "",
            "createdAt" to com.google.firebase.Timestamp.now()
        )

        firestore.collection("users")
            .add(userData)
            .addOnSuccessListener { documentReference ->
                userDocumentId = documentReference.id
                Toast.makeText(this, "Профиль создан", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Ошибка создания профиля: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupListeners() {
        // Кнопка назад
        backButton.setOnClickListener {
            finish()
        }

        // Смена фото профиля
        changePhotoText.setOnClickListener {
            openImagePicker()
        }

        profileImageView.setOnClickListener {
            openImagePicker()
        }

        // Сохранение изменений
        saveButton.setOnClickListener {
            saveUserData()
        }

        // Смена пароля
        changePasswordText.setOnClickListener {
            showChangePasswordDialog()
        }
    }

    private fun openImagePicker() {
        val intent = Intent().apply {
            type = "image/*"
            action = Intent.ACTION_GET_CONTENT
        }
        startActivityForResult(Intent.createChooser(intent, "Выберите фото"), PICK_IMAGE_REQUEST)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.data != null) {
            imageUri = data.data
            Glide.with(this)
                .load(imageUri)
                .placeholder(R.drawable.ic_profile_placeholder)
                .into(profileImageView)

            // Автоматически загружаем фото в Firebase Storage
            uploadImageToFirebase()
        }
    }

    private fun uploadImageToFirebase() {
        imageUri?.let { uri ->
            val currentUser = auth.currentUser
            currentUser?.let { user ->
                // Показываем прогресс
                val progressDialog = ProgressDialog(this).apply {
                    setMessage("Загрузка фото...")
                    setCancelable(false)
                    show()
                }

                val imageRef = storageRef.child("profile_images/${user.uid}.jpg")

                imageRef.putFile(uri)
                    .addOnSuccessListener { taskSnapshot ->
                        // Получаем URL загруженного изображения
                        imageRef.downloadUrl.addOnSuccessListener { downloadUri ->
                            // Обновляем фото в профиле пользователя
                            val profileUpdates = UserProfileChangeRequest.Builder()
                                .setPhotoUri(downloadUri)
                                .build()

                            user.updateProfile(profileUpdates)
                                .addOnCompleteListener { task ->
                                    progressDialog.dismiss()
                                    if (task.isSuccessful) {
                                        Toast.makeText(this, "Фото профиля обновлено", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(this, "Ошибка обновления фото", Toast.LENGTH_SHORT).show()
                                    }
                                }
                        }
                    }
                    .addOnFailureListener { e ->
                        progressDialog.dismiss()
                        Toast.makeText(this, "Ошибка загрузки фото: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    private fun saveUserData() {
        val currentUser = auth.currentUser ?: return

        val name = nameEditText.text.toString().trim()
        val phone = phoneEditText.text.toString().trim()

        // Валидация
        if (TextUtils.isEmpty(name)) {
            nameEditText.error = "Введите имя"
            return
        }

        if (!TextUtils.isEmpty(phone) && !isValidPhone(phone)) {
            phoneEditText.error = "Введите корректный номер телефона"
            return
        }

        // Показываем прогресс
        val progressDialog = ProgressDialog(this).apply {
            setMessage("Сохранение...")
            setCancelable(false)
            show()
        }

        // Обновляем имя в Firebase Auth
        val profileUpdates = UserProfileChangeRequest.Builder()
            .setDisplayName(name)
            .build()

        currentUser.updateProfile(profileUpdates)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    // Сохраняем телефон в Firestore
                    saveAdditionalData(currentUser.uid, phone, progressDialog)
                } else {
                    progressDialog.dismiss()
                    Toast.makeText(this, "Ошибка обновления имени: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun isValidPhone(phone: String): Boolean {
        val phonePattern = Regex("^[+]?[0-9]{10,15}\$")
        return phonePattern.matches(phone)
    }

    private fun saveAdditionalData(userId: String, phone: String, progressDialog: ProgressDialog) {
        val userData = hashMapOf<String, Any>(
            "phone" to phone,
            "updatedAt" to com.google.firebase.Timestamp.now()
        )

        if (userDocumentId != null) {
            // Обновляем существующий документ
            firestore.collection("users").document(userDocumentId!!)
                .update(userData)
                .addOnSuccessListener {
                    progressDialog.dismiss()
                    Toast.makeText(this, "Данные сохранены", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    progressDialog.dismiss()
                    Toast.makeText(this, "Ошибка сохранения данных: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } else {
            // Создаем новый документ
            userData["userId"] = userId
            userData["createdAt"] = com.google.firebase.Timestamp.now()

            firestore.collection("users")
                .add(userData)
                .addOnSuccessListener { documentReference ->
                    userDocumentId = documentReference.id
                    progressDialog.dismiss()
                    Toast.makeText(this, "Данные сохранены", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    progressDialog.dismiss()
                    Toast.makeText(this, "Ошибка сохранения данных: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun showChangePasswordDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_change_password, null)

        val oldPasswordEditText = dialogView.findViewById<EditText>(R.id.oldPasswordEditText)
        val newPasswordEditText = dialogView.findViewById<EditText>(R.id.newPasswordEditText)
        val confirmPasswordEditText = dialogView.findViewById<EditText>(R.id.confirmPasswordEditText)

        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Смена пароля")
            .setView(dialogView)
            .setPositiveButton("Сменить") { _, _ ->
                val oldPassword = oldPasswordEditText.text.toString()
                val newPassword = newPasswordEditText.text.toString()
                val confirmPassword = confirmPasswordEditText.text.toString()

                changePassword(oldPassword, newPassword, confirmPassword)
            }
            .setNegativeButton("Отмена", null)
            .create()

        dialog.show()
    }

    private fun changePassword(oldPassword: String, newPassword: String, confirmPassword: String) {
        // Валидация
        if (TextUtils.isEmpty(oldPassword)) {
            Toast.makeText(this, "Введите старый пароль", Toast.LENGTH_SHORT).show()
            return
        }

        if (TextUtils.isEmpty(newPassword)) {
            Toast.makeText(this, "Введите новый пароль", Toast.LENGTH_SHORT).show()
            return
        }

        if (newPassword.length < 6) {
            Toast.makeText(this, "Пароль должен быть не менее 6 символов", Toast.LENGTH_SHORT).show()
            return
        }

        if (newPassword != confirmPassword) {
            Toast.makeText(this, "Пароли не совпадают", Toast.LENGTH_SHORT).show()
            return
        }

        val currentUser = auth.currentUser
        val email = currentUser?.email

        if (email != null) {
            val progressDialog = ProgressDialog(this).apply {
                setMessage("Смена пароля...")
                setCancelable(false)
                show()
            }

            // Переаутентификация пользователя
            val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(email, oldPassword)

            currentUser.reauthenticate(credential)
                .addOnSuccessListener {
                    // Смена пароля после успешной аутентификации
                    currentUser.updatePassword(newPassword)
                        .addOnCompleteListener { task ->
                            progressDialog.dismiss()
                            if (task.isSuccessful) {
                                Toast.makeText(this, "Пароль успешно изменен", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(this, "Ошибка: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                }
                .addOnFailureListener { e ->
                    progressDialog.dismiss()
                    Toast.makeText(this, "Неверный старый пароль", Toast.LENGTH_SHORT).show()
                }
        }
    }
}