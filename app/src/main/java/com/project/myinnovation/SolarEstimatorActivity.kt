package com.project.myinnovation

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.project.myinnovation.databinding.ActivitySolarEstimatorBinding

class SolarEstimatorActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySolarEstimatorBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySolarEstimatorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        setupSpinner()

        binding.btnEstimate.setOnClickListener {
            validateAndCalculate()
        }
    }

    private fun setupSpinner() {
        val capacities = arrayOf("1 kW", "3 kW", "5 kW", "10 kW", "25 kW")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, capacities)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerCapacity.adapter = adapter
    }

    private fun validateAndCalculate() {
        val billText = binding.etMonthlyBill.text.toString()
        val areaText = binding.etRoofArea.text.toString()

        if (billText.isEmpty()) {
            Toast.makeText(this, getString(R.string.enter_bill_error), Toast.LENGTH_SHORT).show()
            return
        }

        if (areaText.isEmpty()) {
            Toast.makeText(this, getString(R.string.roof_area_error), Toast.LENGTH_SHORT).show()
            return
        }

        val bill = billText.toDouble()
        val area = areaText.toDouble()
        val capacityStr = binding.spinnerCapacity.selectedItem.toString()
        val capacity = capacityStr.split(" ")[0].toDouble()
        val isResidential = binding.rbResidential.isChecked

        calculateDetailedSavings(bill, area, capacity, isResidential)
    }

    private fun calculateDetailedSavings(monthlyBill: Double, roofArea: Double, capacity: Double, isResidential: Boolean) {
        // Base costs per kW
        val baseRate = if (isResidential) 60000.0 else 55000.0
        val totalSystemCost = capacity * baseRate
        
        // Subsidy Logic (Simplified Indian standard)
        var subsidy = 0.0
        if (isResidential) {
            subsidy = when {
                capacity <= 3.0 -> totalSystemCost * 0.40
                capacity <= 10.0 -> (3.0 * baseRate * 0.40) + ((capacity - 3.0) * baseRate * 0.20)
                else -> (3.0 * baseRate * 0.40) + (7.0 * baseRate * 0.20)
            }
        }

        val netInvestment = totalSystemCost - subsidy
        
        // Savings: Assume 1kW produces ~120 units/month. Avg unit price ₹8.
        val unitsProduced = capacity * 120.0
        val monthlySavings = unitsProduced * 8.0
        val annualSavings = monthlySavings * 12.0
        
        val paybackPeriod = if (annualSavings > 0) netInvestment / annualSavings else 0.0
        
        // Environmental Impact: 1.5 tons CO2 per kW per year
        val co2Reduction = capacity * 1500.0

        updateUI(totalSystemCost, subsidy, netInvestment, annualSavings, paybackPeriod, co2Reduction, capacity)
    }

    private fun updateUI(
        totalCost: Double, 
        subsidy: Double, 
        netCost: Double, 
        annualSavings: Double, 
        payback: Double, 
        co2: Double,
        capacity: Double
    ) {
        binding.tvTotalCost.text = getString(R.string.currency_format, totalCost)
        binding.tvSubsidy.text = getString(R.string.currency_format, subsidy)
        binding.tvNetCost.text = getString(R.string.currency_format, netCost)
        binding.tvAnnualSavings.text = getString(R.string.currency_format, annualSavings)
        binding.tvPayback.text = getString(R.string.payback_summary_format, payback)
        binding.tvCo2Reduction.text = getString(R.string.co2_val_format, co2)
        
        // Update Dealer Info
        binding.tvDealerHeader.text = getString(R.string.recommended_dealers, "${capacity.toInt()}kW System")
        val dealerList = when {
            capacity <= 5.0 -> "${getString(R.string.dealer_1_info)}\n\n${getString(R.string.dealer_2_info)}"
            else -> "${getString(R.string.dealer_2_info)}\n\n${getString(R.string.dealer_3_info)}"
        }
        binding.tvDealerList.text = dealerList

        binding.layoutResults.visibility = View.VISIBLE
        
        // Scroll to results
        binding.layoutResults.post {
            binding.layoutResults.parent.requestChildFocus(binding.layoutResults, binding.layoutResults)
        }
    }
}
