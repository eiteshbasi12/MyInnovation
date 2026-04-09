package com.project.myinnovation

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.project.myinnovation.databinding.ActivityProfileBinding

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentProf = sharedPref.getString("USER_PROFESSION", null)
        val currentName = sharedPref.getString("USER_NAME", "")

        // Pre-fill if editing
        if (currentProf != null) {
            binding.etName.setText(currentName)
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
        }

        binding.tvLoginLink.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        binding.btnSaveProfile.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            if (name.isEmpty()) {
                binding.tilName.error = getString(R.string.enter_name_error)
                return@setOnClickListener
            }
            binding.tilName.error = null

            val selectedId = binding.rgProfessions.checkedRadioButtonId
            if (selectedId == -1) {
                Toast.makeText(this, "Please select a profession", Toast.LENGTH_SHORT).show()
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

            with(sharedPref.edit()) {
                putString("USER_NAME", name)
                putString("USER_PROFESSION", profession)
                apply()
            }

            Toast.makeText(this, "Profile Saved!", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}
