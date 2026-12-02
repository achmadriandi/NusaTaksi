package com.example.data.city

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.data.model.ActiveOrder
import com.example.data.model.CityLandmarkType
import com.example.data.model.CityNode
import com.example.data.model.FleetVehicle
import com.example.data.model.RoadEdge
import com.example.data.model.TimePhase
import com.example.data.model.TrafficCar
import com.example.data.model.WeatherType
import java.util.PriorityQueue
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

object JakartaCityMap {
    const val WORLD_SIZE = 2400f

    val nodes: List<CityNode> = listOf(
        // Northwest - Kota Tua & PIK & Bandara
        CityNode("soetta", "Bandara Soetta T3", "Cengkareng", 260f, 260f, CityLandmarkType.AIRPORT),
        CityNode("pik", "PIK Avenue", "Jakarta Utara", 720f, 240f, CityLandmarkType.MALL),
        CityNode("kota_tua", "Kota Tua Fatahillah", "Jakarta Barat", 1180f, 280f, CityLandmarkType.MONUMENT),
        CityNode("ancol", "Taman Impian Ancol", "Jakarta Utara", 1680f, 240f, CityLandmarkType.HUB),
        CityNode("spbu_utara", "SPBU / SPKLU Pluit", "Pluit", 720f, 660f, CityLandmarkType.SPBU),

        // North-Central Ring
        CityNode("grogol", "Simpang Grogol", "Jakarta Barat", 280f, 700f, CityLandmarkType.INTERSECTION),
        CityNode("harmoni", "Harmoni Central", "Jakarta Pusat", 1180f, 680f, CityLandmarkType.INTERSECTION),
        CityNode("kemayoran", "JIExpo Kemayoran", "Jakarta Pusat", 1700f, 680f, CityLandmarkType.HUB),
        CityNode("kelapa_gading", "Mall Kelapa Gading", "Jakarta Utara", 2140f, 440f, CityLandmarkType.MALL),

        // Central Jakarta Heart (Monas, Gambir, Bundaran HI, Menteng)
        CityNode("monas", "Tugu Monas", "Gambir", 1180f, 1080f, CityLandmarkType.MONUMENT),
        CityNode("gambir", "Stasiun Gambir", "Jakarta Pusat", 1560f, 1040f, CityLandmarkType.STATION),
        CityNode("tanah_abang", "Pasar Tanah Abang", "Jakarta Pusat", 720f, 1120f, CityLandmarkType.HUB),
        CityNode("senayan", "GBK Senayan", "Jakarta Pusat", 300f, 1280f, CityLandmarkType.HUB),
        CityNode("menteng", "Taman Menteng", "Menteng", 1620f, 1340f, CityLandmarkType.INTERSECTION),
        CityNode("rawamangun", "Terminal Rawamangun", "Jakarta Timur", 2120f, 1060f, CityLandmarkType.STATION),

        // Business Corridor (Bundaran HI, Sudirman SCBD, Kuningan)
        CityNode("bundaran_hi", "Bundaran HI", "Thamrin", 1180f, 1420f, CityLandmarkType.MONUMENT),
        CityNode("scbd", "Sudirman SCBD", "Kebayoran Baru", 740f, 1580f, CityLandmarkType.HUB),
        CityNode("kuningan", "Mega Kuningan", "Setiabudi", 1580f, 1660f, CityLandmarkType.HUB),
        CityNode("spbu_casablanca", "SPBU / SPKLU Tebet", "Tebet", 2060f, 1560f, CityLandmarkType.SPBU),

        // South Jakarta (Blok M, Kemang, Tebet, Cilandak)
        CityNode("blok_m", "Terminal Blok M", "Kebayoran Baru", 340f, 1960f, CityLandmarkType.STATION),
        CityNode("kemang", "Kemang Raya", "Mampang", 760f, 2060f, CityLandmarkType.MALL),
        CityNode("pancoran", "Tugu Pancoran", "Pancoran", 1560f, 2040f, CityLandmarkType.INTERSECTION),
        CityNode("tb_simatupang", "Cilandak Town Sq", "Jakarta Selatan", 1140f, 2140f, CityLandmarkType.MALL),
        CityNode("tmii", "Taman Mini TMII", "Jakarta Timur", 2100f, 2060f, CityLandmarkType.MONUMENT)
    )

    val nodeById: Map<String, CityNode> = nodes.associateBy { it.id }

