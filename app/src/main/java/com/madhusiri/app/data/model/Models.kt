package com.madhusiri.app.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

enum class UserType { BEEKEEPER, FARMER }

@Parcelize
data class User(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val village: String = "",
    val userType: UserType = UserType.BEEKEEPER,
    val fcmToken: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class Hive(
    val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val village: String = "",
    val colonyCount: Int = 1,
    val isActive: Boolean = true,
    val isClosed: Boolean = false,
    val closedUntil: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class SprayAlert(
    val id: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val village: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val pesticide: String = "",
    val sprayTime: Long = System.currentTimeMillis(),
    val durationHours: Int = 4,
    val radius: Float = 2000f, // 2km in meters
    val status: AlertStatus = AlertStatus.ACTIVE,
    val affectedHives: List<String> = emptyList()
) : Parcelable

enum class AlertStatus { ACTIVE, EXPIRED, CANCELLED }

@Parcelize
data class HiveHealthLog(
    val id: String = "",
    val hiveId: String = "",
    val date: Long = System.currentTimeMillis(),
    val colonyStrength: ColonyStrength = ColonyStrength.MEDIUM,
    val queenPresent: Boolean = true,
    val honeyKg: Float = 0f,
    val diseaseObserved: Boolean = false,
    val diseaseNotes: String = "",
    val generalNotes: String = "",
    val loggedBy: String = ""
) : Parcelable

enum class ColonyStrength { WEAK, MEDIUM, STRONG, VERY_STRONG }

data class BeeTip(
    val id: Int,
    val titleKannada: String,
    val descKannada: String,
    val titleEnglish: String,
    val descEnglish: String,
    val iconRes: Int,
    val category: TipCategory,
    val colorRes: Int
)

enum class TipCategory { SAFE_PESTICIDES, TIMING, BUFFER_ZONE, HIVE_CARE, GENERAL }

data class DashboardStats(
    val activeHives: Int = 0,
    val nearbyAlerts: Int = 0,
    val closedHives: Int = 0,
    val totalHoneyKg: Float = 0f,
    val isSafeToForage: Boolean = true
)
