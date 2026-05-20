package com.madhusiri.app.ui.health

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.madhusiri.app.R
import com.madhusiri.app.data.model.ColonyStrength
import com.madhusiri.app.data.model.Hive
import com.madhusiri.app.data.model.HiveHealthLog
import com.madhusiri.app.data.repository.MadhuSiriRepository
import com.madhusiri.app.databinding.FragmentHealthBinding
import com.madhusiri.app.databinding.SheetAddHealthLogBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class HealthFragment : Fragment() {
    private var _binding: FragmentHealthBinding? = null
    private val binding get() = _binding!!
    private val repo = MadhuSiriRepository()
    private var selectedHive: Hive? = null
    private var myHives = listOf<Hive>()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentHealthBinding.inflate(i, c, false); return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.fabAddLog.setOnClickListener { if (selectedHive != null) showAddLogSheet() else
            Toast.makeText(requireContext(), getString(R.string.select_hive_first), Toast.LENGTH_SHORT).show() }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repo.getMyHivesFlow(repo.currentUserId).collect { hives ->
                    if (_binding == null) return@collect
                    myHives = hives
                    if (hives.isEmpty()) {
                        binding.layoutEmptyHealth.visibility = View.VISIBLE
                        binding.layoutHealthContent.visibility = View.GONE
                    } else {
                        binding.layoutEmptyHealth.visibility = View.GONE
                        binding.layoutHealthContent.visibility = View.VISIBLE
                        setupSpinner(hives)
                        if (selectedHive == null) { selectedHive = hives[0]; loadLogs(hives[0]) }
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun setupSpinner(hives: List<Hive>) {
        val names = hives.map { "${it.name} (${it.colonyCount})" }
        binding.spinnerHive.adapter = ArrayAdapter(requireContext(),
            android.R.layout.simple_spinner_item, names).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        binding.spinnerHive.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: android.widget.AdapterView<*>?, v: View?, pos: Int, id: Long) {
                selectedHive = hives[pos]; loadLogs(hives[pos])
                binding.tvHiveName.text = hives[pos].name
                binding.tvColonyCount.text = getString(R.string.colonies_count, hives[pos].colonyCount)
                binding.tvHiveStatus.text = if (hives[pos].isClosed) getString(R.string.hive_closed) else getString(R.string.hive_open)
            }
            override fun onNothingSelected(p: android.widget.AdapterView<*>?) {}
        }
    }

    private fun loadLogs(hive: Hive) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repo.getHealthLogsFlow(hive.id).collect { logs ->
                    if (_binding == null) return@collect
                    if (logs.isEmpty()) {
                        binding.layoutNoLogs.visibility = View.VISIBLE
                        binding.chartHoney.visibility = View.GONE
                        binding.rvHealthLogs.visibility = View.GONE
                    } else {
                        binding.layoutNoLogs.visibility = View.GONE
                        binding.chartHoney.visibility = View.VISIBLE
                        binding.rvHealthLogs.visibility = View.VISIBLE
                        drawChart(logs); setupLogsList(logs); updateStats(logs)
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun drawChart(logs: List<HiveHealthLog>) {
        try {
            val sorted = logs.sortedBy { it.date }.takeLast(10)
            val entries = sorted.mapIndexed { i, log -> Entry(i.toFloat(), log.honeyKg) }
            val labels = sorted.map { SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date(it.date)) }
            val ds = LineDataSet(entries, getString(R.string.honey_dataset)).apply {
                color = requireContext().getColor(R.color.honey_primary)
                lineWidth = 3f; circleRadius = 5f
                setCircleColor(requireContext().getColor(R.color.honey_primary))
                setDrawFilled(true); fillColor = requireContext().getColor(R.color.honey_light)
                fillAlpha = 60; mode = LineDataSet.Mode.CUBIC_BEZIER
                valueTextColor = requireContext().getColor(R.color.text_secondary)
            }
            binding.chartHoney.apply {
                data = LineData(ds); description.isEnabled = false
                xAxis.valueFormatter = IndexAxisValueFormatter(labels)
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                xAxis.setDrawGridLines(false)
                axisLeft.axisMinimum = 0f; axisRight.isEnabled = false
                animateX(600); invalidate()
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun setupLogsList(logs: List<HiveHealthLog>) {
        val adapter = HealthLogAdapter()
        binding.rvHealthLogs.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
        binding.rvHealthLogs.adapter = adapter
        adapter.submitList(logs.take(5))
    }

    private fun updateStats(logs: List<HiveHealthLog>) {
        binding.tvTotalHoney.text = String.format(Locale.getDefault(), "%.1f %s", logs.sumOf { it.honeyKg.toDouble() }, getString(R.string.kg_short))
        val avg = logs.map { it.colonyStrength.ordinal }.average().toInt().coerceIn(0, 3)
        binding.tvAvgStrength.text = listOf(
            getString(R.string.strength_weak),
            getString(R.string.strength_medium),
            getString(R.string.strength_strong),
            getString(R.string.strength_very_strong)
        )[avg]
        val pct = if (logs.isEmpty()) 0 else
            (logs.count { it.queenPresent && !it.diseaseObserved } * 100 / logs.size)
        binding.tvHealthScore.text = "$pct%"
    }

    private fun showAddLogSheet() {
        val d = BottomSheetDialog(requireContext(), R.style.BottomSheetStyle)
        val b = SheetAddHealthLogBinding.inflate(layoutInflater)
        val opts = arrayOf(
            getString(R.string.strength_weak),
            getString(R.string.strength_medium),
            getString(R.string.strength_strong),
            getString(R.string.strength_very_strong)
        )
        b.spinnerStrength.adapter = ArrayAdapter(requireContext(),
            android.R.layout.simple_spinner_item, opts).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        b.spinnerStrength.setSelection(1)
        b.btnSaveLog.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val log = HiveHealthLog(hiveId = selectedHive!!.id,
                        honeyKg = b.etHoneyKg.text.toString().toFloatOrNull() ?: 0f,
                        queenPresent = b.cbQueenPresent.isChecked,
                        diseaseObserved = b.cbDisease.isChecked,
                        generalNotes = b.etNotes.text.toString().trim(),
                        colonyStrength = ColonyStrength.values()[b.spinnerStrength.selectedItemPosition],
                        loggedBy = repo.currentUserId)
                    repo.addHealthLog(log)
                    d.dismiss()
                    Toast.makeText(requireContext(), getString(R.string.log_saved), Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), getString(R.string.error_with_message, e.message), Toast.LENGTH_SHORT).show()
                }
            }
        }
        d.setContentView(b.root); d.show()
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
