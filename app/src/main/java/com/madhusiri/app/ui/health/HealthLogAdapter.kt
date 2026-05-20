package com.madhusiri.app.ui.health

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.madhusiri.app.R
import com.madhusiri.app.data.model.ColonyStrength
import com.madhusiri.app.data.model.HiveHealthLog
import com.madhusiri.app.databinding.ItemHealthLogBinding
import java.text.SimpleDateFormat
import java.util.*

class HealthLogAdapter : ListAdapter<HiveHealthLog, HealthLogAdapter.VH>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemHealthLogBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
        holder.itemView.alpha = 0f
        holder.itemView.animate().alpha(1f).setDuration(250).setStartDelay((position * 60).toLong()).start()
    }

    class VH(private val b: ItemHealthLogBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(log: HiveHealthLog) {
            b.tvDate.text = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(log.date))
            b.tvHoneyKg.text = "${log.honeyKg} ಕಿ.ಗ್ರಾ"
            b.tvStrength.text = strengthLabel(log.colonyStrength)
            b.tvQueenStatus.text = if (log.queenPresent) "👑 ರಾಣಿ ಇದ್ದಾಳೆ" else "⚠️ ರಾಣಿ ಇಲ್ಲ"
            b.tvQueenStatus.setTextColor(
                b.root.context.getColor(if (log.queenPresent) R.color.nature_primary else R.color.alert_red)
            )
            b.tvDiseaseStatus.text = if (log.diseaseObserved) "🦠 ರೋಗ ಕಂಡಿದೆ" else "✅ ಆರೋಗ್ಯಕರ"
            b.tvDiseaseStatus.setTextColor(
                b.root.context.getColor(if (!log.diseaseObserved) R.color.nature_primary else R.color.alert_red)
            )
            if (log.generalNotes.isNotEmpty()) {
                b.tvNotes.text = log.generalNotes
                b.tvNotes.visibility = android.view.View.VISIBLE
            } else {
                b.tvNotes.visibility = android.view.View.GONE
            }
        }

        private fun strengthLabel(s: ColonyStrength) = when (s) {
            ColonyStrength.WEAK -> "😟 ಕಡಿಮೆ"
            ColonyStrength.MEDIUM -> "😊 ಮಧ್ಯಮ"
            ColonyStrength.STRONG -> "💪 ಹೆಚ್ಚು"
            ColonyStrength.VERY_STRONG -> "🔥 ತುಂಬಾ ಹೆಚ್ಚು"
        }
    }

    class Diff : DiffUtil.ItemCallback<HiveHealthLog>() {
        override fun areItemsTheSame(a: HiveHealthLog, b: HiveHealthLog) = a.id == b.id
        override fun areContentsTheSame(a: HiveHealthLog, b: HiveHealthLog) = a == b
    }
}
