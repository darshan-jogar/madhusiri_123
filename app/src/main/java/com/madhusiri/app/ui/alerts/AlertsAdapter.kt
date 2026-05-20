package com.madhusiri.app.ui.alerts

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.madhusiri.app.data.model.SprayAlert
import com.madhusiri.app.databinding.ItemAlertBinding
import com.madhusiri.app.utils.TimeUtils

class AlertsAdapter(private val onClick: (SprayAlert) -> Unit) :
    ListAdapter<SprayAlert, AlertsAdapter.AlertViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder {
        val binding = ItemAlertBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AlertViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) {
        holder.bind(getItem(position))
        // Stagger animation
        holder.itemView.alpha = 0f
        holder.itemView.translationX = 60f
        holder.itemView.animate()
            .alpha(1f)
            .translationX(0f)
            .setDuration(300)
            .setStartDelay((position * 80).toLong())
            .start()
    }

    inner class AlertViewHolder(private val binding: ItemAlertBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(alert: SprayAlert) {
            val context = binding.root.context
            binding.tvFarmerName.text = alert.farmerName
            binding.tvVillage.text = context.getString(com.madhusiri.app.R.string.location_with_pin, alert.village)
            binding.tvPesticide.text = context.getString(com.madhusiri.app.R.string.pesticide_with_icon, alert.pesticide)
            binding.tvTime.text = TimeUtils.formatRelativeTime(alert.sprayTime)
            binding.tvDuration.text = context.getString(com.madhusiri.app.R.string.duration_risk, alert.durationHours)

            val expiresAt = alert.sprayTime + (alert.durationHours * 3600_000L)
            val remaining = expiresAt - System.currentTimeMillis()
            val remainingHours = remaining / 3600_000
            val remainingMins = (remaining % 3600_000) / 60_000
            binding.tvExpiry.text = if (remaining > 0) {
                if (remainingHours > 0) context.getString(com.madhusiri.app.R.string.remaining_hours_minutes, remainingHours, remainingMins)
                else context.getString(com.madhusiri.app.R.string.remaining_minutes, remainingMins)
            } else context.getString(com.madhusiri.app.R.string.expired)

            // Pulse animation for active alerts
            if (remaining > 0) {
                startPulse(binding.ivAlertIcon)
            }

            binding.root.setOnClickListener { onClick(alert) }
        }

        private fun startPulse(view: android.view.View) {
            val anim = android.view.animation.AnimationUtils.loadAnimation(
                view.context, com.madhusiri.app.R.anim.pulse_subtle
            )
            view.startAnimation(anim)
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<SprayAlert>() {
        override fun areItemsTheSame(a: SprayAlert, b: SprayAlert) = a.id == b.id
        override fun areContentsTheSame(a: SprayAlert, b: SprayAlert) = a == b
    }
}
