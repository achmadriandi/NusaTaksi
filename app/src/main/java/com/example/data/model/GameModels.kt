package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WeatherType(
    val labelId: String,
    val fareMultiplier: Double,
    val gripFactor: Float,
    val rainIntensity: Float
) {
    CERAH("Cerah", 1.0, 1.0f, 0f),
    BERAWAN("Berawan", 1.05, 0.96f, 0f),
    HUJAN_RINGAN("Hujan Ringan", 1.20, 0.86f, 0.45f),
    HUJAN_DERAS("Hujan Deras", 1.35, 0.72f, 0.85f),
    BADAI("Badai Petir", 1.50, 0.60f, 1.0f);

    companion object {
        fun fromRaw(raw: String?): WeatherType =
            entries.firstOrNull { it.name == raw } ?: CERAH
    }
}

enum class TimePhase(
    val labelId: String,
    val fareMultiplier: Double,
    val ambientDarkness: Float
) {
    PAGI("Pagi", 1.15, 0.12f),
    SIANG("Siang", 1.0, 0.0f),
    SENJA("Senja", 1.25, 0.35f),
    MALAM("Malam", 1.30, 0.78f);

    companion object {
        fun fromHour(hour: Int): TimePhase = when (hour) {
            in 5..10 -> PAGI
            in 11..15 -> SIANG
            in 16..18 -> SENJA
            else -> MALAM
        }
    }
}

enum class VehicleSpec(
    val key: String,
    val displayName: String,
    val category: String,
    val description: String,
    val unlockCost: Long,
    val baseTopSpeedKmh: Float,
    val baseAccel: Float,
    val baseHandling: Float,
    val baseFuelDrain: Float,
    val fareBonusMultiplier: Double,
    val isElectric: Boolean
) {
    LCGC_BRIO(
        key = "lcgc_brio",
        displayName = "Brio Nusa",
        category = "LCGC Hemat",
        description = "Kompak, lincah menembus kemacetan Jakarta, dan sangat irit BBM.",
        unlockCost = 0L,
        baseTopSpeedKmh = 95f,
        baseAccel = 44f,
        baseHandling = 1.05f,
        baseFuelDrain = 0.016f,
        fareBonusMultiplier = 1.0,
        isElectric = false
    ),
    MPV_AVANZA(
        key = "mpv_avanza",
        displayName = "Avanza Prima",
        category = "MPV Keluarga",
        description = "Kabin lega favorit penumpang bandara & keluarga (+15% tarif).",
        unlockCost = 180_000L,
        baseTopSpeedKmh = 108f,
        baseAccel = 46f,
        baseHandling = 0.96f,
        baseFuelDrain = 0.020f,
        fareBonusMultiplier = 1.15,
        isElectric = false
    ),
    SEDAN_CIVIC(
        key = "sedan_civic",
        displayName = "Civic Eksekutif",
        category = "Sedan VIP",
        description = "Performa turbo responsif dengan kenyamanan bisnis (+30% tarif).",
        unlockCost = 420_000L,
        baseTopSpeedKmh = 132f,
        baseAccel = 60f,
        baseHandling = 1.15f,
        baseFuelDrain = 0.023f,
        fareBonusMultiplier = 1.30,
        isElectric = false
    ),
    EV_IONIQ(
        key = "ev_ioniq",
        displayName = "Ioniq Nusantara EV",
        category = "Listrik Premium",
        description = "Mobil listrik senyap berakselerasi instan & hemat daya (+50% tarif).",
        unlockCost = 750_000L,
        baseTopSpeedKmh = 146f,
        baseAccel = 72f,
        baseHandling = 1.22f,
        baseFuelDrain = 0.010f,
        fareBonusMultiplier = 1.50,
        isElectric = true
    );

    companion object {
        fun fromKey(key: String?): VehicleSpec =
            entries.firstOrNull { it.key == key } ?: LCGC_BRIO
    }
}

enum class RimStyle(val labelId: String) {
    STANDAR("Velg Baja"),
    SPORT("Alloy Sport"),
    GOLD("Gold Racing"),
    AERO("Aero EV");

    companion object {
        fun fromRaw(raw: String?): RimStyle =
            entries.firstOrNull { it.name == raw } ?: STANDAR
    }
}

enum class RoofAccessory(val labelId: String) {
    NONE("Polos"),
    TAXI_LAMP("Lampu Taksi"),
    LED_BAR("Lightbar LED"),
    ROOF_RACK("Rak Wisata");

    companion object {
        fun fromRaw(raw: String?): RoofAccessory =
            entries.firstOrNull { it.name == raw } ?: TAXI_LAMP
    }
}

enum class HeadlightColor(val labelId: String, val beamColor: Color) {
    HALOGEN("Halogen Hangat", Color(0xFFFDE68A)),
    LED_WHITE("LED Putih", Color(0xFFF8FAFC)),
    XENON_BLUE("Xenon Biru", Color(0xFF7DD3FC));

    companion object {
        fun fromRaw(raw: String?): HeadlightColor =
            entries.firstOrNull { it.name == raw } ?: LED_WHITE
    }
}

enum class UpgradePart(val labelId: String, val descId: String) {
    ENGINE("Mesin & Turbo", "Kecepatan puncak dan akselerasi lebih bertenaga"),
    HANDLING("Suspensi & Ban", "Cengkeraman lebih stabil saat hujan deras & tikungan"),
    EFFICIENCY("Tangki / Baterai", "Konsumsi energi lebih hemat dan jangkauan jauh"),
    GPS("Radar Argo & GPS", "Bonus tarif order +8% per level & jangkauan lebih luas")
}

