package com.madhusiri.app.ui.tips

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.madhusiri.app.R
import com.madhusiri.app.data.model.BeeTip
import com.madhusiri.app.data.model.TipCategory
import com.madhusiri.app.databinding.FragmentTipsBinding

class TipsFragment : Fragment() {
    private var _binding: FragmentTipsBinding? = null
    private val binding get() = _binding!!

    private val allTips = listOf(
        BeeTip(1,"ಬೆಳಿಗ್ಗೆ ಸಿಂಪಡಿಸಿ","ಸೂರ್ಯೋದಯಕ್ಕೆ ಮೊದಲು ಅಥವಾ ಸಂಜೆ 6 ಗಂಟೆಯ ನಂತರ ಸಿಂಪಡಿಸಿ.",
            "Spray Early Morning","Spray before sunrise or after 6 PM.",
            R.drawable.ic_tip_clock, TipCategory.TIMING, R.color.honey_pale),
        BeeTip(2,"ನೀಮ್ ಎಣ್ಣೆ ಬಳಸಿ","ನೀಮ್ ಎಣ್ಣೆ ತುಂಬಿ-ಸ್ನೇಹಿ ಕೀಟನಾಶಕ.",
            "Use Neem Oil","Neem oil is bee-friendly.",
            R.drawable.ic_tip_leaf, TipCategory.SAFE_PESTICIDES, R.color.nature_pale),
        BeeTip(3,"2 ಕಿ.ಮೀ. ಬಫರ್","ತುಂಬಿ ಗೂಡಿನ ಸುತ್ತ 2 ಕಿ.ಮೀ. ಅಪಾಯಕಾರಿ ಕೀಟನಾಶಕ ಸಿಂಪಡಿಸಬೇಡಿ.",
            "2 km Buffer","Avoid toxic spray within 2km of hives.",
            R.drawable.ic_tip_shield, TipCategory.BUFFER_ZONE, R.color.alert_red_light),
        BeeTip(4,"ಕ್ಲೋರ್ಪೈರಿಫಾಸ್ ಬೇಡ","ಕ್ಲೋರ್ಪೈರಿಫಾಸ್ ತುಂಬಿಗಳಿಗೆ ಮಾರಕ.",
            "Avoid Chlorpyrifos","Highly toxic to bees — use neem instead.",
            R.drawable.ic_tip_warning, TipCategory.SAFE_PESTICIDES, R.color.alert_orange_light),
        BeeTip(5,"ಹೂಗಿಡ ಹತ್ತಿರ ಬೇಡ","ಹೂಬಿಡುವ ಗಿಡಗಳ ಹತ್ತಿರ ಕೀಟನಾಶಕ ಸಿಂಪಡಿಸಬೇಡಿ.",
            "Avoid Flowering Plants","Don't spray near plants bees visit.",
            R.drawable.ic_tip_flower, TipCategory.BUFFER_ZONE, R.color.nature_pale),
        BeeTip(6,"ನೀರು ಒದಗಿಸಿ","ಬೇಸಿಗೆಯಲ್ಲಿ ಗೂಡಿನ ಹತ್ತಿರ ನೀರಿನ ಪಾತ್ರೆ ಇಡಿ.",
            "Provide Water","Place a water source near hives in summer.",
            R.drawable.ic_tip_water, TipCategory.HIVE_CARE, R.color.honey_pale),
        BeeTip(7,"ತುಂಬಿ ಬೆಳೆ ಹೆಚ್ಚಿಸುತ್ತವೆ","ತುಂಬಿಗಳು ಬೆಳೆ ಇಳುವರಿ 20-30% ಹೆಚ್ಚಿಸುತ್ತವೆ.",
            "Bees Boost Yield","Bees increase crop yield by 20-30%.",
            R.drawable.ic_tip_bee_flower, TipCategory.GENERAL, R.color.nature_pale),
        BeeTip(8,"ಮಳೆಗಾಲ ಆರೈಕೆ","ಮಳೆಗಾಲದಲ್ಲಿ ಗೂಡು ಒದ್ದೆಯಾಗದಂತೆ ರಕ್ಷಿಸಿ.",
            "Monsoon Care","Protect hives from rain in monsoon.",
            R.drawable.ic_tip_rain, TipCategory.HIVE_CARE, R.color.honey_pale),
        BeeTip(9,"ರಾಣಿ ಪರೀಕ್ಷೆ","ಪ್ರತಿ 2 ವಾರಕ್ಕೊಮ್ಮೆ ರಾಣಿ ಇದ್ದಾಳೋ ಎಂದು ಪರೀಕ್ಷಿಸಿ.",
            "Check Queen","Inspect for queen every 2 weeks.",
            R.drawable.ic_tip_queen, TipCategory.HIVE_CARE, R.color.honey_pale),
        BeeTip(10,"ಎಚ್ಚರಿಕೆ ಕಳುಹಿಸಿ","ಸಿಂಪಡಿಸುವ ಮೊದಲು ಮಧು ಸಿರಿ ಮೂಲಕ ಎಚ್ಚರಿಕೆ ನೀಡಿ.",
            "Send Alert","Always notify beekeepers before spraying.",
            R.drawable.ic_tip_notify, TipCategory.GENERAL, R.color.nature_pale)
    )

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentTipsBinding.inflate(i, c, false); return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupChips()
        showTips(allTips)

        binding.headerCard.alpha = 0f
        binding.headerCard.animate().alpha(1f).setDuration(400).start()
    }

    private fun setupChips() {
        binding.chipAll.setOnCheckedChangeListener { _, c -> if (c) showTips(allTips) }
        binding.chipPesticides.setOnCheckedChangeListener { _, c ->
            if (c) showTips(allTips.filter { it.category == TipCategory.SAFE_PESTICIDES }) }
        binding.chipTiming.setOnCheckedChangeListener { _, c ->
            if (c) showTips(allTips.filter { it.category == TipCategory.TIMING }) }
        binding.chipBuffer.setOnCheckedChangeListener { _, c ->
            if (c) showTips(allTips.filter { it.category == TipCategory.BUFFER_ZONE }) }
        binding.chipHiveCare.setOnCheckedChangeListener { _, c ->
            if (c) showTips(allTips.filter { it.category == TipCategory.HIVE_CARE }) }
    }

    private fun showTips(tips: List<BeeTip>) {
        val adapter = TipsAdapter()
        binding.rvTips.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTips.adapter = adapter
        adapter.submitList(tips)
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
