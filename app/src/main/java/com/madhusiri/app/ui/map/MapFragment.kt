package com.madhusiri.app.ui.map

import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.content.Context
import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.madhusiri.app.R
import com.madhusiri.app.data.model.Hive
import com.madhusiri.app.data.model.SprayAlert
import com.madhusiri.app.data.model.UserType
import com.madhusiri.app.data.repository.MadhuSiriRepository
import com.madhusiri.app.databinding.FragmentMapBinding
import com.madhusiri.app.databinding.SheetAddHiveBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MapFragment : Fragment(), OnMapReadyCallback {
    private var _binding: FragmentMapBinding? = null
    private val binding get() = _binding!!
    private val repo = MadhuSiriRepository()
    private var map: GoogleMap? = null
    private val hiveMarkers = mutableMapOf<String, Marker>()
    private val alertCircles = mutableListOf<Circle>()
    private val alertMarkers = mutableListOf<Marker>()
    private var selectedPlace: LatLng? = null
    private var selectedPlaceMarker: Marker? = null
    private var selectedPlaceName: String = ""
    private var hasFocusedOnAlert = false
    private var pendingAlertPesticide: String? = null

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentMapBinding.inflate(i, c, false); return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (childFragmentManager.findFragmentById(R.id.mapView) as? SupportMapFragment)
            ?.getMapAsync(this)
        binding.fabAddHive.setOnClickListener { showAddHiveSheet() }
        pendingAlertPesticide = readPendingAlertPesticide()
        if (pendingAlertPesticide != null) {
            binding.fabAddHive.visibility = View.GONE
            binding.cardSelectedPlace.visibility = View.VISIBLE
            binding.tvSelectedPlace.text = getString(R.string.tap_map_to_send_alert)
        }
    }

    override fun onMapReady(gMap: GoogleMap) {
        map = gMap
        gMap.mapType = GoogleMap.MAP_TYPE_NORMAL
        gMap.uiSettings.isZoomControlsEnabled = true
        gMap.uiSettings.isMyLocationButtonEnabled = true
        gMap.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(15.3173, 75.7139), 9f))
        gMap.setOnMarkerClickListener { marker ->
            val hive = marker.tag as? Hive ?: return@setOnMarkerClickListener false
            showHiveSheet(hive)
            true
        }
        gMap.setOnMapClickListener { latLng -> selectPlace(latLng) }
        observeData()
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            try { repo.getAllHivesFlow().collect { updateMarkers(it) } }
            catch (e: Exception) { e.printStackTrace() }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            try { repo.getRecentSprayAlertsFlow().collect { updateCircles(it) } }
            catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun updateMarkers(hives: List<Hive>) {
        val m = map ?: return
        val uid = repo.currentUserId
        val now = System.currentTimeMillis()
        hiveMarkers.values.forEach { it.remove() }
        hiveMarkers.clear()
        hives.forEach { hive ->
            val color = when {
                hive.isCurrentlyClosed(now) -> BitmapDescriptorFactory.HUE_RED
                hive.ownerId == uid -> BitmapDescriptorFactory.HUE_YELLOW
                else -> BitmapDescriptorFactory.HUE_GREEN
            }
            m.addMarker(MarkerOptions()
                .position(LatLng(hive.latitude, hive.longitude))
                .title(hive.name)
                .snippet(getString(R.string.hive_marker_snippet, hive.ownerName, hive.colonyCount))
                .icon(BitmapDescriptorFactory.defaultMarker(color))
            )?.also { it.tag = hive; hiveMarkers[hive.id] = it }
        }
    }

    private fun updateCircles(alerts: List<SprayAlert>) {
        val m = map ?: return
        alertCircles.forEach { it.remove() }; alertCircles.clear()
        alertMarkers.forEach { it.remove() }; alertMarkers.clear()
        val validAlerts = alerts.filter { isValidLocation(it.latitude, it.longitude) }
        validAlerts.forEach { alert ->
            val alertPoint = LatLng(alert.latitude, alert.longitude)
            m.addCircle(CircleOptions()
                .center(alertPoint)
                .radius(2000.0)
                .strokeColor(Color.rgb(211, 47, 47))
                .strokeWidth(5f)
                .fillColor(Color.argb(70, 211, 47, 47))
            ).also { alertCircles.add(it) }
            m.addMarker(
                MarkerOptions()
                    .position(alertPoint)
                    .title(getString(R.string.spray_alert))
                    .snippet(getString(R.string.alert_marker_snippet, alert.village, alert.pesticide.ifBlank { getString(R.string.info_unavailable) }))
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
            )?.also { alertMarkers.add(it) }
        }
        if (!hasFocusedOnAlert && validAlerts.isNotEmpty()) {
            val latest = validAlerts.maxBy { it.sprayTime }
            m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(latest.latitude, latest.longitude), 13f))
            hasFocusedOnAlert = true
        }
    }

    private fun selectPlace(latLng: LatLng) {
        selectedPlace = latLng
        selectedPlaceName = ""
        selectedPlaceMarker?.remove()
        val coordinates = formatCoordinates(latLng)
        selectedPlaceMarker = map?.addMarker(
            MarkerOptions()
                .position(latLng)
                .title(getString(R.string.selected_place))
                .snippet(coordinates)
                .icon(blackMarkerIcon())
        )
        binding.cardSelectedPlace.visibility = View.VISIBLE
        binding.tvSelectedPlace.text = getString(R.string.selected_place_loading, coordinates)
        selectedPlaceMarker?.showInfoWindow()
        loadSelectedPlaceName(latLng)
        pendingAlertPesticide?.let { pesticide ->
            showSendAlertFromMapDialog(pesticide, latLng)
        }
    }

    private fun showSendAlertFromMapDialog(pesticide: String, latLng: LatLng) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.confirm_send_alert_title))
            .setMessage(getString(R.string.confirm_send_alert_message, pesticide))
            .setPositiveButton(getString(R.string.send_alert)) { _, _ ->
                sendAlertFromMapSelection(pesticide, latLng)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun sendAlertFromMapSelection(pesticide: String, latLng: LatLng) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val uid = repo.currentUserId
                val user = repo.getUser(uid) ?: run {
                    Toast.makeText(requireContext(), getString(R.string.login_first), Toast.LENGTH_SHORT).show()
                    return@launch
                }
                if (user.userType != UserType.FARMER) {
                    Toast.makeText(requireContext(), getString(R.string.only_farmer_can_send_alert), Toast.LENGTH_SHORT).show()
                    clearPendingAlertSelection()
                    return@launch
                }

                val nearbyHives = findNearbyHives(latLng, 2000f)
                if (nearbyHives.isEmpty()) {
                    Toast.makeText(requireContext(), getString(R.string.no_hives_in_radius), Toast.LENGTH_LONG).show()
                    return@launch
                }

                val placeName = withContext(Dispatchers.IO) { reverseGeocode(latLng) }
                val alertPlace = placeName.ifBlank { formatCoordinates(latLng) }
                val alert = SprayAlert(
                    farmerId = uid,
                    farmerName = user.name,
                    village = alertPlace,
                    latitude = latLng.latitude,
                    longitude = latLng.longitude,
                    pesticide = pesticide,
                    sprayTime = System.currentTimeMillis(),
                    durationHours = 4,
                    affectedHives = nearbyHives.map { it.id }.filter { it.isNotBlank() }
                )
                repo.sendSprayAlert(alert)
                repo.saveUser(user.copy(latitude = latLng.latitude, longitude = latLng.longitude))
                clearPendingAlertSelection()
                Toast.makeText(requireContext(), getString(R.string.alert_sent_with_hive_count, nearbyHives.size), Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.alert_send_failed, e.message), Toast.LENGTH_LONG).show()
            }
        }
    }

    private suspend fun findNearbyHives(center: LatLng, radiusMeters: Float): List<Hive> = withContext(Dispatchers.Default) {
        repo.getAllHives().filter { hive ->
            if (!isValidLocation(hive.latitude, hive.longitude)) return@filter false
            val result = FloatArray(1)
            Location.distanceBetween(center.latitude, center.longitude, hive.latitude, hive.longitude, result)
            result[0] <= radiusMeters
        }
    }

    private fun readPendingAlertPesticide(): String? {
        return requireContext()
            .getSharedPreferences("alert_location_selection", Context.MODE_PRIVATE)
            .getString("pending_pesticide", null)
            ?.takeIf { it.isNotBlank() }
    }

    private fun clearPendingAlertSelection() {
        requireContext()
            .getSharedPreferences("alert_location_selection", Context.MODE_PRIVATE)
            .edit()
            .remove("pending_pesticide")
            .apply()
        pendingAlertPesticide = null
        if (_binding != null) binding.fabAddHive.visibility = View.VISIBLE
    }

    private fun loadSelectedPlaceName(latLng: LatLng) {
        viewLifecycleOwner.lifecycleScope.launch {
            val placeName = withContext(Dispatchers.IO) { reverseGeocode(latLng) }
            if (_binding == null || selectedPlace != latLng) return@launch

            selectedPlaceName = placeName.ifBlank { getString(R.string.place_name_not_found) }
            val coordinates = formatCoordinates(latLng)
            selectedPlaceMarker?.title = selectedPlaceName
            selectedPlaceMarker?.snippet = coordinates
            binding.tvSelectedPlace.text = "$selectedPlaceName\n$coordinates"
            selectedPlaceMarker?.showInfoWindow()
        }
    }

    private fun reverseGeocode(latLng: LatLng): String {
        return try {
            val geocoder = Geocoder(requireContext(), Locale.getDefault())
            val address = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
                ?.firstOrNull()
            address?.toDisplayName().orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun Address.toDisplayName(): String {
        val parts = listOfNotNull(
            featureName,
            thoroughfare,
            subLocality,
            locality,
            subAdminArea,
            adminArea
        )
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        return parts.take(3).joinToString(", ").ifBlank {
            getAddressLine(0).orEmpty()
        }
    }

    private fun formatCoordinates(latLng: LatLng): String {
        return String.format(Locale.US, "%.5f, %.5f", latLng.latitude, latLng.longitude)
    }

    private fun isValidLocation(latitude: Double, longitude: Double): Boolean {
        return latitude in -90.0..90.0 &&
            longitude in -180.0..180.0 &&
            !(latitude == 0.0 && longitude == 0.0)
    }

    private fun Hive.isCurrentlyClosed(now: Long): Boolean {
        return isClosed && closedUntil > now
    }

    private fun showHiveSheet(hive: Hive) {
        val d = BottomSheetDialog(requireContext(), R.style.BottomSheetStyle)
        val b = SheetAddHiveBinding.inflate(layoutInflater)
        b.tvSheetTitle.text = hive.name
        b.etHiveName.setText(hive.name)
        b.etColonyCount.setText(hive.colonyCount.toString())
        if (hive.ownerId == repo.currentUserId) {
            b.btnDeleteHive.visibility = View.VISIBLE
            b.btnDeleteHive.setOnClickListener {
                d.dismiss()
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(getString(R.string.delete_hive_question))
                    .setPositiveButton(getString(R.string.delete)) { _, _ ->
                        viewLifecycleOwner.lifecycleScope.launch { repo.deleteHive(hive.id) }
                    }.setNegativeButton(getString(R.string.cancel), null).show()
            }
        }
        b.btnSaveHive.setOnClickListener { d.dismiss() }
        d.setContentView(b.root); d.show()
    }

    private fun showAddHiveSheet() {
        val d = BottomSheetDialog(requireContext(), R.style.BottomSheetStyle)
        val b = SheetAddHiveBinding.inflate(layoutInflater)
        b.tvSheetTitle.text = getString(R.string.add_new_hive)
        b.btnDeleteHive.visibility = View.GONE
        b.btnSaveHive.setOnClickListener {
            val name = b.etHiveName.text.toString().trim()
            if (name.isEmpty()) { b.tilHiveName.error = getString(R.string.enter_hive_name); return@setOnClickListener }
            val count = b.etColonyCount.text.toString().toIntOrNull() ?: 1
            val center = selectedPlace ?: map?.cameraPosition?.target ?: run { d.dismiss(); return@setOnClickListener }
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val user = repo.getUser(repo.currentUserId)
                    val hive = Hive(ownerId = repo.currentUserId, ownerName = user?.name ?: "",
                        name = name, latitude = center.latitude, longitude = center.longitude,
                        village = user?.village ?: "", colonyCount = count)
                    repo.addHive(hive)
                    d.dismiss()
                    Toast.makeText(requireContext(), getString(R.string.hive_added), Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), getString(R.string.error_with_message, e.message), Toast.LENGTH_SHORT).show()
                }
            }
        }
        d.setContentView(b.root); d.show()
    }

    private fun blackMarkerIcon(): BitmapDescriptor {
        val width = 48
        val height = 64
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        canvas.drawCircle(width / 2f, 22f, 18f, paint)
        val path = android.graphics.Path().apply {
            moveTo(width / 2f, height.toFloat())
            lineTo(width / 2f - 10f, 38f)
            lineTo(width / 2f + 10f, 38f)
            close()
        }
        canvas.drawPath(path, paint)
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
