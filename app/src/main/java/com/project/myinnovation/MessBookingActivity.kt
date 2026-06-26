package com.project.myinnovation

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import com.project.myinnovation.databinding.ActivityMessBookingBinding
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.text.SimpleDateFormat
import java.util.*

class MessBookingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMessBookingBinding
    private var selectedDate: String = ""
    private var selectedMess: String = "Mess 1"
    private var selectedMeal: String = "Breakfast"
    
    private lateinit var todayStr: String
    private lateinit var tomorrowStr: String
    
    // Key: "Date#MealType" (e.g., "09/04/2024#Lunch"), Value: Pair(Slot, Mess)
    private val activeBookings = mutableMapOf<String, Pair<String, String>>()

    // Mock data for availability (Key: "Mess#Date#TimeSlot", Value: Seats)
    private val slotAvailability = mutableMapOf<String, Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMessBookingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.mess_reservation_title)
        
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val calendar = Calendar.getInstance()
        todayStr = sdf.format(calendar.time)
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        tomorrowStr = sdf.format(calendar.time)
        
        selectedDate = todayStr

        // 1. Load all active bookings from SharedPreferences
        loadAllBookings()

        // 2. Setup Date Selection Chips
        binding.chipToday.text = getString(R.string.today_chip, todayStr.take(5))
        binding.chipTomorrow.text = getString(R.string.tomorrow_chip, tomorrowStr.take(5))

        binding.chipGroupDate.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                selectedDate = if (checkedIds.contains(R.id.chip_today)) todayStr else tomorrowStr
                updateUIState()
            }
        }

        binding.chipGroupMeal.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val chip = findViewById<Chip>(checkedIds[0])
                selectedMeal = chip.text.toString()
                updateUIState()
            }
        }

        binding.chipGroupMess.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val chip = findViewById<Chip>(checkedIds[0])
                val newMess = chip.text.toString()
                if (newMess != selectedMess) {
                    selectedMess = newMess
                    refreshSlots()
                }
            }
        }

        binding.btnBookSlot.setOnClickListener {
            val selectedChipId = binding.chipGroupSlots.checkedChipId
            if (selectedChipId != -1) {
                val chip = findViewById<Chip>(selectedChipId)
                val timeSlot = chip.tag as String
                bookSlot(timeSlot)
            } else {
                Snackbar.make(binding.root, getString(R.string.select_slot_warning), Snackbar.LENGTH_SHORT).show()
            }
        }

        binding.btnCancelBooking.setOnClickListener {
            cancelBookingForSelectedDate()
        }

        binding.btnBookOtherDay.setOnClickListener {
            if (selectedDate == todayStr) {
                binding.chipTomorrow.isChecked = true
            } else {
                binding.chipToday.isChecked = true
            }
        }

        updateUIState()
    }

    private fun loadAllBookings() {
        val prefs = getSharedPreferences("MessPrefs", MODE_PRIVATE)
        val allEntries = prefs.all
        // Keys: "booking_09/04/2024#Lunch" -> "Slot|Mess"
        allEntries.forEach { (key, value) ->
            if (key.startsWith("booking_") && value is String) {
                val dateMeal = key.substring(8)
                val parts = value.split("|")
                if (parts.size == 2) {
                    val slot = parts[0]
                    val mess = parts[1]
                    activeBookings[dateMeal] = Pair(slot, mess)
                    
                    val availabilityKey = "$mess#${dateMeal.split("#")[0]}#$slot"
                    slotAvailability[availabilityKey] = 99 
                }
            }
        }
    }

    private fun refreshSlots() {
        binding.chipGroupSlots.removeAllViews()
        
        val todayStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        val isToday = selectedDate == todayStr
        val currentTime = if (isToday) SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) else null

        // Generate slots based on selected meal
        val slots = when (selectedMeal) {
            "Breakfast" -> generateSlots("08:00", "10:00", currentTime)
            "Lunch" -> generateSlots("12:00", "14:30", currentTime)
            "Dinner" -> generateSlots("19:00", "21:30", currentTime)
            else -> emptyList()
        }

        addSlotsToGroup(slots)
        
        if (slots.isEmpty()) {
            val emptyMsg = if (isToday) {
                getString(R.string.no_more_slots_today, selectedMeal)
            } else {
                getString(R.string.no_slots_available, selectedMeal)
            }
            val chip = Chip(this).apply {
                text = emptyMsg
                isEnabled = false
                setChipBackgroundColorResource(R.color.surface_variant)
                setTextColor(ContextCompat.getColor(context, R.color.on_surface_variant))
            }
            binding.chipGroupSlots.addView(chip)
        }
    }

    private fun generateSlots(start: String, end: String, currentTime: String? = null): List<String> {
        val slots = mutableListOf<String>()
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        val startTime = sdf.parse(start) ?: return emptyList()
        val endTime = sdf.parse(end) ?: return emptyList()
        
        val calendar = Calendar.getInstance()
        calendar.time = startTime

        while (calendar.time.before(endTime)) {
            val slotStart = sdf.format(calendar.time)
            calendar.add(Calendar.MINUTE, 30)
            val slotEnd = sdf.format(calendar.time)
            
            if (currentTime == null || slotStart > currentTime) {
                slots.add("$slotStart - $slotEnd")
            }
        }
        return slots
    }

    private fun addSlotsToGroup(slots: List<String>) {
        slots.forEach { slot ->
            val chip = Chip(this)
            val key = "$selectedMess#$selectedDate#$slot"
            val available = slotAvailability.getOrPut(key) { 100 }
            
            chip.text = getString(R.string.slot_available_format, slot, available)
            chip.tag = slot
            chip.isCheckable = true
            
            // Modern State-based Styling
            chip.setChipBackgroundColorResource(R.color.chip_background_state)
            chip.setTextColor(ContextCompat.getColorStateList(this, R.color.chip_text_state))
            chip.chipStrokeColor = ContextCompat.getColorStateList(this, R.color.primary_hub)
            chip.chipStrokeWidth = 3f // ~1dp
            
            if (available < 10 && available > 0) {
                // Subtle warning for low availability if not selected
                // Note: The checked state colors will still take precedence
            }
            
            if (available <= 0) {
                chip.isEnabled = false
                chip.alpha = 0.5f
            }
            
            binding.chipGroupSlots.addView(chip)
        }
    }

    private fun updateUIState() {
        val meals = listOf("Breakfast", "Lunch", "Dinner")
        val bookingsForDay = meals.associateWith { meal ->
            activeBookings["$selectedDate#$meal"]
        }
        
        val isAnyBooked = bookingsForDay.values.any { it != null }
        val currentMealBooking = bookingsForDay[selectedMeal]

        // 1. Handle Daily Pass Card (QR Code and summary)
        if (isAnyBooked) {
            binding.cardActiveBooking.visibility = View.VISIBLE
            
            // Build QR data and summary for ALL meals of the selected day
            val qrData = StringBuilder("DAILY_PASS|$selectedDate")
            val summary = StringBuilder()
            
            meals.forEach { meal ->
                val booking = bookingsForDay[meal]
                if (booking != null) {
                    qrData.append("|$meal:${booking.first}@${booking.second}")
                    summary.append("${meal.first()}: ${booking.first} | ")
                } else {
                    qrData.append("|$meal:NONE")
                    summary.append("${meal.first()}: --- | ")
                }
            }
            
            // Clean up trailing separator
            val summaryText = summary.toString().removeSuffix(" | ")
            
            if (currentMealBooking != null) {
                // If the selected meal is booked, show its specific details prominently
                binding.tvBookedDetails.text = getString(R.string.booked_details_format, currentMealBooking.second, selectedMeal, selectedDate, currentMealBooking.first)
                binding.btnCancelBooking.visibility = View.VISIBLE
                binding.btnCancelBooking.text = getString(R.string.cancel_meal_format, selectedMeal)
            } else {
                // If not booked, show the daily summary in the card
                binding.tvBookedDetails.text = getString(R.string.daily_pass_summary_format, selectedDate, summaryText)
                binding.btnCancelBooking.visibility = View.GONE
            }

            // Generate one QR code for the whole day
            val qrBitmap = generateQRCode(qrData.toString())
            if (qrBitmap != null) {
                binding.ivQrCode.setImageBitmap(qrBitmap)
                binding.ivQrCode.clearColorFilter()
            }
            
            // Check if OTHER day has ANY booking
            val otherDate = if (selectedDate == todayStr) tomorrowStr else todayStr
            val hasOtherDayBooking = meals.any { activeBookings.containsKey("$otherDate#$it") }
            
            if (!hasOtherDayBooking) {
                binding.btnBookOtherDay.visibility = View.VISIBLE
                binding.btnBookOtherDay.text = if (selectedDate == todayStr) {
                    getString(R.string.book_for_tomorrow)
                } else {
                    getString(R.string.book_for_today)
                }
            } else {
                binding.btnBookOtherDay.visibility = View.GONE
            }

            binding.cardActiveBooking.startAnimation(AnimationUtils.loadAnimation(this, android.R.anim.fade_in))
        } else {
            binding.cardActiveBooking.visibility = View.GONE
        }

        // 2. Handle Booking Controls (Always show if the current meal isn't booked)
        if (currentMealBooking == null) {
            binding.layoutBookingControls.visibility = View.VISIBLE
            refreshSlots()
        } else {
            binding.layoutBookingControls.visibility = View.GONE
        }
    }

    private fun generateQRCode(text: String): Bitmap? {
        val width = 500
        val height = 500
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        val writer = MultiFormatWriter()
        try {
            val bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, width, height)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
        } catch (e: Exception) {
            return null
        }
        return bitmap
    }

    private fun bookSlot(timeSlot: String) {
        val key = "$selectedMess#$selectedDate#$timeSlot"
        val current = slotAvailability[key] ?: 100
        
        if (current <= 0) {
            Snackbar.make(binding.root, "Sorry, this slot is full!", Snackbar.LENGTH_SHORT).show()
            return
        }

        // Update local state
        val bookingKey = "$selectedDate#$selectedMeal"
        activeBookings[bookingKey] = Pair(timeSlot, selectedMess)
        slotAvailability[key] = current - 1
        
        // Save to SharedPreferences with date-meal specific keys
        val prefs = getSharedPreferences("MessPrefs", MODE_PRIVATE)
        prefs.edit().apply {
            putString("booking_$bookingKey", "$timeSlot|$selectedMess")
            apply()
        }
        
        updateUIState()
        Snackbar.make(binding.root, getString(R.string.pass_generated_msg, selectedMeal, selectedDate), Snackbar.LENGTH_LONG).show()
    }

    private fun cancelBookingForSelectedDate() {
        val bookingKey = "$selectedDate#$selectedMeal"
        val booking = activeBookings[bookingKey]
        if (booking != null) {
            val (slot, mess) = booking
            val key = "$mess#$selectedDate#$slot"
            val current = slotAvailability[key] ?: 99
            slotAvailability[key] = current + 1
            
            // Remove from local state
            activeBookings.remove(bookingKey)
            
            // Remove from SharedPreferences
            val prefs = getSharedPreferences("MessPrefs", MODE_PRIVATE)
            prefs.edit().apply {
                remove("booking_$bookingKey")
                apply()
            }
            
            updateUIState()
            Snackbar.make(binding.root, getString(R.string.booking_cleared_msg, selectedMeal, selectedDate), Snackbar.LENGTH_SHORT).show()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
