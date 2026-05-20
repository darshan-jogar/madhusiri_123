package com.madhusiri.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.madhusiri.app.data.model.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class MadhuSiriRepository {

    private val auth: FirebaseAuth? by lazy {
        try { FirebaseAuth.getInstance() } catch (e: Exception) { null }
    }
    private val db: FirebaseFirestore? by lazy {
        try { FirebaseFirestore.getInstance() } catch (e: Exception) { null }
    }

    val currentUserId: String
        get() = try { auth?.currentUser?.uid ?: "" } catch (e: Exception) { "" }

    // ── USER ──────────────────────────────────────────────────────

    suspend fun saveUser(user: User) {
        try { db?.collection("users")?.document(user.uid)?.set(user)?.await() }
        catch (e: Exception) { e.printStackTrace() }
    }

    suspend fun getUser(uid: String): User? = try {
        db?.collection("users")?.document(uid)?.get()?.await()?.toObject(User::class.java)
    } catch (e: Exception) { null }

    fun getUserFlow(uid: String): Flow<User?> = callbackFlow {
        val firestore = db ?: run { trySend(null); close(); return@callbackFlow }
        val reg = firestore.collection("users").document(uid)
            .addSnapshotListener { snap, _ -> trySend(snap?.toObject(User::class.java)) }
        awaitClose { reg.remove() }
    }

    // ── HIVES ──────────────────────────────────────────────────────

    suspend fun addHive(hive: Hive): String {
        return try {
            val col = db?.collection("hives") ?: return ""
            val doc = col.document()
            doc.set(hive.copy(id = doc.id)).await()
            doc.id
        } catch (e: Exception) { "" }
    }

    suspend fun updateHive(hive: Hive) {
        try { db?.collection("hives")?.document(hive.id)?.set(hive)?.await() }
        catch (e: Exception) { e.printStackTrace() }
    }

    suspend fun deleteHive(hiveId: String) {
        try { db?.collection("hives")?.document(hiveId)?.delete()?.await() }
        catch (e: Exception) { e.printStackTrace() }
    }

    suspend fun closeHive(hiveId: String, hours: Int) {
        try {
            val closedUntil = System.currentTimeMillis() + (hours * 3600_000L)
            db?.collection("hives")?.document(hiveId)
                ?.update("isClosed", true, "closedUntil", closedUntil)?.await()
        } catch (e: Exception) { e.printStackTrace() }
    }

    suspend fun closeMyHives(ownerId: String, hours: Int): Int {
        val firestore = db ?: throw IllegalStateException("Firestore not configured")
        val hives = firestore.collection("hives")
            .whereEqualTo("ownerId", ownerId)
            .get()
            .await()
        if (hives.isEmpty) return 0

        val closedUntil = System.currentTimeMillis() + (hours * 3600_000L)
        val batch = firestore.batch()
        hives.documents.forEach { doc ->
            batch.update(doc.reference, mapOf(
                "isClosed" to true,
                "closedUntil" to closedUntil
            ))
        }
        batch.commit().await()
        return hives.size()
    }

    fun getMyHivesFlow(ownerId: String): Flow<List<Hive>> = callbackFlow {
        val firestore = db ?: run { trySend(emptyList()); close(); return@callbackFlow }
        // Simple single-field query - no composite index needed
        val reg = firestore.collection("hives")
            .whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snap, err ->
                if (err != null) { trySend(emptyList()); return@addSnapshotListener }
                trySend(snap?.toObjects(Hive::class.java) ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    fun getAllHivesFlow(): Flow<List<Hive>> = callbackFlow {
        val firestore = db ?: run { trySend(emptyList()); close(); return@callbackFlow }
        // Simple collection read - no index needed
        val reg = firestore.collection("hives")
            .addSnapshotListener { snap, err ->
                if (err != null) { trySend(emptyList()); return@addSnapshotListener }
                trySend(snap?.toObjects(Hive::class.java) ?: emptyList())
            }
        awaitClose { reg.remove() }
    }

    suspend fun getAllHives(): List<Hive> {
        val firestore = db ?: return emptyList()
        return try {
            firestore.collection("hives").get().await().toObjects(Hive::class.java)
        } catch (e: Exception) { emptyList() }
    }

    // ── SPRAY ALERTS ───────────────────────────────────────────────

    suspend fun sendSprayAlert(alert: SprayAlert): String {
        val col = db?.collection("spray_alerts")
            ?: throw IllegalStateException("Firestore not configured")
        return try {
            val doc = col.document()
            val savedAlert = alert.copy(id = doc.id)
            doc.set(savedAlert).await()
            createSprayNotificationRequest(savedAlert)
            doc.id
        } catch (e: Exception) {
            throw e
        }
    }

    private suspend fun createSprayNotificationRequest(alert: SprayAlert) {
        val firestore = db ?: return
        try {
            firestore.collection("notification_requests")
                .document(alert.id)
                .set(mapOf(
                    "type" to "spray_alert",
                    "title" to "🚨 ಸಿಂಪಡಣೆ ಎಚ್ಚರಿಕೆ",
                    "body" to "${alert.farmerName} ಅವರು ${alert.pesticide.ifBlank { "ಕೀಟನಾಶಕ" }} ಸಿಂಪಡಿಸುತ್ತಿದ್ದಾರೆ. ಗೂಡು ಮುಚ್ಚಿ!",
                    "village" to alert.village,
                    "latitude" to alert.latitude,
                    "longitude" to alert.longitude,
                    "alertId" to alert.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "processed" to false
                ))
                .await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateFcmToken(uid: String, token: String) {
        try {
            db?.collection("users")?.document(uid)?.update("fcmToken", token)?.await()
        } catch (e: Exception) { e.printStackTrace() }
    }

    fun getActiveAlertsFlow(): Flow<List<SprayAlert>> = callbackFlow {
        val firestore = db ?: run { trySend(emptyList()); close(); return@callbackFlow }
        // Read the collection directly and sort/filter locally to avoid query/index surprises.
        val reg = firestore.collection("spray_alerts")
            .addSnapshotListener { snap, err ->
                if (err != null) { trySend(emptyList()); return@addSnapshotListener }
                val now = System.currentTimeMillis()
                val active = (snap?.toObjects(SprayAlert::class.java) ?: emptyList())
                    .filter { it.status == AlertStatus.ACTIVE &&
                              it.sprayTime + (it.durationHours * 3600_000L) > now }
                    .sortedByDescending { it.sprayTime }
                    .take(50)
                trySend(active)
        }
        awaitClose { reg.remove() }
    }

    fun getRecentSprayAlertsFlow(): Flow<List<SprayAlert>> = callbackFlow {
        val firestore = db ?: run { trySend(emptyList()); close(); return@callbackFlow }
        val reg = firestore.collection("spray_alerts")
            .addSnapshotListener { snap, err ->
                if (err != null) { trySend(emptyList()); return@addSnapshotListener }
                val oneDayAgo = System.currentTimeMillis() - 24 * 3600_000L
                val alerts = (snap?.toObjects(SprayAlert::class.java) ?: emptyList())
                    .filter { it.sprayTime >= oneDayAgo }
                    .sortedByDescending { it.sprayTime }
                    .take(50)
                trySend(alerts)
            }
        awaitClose { reg.remove() }
    }

    // ── HEALTH LOGS ────────────────────────────────────────────────

    suspend fun addHealthLog(log: HiveHealthLog): String {
        return try {
            val col = db?.collection("hive_health") ?: return ""
            val doc = col.document()
            doc.set(log.copy(id = doc.id)).await()
            doc.id
        } catch (e: Exception) { "" }
    }

    fun getHealthLogsFlow(hiveId: String): Flow<List<HiveHealthLog>> = callbackFlow {
        val firestore = db ?: run { trySend(emptyList()); close(); return@callbackFlow }
        // Single-field query + orderBy on same field - no composite index needed
        val reg = firestore.collection("hive_health")
            .whereEqualTo("hiveId", hiveId)
            .addSnapshotListener { snap, err ->
                if (err != null) { trySend(emptyList()); return@addSnapshotListener }
                val sorted = (snap?.toObjects(HiveHealthLog::class.java) ?: emptyList())
                    .sortedByDescending { it.date }.take(30)
                trySend(sorted)
            }
        awaitClose { reg.remove() }
    }
}
