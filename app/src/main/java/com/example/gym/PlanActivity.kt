package com.example.gym

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.firebase.firestore.FirebaseFirestore

class PlanActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val trainingsCollection = db.collection("train")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_plan)


            val mainBtn = findViewById<Button>(R.id.traningBtn)
            val chatBtn = findViewById<Button>(R.id.chatBtn)
            val planBtn = findViewById<Button>(R.id.planBtn)
            val profileBtn = findViewById<Button>(R.id.profileBtn)
            mainBtn.setOnClickListener {
                val intent = Intent(this, MainActivity::class.java)
                startActivity(intent)
                finish()
            }

            chatBtn.setOnClickListener {
                val intent = Intent(this, ChatsActivity::class.java)
                startActivity(intent)
                finish()
            }

            planBtn.setOnClickListener {
                val intent = Intent(this, PlanActivity::class.java)
                startActivity(intent)
                finish()
            }

            profileBtn.setOnClickListener {
                val intent = Intent(this, ProfileActivity::class.java)
                startActivity(intent)
                finish()
            }
        }}
