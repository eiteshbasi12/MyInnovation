package com.project.myinnovation

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.project.myinnovation.databinding.ActivityComplaintRegistrationBinding
import com.project.myinnovation.databinding.ItemComplaintBinding
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class ComplaintRegistrationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityComplaintRegistrationBinding
    private var capturedImage: Bitmap? = null

    private val takePictureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val imageBitmap = result.data?.extras?.get("data") as? Bitmap
            if (imageBitmap != null) {
                capturedImage = imageBitmap
                binding.ivCapturedPhoto.setImageBitmap(imageBitmap)
                binding.ivCapturedPhoto.visibility = View.VISIBLE
                binding.layoutCameraPlaceholder.visibility = View.GONE
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityComplaintRegistrationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        loadComplaints()

        binding.cardTakePhoto.setOnClickListener {
            val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            try {
                takePictureLauncher.launch(takePictureIntent)
            } catch (e: Exception) {
                Toast.makeText(this, "Camera not available", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnSubmitComplaint.setOnClickListener {
            val type = binding.etIssueType.text.toString()
            val description = binding.etDescription.text.toString()

            if (type.isNotEmpty() && description.isNotEmpty()) {
                if (capturedImage == null) {
                    Toast.makeText(this, getString(R.string.take_photo_error), Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                saveComplaint(type, description)
            } else {
                Toast.makeText(this, getString(R.string.fill_all_details), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveComplaint(type: String, description: String) {
        val prefs = getSharedPreferences("ComplaintsPrefs", MODE_PRIVATE)
        val complaintsJson = prefs.getString("all_complaints", "[]")
        val complaintsArray = JSONArray(complaintsJson)

        val id = "INV${System.currentTimeMillis().toString().takeLast(6)}"
        val date = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())

        // Randomly assign a status for demo/pipeline purposes: "Submitted", "Reviewed", "Planned", "Fixed"
        val statuses = listOf("Submitted", "Reviewed", "Planned", "Fixed")
        val status = statuses.random()

        val newComplaint = JSONObject().apply {
            put("id", id)
            put("type", type)
            put("description", description)
            put("status", status)
            put("date", date)
        }

        // Add to the beginning of the list
        val newArray = JSONArray()
        newArray.put(newComplaint)
        for (i in 0 until complaintsArray.length()) {
            newArray.put(complaintsArray.get(i))
        }

        prefs.edit().putString("all_complaints", newArray.toString()).apply()

        Toast.makeText(this, getString(R.string.complaint_registered, id), Toast.LENGTH_LONG).show()
        
        // Reset UI
        binding.etIssueType.text?.clear()
        binding.etDescription.text?.clear()
        binding.ivCapturedPhoto.visibility = View.GONE
        binding.layoutCameraPlaceholder.visibility = View.VISIBLE
        capturedImage = null
        
        loadComplaints()
    }

    private fun loadComplaints() {
        binding.layoutComplaintsList.removeAllViews()
        val prefs = getSharedPreferences("ComplaintsPrefs", MODE_PRIVATE)
        val complaintsJson = prefs.getString("all_complaints", "[]")
        val complaintsArray = JSONArray(complaintsJson)

        if (complaintsArray.length() == 0) {
            binding.tvNoComplaints.visibility = View.VISIBLE
            return
        }

        binding.tvNoComplaints.visibility = View.GONE

        for (i in 0 until complaintsArray.length()) {
            val complaint = complaintsArray.getJSONObject(i)
            addComplaintToUI(complaint)
        }
    }

    private fun addComplaintToUI(complaint: JSONObject) {
        val itemBinding = ItemComplaintBinding.inflate(layoutInflater, binding.layoutComplaintsList, false)
        
        val id = complaint.getString("id")
        val type = complaint.getString("type")
        val status = complaint.getString("status") // "Submitted", "Reviewed", "Planned", "Fixed"
        val date = complaint.getString("date")
        val desc = complaint.optString("description", "")

        itemBinding.tvItemType.text = type
        itemBinding.tvItemStatus.text = status.uppercase()
        itemBinding.tvItemId.text = "#$id"
        itemBinding.tvItemDescription.text = desc
        itemBinding.tvItemDate.text = date
        
        updatePipeline(itemBinding, status)

        if (desc.isEmpty()) {
            itemBinding.tvItemDescription.visibility = View.GONE
        }

        binding.layoutComplaintsList.addView(itemBinding.root)
    }

    private fun updatePipeline(itemBinding: ItemComplaintBinding, status: String) {
        val activeColor = ContextCompat.getColor(this, R.color.primary_hub)
        val inactiveColor = ContextCompat.getColor(this, R.color.chart_grid)

        itemBinding.tvItemStatus.setTextColor(Color.WHITE) // Default for badges

        when (status) {
            "Submitted" -> {
                itemBinding.step1.setBackgroundColor(activeColor)
                itemBinding.step2.setBackgroundColor(inactiveColor)
                itemBinding.step3.setBackgroundColor(inactiveColor)
                itemBinding.step4.setBackgroundColor(inactiveColor)
                itemBinding.tvItemStatus.setBackgroundResource(R.drawable.badge_background)
            }
            "Reviewed" -> {
                itemBinding.step1.setBackgroundColor(activeColor)
                itemBinding.step2.setBackgroundColor(activeColor)
                itemBinding.step3.setBackgroundColor(inactiveColor)
                itemBinding.step4.setBackgroundColor(inactiveColor)
                itemBinding.tvItemStatus.setBackgroundResource(R.drawable.badge_background)
            }
            "Planned" -> {
                itemBinding.step1.setBackgroundColor(activeColor)
                itemBinding.step2.setBackgroundColor(activeColor)
                itemBinding.step3.setBackgroundColor(activeColor)
                itemBinding.step4.setBackgroundColor(inactiveColor)
                itemBinding.tvItemStatus.setBackgroundResource(R.drawable.badge_background)
            }
            "Fixed" -> {
                itemBinding.step1.setBackgroundColor(activeColor)
                itemBinding.step2.setBackgroundColor(activeColor)
                itemBinding.step3.setBackgroundColor(activeColor)
                itemBinding.step4.setBackgroundColor(activeColor)
                itemBinding.tvItemStatus.setBackgroundResource(R.drawable.badge_background_fixed)
                itemBinding.tvItemStatus.setTextColor(ContextCompat.getColor(this, R.color.status_green_text))
            }
        }
    }
}