    val edges: List<RoadEdge> = listOf(
        // Outer Toll & Major Arteries
        RoadEdge("soetta", "pik", lanes = 3, isToll = true),
        RoadEdge("soetta", "grogol", lanes = 3, isToll = true),
        RoadEdge("pik", "kota_tua", lanes = 2),
        RoadEdge("pik", "spbu_utara", lanes = 2),
        RoadEdge("kota_tua", "ancol", lanes = 2),
        RoadEdge("kota_tua", "harmoni", lanes = 3),
        RoadEdge("ancol", "kelapa_gading", lanes = 2, isToll = true),
        RoadEdge("ancol", "kemayoran", lanes = 2),
        RoadEdge("kelapa_gading", "rawamangun", lanes = 3, isToll = true),

        // Inner North-Central
        RoadEdge("grogol", "spbu_utara", lanes = 2),
        RoadEdge("grogol", "tanah_abang", lanes = 2),
        RoadEdge("grogol", "senayan", lanes = 3, isToll = true),
        RoadEdge("spbu_utara", "harmoni", lanes = 2),
        RoadEdge("spbu_utara", "tanah_abang", lanes = 2),
        RoadEdge("harmoni", "kemayoran", lanes = 2),
        RoadEdge("harmoni", "monas", lanes = 3),
        RoadEdge("kemayoran", "gambir", lanes = 2),
        RoadEdge("kemayoran", "rawamangun", lanes = 2),

        // Central Core
        RoadEdge("monas", "gambir", lanes = 2),
        RoadEdge("monas", "tanah_abang", lanes = 2),
        RoadEdge("monas", "bundaran_hi", lanes = 3),
        RoadEdge("gambir", "menteng", lanes = 2),
        RoadEdge("gambir", "rawamangun", lanes = 2),
        RoadEdge("tanah_abang", "senayan", lanes = 2),
        RoadEdge("tanah_abang", "bundaran_hi", lanes = 2),
        RoadEdge("senayan", "scbd", lanes = 3),
        RoadEdge("senayan", "blok_m", lanes = 3),

        // Sudirman-Thamrin-Kuningan
        RoadEdge("bundaran_hi", "menteng", lanes = 2),
        RoadEdge("bundaran_hi", "scbd", lanes = 3),
        RoadEdge("bundaran_hi", "kuningan", lanes = 3),
        RoadEdge("menteng", "kuningan", lanes = 2),
        RoadEdge("menteng", "spbu_casablanca", lanes = 2),
        RoadEdge("rawamangun", "spbu_casablanca", lanes = 3, isToll = true),

        // South Jakarta
        RoadEdge("scbd", "blok_m", lanes = 2),
        RoadEdge("scbd", "kemang", lanes = 2),
        RoadEdge("scbd", "kuningan", lanes = 3),
        RoadEdge("kuningan", "spbu_casablanca", lanes = 2),
        RoadEdge("kuningan", "pancoran", lanes = 3),
        RoadEdge("spbu_casablanca", "tmii", lanes = 3, isToll = true),
        RoadEdge("spbu_casablanca", "pancoran", lanes = 2),
        RoadEdge("blok_m", "kemang", lanes = 2),
        RoadEdge("kemang", "tb_simatupang", lanes = 2),
        RoadEdge("tb_simatupang", "pancoran", lanes = 2),
        RoadEdge("pancoran", "tmii", lanes = 3, isToll = true)
    )

    val adjacency: Map<String, List<String>> = buildMap<String, MutableList<String>> {
        nodes.forEach { put(it.id, mutableListOf()) }
        edges.forEach { edge ->
            get(edge.fromId)?.add(edge.toId)
            get(edge.toId)?.add(edge.fromId)
        }
    }

    val passengerLandmarks: List<CityNode> =
        nodes.filter { it.type != CityLandmarkType.INTERSECTION && it.type != CityLandmarkType.SPBU }

    fun nearestNode(x: Float, y: Float): CityNode =
        nodes.minBy { hypot(it.x - x, it.y - y) }

    fun shortestPathNodes(fromNodeId: String, toNodeId: String): List<CityNode> {
        if (fromNodeId == toNodeId) return listOfNotNull(nodeById[toNodeId])
        val dist = mutableMapOf<String, Float>().withDefault { Float.MAX_VALUE }
        val prev = mutableMapOf<String, String>()
        val visited = mutableSetOf<String>()
        val queue = PriorityQueue<Pair<String, Float>>(compareBy { it.second })

        dist[fromNodeId] = 0f
        queue.add(fromNodeId to 0f)

        while (queue.isNotEmpty()) {
            val (u, d) = queue.poll() ?: break
            if (!visited.add(u)) continue
            if (u == toNodeId) break

            val uNode = nodeById[u] ?: continue
            for (v in adjacency[u].orEmpty()) {
                val vNode = nodeById[v] ?: continue
                val edgeCost = hypot(vNode.x - uNode.x, vNode.y - uNode.y)
                val alt = d + edgeCost
                if (alt < dist.getValue(v)) {
                    dist[v] = alt
                    prev[v] = u
                    queue.add(v to alt)
                }
            }
        }

        val path = mutableListOf<CityNode>()
        var curr: String? = toNodeId
        while (curr != null) {
            nodeById[curr]?.let { path.add(it) }
            curr = prev[curr]
        }
        path.reverse()
        return if (path.isNotEmpty() && path.first().id == fromNodeId) path else listOfNotNull(nodeById[toNodeId])
    }

