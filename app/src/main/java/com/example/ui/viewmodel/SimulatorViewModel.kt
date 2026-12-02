package com.example.ui.viewmodel

import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.city.JakartaCityMap
import com.example.data.model.ActiveOrder
import com.example.data.model.CameraMode
import com.example.data.model.CityLandmarkType
import com.example.data.model.CityNode
import com.example.data.model.DriverProfile
import com.example.data.model.DrivingControlMode
import com.example.data.model.FleetVehicle
import com.example.data.model.GearMode
import com.example.data.model.HeadlightColor
import com.example.data.model.RainDrop
import com.example.data.model.RimStyle
import com.example.data.model.RoofAccessory
import com.example.data.model.SteeringMode
import com.example.data.model.TimePhase
import com.example.data.model.TrafficCar
import com.example.data.model.TripPhase
import com.example.data.model.TripRecord
import com.example.data.model.UpgradePart
import com.example.data.model.VehicleSpec
import com.example.data.model.WeatherType
import com.example.data.repository.TaxiRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Ready(val profile: DriverProfile) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

data class CompletedTripSummary(
    val trip: TripRecord,
    val comfortScore: Int
)

data class SimWorldState(
    val carX: Float = 1180f,
    val carY: Float = 1080f,
    val carHeadingRad: Float = (-PI / 2).toFloat(),
    val speedKmh: Float = 0f,
    val steeringInput: Float = 0f,
    val throttlePressed: Boolean = false,
    val brakePressed: Boolean = false,
    val controlMode: DrivingControlMode = DrivingControlMode.MANUAL,
    val isOnBid: Boolean = true,
    val fuelLevelFloat: Float = 100f,
    val gameTotalMinutes: Float = 8f * 60f + 30f,
    val weather: WeatherType = WeatherType.CERAH,
    val autoWeatherAndTime: Boolean = true,
    val lightningFlashAlpha: Float = 0f,
    val rainDrops: List<RainDrop> = List(70) {
        RainDrop(
            x = Random.nextFloat(),
            y = Random.nextFloat(),
            length = 18f + Random.nextFloat() * 24f,
            speed = 1.2f + Random.nextFloat() * 0.9f,
            alpha = 0.28f + Random.nextFloat() * 0.4f
        )
    },
    val trafficCars: List<TrafficCar> = JakartaCityMap.initialTrafficCars(),
    val incomingOffer: ActiveOrder? = null,
    val offerSecondsLeft: Int = 0,
    val activeOrder: ActiveOrder? = null,
    val tripPhase: TripPhase = TripPhase.IDLE,
    val gpsRoute: List<CityNode> = emptyList(),
    val remainingDistanceM: Int = 0,
    val turnInstruction: String = "Siap menerima order penumpang",
    val currentArgoFare: Long = 0L,
    val passengerComfort: Float = 100f,
    val nearSpbuNode: CityNode? = null,
    val lastTripSummary: CompletedTripSummary? = null,
    val isDrivingActive: Boolean = true,
    val cameraMode: CameraMode = CameraMode.COCKPIT,
    val steeringMode: SteeringMode = SteeringMode.WHEEL,
    val gear: GearMode = GearMode.D,
    val rpm: Float = 850f,
    val virtualGearNumber: Int = 1,
    val headlightsOn: Boolean = false,
    val highBeamOn: Boolean = false,
    val wipersOn: Boolean = false,
    val wiperPhase: Float = 0f,
    val leftBlinker: Boolean = false,
    val rightBlinker: Boolean = false,
    val hazardOn: Boolean = false,
    val hornPressed: Boolean = false,
    val soundMuted: Boolean = false,
    val collisionWarningTimer: Float = 0f
) {
    val gameHour: Int get() = ((gameTotalMinutes.toInt() / 60) % 24 + 24) % 24
    val gameMinute: Int get() = (gameTotalMinutes.toInt() % 60 + 60) % 60
    val timePhase: TimePhase get() = TimePhase.fromHour(gameHour)
    val totalSurgeMultiplier: Double get() = weather.fareMultiplier * timePhase.fareMultiplier
}

