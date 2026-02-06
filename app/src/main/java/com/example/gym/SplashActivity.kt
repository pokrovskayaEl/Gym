package com.example.gym

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.example.gym.MainActivity
import com.example.gym.R
import kotlinx.coroutines.* // Если используете корутины

class SplashActivity : AppCompatActivity() {

    // Время показа splash screen в миллисекундах
    private val SPLASH_DELAY: Long = 2000

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Способ 1: Использование Handler
        Handler(Looper.getMainLooper()).postDelayed({
            startMainActivity()
        }, SPLASH_DELAY)

        // Способ 2: Использование корутин (требует зависимости)
        // lifecycleScope.launch {
        //     delay(SPLASH_DELAY)
        //     startMainActivity()
        // }
    }

    private fun startMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish() // Закрываем SplashActivity чтобы нельзя было вернуться назад
    }


}