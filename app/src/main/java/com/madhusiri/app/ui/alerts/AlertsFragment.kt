package com.madhusiri.app.ui.alerts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.madhusiri.app.data.model.SprayAlert
import com.madhusiri.app.data.repository.MadhuSiriRepository
import com.madhusiri.app.databinding.FragmentAlertsBinding
import com.madhusiri.app.utils.TimeUtils
import kotlinx.coroutines.launch

class AlertsFragment : Fragment() {
    private var _binding: FragmentAlertsBinding? = null
    private val binding get() = _binding!!
    private val repo = MadhuSiriRepository()
    private val adapter = AlertsAdapter { alert -> showAlertDetails(alert) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _binding = FragmentAlertsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvAlerts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAlerts.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repo.getActiveAlertsFlow().collect { alerts ->
                    if (_binding == null) return@collect
                    if (alerts.isEmpty()) {
                        adapter.submitList(emptyList())
                        binding.rvAlerts.visibility = View.GONE
                        binding.layoutEmptyAlerts.visibility = View.VISIBLE
                        binding.tvAlertCount.text = getString(com.madhusiri.app.R.string.no_alerts_count)
                    } else {
                        binding.rvAlerts.visibility = View.VISIBLE
                        binding.layoutEmptyAlerts.visibility = View.GONE
                        binding.tvAlertCount.text = resources.getQuantityString(
                            com.madhusiri.app.R.plurals.active_alerts_count,
                            alerts.size,
                            alerts.size
                        )
                        adapter.submitList(alerts)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        binding.headerCard.alpha = 0f
        binding.headerCard.animate().alpha(1f).setDuration(400).start()
    }

    private fun showAlertDetails(alert: SprayAlert) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(com.madhusiri.app.R.string.spray_alert))
            .setMessage(
                getString(
                    com.madhusiri.app.R.string.alert_details,
                    alert.farmerName,
                    alert.village,
                    alert.pesticide.ifBlank { getString(com.madhusiri.app.R.string.info_unavailable) },
                    TimeUtils.formatRelativeTime(alert.sprayTime),
                    alert.durationHours
                )
            )
            .setPositiveButton(com.madhusiri.app.R.string.ok, null)
            .show()
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}

class SpacingDecoration(private val spaceDp: Int) : androidx.recyclerview.widget.RecyclerView.ItemDecoration() {
    override fun getItemOffsets(out: android.graphics.Rect, view: View,
        parent: androidx.recyclerview.widget.RecyclerView, state: androidx.recyclerview.widget.RecyclerView.State) {
        out.bottom = spaceDp
    }
}
