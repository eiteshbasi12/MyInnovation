package com.project.myinnovation

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.RadarData
import com.github.mikephil.charting.data.RadarDataSet
import com.github.mikephil.charting.data.RadarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.project.myinnovation.databinding.ActivityAiFeatureDetailBinding
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.random.Random

class AIFeatureDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiFeatureDetailBinding
    private var isMonitoring = false
    private var isSoilAnalyzing = false
    private var isLightingActive = false
    private var isHealthGuardActive = false
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var cameraExecutor: ExecutorService

    // Network properties
    private val networkData = mutableListOf<Entry>()
    private var dataCount = 0f

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(this, "Camera permission is required for AI features", Toast.LENGTH_SHORT).show()
        }
    }

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val imageBitmap = result.data?.extras?.get("data") as? Bitmap
            if (imageBitmap != null) {
                binding.cameraPreviewCard.visibility = View.VISIBLE
                binding.viewFinder.visibility = View.GONE
                binding.ivCameraFeed.visibility = View.VISIBLE
                binding.ivCameraFeed.setImageBitmap(imageBitmap)
                binding.placeholderText.visibility = View.GONE
                
                val featureType = intent.getStringExtra("FEATURE_TYPE") ?: ""
                if (featureType == "SOIL") {
                    startSoilSensorSimulation()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiFeatureDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        cameraExecutor = Executors.newSingleThreadExecutor()

        val featureType = intent.getStringExtra("FEATURE_TYPE") ?: "UNKNOWN"
        setupUI(featureType)
    }

    private fun setupUI(featureType: String) {
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val profession = sharedPref.getString("USER_PROFESSION", "UNKNOWN")

        when (featureType) {
            "NETWORK" -> {
                binding.toolbar.title = getString(R.string.network_monitor)
                binding.featureTitle.text = getString(R.string.ai_network_monitoring)
                binding.featureDescription.text = getString(R.string.network_monitoring_desc)
                binding.featureIcon.setImageResource(android.R.drawable.stat_sys_upload_done)
                binding.btnAction.text = getString(R.string.monitor_connection)
                
                setupNetworkChart()
                
                binding.btnAction.setOnClickListener {
                    if (!isMonitoring) startNetworkMonitoring() else stopNetworkMonitoring()
                }

                // Profession-based: Software employees get a "Demo Video" for Network Analysis as requested
                if (profession == "EMPLOYEE" || profession == "ALL") {
                    binding.exerciseReminderCard.visibility = View.VISIBLE
                    binding.exerciseReminderCard.setCardBackgroundColor(ContextCompat.getColor(this, R.color.status_blue_bg))
                    binding.tvRecommendedExercise.text = "Watch Network Analysis Tutorial"
                    binding.btnWatchDemo.text = "Watch Demo"
                    binding.btnWatchDemo.setOnClickListener {
                        val intent = Intent(this, VideoPlayerActivity::class.java).apply {
                            putExtra("VIDEO_TITLE", "Network Analysis Guide")
                            putExtra("VIDEO_RES_ID", R.raw.spine_stretch) // Using existing video as placeholder
                        }
                        startActivity(intent)
                    }
                }
            }
            "SOIL" -> {
                binding.toolbar.title = getString(R.string.soil_analysis)
                binding.featureTitle.text = getString(R.string.soil_health_lab)
                binding.featureDescription.text = getString(R.string.soil_analysis_desc)
                binding.featureIcon.setImageResource(android.R.drawable.ic_menu_camera)
                binding.btnAction.text = getString(R.string.scan_soil_sample)
                
                setupSoilRadarChart()
                
                binding.btnAction.setOnClickListener {
                    if (!isSoilAnalyzing) {
                        val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                        cameraLauncher.launch(takePictureIntent)
                    }
                }

                // Farmers might want manual input too
                if (profession == "FARMER" || profession == "ALL") {
                    binding.soilInputCard.visibility = View.VISIBLE
                    setupSoilInputListeners()
                }
            }
            "LIGHTING" -> {
                binding.toolbar.title = getString(R.string.smart_lighting)
                binding.featureTitle.text = getString(R.string.smart_lighting_hub)
                binding.featureDescription.text = getString(R.string.smart_lighting_desc)
                binding.featureIcon.setImageResource(android.R.drawable.ic_menu_day)
                binding.btnAction.text = getString(R.string.connect_lighting)
                
                setupLightingChart()
                
                binding.btnAction.setOnClickListener {
                    if (!isLightingActive) startLightingSimulation() else stopLightingSimulation()
                }
            }
            "HEALTH" -> {
                binding.toolbar.title = getString(R.string.health_assistant)
                binding.featureTitle.text = getString(R.string.exercise_ai_monitor)
                binding.featureDescription.text = getString(R.string.exercise_monitor_desc)
                binding.featureIcon.setImageResource(android.R.drawable.ic_menu_camera)
                binding.btnAction.text = getString(R.string.start_ai_workout)
                
                binding.btnAction.setOnClickListener {
                    if (!isHealthGuardActive) {
                        checkCameraPermission()
                    } else {
                        stopHealthGuardSimulation()
                    }
                }
                
                binding.btnWatchDemo.setOnClickListener {
                    val exercise = binding.tvRecommendedExercise.text.toString()
                    val videoResId = when {
                        exercise.contains(getString(R.string.spine_exercise)) -> R.raw.spine_stretch
                        exercise.contains(getString(R.string.eye_exercise)) -> R.raw.eye_rule
                        exercise.contains(getString(R.string.hand_exercise)) -> R.raw.wrist_rotation
                        else -> -1
                    }
                    
                    if (videoResId != -1) {
                        val intent = Intent(this, VideoPlayerActivity::class.java).apply {
                            putExtra("VIDEO_TITLE", exercise.substringBefore(" recommended"))
                            putExtra("VIDEO_RES_ID", videoResId)
                        }
                        startActivity(intent)
                    } else {
                        Toast.makeText(this, "Demo video not available for this exercise", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun setupSoilInputListeners() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val nStr = binding.etNitrogen.text.toString()
                val pStr = binding.etPhosphorus.text.toString()
                if (nStr.isNotEmpty() && pStr.isNotEmpty()) {
                    val n = nStr.toFloatOrNull() ?: 0f
                    val p = pStr.toFloatOrNull() ?: 0f
                    updateSoilUI(n, p, 40f, 45f, 6.5f)
                    
                    val rec = if (n > 50) getString(R.string.high_nitrogen_rec) else getString(R.string.mod_nitrogen_rec)
                    binding.tvSoilRecommendation.text = "${getString(R.string.ai_recommendation_prefix)}$rec"
                    binding.soilAnalysisCard.visibility = View.VISIBLE
                }
            }
        }
        binding.etNitrogen.addTextChangedListener(watcher)
        binding.etPhosphorus.addTextChangedListener(watcher)
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startHealthGuardSimulation()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        binding.cameraPreviewCard.visibility = View.VISIBLE
        binding.viewFinder.visibility = View.VISIBLE
        binding.ivCameraFeed.visibility = View.GONE
        binding.placeholderText.visibility = View.GONE

        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
                }

            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview)
            } catch (exc: Exception) {
                Log.e("CameraX", "Use case binding failed", exc)
            }

        }, ContextCompat.getMainExecutor(this))
    }

    // --- Network Logic ---
    private fun setupNetworkChart() {
        val gridCol = ContextCompat.getColor(this, R.color.chart_grid)
        val labelCol = ContextCompat.getColor(this, R.color.chart_text)
        
        binding.networkChart.apply {
            description.isEnabled = false
            setTouchEnabled(false)
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                gridColor = gridCol
                textColor = labelCol
            }
            axisLeft.apply {
                gridColor = gridCol
                textColor = labelCol
            }
            axisRight.isEnabled = false
            legend.isEnabled = false
        }
    }

    private fun startNetworkMonitoring() {
        isMonitoring = true
        binding.networkMonitorCard.visibility = View.VISIBLE
        binding.placeholderText.visibility = View.GONE
        binding.btnAction.text = "Stop Monitoring"
        
        handler.post(object : Runnable {
            override fun run() {
                if (!isMonitoring) return
                updateNetworkUI(Random.nextInt(20, 150).toFloat(), Random.nextFloat() * 2)
                handler.postDelayed(this, 1000)
            }
        })
    }

    private fun stopNetworkMonitoring() {
        isMonitoring = false
        binding.btnAction.text = getString(R.string.monitor_connection)
        binding.resultText.visibility = View.VISIBLE
        binding.resultText.text = getString(R.string.network_analysis_complete)
    }

    private fun updateNetworkUI(latency: Float, packetLoss: Float) {
        binding.tvLatency.text = "${latency.toInt()} ms"
        binding.tvPacketLoss.text = String.format("%.1f%%", packetLoss)
        
        networkData.add(Entry(dataCount++, latency))
        if (networkData.size > 20) networkData.removeAt(0)
        
        val dataSet = LineDataSet(networkData, "Latency").apply {
            color = Color.parseColor("#1A73E8")
            lineWidth = 3f
            setDrawCircles(true)
            circleRadius = 4f
            setCircleColor(Color.parseColor("#1A73E8"))
            setDrawValues(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawFilled(true)
            fillColor = Color.parseColor("#1A73E8")
            fillAlpha = 40
        }
        
        binding.networkChart.data = LineData(dataSet)
        binding.networkChart.invalidate()
    }

    // --- Soil Logic ---
    private fun setupSoilRadarChart() {
        val gridCol = ContextCompat.getColor(this, R.color.chart_grid)
        val labelCol = ContextCompat.getColor(this, R.color.chart_text)

        binding.soilRadarChart.apply {
            description.isEnabled = false
            webLineWidth = 1.5f
            webColor = gridCol
            webLineWidthInner = 1f
            webColorInner = gridCol
            webAlpha = 150
            
            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(arrayOf("N", "P", "K", "Moist", "pH"))
                textColor = labelCol
                textSize = 12f
            }
            
            yAxis.apply {
                axisMinimum = 0f
                setDrawLabels(false)
            }
            
            legend.isEnabled = false
        }
    }

    private fun startSoilSensorSimulation() {
        isSoilAnalyzing = true
        binding.soilAnalysisCard.visibility = View.VISIBLE
        binding.btnAction.isEnabled = false
        binding.btnAction.text = getString(R.string.analyzing_soil)
        
        var ticks = 0
        handler.post(object : Runnable {
            override fun run() {
                if (ticks < 10) {
                    val n = Random.nextInt(30, 70).toFloat()
                    val p = Random.nextInt(20, 50).toFloat()
                    val k = Random.nextInt(40, 80).toFloat()
                    val moist = Random.nextInt(30, 60).toFloat()
                    val ph = Random.nextFloat() * 2 + 5.5f
                    
                    updateSoilUI(n, p, k, moist, ph)
                    ticks++
                    handler.postDelayed(this, 400)
                } else {
                    showFinalSoilRecommendation()
                }
            }
        })
    }

    private fun updateSoilUI(n: Float, p: Float, k: Float, moist: Float, ph: Float) {
        binding.tvMoisture.text = String.format("%.1f%%", moist)
        binding.tvPh.text = String.format("%.1f", ph)
        
        val entries = listOf(
            RadarEntry(n), RadarEntry(p), RadarEntry(k), RadarEntry(moist), RadarEntry(ph * 10)
        )
        
        val dataSet = RadarDataSet(entries, "Soil Data").apply {
            color = Color.parseColor("#4CAF50")
            fillColor = Color.parseColor("#4CAF50")
            setDrawFilled(true)
            fillAlpha = 120
            lineWidth = 3f
            valueTextSize = 0f
        }
        
        binding.soilRadarChart.data = RadarData(dataSet)
        binding.soilRadarChart.invalidate()
    }

    private fun showFinalSoilRecommendation() {
        isSoilAnalyzing = false
        binding.btnAction.isEnabled = true
        binding.btnAction.text = getString(R.string.scan_soil_sample)
        
        val rec = StringBuilder()
        rec.append("• ${getString(R.string.fertilizer_rec_format, "Nitrogen (Urea)", "2.5kg/acre", "Early Morning")}\n")
        rec.append("• ${getString(R.string.fertilizer_rec_format, "Potash", "1.2kg/acre", "Pre-sunset")}\n")
        rec.append("• Warning: pH level slightly acidic. Add 500g Lime per bed to neutralize.\n")
        rec.append("• AI Analysis: High probability of Yellow Rust if moisture exceeds 65%. Apply preventative fungicide (Propiconazole) within 48h.")
        
        binding.tvSoilRecommendation.text = rec.toString()
        binding.tvSoilRecommendation.setTextColor(Color.parseColor("#1B5E20"))
        
        Toast.makeText(this, getString(R.string.captured_soil_image), Toast.LENGTH_SHORT).show()
    }

    // --- Lighting Logic ---
    private fun setupLightingChart() {
        val gridCol = ContextCompat.getColor(this, R.color.chart_grid)
        val labelCol = ContextCompat.getColor(this, R.color.chart_text)

        binding.lightingBarChart.apply {
            description.isEnabled = false
            setTouchEnabled(false)
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                valueFormatter = IndexAxisValueFormatter(arrayOf("Outdoor", "Indoor (LED)", "Total (Visibility)"))
                setDrawGridLines(false)
                granularity = 1f
                textColor = labelCol
            }
            axisLeft.apply {
                axisMinimum = 0f
                axisMaximum = 1000f
                setDrawGridLines(true)
                gridColor = gridCol
                textColor = labelCol
            }
            axisRight.isEnabled = false
            legend.isEnabled = false
        }
    }

    private fun startLightingSimulation() {
        isLightingActive = true
        binding.lightingControlCard.visibility = View.VISIBLE
        binding.placeholderText.visibility = View.GONE
        binding.btnAction.text = "Deactivate Adaptive Mode"
        
        handler.post(object : Runnable {
            override fun run() {
                if (!isLightingActive) return
                
                // Simulate changing cloud cover / outdoor light (200 - 800 Lux)
                val outdoorLux = (500 + Random.nextInt(-300, 300)).toFloat()
                
                // AI Logic: Target 600 Lux for optimal classroom visibility
                val targetLux = 600f
                val ledDeficit = (targetLux - outdoorLux).coerceAtLeast(0f)
                val ledPercent = ((ledDeficit / targetLux) * 100).toInt().coerceIn(0, 100)
                val totalLux = outdoorLux + (ledPercent * 6).toFloat() // simplified scale
                
                updateLightingUI(outdoorLux, ledPercent, totalLux)
                handler.postDelayed(this, 1500)
            }
        })
    }

    private fun stopLightingSimulation() {
        isLightingActive = false
        binding.btnAction.text = getString(R.string.connect_lighting)
        binding.resultText.visibility = View.VISIBLE
        binding.resultText.text = "Adaptive Mode Deactivated. Reverting to manual control."
    }

    private fun updateLightingUI(outdoor: Float, ledPercent: Int, total: Float) {
        val labelCol = ContextCompat.getColor(this, R.color.chart_text)
        binding.tvOutdoorLux.text = getString(R.string.outdoor_lux_label, outdoor)
        binding.tvIndoorBrightness.text = getString(R.string.indoor_brightness_label, ledPercent)
        binding.lightingProgress.progress = ledPercent
        
        // Calculate energy saved (assuming 100% LED was previous default)
        val energySaved = 100 - ledPercent
        binding.tvEnergySaved.text = getString(R.string.energy_saved_label, energySaved)

        val entries = listOf(
            BarEntry(0f, outdoor),
            BarEntry(1f, (ledPercent * 6).toFloat()),
            BarEntry(2f, total)
        )

        val dataSet = BarDataSet(entries, "Lux Levels").apply {
            colors = listOf(
                Color.parseColor("#90CAF9"), // Outdoor (Blue)
                Color.parseColor("#FFD54F"), // LED (Yellow)
                Color.parseColor("#81C784")  // Total (Green)
            )
            valueTextSize = 12f
            valueTextColor = labelCol
        }

        binding.lightingBarChart.data = BarData(dataSet)
        binding.lightingBarChart.invalidate()
    }

    // --- Health Guard Logic ---
    private fun startHealthGuardSimulation() {
        isHealthGuardActive = true
        startCamera()
        binding.healthMonitorCard.visibility = View.VISIBLE
        binding.btnAction.text = getString(R.string.stop_ai_workout)
        
        handler.post(object : Runnable {
            override fun run() {
                if (!isHealthGuardActive) return
                
                // Randomly simulate posture and fatigue
                val postureScore = Random.nextInt(0, 100)
                val pressureStatus = if (Random.nextBoolean()) "Optimal" else "Uneven (Leaning)"
                val fatigueLevel = if (Random.nextInt(0, 10) > 7) "High" else "Low"
                
                updateHealthUI(postureScore, pressureStatus, fatigueLevel)
                
                // Show reminder every few cycles
                if (postureScore < 40 || fatigueLevel == "High") {
                    showExerciseReminder()
                } else {
                    binding.exerciseReminderCard.visibility = View.GONE
                }
                
                handler.postDelayed(this, 2000)
            }
        })
    }

    private fun stopHealthGuardSimulation() {
        isHealthGuardActive = false
        binding.btnAction.text = getString(R.string.start_ai_workout)
        binding.healthMonitorCard.visibility = View.GONE
        binding.cameraPreviewCard.visibility = View.GONE
        binding.placeholderText.visibility = View.VISIBLE
        
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            cameraProviderFuture.get().unbindAll()
        }, ContextCompat.getMainExecutor(this))
    }

    private fun updateHealthUI(score: Int, pressure: String, fatigue: String) {
        val status = when {
            score > 80 -> "EXCELLENT"
            score > 50 -> "GOOD"
            else -> "POOR (Adjust Back)"
        }
        
        binding.tvPostureStatus.text = getString(R.string.posture_status_label, status)
        binding.tvPostureStatus.setTextColor(if (score > 50) Color.parseColor("#1A73E8") else Color.RED)
        
        binding.tvChairPressure.text = "Pressure: $pressure"
        binding.tvEyeFatigue.text = "Fatigue: $fatigue"
    }

    private fun showExerciseReminder() {
        binding.exerciseReminderCard.visibility = View.VISIBLE
        val exercises = listOf(
            getString(R.string.spine_exercise),
            getString(R.string.eye_exercise),
            getString(R.string.hand_exercise)
        )
        binding.tvRecommendedExercise.text = "${exercises.random()} recommended now."
    }

    override fun onDestroy() {
        super.onDestroy()
        isMonitoring = false
        isSoilAnalyzing = false
        isLightingActive = false
        isHealthGuardActive = false
        cameraExecutor.shutdown()
        handler.removeCallbacksAndMessages(null)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
