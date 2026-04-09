package com.project.myinnovation

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.project.myinnovation.databinding.ActivityLocationDetailsBinding

class LocationDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLocationDetailsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLocationDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        setupRecyclerView()
    }

    private fun setupRecyclerView() {
        val centers = listOf(
            ServiceCenter(getString(R.string.center_1_name), getString(R.string.center_1_addr), "10 mins", "0.8 km", getString(R.string.digital_hub_tag), "09:00", "17:00"),
            ServiceCenter(getString(R.string.center_2_name), getString(R.string.center_2_addr), "25 mins", "2.1 km", getString(R.string.government_tag), "10:00", "18:00"),
            ServiceCenter(getString(R.string.center_3_name), getString(R.string.center_3_addr), "5 mins", "3.5 km", getString(R.string.banking_tag), "09:30", "16:30"),
            ServiceCenter(getString(R.string.center_4_name), getString(R.string.center_4_addr), "40 mins", "5.2 km", getString(R.string.e_seva_tag), "08:00", "20:00")
        )

        binding.rvServiceCenters.layoutManager = LinearLayoutManager(this)
        binding.rvServiceCenters.adapter = ServiceCenterAdapter(centers)
    }
}
