package com.project.myinnovation

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.project.myinnovation.databinding.ActivityProfileBinding
import java.util.*

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentLang = sharedPref.getString("USER_LANGUAGE", "en")
        setLocale(currentLang ?: "en")

        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val currentProf = sharedPref.getString("USER_PROFESSION", null)
        val currentName = sharedPref.getString("USER_NAME", "")

        val isRegistered = currentProf != null

        if (isRegistered) {
            binding.tvTitle.text = getString(R.string.profile_settings_title)
            binding.etName.setText(currentName)
            binding.etName.isEnabled = false
            binding.tilName.alpha = 0.7f
            binding.rgProfessions.isEnabled = false
            for (i in 0 until binding.rgProfessions.childCount) {
                binding.rgProfessions.getChildAt(i).isEnabled = false
            }
            binding.tvProfPrompt.text = getString(R.string.profession_locked_msg)
            binding.btnSaveProfile.text = getString(R.string.update_language_btn)
            binding.btnResetProfile.visibility = android.view.View.VISIBLE
            binding.tvLoginLink.visibility = android.view.View.GONE

            when (currentProf) {
                "TEACHER" -> binding.rbTeacher.isChecked = true
                "STUDENT" -> binding.rbStudent.isChecked = true
                "FARMER" -> binding.rbFarmer.isChecked = true
                "VILLAGE" -> binding.rbVillage.isChecked = true
                "URBAN" -> binding.rbUrban.isChecked = true
                "EMPLOYEE" -> binding.rbEmployee.isChecked = true
                "ORGANIZATION" -> binding.rbOrg.isChecked = true
                "ALL" -> binding.rbAll.isChecked = true
            }
        } else {
            binding.tvTitle.text = getString(R.string.select_profession)
            binding.btnSaveProfile.text = getString(R.string.save_profile)
            binding.tvLoginLink.visibility = android.view.View.VISIBLE
        }

        // Set current language
        when (currentLang) {
            "hi" -> binding.rbHindi.isChecked = true
            "te" -> binding.rbTelugu.isChecked = true
            else -> binding.rbEnglish.isChecked = true
        }

        // Automatic Language Switch
        binding.rgLanguages.setOnCheckedChangeListener { _, checkedId ->
            val langCode = when (checkedId) {
                R.id.rb_hindi -> "hi"
                R.id.rb_telugu -> "te"
                else -> "en"
            }
            
            // Save immediately
            sharedPref.edit().putString("USER_LANGUAGE", langCode).apply()
            
            // Apply locale and restart activity to reflect changes
            setLocale(langCode)
            
            // To refresh all UI elements with the new language
            val intent = Intent(this, ProfileActivity::class.java)
            intent.putExtra("FIRST_TIME", getIntent().getBooleanExtra("FIRST_TIME", false))
            startActivity(intent)
            finish()
            overridePendingTransition(0, 0)
        }

        binding.tvLoginLink.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        binding.btnResetProfile.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.reset_confirm_title)
                .setMessage(R.string.reset_confirm_msg)
                .setPositiveButton(R.string.yes_reset) { _, _ ->
                    // Clear all user preferences
                    sharedPref.edit().clear().apply()
                    // Clear mess bookings too
                    getSharedPreferences("MessPrefs", Context.MODE_PRIVATE).edit().clear().apply()
                    
                    Toast.makeText(this, "Profile reset. Please register again.", Toast.LENGTH_SHORT).show()
                    
                    val intent = Intent(this, ProfileActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        binding.btnSaveProfile.setOnClickListener {
            if (isRegistered) {
                // Only language is already saved by the radio group listener
                Toast.makeText(this, getString(R.string.language_updated_toast), Toast.LENGTH_SHORT).show()
                finish()
                return@setOnClickListener
            }

            val name = binding.etName.text.toString().trim()
            if (name.isEmpty()) {
                binding.tilName.error = getString(R.string.enter_name_error)
                return@setOnClickListener
            }
            binding.tilName.error = null

            val selectedId = binding.rgProfessions.checkedRadioButtonId
            if (selectedId == -1) {
                Toast.makeText(this, getString(R.string.select_profession_error), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val profession = when (selectedId) {
                R.id.rb_teacher -> "TEACHER"
                R.id.rb_student -> "STUDENT"
                R.id.rb_farmer -> "FARMER"
                R.id.rb_village -> "VILLAGE"
                R.id.rb_urban -> "URBAN"
                R.id.rb_employee -> "EMPLOYEE"
                R.id.rb_org -> "ORGANIZATION"
                R.id.rb_all -> "ALL"
                else -> "UNKNOWN"
            }

            val langCode = when (binding.rgLanguages.checkedRadioButtonId) {
                R.id.rb_hindi -> "hi"
                R.id.rb_telugu -> "te"
                else -> "en"
            }

            with(sharedPref.edit()) {
                putString("USER_NAME", name)
                putString("USER_PROFESSION", profession)
                putString("USER_LANGUAGE", langCode)
                apply()
            }

            Toast.makeText(this, getString(R.string.profile_saved_toast), Toast.LENGTH_SHORT).show()
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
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