    fun calculatePathDistanceMeters(route: List<CityNode>, currentPos: Offset): Int {
        if (route.isEmpty()) return 0
        var totalPx = hypot(route.first().x - currentPos.x, route.first().y - currentPos.y)
        for (i in 0 until route.lastIndex) {
            totalPx += hypot(route[i + 1].x - route[i].x, route[i + 1].y - route[i].y)
        }
        // Scale: 1 world px ~= 3.5 meters in stylized Jakarta grid
        return (totalPx * 3.5f).roundToInt().coerceAtLeast(150)
    }

    fun turnInstruction(carX: Float, carY: Float, carHeadingRad: Float, route: List<CityNode>): String {
        val target = route.firstOrNull() ?: return "Ikuti rute GPS"
        val distToNextM = (hypot(target.x - carX, target.y - carY) * 3.5f).roundToInt()
        val desiredAngle = atan2(target.y - carY, target.x - carX)
        var diff = desiredAngle - carHeadingRad
        while (diff > Math.PI) diff -= (2 * Math.PI).toFloat()
        while (diff < -Math.PI) diff += (2 * Math.PI).toFloat()

        val dirText = when {
            diff < -0.55f -> "Belok Kiri"
            diff > 0.55f -> "Belok Kanan"
            else -> "Lurus"
        }
        return "$dirText • ${distToNextM}m menuju ${target.name}"
    }

    private val passengerNames = listOf(
        "Budi Santoso", "Siti Rahma", "Raka Pratama", "Dewi Lestari",
        "Fajar Nugroho", "Nadia Putri", "Hendra Wijaya", "Ayu Kartika",
        "Dimas Saputra", "Rina Kusuma", "Bagas Mahendra", "Tania Permata"
    )

    private val passengerNotes = listOf(
        "Tolong lewat jalan utama ya Pak/Bu",
        "Sedang buru-buru ke rapat, nyetir halus ya",
        "Bawa koper, mohon berhenti di lobi depan",
        "Hati-hati jalanan licin, utamakan aman",
        "Terima kasih sudah jemput cepat!"
    )

    fun generateOrder(
        carX: Float,
        carY: Float,
        weather: WeatherType,
        timePhase: TimePhase,
        vehicle: FleetVehicle
    ): ActiveOrder {
        val near = nearestNode(carX, carY)
        val pickupPool = passengerLandmarks.filter { it.id != near.id }
            .sortedBy { hypot(it.x - carX, it.y - carY) }
        val maxPool = (4 + vehicle.gpsLevel.toInt()).coerceAtMost(pickupPool.size)
        val pickup = pickupPool[Random.nextInt(maxPool.coerceAtLeast(1))]

        val dropoffPool = passengerLandmarks.filter { it.id != pickup.id }
        val dropoff = dropoffPool[Random.nextInt(dropoffPool.size)]

        val route = shortestPathNodes(pickup.id, dropoff.id)
        val distMeters = calculatePathDistanceMeters(route, Offset(pickup.x, pickup.y))

        val spec = vehicle.spec()
        val baseFare = ((12_000L + (distMeters / 1000.0 * 4_800L).roundToInt()) *
            spec.fareBonusMultiplier * vehicle.gpsBonusMultiplier()).roundToLong()

        val surge = (weather.fareMultiplier * timePhase.fareMultiplier)
        val estimatedTotal = (baseFare * surge).roundToLong()

        return ActiveOrder(
            id = UUID.randomUUID().toString(),
            passengerName = passengerNames.random(),
            passengerRating = listOf(4.8, 4.9, 5.0, 4.7, 5.0).random(),
            pickupNode = pickup,
            dropoffNode = dropoff,
            distanceMeters = distMeters,
            baseFare = baseFare,
            surgeMultiplier = surge,
            estimatedTotal = estimatedTotal,
            note = passengerNotes.random()
        )
    }

    fun initialTrafficCars(): List<TrafficCar> {
        val colors = listOf(
            Color(0xFFCBD5E1),
            Color(0xFF94A3B8),
            Color(0xFF38BDF8),
            Color(0xFFFBBF24),
            Color(0xFFF87171),
            Color(0xFFA78BFA)
        )
        return List(14) { idx ->
            val edge = edges[idx % edges.size]
            val reverse = idx % 2 == 1
            TrafficCar(
                id = idx,
                fromId = if (reverse) edge.toId else edge.fromId,
                toId = if (reverse) edge.fromId else edge.toId,
                progress = (idx * 0.13f) % 1f,
                speed = 0.08f + (idx % 4) * 0.025f,
                color = colors[idx % colors.size],
                laneOffset = 14f
            )
        }
    }

    fun trafficPositionAndAngle(car: TrafficCar): Pair<Offset, Float> {
        val from = nodeById[car.fromId] ?: return Offset.Zero to 0f
        val to = nodeById[car.toId] ?: return Offset.Zero to 0f
        val dx = to.x - from.x
        val dy = to.y - from.y
        val angle = atan2(dy, dx)
        // Right-hand/Indonesian left-hand drive offset (Indonesian drives on LEFT side!)
        val perpX = sin(angle) * car.laneOffset
        val perpY = -cos(angle) * car.laneOffset
        val x = from.x + dx * car.progress + perpX
        val y = from.y + dy * car.progress + perpY
        return Offset(x, y) to angle
    }
}
