package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.DriverProfile
import com.example.data.model.FleetVehicle
import com.example.data.model.HeadlightColor
import com.example.data.model.RimStyle
import com.example.data.model.RoofAccessory
import com.example.data.model.TripRecord
import com.example.data.model.UpgradePart
import com.example.data.model.VehicleSpec
import com.example.data.model.WeatherType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TaxiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengemudi harus login dengan Google sebelum mengakses data.")
    }

    fun observeDriverProfile(userId: String): Flow<DriverProfile?> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            DriverProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeFleet(userId: String): Flow<List<FleetVehicle>> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId/vehicles"
        emitAll(
            db.collection("users").document(userId).collection("vehicles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FleetVehicle::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTrips(userId: String): Flow<List<TripRecord>> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId/trips"
        emitAll(
            db.collection("users").document(userId).collection("trips")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TripRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDriverInitialized(userId: String, displayName: String?): Result<Unit> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "UID pengguna tidak sesuai." }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val cleanName = (displayName?.trim()?.take(45)).orEmpty().ifBlank { "Driver Nusantara" }
                val profilePayload = mapOf(
                    "userId" to uid,
                    "driverName" to cleanName,
                    "balance" to 75_000L,
                    "totalEarnings" to 0L,
                    "totalTrips" to 0L,
                    "ratingSum" to 5.0,
                    "ratingCount" to 1L,
                    "activeVehicleId" to VehicleSpec.LCGC_BRIO.key,
                    "fuelLevel" to 100L,
                    "gameHour" to 8L,
                    "gameMinute" to 30L,
                    "weatherType" to WeatherType.CERAH.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(profilePayload).await()
            }

            val vehiclesRef = userRef.collection("vehicles")
            val existingVehicles = vehiclesRef.get().await().documents.map { it.id }.toSet()

            VehicleSpec.entries.forEachIndexed { idx, spec ->
                if (spec.key !in existingVehicles) {
                    currentPath = "users/$uid/vehicles/${spec.key}"
                    val defaultColor = when (spec) {
                        VehicleSpec.LCGC_BRIO -> "#10B981"
                        VehicleSpec.MPV_AVANZA -> "#2563EB"
                        VehicleSpec.SEDAN_CIVIC -> "#1E293B"
                        VehicleSpec.EV_IONIQ -> "#06B6D4"
                    }
                    val vehiclePayload = mapOf(
                        "userId" to uid,
                        "vehicleKey" to spec.key,
                        "unlocked" to (spec == VehicleSpec.LCGC_BRIO),
                        "engineLevel" to 1L,
                        "handlingLevel" to 1L,
                        "efficiencyLevel" to 1L,
                        "gpsLevel" to 1L,
                        "paintColorHex" to defaultColor,
                        "rimStyle" to if (spec == VehicleSpec.EV_IONIQ) RimStyle.AERO.name else RimStyle.STANDAR.name,
                        "roofAccessory" to RoofAccessory.TAXI_LAMP.name,
                        "headlightColor" to if (spec.isElectric) HeadlightColor.XENON_BLUE.name else HeadlightColor.LED_WHITE.name,
                        "plateNumber" to "B ${1420 + idx * 17} NTK",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    vehiclesRef.document(spec.key).set(vehiclePayload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun recordCompletedTrip(
        userId: String,
        trip: TripRecord,
        newBalance: Long,
        newTotalEarnings: Long,
        newTotalTrips: Long,
        newRatingSum: Double,
        newRatingCount: Long,
        newFuelLevel: Long,
        gameHour: Long,
        gameMinute: Long,
        weatherType: WeatherType
    ): Result<Unit> {
        var docPath = "users/$userId/trips"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi pengemudi berubah." }

            val tripRef = db.collection("users").document(uid).collection("trips").document()
            docPath = tripRef.path
            val tripPayload = mapOf(
                "userId" to uid,
                "passengerName" to trip.passengerName.take(50),
                "pickupName" to trip.pickupName.take(60),
                "dropoffName" to trip.dropoffName.take(60),
                "vehicleKey" to trip.vehicleKey,
                "distanceMeters" to trip.distanceMeters.coerceIn(0L, 100_000L),
                "baseFare" to trip.baseFare.coerceAtLeast(0L),
                "weatherBonus" to trip.weatherBonus.coerceAtLeast(0L),
                "tipAmount" to trip.tipAmount.coerceAtLeast(0L),
                "totalFare" to trip.totalFare.coerceAtLeast(0L),
                "rating" to trip.rating.coerceIn(1.0, 5.0),
                "weatherAtTrip" to trip.weatherAtTrip,
                "timePhase" to trip.timePhase,
                "createdAt" to FieldValue.serverTimestamp()
            )
            tripRef.set(tripPayload).await()

            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "balance" to newBalance.coerceIn(0L, 1_000_000_000L),
                    "totalEarnings" to newTotalEarnings.coerceIn(0L, 1_000_000_000L),
                    "totalTrips" to newTotalTrips.coerceIn(0L, 1_000_000L),
                    "ratingSum" to newRatingSum.coerceAtLeast(0.0),
                    "ratingCount" to newRatingCount.coerceIn(0L, 1_000_000L),
                    "fuelLevel" to newFuelLevel.coerceIn(0L, 100L),
                    "gameHour" to gameHour.coerceIn(0L, 23L),
                    "gameMinute" to gameMinute.coerceIn(0L, 59L),
                    "weatherType" to weatherType.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWorldAndFuel(
        userId: String,
        fuelLevel: Long,
        gameHour: Long,
        gameMinute: Long,
        weatherType: WeatherType
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "fuelLevel" to fuelLevel.coerceIn(0L, 100L),
                    "gameHour" to gameHour.coerceIn(0L, 23L),
                    "gameMinute" to gameMinute.coerceIn(0L, 59L),
                    "weatherType" to weatherType.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun refuelVehicle(userId: String, newBalance: Long): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "balance" to newBalance.coerceAtLeast(0L),
                    "fuelLevel" to 100L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun selectActiveVehicle(userId: String, vehicleKey: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "activeVehicleId" to vehicleKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unlockVehicle(userId: String, vehicleKey: String, newBalance: Long): Result<Unit> {
        var docPath = "users/$userId/vehicles/$vehicleKey"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("vehicles").document(vehicleKey)
                .update(
                    mapOf(
                        "unlocked" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "balance" to newBalance.coerceAtLeast(0L),
                    "activeVehicleId" to vehicleKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upgradeVehiclePart(
        userId: String,
        vehicleKey: String,
        part: UpgradePart,
        newLevel: Long,
        newBalance: Long
    ): Result<Unit> {
        var docPath = "users/$userId/vehicles/$vehicleKey"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val fieldName = when (part) {
                UpgradePart.ENGINE -> "engineLevel"
                UpgradePart.HANDLING -> "handlingLevel"
                UpgradePart.EFFICIENCY -> "efficiencyLevel"
                UpgradePart.GPS -> "gpsLevel"
            }
            db.collection("users").document(uid).collection("vehicles").document(vehicleKey)
                .update(
                    mapOf(
                        fieldName to newLevel.coerceIn(1L, 5L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "balance" to newBalance.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun customizeVehicle(
        userId: String,
        vehicleKey: String,
        paintColorHex: String,
        rimStyle: RimStyle,
        roofAccessory: RoofAccessory,
        headlightColor: HeadlightColor,
        plateNumber: String
    ): Result<Unit> {
        val docPath = "users/$userId/vehicles/$vehicleKey"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val sanitizedPlate = plateNumber.trim().uppercase()
                .replace(Regex("[^A-Z0-9 ]"), "")
                .take(14)
                .let { if (it.length < 2) "B 1428 NTK" else it }
            require(Regex("^#[0-9A-Fa-f]{6}$").matches(paintColorHex)) { "Format warna tidak valid" }

            db.collection("users").document(uid).collection("vehicles").document(vehicleKey)
                .update(
                    mapOf(
                        "paintColorHex" to paintColorHex,
                        "rimStyle" to rimStyle.name,
                        "roofAccessory" to roofAccessory.name,
                        "headlightColor" to headlightColor.name,
                        "plateNumber" to sanitizedPlate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
