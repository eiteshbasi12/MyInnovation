package com.project.myinnovation

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.project.myinnovation.databinding.ActivityLoginBinding
import java.util.*

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentLang = sharedPref.getString("USER_LANGUAGE", "en")
        setLocale(currentLang ?: "en")

        super.onCreate(savedInstanceState)
        
        val savedName = sharedPref.getString("USER_NAME", null)

        // If no user is registered, go to Profile (Register) Activity
        if (savedName == null) {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener {
            val enteredName = binding.etLoginName.text.toString().trim()
            if (enteredName.isEmpty()) {
                binding.tilLoginName.error = getString(R.string.enter_name_error)
                return@setOnClickListener
            }

            if (enteredName.equals(savedName, ignoreCase = true)) {
                Toast.makeText(this, "Welcome back, $savedName!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                binding.tilLoginName.error = "User not found. Please check the name or register."
            }
        }

        binding.tvRegisterLink.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }

    private fun setLocale(langCode: String) {
        val locale = Locale(langCode)
        Locale.setDefault(locale)
        val config = Configuration()
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}
