package com.example.gym


import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import android.widget.CheckBox

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    // Views
    private lateinit var firstNameEditText: TextInputEditText
    private lateinit var lastNameEditText: TextInputEditText
    private lateinit var emailEditText: TextInputEditText
    private lateinit var phoneEditText: TextInputEditText
    private lateinit var passwordEditText: TextInputEditText
    private lateinit var confirmPasswordEditText: TextInputEditText
    private lateinit var registerButton: MaterialButton
    private lateinit var loginButton: android.widget.TextView
    private lateinit var backButton: android.widget.ImageView
    private lateinit var termsCheckbox: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register) // Убедитесь, что у вас есть этот layout файл

        // Инициализация Firebase Auth
        auth = FirebaseAuth.getInstance()

        // Инициализация views
        initViews()
        setupClickListeners()
    }

    private fun initViews() {
        firstNameEditText = findViewById(R.id.firstNameEditText)
        lastNameEditText = findViewById(R.id.lastNameEditText)
        emailEditText = findViewById(R.id.emailEditText)
        phoneEditText = findViewById(R.id.phoneEditText)
        passwordEditText = findViewById(R.id.passwordEditText)
        confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText)

        registerButton = findViewById(R.id.registerButton)
        loginButton = findViewById(R.id.loginButton)
        backButton = findViewById(R.id.backButton)
        termsCheckbox = findViewById(R.id.termsCheckbox)
    }

    private fun setupClickListeners() {
        // Кнопка регистрации
        registerButton.setOnClickListener {
            val firstName = firstNameEditText.text.toString().trim()
            val lastName = lastNameEditText.text.toString().trim()
            val email = emailEditText.text.toString().trim()
            val phone = phoneEditText.text.toString().trim()
            val password = passwordEditText.text.toString().trim()
            val confirmPassword = confirmPasswordEditText.text.toString().trim()

            if (validateInputs(firstName, lastName, email, phone, password, confirmPassword)) {
                registerUser(firstName, lastName, email, phone, password)
            }
        }

        // Переход ко входу
        loginButton.setOnClickListener {
            finish() // Возврат к экрану входа
        }

        // Кнопка назад
        backButton.setOnClickListener {
            finish()
        }
    }

    private fun validateInputs(
        firstName: String,
        lastName: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String
    ): Boolean {
        var isValid = true

        // Валидация имени
        if (TextUtils.isEmpty(firstName)) {
            firstNameEditText.error = "Введите имя"
            isValid = false
        } else {
            firstNameEditText.error = null
        }

        // Валидация фамилии
        if (TextUtils.isEmpty(lastName)) {
            lastNameEditText.error = "Введите фамилию"
            isValid = false
        } else {
            lastNameEditText.error = null
        }

        // Валидация email
        if (TextUtils.isEmpty(email)) {
            emailEditText.error = "Введите email"
            isValid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.error = "Введите корректный email"
            isValid = false
        } else {
            emailEditText.error = null
        }

        // Валидация телефона
        if (TextUtils.isEmpty(phone)) {
            phoneEditText.error = "Введите номер телефона"
            isValid = false
        } else {
            // Базовая валидация телефона (можно настроить под ваш формат)
            val phonePattern = Regex("^[+]?[0-9]{10,15}\$")
            if (!phonePattern.matches(phone)) {
                phoneEditText.error = "Введите корректный номер телефона"
                isValid = false
            } else {
                phoneEditText.error = null
            }
        }

        // Валидация пароля
        if (TextUtils.isEmpty(password)) {
            passwordEditText.error = "Введите пароль"
            isValid = false
        } else if (password.length < 8) {
            passwordEditText.error = "Пароль должен быть минимум 8 символов"
            isValid = false
        } else {
            passwordEditText.error = null
        }

        // Подтверждение пароля
        if (TextUtils.isEmpty(confirmPassword)) {
            confirmPasswordEditText.error = "Подтвердите пароль"
            isValid = false
        } else if (password != confirmPassword) {
            confirmPasswordEditText.error = "Пароли не совпадают"
            isValid = false
        } else {
            confirmPasswordEditText.error = null
        }

        // Проверка чекбокса
        if (!termsCheckbox.isChecked) {
            Toast.makeText(this, "Примите условия пользования", Toast.LENGTH_SHORT).show()
            isValid = false
        }

        return isValid
    }

    private fun registerUser(
        firstName: String,
        lastName: String,
        email: String,
        phone: String,
        password: String
    ) {
        registerButton.isEnabled = false
        registerButton.text = "Регистрация..."

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                registerButton.isEnabled = true
                registerButton.text = "Создать аккаунт"

                if (task.isSuccessful) {
                    // Регистрация успешна
                    val user = auth.currentUser

                    // Обновление профиля пользователя с именем и фамилией
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName("$firstName $lastName")
                        .build()

                    user?.updateProfile(profileUpdates)
                        ?.addOnCompleteListener { profileTask ->
                            if (profileTask.isSuccessful) {
                                // Отправка email подтверждения
                                sendEmailVerification(user)

                                // Здесь можно сохранить телефон в дополнительной базе данных
                                // saveUserData(user.uid, firstName, lastName, email, phone)

                                showSuccessDialog()
                            } else {
                                Toast.makeText(
                                    this,
                                    "Ошибка обновления профиля: ${profileTask.exception?.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                } else {
                    // Ошибка регистрации
                    val errorMessage = getErrorMessage(task.exception?.message)
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun getErrorMessage(error: String?): String {
        return when (error) {
            "The email address is already in use by another account." ->
                "Email уже используется другим аккаунтом"
            "The email address is badly formatted." ->
                "Некорректный формат email"
            "The given password is invalid. [ Password should be at least 6 characters ]" ->
                "Пароль должен быть минимум 6 символов"
            else -> "Ошибка регистрации: $error"
        }
    }

    private fun sendEmailVerification(user: com.google.firebase.auth.FirebaseUser) {
        user.sendEmailVerification()
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    Toast.makeText(
                        this,
                        "Ошибка отправки email подтверждения: ${task.exception?.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
    }

    private fun showSuccessDialog() {
        // Показываем диалог с подтверждением регистрации
        android.app.AlertDialog.Builder(this)
            .setTitle("Регистрация успешна!")
            .setMessage("На вашу почту отправлено письмо с подтверждением. Пожалуйста, подтвердите email для полного доступа к аккаунту.")
            .setPositiveButton("ОК") { dialog, which ->
                // Возвращаемся на экран входа
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                startActivity(intent)
                finish()
            }
            .setCancelable(false)
            .show()
    }
}