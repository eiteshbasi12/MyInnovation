package com.project.myinnovation

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.project.myinnovation.databinding.ItemServiceCenterBinding

class ServiceCenterAdapter(private val centers: List<ServiceCenter>) :
    RecyclerView.Adapter<ServiceCenterAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemServiceCenterBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemServiceCenterBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val center = centers[position]
        holder.binding.tvCenterName.text = center.name
        holder.binding.tvCenterAddress.text = center.address
        holder.binding.tvDistance.text = holder.itemView.context.getString(R.string.distance_format, center.distance)
        holder.binding.tvServiceType.text = center.type
        holder.binding.tvHours.text = holder.itemView.context.getString(R.string.hours_format, center.openTime, center.closeTime)

        val isOpen = isCenterOpen(center.openTime, center.closeTime)
        if (isOpen) {
            holder.binding.tvStatus.text = holder.itemView.context.getString(R.string.status_open)
            holder.binding.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.status_blue_text))
            holder.binding.tvStatus.backgroundTintList = android.content.res.ColorStateList.valueOf(holder.itemView.context.getColor(R.color.status_blue_bg))
            holder.binding.tvWaitTime.visibility = android.view.View.VISIBLE
            holder.binding.ivWaitIcon.visibility = android.view.View.VISIBLE
            holder.binding.layoutWaitInfo.visibility = android.view.View.VISIBLE
            holder.binding.tvWaitTime.text = holder.itemView.context.getString(R.string.wait_time_format, center.waitTime)
        } else {
            holder.binding.tvStatus.text = holder.itemView.context.getString(R.string.status_closed)
            holder.binding.tvStatus.setTextColor(holder.itemView.context.getColor(R.color.status_red_text))
            holder.binding.tvStatus.backgroundTintList = android.content.res.ColorStateList.valueOf(holder.itemView.context.getColor(R.color.status_red_bg))
            holder.binding.tvWaitTime.visibility = android.view.View.GONE
            holder.binding.ivWaitIcon.visibility = android.view.View.GONE
            holder.binding.layoutWaitInfo.visibility = android.view.View.GONE
        }
        
        holder.binding.btnDirections.text = holder.itemView.context.getString(R.string.maps_label)
        holder.binding.btnDirections.setOnClickListener {
            val context = holder.itemView.context
            val gmmIntentUri = android.net.Uri.parse("google.navigation:q=${center.address}")
            val mapIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, gmmIntentUri)
            mapIntent.setPackage("com.google.android.apps.maps")
            if (mapIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapIntent)
            } else {
                val browserIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, 
                    android.net.Uri.parse("https://www.google.com/maps/search/?api=1&query=${center.address}"))
                context.startActivity(browserIntent)
            }
        }
    }

    private fun isCenterOpen(open: String, close: String): Boolean {
        return try {
            val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            val now = java.util.Calendar.getInstance()
            val currentTime = sdf.parse("${now.get(java.util.Calendar.HOUR_OF_DAY)}:${now.get(java.util.Calendar.MINUTE)}")
            val openTime = sdf.parse(open)
            val closeTime = sdf.parse(close)
            currentTime != null && openTime != null && closeTime != null && 
                    currentTime.after(openTime) && currentTime.before(closeTime)
        } catch (e: Exception) {
            false
        }
    }

    override fun getItemCount() = centers.size
}