class SimulatorViewModel(
    private val repository: TaxiRepository,
    private val currentUserId: String,
    private val initialDisplayName: String?
) : ViewModel() {

    val profileState: StateFlow<ProfileUiState> = repository.observeDriverProfile(currentUserId)
        .map<DriverProfile?, ProfileUiState> { profile ->
            if (profile != null) ProfileUiState.Ready(profile) else ProfileUiState.Loading
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(ProfileUiState.Error(rootError.localizedMessage ?: "Gagal memuat profil driver"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProfileUiState.Loading
        )

    val fleetState: StateFlow<List<FleetVehicle>> = repository.observeFleet(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing fleet", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val tripsState: StateFlow<List<TripRecord>> = repository.observeTrips(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing trips", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _world = MutableStateFlow(SimWorldState())
    val world: StateFlow<SimWorldState> = _world.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    private var worldSeededFromProfile = false
    private var offerSpawnTimer = 3.5f
    private var offerCountdownAccum = 0f
    private var weatherShiftTimer = 38f
    private var cloudSyncTimer = 0f
    private var lightningCooldown = 6f
    private var cruiseTargetNode: CityNode? = null

    init {
        retryInitialization()

        viewModelScope.launch {
            profileState.collect { state ->
                if (state is ProfileUiState.Ready && !worldSeededFromProfile) {
                    worldSeededFromProfile = true
                    val p = state.profile
                    _world.update { curr ->
                        curr.copy(
                            fuelLevelFloat = p.fuelLevel.toFloat().coerceIn(0f, 100f),
                            gameTotalMinutes = (p.gameHour * 60 + p.gameMinute).toFloat(),
                            weather = WeatherType.fromRaw(p.weatherType)
                        )
                    }
                }
            }
        }

        startSimulationLoop()
    }

    fun retryInitialization() {
        viewModelScope.launch {
            _initError.value = null
            val initRes = repository.ensureDriverInitialized(currentUserId, initialDisplayName)
            if (initRes.isFailure) {
                val msg = initRes.exceptionOrNull()?.localizedMessage
                    ?: "Gagal terhubung ke server garasi NusaTaksi."
                _initError.value = msg
                _events.tryEmit("Gagal inisialisasi garasi awal: $msg")
            }
        }
    }

    fun setDrivingActive(active: Boolean) {
        _world.update {
            it.copy(
                isDrivingActive = active,
                throttlePressed = false,
                brakePressed = false,
                steeringInput = 0f
            )
        }
    }

    private fun currentProfile(): DriverProfile? =
        (profileState.value as? ProfileUiState.Ready)?.profile

    fun currentVehicle(): FleetVehicle {
        val activeId = currentProfile()?.activeVehicleId ?: VehicleSpec.LCGC_BRIO.key
        return fleetState.value.firstOrNull { it.vehicleKey == activeId }
            ?: fleetState.value.firstOrNull()
            ?: FleetVehicle(userId = currentUserId, vehicleKey = VehicleSpec.LCGC_BRIO.key, unlocked = true)
    }

    private fun startSimulationLoop() {
        viewModelScope.launch {
            var lastTimeMs = System.currentTimeMillis()
            while (isActive) {
                delay(16L)
                val nowMs = System.currentTimeMillis()
                val dt = ((nowMs - lastTimeMs).coerceIn(8L, 64L)) / 1000f
                lastTimeMs = nowMs

                stepSimulation(dt)
            }
        }
    }

    private fun stepSimulation(dt: Float) {
        val state = _world.value
        val vehicle = currentVehicle()
        val spec = vehicle.spec()

        // 1. Day-Night Clock & Dynamic Weather
        var nextMinutes = state.gameTotalMinutes
        var nextWeather = state.weather
        var nextFlash = (state.lightningFlashAlpha - dt * 2.4f).coerceAtLeast(0f)

        if (state.autoWeatherAndTime) {
            // 1 game minute every ~1.25 real seconds
            nextMinutes = (nextMinutes + dt * 0.8f) % (24f * 60f)
            weatherShiftTimer -= dt
            if (weatherShiftTimer <= 0f) {
                weatherShiftTimer = 42f + Random.nextFloat() * 25f
                nextWeather = nextDynamicWeather(nextWeather)
            }
        }

        if (nextWeather == WeatherType.BADAI) {
            lightningCooldown -= dt
            if (lightningCooldown <= 0f) {
                lightningCooldown = 4f + Random.nextFloat() * 7f
                nextFlash = 0.72f
            }
        }

        // Animate raindrops
        val nextRain = if (nextWeather.rainIntensity > 0f) {
            state.rainDrops.map { drop ->
                val ny = drop.y + drop.speed * dt * (0.7f + nextWeather.rainIntensity * 0.6f)
                val nx = drop.x - dt * 0.14f
                drop.copy(
                    x = if (nx < 0f) nx + 1f else nx,
                    y = if (ny > 1f) ny - 1f else ny
                )
            }
        } else state.rainDrops

        // 2. Traffic AI
        val nextTraffic = state.trafficCars.map { tCar ->
            val newProg = tCar.progress + tCar.speed * dt
            if (newProg >= 1f) {
                val neighbors = JakartaCityMap.adjacency[tCar.toId].orEmpty()
                val nextTo = neighbors.filter { it != tCar.fromId }.randomOrNull()
                    ?: neighbors.firstOrNull()
                    ?: tCar.fromId
                tCar.copy(fromId = tCar.toId, toId = nextTo, progress = 0f)
            } else {
                tCar.copy(progress = newProg)
            }
        }

        // 3. Car Physics & Navigation
        var carX = state.carX
        var carY = state.carY
        var heading = state.carHeadingRad
        var speedKmh = state.speedKmh
        var fuel = state.fuelLevelFloat
        var comfort = state.passengerComfort
        var route = state.gpsRoute
        var tripPhase = state.tripPhase
        var activeOrder = state.activeOrder
        var argoFare = state.currentArgoFare
        var incomingOffer = state.incomingOffer
        var offerLeft = state.offerSecondsLeft
        var gear = state.gear
        var rpm = state.rpm
        var virtualGear = state.virtualGearNumber
        var wiperPhase = state.wiperPhase
        var collisionTimer = (state.collisionWarningTimer - dt).coerceAtLeast(0f)

        val wipersActive = state.wipersOn || nextWeather.rainIntensity > 0f
        wiperPhase = if (wipersActive) {
            val sweepRate = 1.6f + nextWeather.rainIntensity * 1.4f
            (wiperPhase + dt * sweepRate) % 2f
        } else {
            (wiperPhase - dt * 2.5f).coerceAtLeast(0f)
        }

        if (state.isDrivingActive) {
            val outOfFuel = fuel <= 0.1f
            val baseTop = if (outOfFuel) 22f else vehicle.topSpeedKmh()
            val topSpeed = if (gear == GearMode.R) 28f else baseTop

            // Determine steering and throttle (Manual vs Auto-GPS)
            var steerCmd = state.steeringInput
            var gasCmd = state.throttlePressed
            var brakeCmd = state.brakePressed

            if (state.controlMode == DrivingControlMode.AUTO_GPS) {
                gear = GearMode.D
                val autoTarget = when {
                    route.isNotEmpty() -> route.first()
                    else -> {
                        val currCruise = cruiseTargetNode
                        if (currCruise == null || hypot(currCruise.x - carX, currCruise.y - carY) < 85f) {
                            val near = JakartaCityMap.nearestNode(carX, carY)
                            val nextId = JakartaCityMap.adjacency[near.id].orEmpty().randomOrNull() ?: near.id
                            cruiseTargetNode = JakartaCityMap.nodeById[nextId]
                        }
                        cruiseTargetNode
                    }
                }

                if (autoTarget != null) {
                    val desiredAngle = atan2(autoTarget.y - carY, autoTarget.x - carX)
                    var angleDiff = desiredAngle - heading
                    while (angleDiff > PI) angleDiff -= (2 * PI).toFloat()
                    while (angleDiff < -PI) angleDiff += (2 * PI).toFloat()

                    steerCmd = (angleDiff * 1.9f).coerceIn(-1f, 1f)
                    val targetSpeed = if (kotlin.math.abs(angleDiff) > 0.65f) topSpeed * 0.55f else topSpeed * 0.85f
                    if (speedKmh < targetSpeed) {
                        gasCmd = true
                        brakeCmd = false
                    } else {
                        gasCmd = false
                        brakeCmd = speedKmh > targetSpeed + 12f
                    }
                }
            }

            // Apply acceleration / braking per GearMode
            when (gear) {
                GearMode.P -> {
                    speedKmh = (speedKmh - 110f * dt).coerceAtLeast(0f)
                    rpm = 820f
                }
                GearMode.N -> {
                    speedKmh = (speedKmh - 22f * dt).coerceAtLeast(0f)
                    val targetRpm = if (gasCmd) 5200f else 850f
                    rpm += (targetRpm - rpm) * (dt * 6f).coerceIn(0f, 1f)
                }
                GearMode.D, GearMode.R -> {
                    if (gasCmd) {
                        val accel = if (gear == GearMode.R) vehicle.acceleration() * 0.65f else vehicle.acceleration()
                        speedKmh = (speedKmh + accel * dt).coerceAtMost(topSpeed)
                    } else if (brakeCmd) {
                        val wetBrakeFactor = nextWeather.gripFactor.coerceAtLeast(0.55f)
                        speedKmh = (speedKmh - 95f * wetBrakeFactor * dt).coerceAtLeast(0f)
                    } else {
                        speedKmh = (speedKmh - 24f * dt).coerceAtLeast(0f)
                    }

                    // 5-speed automatic transmission RPM curve
                    virtualGear = when {
                        gear == GearMode.R -> 1
                        speedKmh < 24f -> 1
                        speedKmh < 48f -> 2
                        speedKmh < 78f -> 3
                        speedKmh < 110f -> 4
                        else -> 5
                    }
                    val gearMin = (virtualGear - 1) * 24f
                    val gearSpan = 30f
                    val ratio = ((speedKmh - gearMin) / gearSpan).coerceIn(0.05f, 1f)
                    val targetRpm = (850f + ratio * 4600f + if (gasCmd) 650f else 0f).coerceIn(820f, 6700f)
                    rpm += (targetRpm - rpm) * (dt * 7f).coerceIn(0f, 1f)
                }
            }

            // Turning scaled by handling & weather grip (reverses steering direction in Reverse gear!)
            val directionSign = if (gear == GearMode.R) -1f else 1f
            if (speedKmh > 1f && kotlin.math.abs(steerCmd) > 0.02f) {
                val turnSpeedFactor = (speedKmh / 55f).coerceIn(0.35f, 1.3f)
                val grip = (nextWeather.gripFactor + (vehicle.handlingLevel - 1) * 0.06f).coerceIn(0.55f, 1.15f)
                val turnRate = 2.25f * vehicle.handlingScore() * grip * turnSpeedFactor
                heading += steerCmd * directionSign * turnRate * dt
            }

            // Move car in world coordinates (1 km/h ~= 2.1 world px/s for snappy map pacing)
            val worldPxPerSec = speedKmh * 2.1f * directionSign
            val prevX = carX
            val prevY = carY
            carX = (carX + cos(heading) * worldPxPerSec * dt).coerceIn(110f, JakartaCityMap.WORLD_SIZE - 110f)
            carY = (carY + sin(heading) * worldPxPerSec * dt).coerceIn(110f, JakartaCityMap.WORLD_SIZE - 110f)

            val movedPx = hypot(carX - prevX, carY - prevY)
            if (movedPx > 0.05f && !outOfFuel) {
                fuel = (fuel - movedPx * vehicle.fuelDrainRate() * 0.14f).coerceAtLeast(0f)
            }

            // Live argo fare ticking while passenger is on board
            if (tripPhase == TripPhase.PICKED_UP && activeOrder != null && movedPx > 0.05f) {
                val timePhaseNow = TimePhase.fromHour(((nextMinutes.toInt() / 60) % 24 + 24) % 24)
                val surgeMult = nextWeather.fareMultiplier * timePhaseNow.fareMultiplier
                val targetEst = (activeOrder.baseFare * surgeMult).roundToLong()
                argoFare = (argoFare + (movedPx * 18f * surgeMult).roundToLong()).coerceAtMost(targetEst)
            }

            // AI Traffic collision check
            if (speedKmh > 12f) {
                for (tCar in nextTraffic) {
                    val (tPos, _) = JakartaCityMap.trafficPositionAndAngle(tCar)
                    if (hypot(tPos.x - carX, tPos.y - carY) < 13.5f) {
                        speedKmh *= 0.42f
                        collisionTimer = 1.2f
                        if (tripPhase == TripPhase.PICKED_UP) {
                            comfort = (comfort - 6f).coerceAtLeast(50f)
                        }
                        break
                    }
                }
            }

            // Road adherence & passenger comfort
            val onRoad = isNearAnyRoad(carX, carY)
            if (!onRoad && speedKmh > 45f) {
                speedKmh = (speedKmh - 38f * dt).coerceAtLeast(38f)
                if (tripPhase == TripPhase.PICKED_UP) {
                    comfort = (comfort - 4.5f * dt).coerceAtLeast(55f)
                }
            }
            if (tripPhase == TripPhase.PICKED_UP && brakeCmd && speedKmh > 75f) {
                comfort = (comfort - 3.5f * dt).coerceAtLeast(55f)
            }

            // Advance GPS waypoint progression
            if (route.isNotEmpty()) {
                val firstWp = route.first()
                if (hypot(firstWp.x - carX, firstWp.y - carY) < 75f && route.size > 1) {
                    route = route.drop(1)
                }
            }

            // Check pickup / dropoff arrival
            if (tripPhase == TripPhase.GOING_TO_PICKUP && activeOrder != null) {
                val dPickup = hypot(activeOrder.pickupNode.x - carX, activeOrder.pickupNode.y - carY)
                if (dPickup < 80f) {
                    tripPhase = TripPhase.PICKED_UP
                    comfort = 100f
                    argoFare = activeOrder.baseFare
                    val nextRoute = JakartaCityMap.shortestPathNodes(
                        activeOrder.pickupNode.id,
                        activeOrder.dropoffNode.id
                    )
                    route = nextRoute
                    _events.tryEmit("Penumpang ${activeOrder.passengerName} naik! Tujuan: ${activeOrder.dropoffNode.name}")
                }
            } else if (tripPhase == TripPhase.PICKED_UP && activeOrder != null) {
                val dDropoff = hypot(activeOrder.dropoffNode.x - carX, activeOrder.dropoffNode.y - carY)
                if (dDropoff < 85f) {
                    val completedOrder = activeOrder
                    val finalComfort = comfort.roundToInt()
                    val timePhaseNow = TimePhase.fromHour(((nextMinutes.toInt() / 60) % 24 + 24) % 24)
                    val surgeBonus = ((completedOrder.baseFare * (nextWeather.fareMultiplier * timePhaseNow.fareMultiplier - 1.0))
                        .roundToLong()).coerceAtLeast(0L)
                    val tip = if (finalComfort >= 90) {
                        (4_000L + spec.fareBonusMultiplier * 3_500L).roundToLong()
                    } else if (finalComfort >= 75) 2_000L else 0L
                    val totalPayout = completedOrder.baseFare + surgeBonus + tip
                    val tripRating = when {
                        finalComfort >= 92 -> 5.0
                        finalComfort >= 80 -> 4.8
                        finalComfort >= 68 -> 4.6
                        else -> 4.3
                    }

                    val record = TripRecord(
                        userId = currentUserId,
                        passengerName = completedOrder.passengerName,
                        pickupName = completedOrder.pickupNode.name,
                        dropoffName = completedOrder.dropoffNode.name,
                        vehicleKey = vehicle.vehicleKey,
                        distanceMeters = completedOrder.distanceMeters.toLong(),
                        baseFare = completedOrder.baseFare,
                        weatherBonus = surgeBonus,
                        tipAmount = tip,
                        totalFare = totalPayout,
                        rating = tripRating,
                        weatherAtTrip = nextWeather.name,
                        timePhase = timePhaseNow.name
                    )

                    activeOrder = null
                    route = emptyList()
                    tripPhase = TripPhase.TRIP_SUMMARY
                    speedKmh = 0f
                    argoFare = 0L

                    persistTripCompletion(
                        trip = record,
                        comfortScore = finalComfort,
                        fuelRemaining = fuel.roundToInt().toLong(),
                        gameHour = ((nextMinutes.toInt() / 60) % 24 + 24) % 24,
                        gameMinute = (nextMinutes.toInt() % 60 + 60) % 60,
                        weather = nextWeather
                    )
                    _world.update {
                        it.copy(
                            carX = carX,
                            carY = carY,
                            carHeadingRad = heading,
                            speedKmh = 0f,
                            fuelLevelFloat = fuel,
                            gameTotalMinutes = nextMinutes,
                            weather = nextWeather,
                            lightningFlashAlpha = nextFlash,
                            rainDrops = nextRain,
                            trafficCars = nextTraffic,
                            activeOrder = null,
                            tripPhase = TripPhase.TRIP_SUMMARY,
                            gpsRoute = emptyList(),
                            remainingDistanceM = 0,
                            turnInstruction = "Perjalanan selesai!",
                            currentArgoFare = 0L,
                            lastTripSummary = CompletedTripSummary(record, finalComfort)
                        )
                    }
                    return
                }
            }

            // Order Offer Dispatch Timer
            if (tripPhase == TripPhase.IDLE && state.isOnBid && fuel > 3f) {
                if (incomingOffer == null) {
                    offerSpawnTimer -= dt
                    if (offerSpawnTimer <= 0f) {
                        val timePhaseNow = TimePhase.fromHour(((nextMinutes.toInt() / 60) % 24 + 24) % 24)
                        incomingOffer = JakartaCityMap.generateOrder(
                            carX = carX,
                            carY = carY,
                            weather = nextWeather,
                            timePhase = timePhaseNow,
                            vehicle = vehicle
                        )
                        offerLeft = 15
                        offerCountdownAccum = 0f
                    }
                } else {
                    offerCountdownAccum += dt
                    if (offerCountdownAccum >= 1f) {
                        offerCountdownAccum -= 1f
                        offerLeft -= 1
                        if (offerLeft <= 0) {
                            incomingOffer = null
                            offerSpawnTimer = 4f
                        }
                    }
                }
            }
        }

        // Check nearby SPBU / SPKLU
        val nearSpbu = JakartaCityMap.nodes.firstOrNull {
            it.type == CityLandmarkType.SPBU && hypot(it.x - carX, it.y - carY) < 105f
        }

        val remDistM = JakartaCityMap.calculatePathDistanceMeters(route, Offset(carX, carY))
        val navInstruction = when (tripPhase) {
            TripPhase.GOING_TO_PICKUP ->
                "Jemput ${activeOrder?.passengerName.orEmpty()}: " +
                    JakartaCityMap.turnInstruction(carX, carY, heading, route)
            TripPhase.PICKED_UP ->
                "Antar ke ${activeOrder?.dropoffNode?.name.orEmpty()}: " +
                    JakartaCityMap.turnInstruction(carX, carY, heading, route)
            TripPhase.TRIP_SUMMARY -> "Perjalanan selesai"
            TripPhase.IDLE -> if (state.isOnBid) "Mencari penumpang di sekitar Anda..." else "Mode Istirahat (Off-Bid)"
        }

        // Periodic lightweight cloud state sync every 25s
        cloudSyncTimer += dt
        if (cloudSyncTimer >= 25f) {
            cloudSyncTimer = 0f
            val h = ((nextMinutes.toInt() / 60) % 24 + 24) % 24
            val m = (nextMinutes.toInt() % 60 + 60) % 60
            viewModelScope.launch {
                repository.updateWorldAndFuel(
                    userId = currentUserId,
                    fuelLevel = fuel.roundToInt().toLong(),
                    gameHour = h.toLong(),
                    gameMinute = m.toLong(),
                    weatherType = nextWeather
                )
            }
        }

        _world.update {
            it.copy(
                carX = carX,
                carY = carY,
                carHeadingRad = heading,
                speedKmh = speedKmh,
                fuelLevelFloat = fuel,
                gameTotalMinutes = nextMinutes,
                weather = nextWeather,
                lightningFlashAlpha = nextFlash,
                rainDrops = nextRain,
                trafficCars = nextTraffic,
                incomingOffer = incomingOffer,
                offerSecondsLeft = offerLeft,
                activeOrder = activeOrder,
                tripPhase = tripPhase,
                gpsRoute = route,
                remainingDistanceM = if (route.isEmpty()) 0 else remDistM,
                turnInstruction = navInstruction,
                currentArgoFare = argoFare,
                passengerComfort = comfort,
                nearSpbuNode = nearSpbu,
                gear = gear,
                rpm = rpm,
                virtualGearNumber = virtualGear,
                wiperPhase = wiperPhase,
                collisionWarningTimer = collisionTimer
            )
        }
    }

    private fun isNearAnyRoad(x: Float, y: Float): Boolean {
        for (edge in JakartaCityMap.edges) {
            val a = JakartaCityMap.nodeById[edge.fromId] ?: continue
            val b = JakartaCityMap.nodeById[edge.toId] ?: continue
            val dx = b.x - a.x
            val dy = b.y - a.y
            val lenSq = dx * dx + dy * dy
            if (lenSq <= 0f) continue
            val t = (((x - a.x) * dx + (y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
            val projX = a.x + t * dx
            val projY = a.y + t * dy
            if (hypot(x - projX, y - projY) <= 46f) return true
        }
        return false
    }

    private fun nextDynamicWeather(current: WeatherType): WeatherType {
        return when (current) {
            WeatherType.CERAH -> listOf(WeatherType.CERAH, WeatherType.BERAWAN, WeatherType.HUJAN_RINGAN).random()
            WeatherType.BERAWAN -> listOf(WeatherType.CERAH, WeatherType.HUJAN_RINGAN, WeatherType.HUJAN_DERAS).random()
            WeatherType.HUJAN_RINGAN -> listOf(WeatherType.BERAWAN, WeatherType.HUJAN_DERAS, WeatherType.CERAH).random()
            WeatherType.HUJAN_DERAS -> listOf(WeatherType.HUJAN_RINGAN, WeatherType.BADAI, WeatherType.BERAWAN).random()
            WeatherType.BADAI -> listOf(WeatherType.HUJAN_DERAS, WeatherType.HUJAN_RINGAN).random()
        }
    }

    private fun persistTripCompletion(
        trip: TripRecord,
        comfortScore: Int,
        fuelRemaining: Long,
        gameHour: Int,
        gameMinute: Int,
        weather: WeatherType
    ) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val res = repository.recordCompletedTrip(
                userId = currentUserId,
                trip = trip,
                newBalance = profile.balance + trip.totalFare,
                newTotalEarnings = profile.totalEarnings + trip.totalFare,
                newTotalTrips = profile.totalTrips + 1,
                newRatingSum = profile.ratingSum + trip.rating,
                newRatingCount = profile.ratingCount + 1,
                newFuelLevel = fuelRemaining,
                gameHour = gameHour.toLong(),
                gameMinute = gameMinute.toLong(),
                weatherType = weather
            )
            if (res.isFailure) {
                _events.tryEmit("Gagal menyimpan perjalanan ke cloud: ${res.exceptionOrNull()?.localizedMessage}")
            } else {
                _events.tryEmit("Trip selesai! Kenyamanan $comfortScore% • +Rp ${trip.totalFare}")
            }
        }
    }

    // Driving & Simulation Controls
    fun setThrottle(pressed: Boolean) = _world.update { it.copy(throttlePressed = pressed) }
    fun setBrake(pressed: Boolean) = _world.update { it.copy(brakePressed = pressed) }
    fun setSteering(value: Float) = _world.update { it.copy(steeringInput = value.coerceIn(-1f, 1f)) }

    fun cycleCameraMode() {
        _world.update {
            val all = CameraMode.entries
            val next = all[(all.indexOf(it.cameraMode) + 1) % all.size]
            it.copy(cameraMode = next)
        }
    }

    fun cycleSteeringMode() {
        _world.update {
            val all = SteeringMode.entries
            val next = all[(all.indexOf(it.steeringMode) + 1) % all.size]
            it.copy(steeringMode = next, steeringInput = 0f)
        }
    }

    fun setGear(gear: GearMode) {
        _world.update { it.copy(gear = gear) }
    }

    fun toggleHeadlights() {
        _world.update {
            if (!it.headlightsOn) {
                it.copy(headlightsOn = true, highBeamOn = false)
            } else if (!it.highBeamOn) {
                it.copy(headlightsOn = true, highBeamOn = true)
            } else {
                it.copy(headlightsOn = false, highBeamOn = false)
            }
        }
    }

    fun toggleWipers() {
        _world.update { it.copy(wipersOn = !it.wipersOn) }
    }

    fun toggleLeftBlinker() {
        _world.update { it.copy(leftBlinker = !it.leftBlinker, rightBlinker = false, hazardOn = false) }
    }

    fun toggleRightBlinker() {
        _world.update { it.copy(rightBlinker = !it.rightBlinker, leftBlinker = false, hazardOn = false) }
    }

    fun toggleHazard() {
        _world.update {
            val next = !it.hazardOn
            it.copy(hazardOn = next, leftBlinker = false, rightBlinker = false)
        }
    }

    fun setHorn(pressed: Boolean) {
        _world.update { it.copy(hornPressed = pressed) }
    }

    fun toggleSoundMuted() {
        _world.update { it.copy(soundMuted = !it.soundMuted) }
    }

    fun toggleControlMode() {
        _world.update {
            val next = if (it.controlMode == DrivingControlMode.MANUAL) {
                DrivingControlMode.AUTO_GPS
            } else DrivingControlMode.MANUAL
            it.copy(controlMode = next, throttlePressed = false, brakePressed = false, steeringInput = 0f)
        }
    }

    fun toggleOnBid() {
        _world.update {
            val nextBid = !it.isOnBid
            if (nextBid) offerSpawnTimer = 1.5f
            it.copy(isOnBid = nextBid, incomingOffer = if (!nextBid) null else it.incomingOffer)
        }
    }

    fun searchOrderNow() {
        val state = _world.value
        if (state.tripPhase != TripPhase.IDLE) return
        if (state.fuelLevelFloat <= 3f) {
            _events.tryEmit("Bahan bakar / baterai habis! Isi ulang terlebih dahulu.")
            return
        }
        val order = JakartaCityMap.generateOrder(
            carX = state.carX,
            carY = state.carY,
            weather = state.weather,
            timePhase = state.timePhase,
            vehicle = currentVehicle()
        )
        _world.update {
            it.copy(
                isOnBid = true,
                incomingOffer = order,
                offerSecondsLeft = 15
            )
        }
    }

    fun acceptOrder() {
        val state = _world.value
        val offer = state.incomingOffer ?: return
        val nearest = JakartaCityMap.nearestNode(state.carX, state.carY)
        val routeToPickup = JakartaCityMap.shortestPathNodes(nearest.id, offer.pickupNode.id)
        _world.update {
            it.copy(
                incomingOffer = null,
                activeOrder = offer,
                tripPhase = TripPhase.GOING_TO_PICKUP,
                gpsRoute = routeToPickup,
                passengerComfort = 100f,
                currentArgoFare = 0L
            )
        }
    }

    fun declineOrder() {
        offerSpawnTimer = 3.5f
        _world.update { it.copy(incomingOffer = null, offerSecondsLeft = 0) }
    }

    fun cancelActiveTrip() {
        offerSpawnTimer = 4f
        _world.update {
            it.copy(
                activeOrder = null,
                tripPhase = TripPhase.IDLE,
                gpsRoute = emptyList(),
                currentArgoFare = 0L
            )
        }
        _events.tryEmit("Order dibatalkan.")
    }

    fun dismissTripSummary() {
        offerSpawnTimer = 3f
        _world.update {
            it.copy(
                lastTripSummary = null,
                tripPhase = TripPhase.IDLE
            )
        }
    }

    fun routeToNearestSpbu() {
        val state = _world.value
        if (state.tripPhase != TripPhase.IDLE) {
            _events.tryEmit("Selesaikan pengantaran penumpang dulu atau isi darurat.")
            return
        }
        val spbu = JakartaCityMap.nodes
            .filter { it.type == CityLandmarkType.SPBU }
            .minByOrNull { hypot(it.x - state.carX, it.y - state.carY) } ?: return
        val near = JakartaCityMap.nearestNode(state.carX, state.carY)
        val path = JakartaCityMap.shortestPathNodes(near.id, spbu.id)
        _world.update {
            it.copy(
                gpsRoute = path,
                turnInstruction = "Menuju ${spbu.name}"
            )
        }
        _events.tryEmit("GPS diarahkan ke ${spbu.name}")
    }

    fun refuelNow(isEmergency: Boolean = false) {
        val profile = currentProfile() ?: return
        val state = _world.value
        val missingPct = (100f - state.fuelLevelFloat).coerceAtLeast(0f)
        if (missingPct < 3f) {
            _events.tryEmit("Tangki / baterai sudah penuh.")
            return
        }
        val isEv = currentVehicle().spec().isElectric
        val unitRate = if (isEv) 120L else 220L
        val baseCost = (missingPct * unitRate).roundToLong().coerceAtLeast(3_000L)
        val totalCost = if (isEmergency) baseCost + 5_000L else baseCost

        if (profile.balance < totalCost) {
            _events.tryEmit("Saldo tidak cukup (butuh Rp $totalCost).")
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.refuelVehicle(currentUserId, profile.balance - totalCost)
            _isSaving.value = false
            if (res.isSuccess) {
                _world.update { it.copy(fuelLevelFloat = 100f) }
                _events.tryEmit(
                    if (isEv) "Baterai terisi penuh 100% (-Rp $totalCost)"
                    else "Tangki BBM terisi penuh 100% (-Rp $totalCost)"
                )
            } else {
                _events.tryEmit("Gagal isi ulang: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun setWeatherManual(weatherType: WeatherType) {
        _world.update { it.copy(weather = weatherType, autoWeatherAndTime = false) }
        val state = _world.value
        viewModelScope.launch {
            repository.updateWorldAndFuel(
                currentUserId,
                state.fuelLevelFloat.roundToInt().toLong(),
                state.gameHour.toLong(),
                state.gameMinute.toLong(),
                weatherType
            )
        }
    }

    fun setTimeOfDayPreset(hour: Int) {
        _world.update {
            it.copy(gameTotalMinutes = (hour.coerceIn(0, 23) * 60).toFloat(), autoWeatherAndTime = false)
        }
        val state = _world.value
        viewModelScope.launch {
            repository.updateWorldAndFuel(
                currentUserId,
                state.fuelLevelFloat.roundToInt().toLong(),
                hour.toLong(),
                0L,
                state.weather
            )
        }
    }

    fun toggleAutoWeatherAndTime() {
        _world.update { it.copy(autoWeatherAndTime = !it.autoWeatherAndTime) }
    }

    // Garage: Fleet, Upgrades & Customization
    fun selectVehicle(vehicle: FleetVehicle) {
        if (!vehicle.unlocked) return
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.selectActiveVehicle(currentUserId, vehicle.vehicleKey)
            _isSaving.value = false
            if (res.isSuccess) {
                _events.tryEmit("Armada aktif diganti ke ${vehicle.spec().displayName}")
            } else {
                _events.tryEmit("Gagal mengganti armada.")
            }
        }
    }

    fun unlockVehicle(vehicle: FleetVehicle) {
        val profile = currentProfile() ?: return
        val cost = vehicle.spec().unlockCost
        if (vehicle.unlocked) return
        if (profile.balance < cost) {
            _events.tryEmit("Saldo belum cukup! Butuh Rp $cost")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.unlockVehicle(currentUserId, vehicle.vehicleKey, profile.balance - cost)
            _isSaving.value = false
            if (res.isSuccess) {
                _events.tryEmit("Selamat! ${vehicle.spec().displayName} resmi masuk armada Anda!")
            } else {
                _events.tryEmit("Gagal membeli armada: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun upgradePart(vehicle: FleetVehicle, part: UpgradePart) {
        val profile = currentProfile() ?: return
        val currentLevel = when (part) {
            UpgradePart.ENGINE -> vehicle.engineLevel
            UpgradePart.HANDLING -> vehicle.handlingLevel
            UpgradePart.EFFICIENCY -> vehicle.efficiencyLevel
            UpgradePart.GPS -> vehicle.gpsLevel
        }
        if (currentLevel >= 5L) {
            _events.tryEmit("${part.labelId} sudah level maksimal!")
            return
        }
        val cost = vehicle.upgradeCostFor(currentLevel)
        if (profile.balance < cost) {
            _events.tryEmit("Saldo belum cukup untuk upgrade (Rp $cost)")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.upgradeVehiclePart(
                userId = currentUserId,
                vehicleKey = vehicle.vehicleKey,
                part = part,
                newLevel = currentLevel + 1L,
                newBalance = profile.balance - cost
            )
            _isSaving.value = false
            if (res.isSuccess) {
                _events.tryEmit("${part.labelId} naik ke Level ${currentLevel + 1}!")
            } else {
                _events.tryEmit("Gagal upgrade: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun saveCustomization(
        vehicle: FleetVehicle,
        paintColorHex: String,
        rimStyle: RimStyle,
        roofAccessory: RoofAccessory,
        headlightColor: HeadlightColor,
        plateNumber: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.customizeVehicle(
                userId = currentUserId,
                vehicleKey = vehicle.vehicleKey,
                paintColorHex = paintColorHex,
                rimStyle = rimStyle,
                roofAccessory = roofAccessory,
                headlightColor = headlightColor,
                plateNumber = plateNumber
            )
            _isSaving.value = false
            if (res.isSuccess) {
                _events.tryEmit("Kustomisasi ${vehicle.spec().displayName} disimpan!")
            } else {
                _events.tryEmit("Gagal menyimpan kustomisasi: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    private companion object {
        const val TAG = "SimulatorVM"
    }
}
