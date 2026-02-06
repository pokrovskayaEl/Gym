package com.example.gym

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QRCodeActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var qrCodeImageView: ImageView
    private lateinit var backButton: ImageButton
    private lateinit var shareButton: Button
    private lateinit var userInfoTextView: TextView
    private var qrBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qrcode)

        // Устанавливаем прозрачный статус бар
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = Color.TRANSPARENT

        // Инициализация Firebase
        auth = FirebaseAuth.getInstance()

        // Находим элементы по ID
        initViews()

        // Генерируем QR-код
        generateQRCode()

        // Назначаем обработчики
        setupClickListeners()
    }

    private fun initViews() {
        qrCodeImageView = findViewById(R.id.qrCodeImageView)
        backButton = findViewById(R.id.backButton)
        shareButton = findViewById(R.id.shareButton)
        userInfoTextView = findViewById(R.id.userInfoTextView)
    }

    private fun setupClickListeners() {
        backButton.setOnClickListener {
            finish()
        }

        shareButton.setOnClickListener {
            shareQRCode()
        }
    }

    private fun generateQRCode() {
        val currentUser = auth.currentUser

        if (currentUser == null) {
            Toast.makeText(this, "Пользователь не авторизован", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Получаем данные пользователя
        val userName = currentUser.displayName ?: "Пользователь"
        val userEmail = currentUser.email ?: "Не указан"
        val date = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date())

        // Формируем текст для QR-кода
        val qrText = """
            GOLDEN GYM
            ----------
            Имя: $userName
            Email: $userEmail
            Дата: $date
            ----------
            Действителен 30 дней
        """.trimIndent()

        // Показываем приветствие
        val firstName = userName.split(" ").firstOrNull() ?: "Пользователь"
        userInfoTextView.text = "Добро пожаловать, $firstName!"

        // Генерируем QR-код
        qrBitmap = createQRCodeBitmap(qrText)
        qrCodeImageView.setImageBitmap(qrBitmap)
    }

    private fun createQRCodeBitmap(content: String): Bitmap {
        return try {
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, 512, 512)

            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)

            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            // Создаем QR-код с ошибкой
            Bitmap.createBitmap(512, 512, Bitmap.Config.RGB_565).apply {
                eraseColor(Color.WHITE)
            }
        }
    }

    private fun shareQRCode() {
        qrBitmap?.let { bitmap ->
            try {
                // Сохраняем во временный файл
                val cachePath = File(externalCacheDir, "qr_images")
                if (!cachePath.exists()) {
                    cachePath.mkdirs()
                }

                val file = File(cachePath, "goldengym_qr_${System.currentTimeMillis()}.png")
                val stream = FileOutputStream(file)
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.flush()
                stream.close()

                // Получаем URI через FileProvider
                val uri = FileProvider.getUriForFile(
                    this,
                    "${packageName}.provider",
                    file
                )

                // Создаем Intent для расшаривания
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Мой QR-код из приложения GoldenGym\nПокажите этот код на ресепшене"
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                // Показываем диалог выбора приложения
                startActivity(Intent.createChooser(shareIntent, "Поделиться QR-кодом"))

            } catch (e: Exception) {
                Toast.makeText(this, "Ошибка: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }
    }
}