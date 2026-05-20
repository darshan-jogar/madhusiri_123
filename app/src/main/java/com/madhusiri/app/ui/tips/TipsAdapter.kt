package com.madhusiri.app.ui.tips

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.madhusiri.app.data.model.BeeTip
import com.madhusiri.app.databinding.ItemTipBinding
import java.util.Locale

class TipsAdapter : ListAdapter<BeeTip, TipsAdapter.VH>(Diff()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTipBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
        holder.itemView.alpha = 0f
        holder.itemView.translationY = 40f
        holder.itemView.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(300)
            .setStartDelay((position * 70).toLong())
            .start()
    }

    class VH(private val b: ItemTipBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(tip: BeeTip) {
            val english = Locale.getDefault().language == "en"
            b.ivTipIcon.setImageResource(tip.iconRes)
            b.tvTitleKannada.text = if (english) tip.titleEnglish else tip.titleKannada
            b.tvDescKannada.text = if (english) tip.descEnglish else tip.descKannada
            b.tvTitleEnglish.text = if (english) tip.titleKannada else tip.titleEnglish
            b.cardTip.setCardBackgroundColor(b.root.context.getColor(tip.colorRes))

            // Expand/collapse on click
            var isExpanded = false
            b.root.setOnClickListener {
                isExpanded = !isExpanded
                b.tvDescKannada.maxLines = if (isExpanded) Int.MAX_VALUE else 2
                b.tvTitleEnglish.visibility = if (isExpanded) android.view.View.VISIBLE else android.view.View.GONE
                b.ivExpand.rotation = if (isExpanded) 180f else 0f
                b.ivExpand.animate().rotation(if (isExpanded) 180f else 0f).setDuration(200).start()
            }

            b.tvDescKannada.maxLines = 2
            b.tvTitleEnglish.visibility = android.view.View.GONE
        }
    }

    class Diff : DiffUtil.ItemCallback<BeeTip>() {
        override fun areItemsTheSame(a: BeeTip, b: BeeTip) = a.id == b.id
        override fun areContentsTheSame(a: BeeTip, b: BeeTip) = a == b
    }
}
