package com.madhusiri.app.ui.home

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.os.Bundle
import android.content.Intent
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.graphics.Typeface
import android.os.Build
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.core.os.LocaleListCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.android.gms.maps.model.LatLng
import com.madhusiri.app.R
import com.madhusiri.app.data.model.SprayAlert
import com.madhusiri.app.data.model.User
import com.madhusiri.app.data.model.UserType
import com.madhusiri.app.data.model.Hive
import com.madhusiri.app.data.repository.MadhuSiriRepository
import com.madhusiri.app.databinding.FragmentHomeBinding
import com.madhusiri.app.ui.AuthActivity
import com.madhusiri.app.utils.AnimUtils
import com.madhusiri.app.utils.TimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val repository = MadhuSiriRepository()
    private var currentUser: com.madhusiri.app.data.model.User? = null
    private val seenAlertIds = mutableSetOf<String>()
    private var alertsInitialized = false
    private var latestHives: List<Hive> = emptyList()
    private var latestMyHives: List<Hive> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        updateTimeGreeting()
        setupClickListeners()
        animateCards()
        loadData()
    }

    private fun loadData() {
        val uid = try { repository.currentUserId } catch (e: Exception) { return }
        if (uid.isEmpty()) return

        // Observe user
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repository.getUserFlow(uid).collect { user ->
                    currentUser = user
                    if (_binding != null) user?.let {
                        updateUI(it)
                        updateDashboardStats()
                    }
                }
            } catch (e: Exception) { /* Firebase not configured */ }
        }

        // Observe all hives
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repository.getAllHivesFlow().collect { hives ->
                    if (_binding == null) return@collect
                    latestHives = hives
                    updateDashboardStats()
                }
            } catch (e: Exception) { /* ignore */ }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repository.getMyHivesFlow(uid).collect { hives ->
                    if (_binding == null) return@collect
                    latestMyHives = hives
                    updateDashboardStats()
                }
            } catch (e: Exception) { /* ignore */ }
        }

        // Observe alerts
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repository.getActiveAlertsFlow().collect { alerts ->
                    if (_binding == null) return@collect
                    binding.tvAlertsCount.text = alerts.size.toString()
                    maybeNotifyNewAlerts(alerts)
                    if (alerts.isNotEmpty()) {
                        showAlertBanner(alerts.first())
                    } else {
                        binding.cardAlertBanner.visibility = View.GONE
                        binding.cardSafeStatus.visibility = View.VISIBLE
                        binding.tvForagingStatus.text = getString(R.string.foraging_safe_with_icon)
                        binding.tvForagingStatus.setTextColor(requireContext().getColor(R.color.nature_primary))
                    }
                }
            } catch (e: Exception) { /* ignore */ }
        }
    }

    private fun updateUI(user: com.madhusiri.app.data.model.User) {
        binding.tvWelcomeUser.text = getString(R.string.greeting_user, user.name)
        binding.tvVillage.text = getString(R.string.location_with_pin, user.village)
        updateLanguageButton()
        if (user.userType == UserType.BEEKEEPER) {
            binding.layoutBeekeeperActions.visibility = View.VISIBLE
            binding.layoutFarmerActions.visibility = View.GONE
            binding.tvUserTypeLabel.text = getString(R.string.user_type_beekeeper)
            binding.fabEmergency.text = getString(R.string.view_alerts)
        } else {
            binding.layoutBeekeeperActions.visibility = View.GONE
            binding.layoutFarmerActions.visibility = View.VISIBLE
            binding.tvUserTypeLabel.text = getString(R.string.user_type_farmer)
            binding.fabEmergency.text = getString(R.string.spray_alert)
        }
    }

    private fun updateDashboardStats() {
        if (_binding == null) return
        val user = currentUser
        val hivesForDashboard = if (user?.userType == UserType.BEEKEEPER) {
            latestMyHives
        } else {
            latestHives
        }
        val now = System.currentTimeMillis()
        val openHives = hivesForDashboard.count { it.isActive && !it.isCurrentlyClosed(now) }
        val closedHives = hivesForDashboard.count { it.isCurrentlyClosed(now) }
        binding.tvActiveHivesCount.text = openHives.toString()
        binding.tvClosedHivesCount.text = closedHives.toString()
    }

    private fun updateTimeGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        binding.tvGreeting.text = when (hour) {
            in 5..11 -> getString(R.string.good_morning)
            in 12..16 -> getString(R.string.good_afternoon)
            in 17..20 -> getString(R.string.good_evening)
            else -> getString(R.string.good_night)
        }
    }

    private fun showAlertBanner(alert: SprayAlert) {
        if (_binding == null) return
        binding.cardAlertBanner.visibility = View.VISIBLE
        binding.cardSafeStatus.visibility = View.GONE
        binding.tvAlertFarmer.text = alert.farmerName
        binding.tvAlertVillage.text = alert.village
        binding.tvAlertPesticide.text = getString(R.string.pesticide_value, alert.pesticide.ifBlank { getString(R.string.info_unavailable) })
        binding.tvAlertTime.text = TimeUtils.formatRelativeTime(alert.sprayTime)
        binding.tvForagingStatus.text = getString(R.string.spray_active_with_icon)
        binding.tvForagingStatus.setTextColor(requireContext().getColor(R.color.alert_orange))
        binding.btnCloseHivesAction.setOnClickListener { showCloseHiveDialog() }
    }

    private fun showCloseHiveDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.close_hive_question))
            .setMessage(getString(R.string.close_hive_message))
            .setPositiveButton(getString(R.string.yes_close)) { _, _ -> closeMyHives() }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun closeMyHives() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val uid = repository.currentUserId
                if (uid.isBlank()) {
                    Toast.makeText(requireContext(), "ಮೊದಲು ಲಾಗಿನ್ ಮಾಡಿ", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val closedCount = repository.closeMyHives(uid, 4)
                if (_binding != null) {
                    latestHives = latestHives.map {
                        if (it.ownerId == uid) it.copy(isClosed = true, closedUntil = System.currentTimeMillis() + 4 * 3600_000L) else it
                    }
                    latestMyHives = latestMyHives.map {
                        it.copy(isClosed = true, closedUntil = System.currentTimeMillis() + 4 * 3600_000L)
                    }
                    updateDashboardStats()
                    if (closedCount > 0) {
                        AnimUtils.showSuccessSnackbar(binding.root, getString(R.string.hives_closed_success, closedCount))
                    } else {
                        Toast.makeText(requireContext(), getString(R.string.no_hives_found), Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.close_hive_failed, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun maybeNotifyNewAlerts(alerts: List<SprayAlert>) {
        val user = currentUser ?: return
        if (user.userType != UserType.BEEKEEPER) {
            seenAlertIds.clear()
            seenAlertIds.addAll(alerts.map { it.id })
            alertsInitialized = true
            return
        }

        if (!alertsInitialized) {
            seenAlertIds.addAll(alerts.map { it.id })
            alertsInitialized = true
            return
        }

        alerts
            .filter { it.id.isNotBlank() && it.id !in seenAlertIds && it.farmerId != user.uid }
            .forEach { alert ->
                showSprayAlertNotification(alert)
                seenAlertIds.add(alert.id)
            }
    }

    private fun showSprayAlertNotification(alert: SprayAlert) {
        val context = context ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val channelId = "spray_alert_channel"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.spray_alert),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.pesticide_spray_alerts)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(context, com.madhusiri.app.ui.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = getString(R.string.notification_body, alert.farmerName, alert.pesticide.ifBlank { getString(R.string.pesticide) })
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_bee_notification)
            .setContentTitle(getString(R.string.spray_alert_with_icon))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(ContextCompat.getColor(context, R.color.alert_red))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .build()

        manager.notify(alert.id.hashCode(), notification)
    }

    private fun setupClickListeners() {
        binding.btnSprayAlert.setOnClickListener {
            AnimUtils.pulse(it)
            showSprayAlertDialog()
        }
        binding.btnViewMap.setOnClickListener {
            AnimUtils.pulse(it)
            findNavController().navigate(R.id.action_home_to_map)
        }
        binding.btnViewTips.setOnClickListener {
            AnimUtils.pulse(it)
            findNavController().navigate(R.id.action_home_to_tips)
        }
        binding.fabEmergency.setOnClickListener {
            AnimUtils.pulse(it)
            if (currentUser?.userType == UserType.BEEKEEPER) {
                findNavController().navigate(R.id.action_home_to_alerts)
            } else {
                showSprayAlertDialog()
            }
        }
        binding.btnLogout.setOnClickListener { showLogoutDialog() }
        binding.btnLanguage.setOnClickListener { toggleLanguage() }
    }

    private fun showLogoutDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.logout))
            .setMessage(getString(R.string.logout_message))
            .setPositiveButton(getString(R.string.logout)) { _, _ -> logout() }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun toggleLanguage() {
        val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        val next = if (current == "en") "kn" else "en"
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(next))
    }

    private fun updateLanguageButton() {
        val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        binding.btnLanguage.text = if (current == "en") "ಕನ್ನಡ" else "English"
    }

    private fun logout() {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (_: Exception) {}

        val intent = Intent(requireContext(), AuthActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
    }

    private fun showSprayAlertDialog() {
        val pesticides = resources.getStringArray(R.array.pesticide_options)

        val density = resources.displayMetrics.density
        val list = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt(), 0)
        }
        var dialog: androidx.appcompat.app.AlertDialog? = null

        pesticides.forEach { pesticide ->
            val row = TextView(requireContext()).apply {
                text = pesticide
                textSize = 17f
                typeface = Typeface.create("sans", Typeface.NORMAL)
                setTextColor(requireContext().getColor(R.color.text_primary))
                minHeight = (52 * density).toInt()
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding((16 * density).toInt(), 0, (16 * density).toInt(), 0)
                isClickable = true
                isFocusable = true
                setBackgroundResource(android.R.drawable.list_selector_background)
                setOnClickListener {
                    dialog?.dismiss()
                    if (pesticide == pesticides.last()) {
                        showCustomPesticideDialog()
                    } else {
                        beginMapAlertLocationSelection(pesticide)
                    }
                }
            }
            list.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }

        dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.spray_alert_with_icon))
            .setMessage(getString(R.string.which_pesticide))
            .setView(list)
            .setNegativeButton(getString(R.string.cancel), null)
            .create()
        dialog.show()
    }

    private fun showCustomPesticideDialog() {
        val input = EditText(requireContext()).apply {
            hint = getString(R.string.pesticide_name)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            setSingleLine(true)
            setPadding(48, 16, 48, 16)
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.add_pesticide))
            .setView(input)
            .setPositiveButton(getString(R.string.send_alert)) { _, _ ->
                val pesticide = input.text.toString().trim()
                beginMapAlertLocationSelection(pesticide.ifBlank { resources.getStringArray(R.array.pesticide_options).last() })
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun beginMapAlertLocationSelection(pesticide: String) {
        requireContext()
            .getSharedPreferences("alert_location_selection", Context.MODE_PRIVATE)
            .edit()
            .putString("pending_pesticide", pesticide)
            .apply()
        Toast.makeText(requireContext(), getString(R.string.tap_map_to_send_alert), Toast.LENGTH_LONG).show()
        findNavController().navigate(R.id.action_home_to_map)
    }

    private fun showAlertLocationDialog(pesticide: String) {
        val input = EditText(requireContext()).apply {
            hint = getString(R.string.alert_location_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            setSingleLine(true)
            setPadding(48, 16, 48, 16)
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.alert_location_title))
            .setMessage(getString(R.string.alert_location_message))
            .setView(input)
            .setPositiveButton(getString(R.string.use_typed_location)) { _, _ ->
                val place = input.text.toString().trim()
                if (place.isBlank()) {
                    Toast.makeText(requireContext(), getString(R.string.enter_alert_location), Toast.LENGTH_SHORT).show()
                } else {
                    sendSprayAlert(pesticide, place)
                }
            }
            .setNegativeButton(getString(R.string.use_current_location)) { _, _ ->
                sendSprayAlert(pesticide, null)
            }
            .show()
    }

    private fun sendSprayAlert(pesticide: String, typedLocation: String?) {
        val pesticideName = pesticide.trim()
        if (pesticideName.isBlank()) {
            Toast.makeText(requireContext(), getString(R.string.enter_pesticide_name), Toast.LENGTH_SHORT).show()
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val uid = repository.currentUserId
                if (uid.isBlank()) {
                    Toast.makeText(requireContext(), getString(R.string.login_first), Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val user: User = currentUser ?: repository.getUser(uid) ?: run {
                    Toast.makeText(requireContext(), getString(R.string.farmer_info_missing), Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val alertLocation = resolveAlertLocation(user, typedLocation) ?: run {
                    Toast.makeText(requireContext(), getString(R.string.location_missing), Toast.LENGTH_LONG).show()
                    return@launch
                }
                val nearbyHives = findNearbyHives(alertLocation, 2000f)
                if (nearbyHives.isEmpty()) {
                    Toast.makeText(requireContext(), getString(R.string.no_hives_in_radius), Toast.LENGTH_LONG).show()
                    return@launch
                }
                val alert = SprayAlert(
                    farmerId = uid,
                    farmerName = user.name,
                    village = typedLocation?.ifBlank { user.village } ?: user.village,
                    latitude = alertLocation.latitude,
                    longitude = alertLocation.longitude,
                    pesticide = pesticideName,
                    sprayTime = System.currentTimeMillis(),
                    durationHours = 4,
                    affectedHives = nearbyHives.map { it.id }.filter { it.isNotBlank() }
                )
                val alertId = repository.sendSprayAlert(alert)
                repository.saveUser(user.copy(latitude = alertLocation.latitude, longitude = alertLocation.longitude))
                currentUser = user.copy(latitude = alertLocation.latitude, longitude = alertLocation.longitude)
                if (_binding != null) {
                    binding.tvAlertsCount.text = (binding.tvAlertsCount.text.toString().toIntOrNull()?.plus(1) ?: 1).toString()
                    AnimUtils.showSuccessSnackbar(binding.root, getString(R.string.alert_sent_with_pesticide, pesticideName))
                }
                if (alertId.isBlank()) throw IllegalStateException("Alert was not saved")
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.alert_send_failed, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    private suspend fun resolveAlertLocation(user: User, typedLocation: String?): LatLng? {
        if (!typedLocation.isNullOrBlank()) {
            return geocodeVillage(typedLocation)
        }
        if (isValidLocation(user.latitude, user.longitude)) {
            return LatLng(user.latitude, user.longitude)
        }

        getDeviceLocation()?.let { return LatLng(it.latitude, it.longitude) }
        return geocodeVillage(user.village)
    }

    private suspend fun findNearbyHives(center: LatLng, radiusMeters: Float): List<Hive> = withContext(Dispatchers.Default) {
        repository.getAllHives().filter { hive ->
            if (!isValidLocation(hive.latitude, hive.longitude)) return@filter false
            val result = FloatArray(1)
            Location.distanceBetween(center.latitude, center.longitude, hive.latitude, hive.longitude, result)
            result[0] <= radiusMeters
        }
    }

    private suspend fun getDeviceLocation(): Location? {
        val context = context ?: return null
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return null

        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            client.lastLocation.await()
                ?: client.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    CancellationTokenSource().token
                ).await()
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun geocodeVillage(village: String): LatLng? = withContext(Dispatchers.IO) {
        if (village.isBlank()) return@withContext null
        try {
            val address = Geocoder(requireContext(), Locale.getDefault())
                .getFromLocationName("$village, Karnataka, India", 1)
                ?.firstOrNull()
            val lat = address?.latitude ?: return@withContext null
            val lng = address.longitude
            if (isValidLocation(lat, lng)) LatLng(lat, lng) else null
        } catch (_: Exception) {
            null
        }
    }

    private fun isValidLocation(latitude: Double, longitude: Double): Boolean {
        return latitude in -90.0..90.0 &&
            longitude in -180.0..180.0 &&
            !(latitude == 0.0 && longitude == 0.0)
    }

    private fun com.madhusiri.app.data.model.Hive.isCurrentlyClosed(now: Long): Boolean {
        return isClosed && closedUntil > now
    }

    private fun animateCards() {
        val views = listOf(binding.cardWelcome, binding.cardSafeStatus, binding.cardStats)
        views.forEachIndexed { i, v ->
            v.alpha = 0f
            v.translationY = 60f
            v.animate().alpha(1f).translationY(0f).setDuration(400).setStartDelay((i * 120).toLong()).start()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