@Keep
@IgnoreExtraProperties
data class DriverProfile(
    val userId: String = "",
    val driverName: String = "Driver Nusantara",
    val balance: Long = 75_000L,
    val totalEarnings: Long = 0L,
    val totalTrips: Long = 0L,
    val ratingSum: Double = 5.0,
    val ratingCount: Long = 1L,
    val activeVehicleId: String = VehicleSpec.LCGC_BRIO.key,
    val fuelLevel: Long = 100L,
    val gameHour: Long = 8L,
    val gameMinute: Long = 30L,
    val weatherType: String = WeatherType.CERAH.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val averageRating: Double
        get() = if (ratingCount <= 0L) 5.0 else (ratingSum / ratingCount).coerceIn(1.0, 5.0)
}

@Keep
@IgnoreExtraProperties
data class FleetVehicle(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vehicleKey: String = VehicleSpec.LCGC_BRIO.key,
    val unlocked: Boolean = false,
    val engineLevel: Long = 1L,
    val handlingLevel: Long = 1L,
    val efficiencyLevel: Long = 1L,
    val gpsLevel: Long = 1L,
    val paintColorHex: String = "#10B981",
    val rimStyle: String = RimStyle.STANDAR.name,
    val roofAccessory: String = RoofAccessory.TAXI_LAMP.name,
    val headlightColor: String = HeadlightColor.LED_WHITE.name,
    val plateNumber: String = "B 1428 NTK",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun spec(): VehicleSpec = VehicleSpec.fromKey(vehicleKey)
    fun upgradeCostFor(level: Long): Long = 28_000L * level
    fun topSpeedKmh(): Float = spec().baseTopSpeedKmh + (engineLevel - 1) * 14f
    fun acceleration(): Float = spec().baseAccel + (engineLevel - 1) * 10f
    fun handlingScore(): Float = spec().baseHandling + (handlingLevel - 1) * 0.14f
    fun fuelDrainRate(): Float = (spec().baseFuelDrain * (1f - (efficiencyLevel - 1) * 0.11f)).coerceAtLeast(0.004f)
    fun gpsBonusMultiplier(): Double = 1.0 + (gpsLevel - 1) * 0.08
}

@Keep
@IgnoreExtraProperties
data class TripRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val passengerName: String = "",
    val pickupName: String = "",
    val dropoffName: String = "",
    val vehicleKey: String = VehicleSpec.LCGC_BRIO.key,
    val distanceMeters: Long = 0L,
    val baseFare: Long = 0L,
    val weatherBonus: Long = 0L,
    val tipAmount: Long = 0L,
    val totalFare: Long = 0L,
    val rating: Double = 5.0,
    val weatherAtTrip: String = WeatherType.CERAH.name,
    val timePhase: String = TimePhase.SIANG.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class CityLandmarkType {
    HUB,
    STATION,
    AIRPORT,
    MALL,
    MONUMENT,
    SPBU,
    INTERSECTION
}

data class CityNode(
    val id: String,
    val name: String,
    val district: String,
    val x: Float,
    val y: Float,
    val type: CityLandmarkType
)

data class RoadEdge(
    val fromId: String,
    val toId: String,
    val lanes: Int = 2,
    val isToll: Boolean = false
)

data class ActiveOrder(
    val id: String,
    val passengerName: String,
    val passengerRating: Double,
    val pickupNode: CityNode,
    val dropoffNode: CityNode,
    val distanceMeters: Int,
    val baseFare: Long,
    val surgeMultiplier: Double,
    val estimatedTotal: Long,
    val note: String
)

enum class TripPhase {
    IDLE,
    GOING_TO_PICKUP,
    PICKED_UP,
    TRIP_SUMMARY
}

enum class DrivingControlMode(val labelId: String) {
    MANUAL("Setir Manual"),
    AUTO_GPS("Pandu GPS")
}

enum class CameraMode(val labelId: String) {
    COCKPIT("Kabin"),
    CHASE_CLOSE("Belakang"),
    HOOD("Kap Mesin"),
    ORBIT_FAR("Sinematik")
}

enum class SteeringMode(val labelId: String) {
    WHEEL("Setir"),
    BUTTONS("Tombol"),
    TILT("Tilt HP")
}

enum class GearMode(val labelId: String) {
    P("P"),
    R("R"),
    N("N"),
    D("D")
}

data class TrafficCar(
    val id: Int,
    val fromId: String,
    val toId: String,
    val progress: Float,
    val speed: Float,
    val color: Color,
    val laneOffset: Float
)

data class RainDrop(
    val x: Float,
    val y: Float,
    val length: Float,
    val speed: Float,
    val alpha: Float
)

data class PaintPreset(
    val name: String,
    val hex: String
)

val NusaPaintPresets = listOf(
    PaintPreset("Hijau Nusantara", "#10B981"),
    PaintPreset("Kuning Taksi", "#F59E0B"),
    PaintPreset("Biru Eksekutif", "#2563EB"),
    PaintPreset("Hitam Elegan", "#1E293B"),
    PaintPreset("Putih Mutiara", "#E2E8F0"),
    PaintPreset("Merah Sport", "#EF4444"),
    PaintPreset("Cyan Listrik", "#06B6D4"),
    PaintPreset("Ungu Malam", "#8B5CF6")
)
