package com.project.myinnovation

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.project.myinnovation.databinding.ActivityMainBinding
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var currentLanguage: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply locale before super.onCreate
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        currentLanguage = sharedPref.getString("USER_LANGUAGE", "en")
        applyLocale(currentLanguage ?: "en")

        super.onCreate(savedInstanceState)
        
        val profession = sharedPref.getString("USER_PROFESSION", null)
        val name = sharedPref.getString("USER_NAME", "User")
        
        if (profession == null) {
            val intent = Intent(this, ProfileActivity::class.java)
            intent.putExtra("FIRST_TIME", true)
            startActivity(intent)
            finish()
            return
        }
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greetingRes = when (hour) {
            in 5..11 -> R.string.user_greeting
            in 12..16 -> R.string.good_afternoon
            in 17..20 -> R.string.good_evening
            else -> R.string.good_night
        }
        binding.tvUserGreeting.text = getString(greetingRes, name)

        updateVisibilityBasedOnProfession(profession)
        setupClickListeners()
    }

    private fun updateVisibilityBasedOnProfession(profession: String) {
        val isAll = profession == "ALL"

        // Mess Booking
        binding.cardSlotBooking.visibility = if (isAll || profession == "STUDENT" || profession == "TEACHER") View.VISIBLE else View.GONE
        
        // AI Utilities
        binding.cardNetworkMonitor.visibility = if (isAll || profession == "EMPLOYEE" || profession == "ORGANIZATION") View.VISIBLE else View.GONE
        binding.cardSoilAnalysis.visibility = if (isAll || profession == "FARMER" || profession == "VILLAGE") View.VISIBLE else View.GONE
        binding.cardSmartLighting.visibility = if (isAll || profession == "TEACHER") View.VISIBLE else View.GONE
        binding.cardHealthAssistant.visibility = if (isAll || profession == "EMPLOYEE" || profession == "STUDENT") View.VISIBLE else View.GONE
        
        // Quick Actions
        binding.cardComplaints.visibility = if (isAll || profession == "VILLAGE" || profession == "URBAN" || profession == "STUDENT") View.VISIBLE else View.GONE
        binding.cardLocationDetails.visibility = if (isAll || profession == "VILLAGE" || profession == "URBAN" || profession == "FARMER") View.VISIBLE else View.GONE
        binding.cardSolarEstimation.visibility = if (isAll || profession == "URBAN" || profession == "FARMER" || profession == "ORGANIZATION") View.VISIBLE else View.GONE

        // Hide Quick Actions header if no quick actions visible
        val quickActionsVisible = isAll || binding.cardComplaints.visibility == View.VISIBLE ||
                binding.cardLocationDetails.visibility == View.VISIBLE ||
                binding.cardSolarEstimation.visibility == View.VISIBLE

        binding.tvQuickActionsLabel.visibility = if (quickActionsVisible) View.VISIBLE else View.GONE
        binding.containerQuickActions.visibility = if (quickActionsVisible) View.VISIBLE else View.GONE

        // Hide AI header if no AI features visible
        val aiVisible = isAll || binding.cardNetworkMonitor.visibility == View.VISIBLE ||
                        binding.cardSoilAnalysis.visibility == View.VISIBLE || 
                        binding.cardSmartLighting.visibility == View.VISIBLE || 
                        binding.cardHealthAssistant.visibility == View.VISIBLE
        
        binding.tvAiUtilitiesLabel.visibility = if (aiVisible) View.VISIBLE else View.GONE
        binding.scrollAiUtilities.visibility = if (aiVisible) View.VISIBLE else View.GONE
    }

    override fun onResume() {
        super.onResume()
        
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val lang = sharedPref.getString("USER_LANGUAGE", "en")
        
        // If language was changed in ProfileActivity, recreate MainActivity
        if (lang != currentLanguage) {
            recreate()
            return
        }

        if (!::binding.isInitialized) return

        val profession = sharedPref.getString("USER_PROFESSION", null)
        if (profession != null) {
            updateVisibilityBasedOnProfession(profession)
        }
        
        updateMessSlotStatus()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_profile -> {
                val intent = Intent(this, ProfileActivity::class.java)
                startActivity(intent)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun updateMessSlotStatus() {
        val prefs = getSharedPreferences("MessPrefs", MODE_PRIVATE)
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val todayStr = sdf.format(Date())
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val tomorrowStr = sdf.format(calendar.time)

        val meals = listOf(
            getString(R.string.breakfast_label) to getString(R.string.breakfast_prefix),
            getString(R.string.lunch_label) to getString(R.string.lunch_prefix),
            getString(R.string.dinner_label) to getString(R.string.dinner_prefix)
        )

        fun getDayStatus(dateStr: String): String {
            val bookedMeals = meals.filter { (mealName, _) ->
                // Note: The key in SharedPreferences remains in English to ensure data consistency
                // during language switches.
                val englishMealName = when(mealName) {
                    getString(R.string.breakfast_label) -> "Breakfast"
                    getString(R.string.lunch_label) -> "Lunch"
                    else -> "Dinner"
                }
                prefs.getString("booking_$dateStr#$englishMealName", null) != null
            }
            
            if (bookedMeals.isEmpty()) return getString(R.string.not_booked)
            
            return bookedMeals.joinToString(", ") { (mealName, prefix) ->
                val englishMealName = when(mealName) {
                    getString(R.string.breakfast_label) -> "Breakfast"
                    getString(R.string.lunch_label) -> "Lunch"
                    else -> "Dinner"
                }
                val bookingKey = "$dateStr#$englishMealName"
                val value = prefs.getString("booking_$bookingKey", "") ?: ""
                val slot = value.split("|").getOrElse(0) { "" }.take(5)
                getString(R.string.meal_status_short, prefix, slot)
            }
        }

        binding.tvTodayStatus.text = getString(R.string.today_label, getDayStatus(todayStr))
        binding.tvTomorrowStatus.text = getString(R.string.tomorrow_label, getDayStatus(tomorrowStr))

        val hasAnyBookingToday = meals.any { prefs.getString("booking_$todayStr#$it", null) != null }
        val hasAnyBookingTomorrow = meals.any { prefs.getString("booking_$tomorrowStr#$it", null) != null }

        // Use high contrast colors for the Hub blue card
        binding.tvTodayStatus.setTextColor(if (hasAnyBookingToday) getColor(android.R.color.white) else Color.parseColor("#B0FFFFFF"))
        binding.tvTomorrowStatus.setTextColor(if (hasAnyBookingTomorrow) getColor(android.R.color.white) else Color.parseColor("#B0FFFFFF"))
    }

    private fun setupClickListeners() {
        binding.cardSlotBooking.setOnClickListener {
            val intent = Intent(this, MessBookingActivity::class.java)
            startActivity(intent)
        }

        binding.cardLocationDetails.setOnClickListener {
            val intent = Intent(this, LocationDetailsActivity::class.java)
            startActivity(intent)
        }

        binding.cardComplaints.setOnClickListener {
            val intent = Intent(this, ComplaintRegistrationActivity::class.java)
            startActivity(intent)
        }

        binding.cardSolarEstimation.setOnClickListener {
            val intent = Intent(this, SolarEstimatorActivity::class.java)
            startActivity(intent)
        }

        binding.cardNetworkMonitor.setOnClickListener {
            val intent = Intent(this, AIFeatureDetailActivity::class.java)
            intent.putExtra("FEATURE_TYPE", "NETWORK")
            startActivity(intent)
        }

        binding.cardSoilAnalysis.setOnClickListener {
            val intent = Intent(this, AIFeatureDetailActivity::class.java)
            intent.putExtra("FEATURE_TYPE", "SOIL")
            startActivity(intent)
        }

        binding.cardSmartLighting.setOnClickListener {
            val intent = Intent(this, AIFeatureDetailActivity::class.java)
            intent.putExtra("FEATURE_TYPE", "LIGHTING")
            startActivity(intent)
        }

        binding.cardHealthAssistant.setOnClickListener {
            val intent = Intent(this, AIFeatureDetailActivity::class.java)
            intent.putExtra("FEATURE_TYPE", "HEALTH")
            startActivity(intent)
        }
    }

    private fun applyLocale(langCode: String) {
        val locale = Locale(langCode)
        Locale.setDefault(locale)
        val config = Configuration()
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}
