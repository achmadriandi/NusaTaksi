package com.example.sim3d

import com.example.data.city.JakartaCityMap
import com.example.data.model.CityLandmarkType
import com.example.data.model.CityNode
import com.example.data.model.FleetVehicle
import com.example.data.model.GearMode
import com.example.data.model.HeadlightColor
import com.example.data.model.RimStyle
import com.example.data.model.RoofAccessory
import com.example.data.model.TripPhase
import com.example.ui.util.parseHexColor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Vertex layout: 10 floats per vertex
 * [x, y, z, nx, ny, nz, r, g, b, emissive]
 */
const val FLOATS_PER_VERTEX = 10

class MeshBuilder(initialFloats: Int = 16384) {
    private var data = FloatArray(initialFloats)
    var floatCount = 0
        private set

    fun clear() {
        floatCount = 0
    }

    private fun ensureCapacity(extraFloats: Int) {
        if (floatCount + extraFloats <= data.size) return
        var newCap = data.size * 2
        while (newCap < floatCount + extraFloats) newCap *= 2
        data = data.copyOf(newCap)
    }

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f
    ) {
        ensureCapacity(FLOATS_PER_VERTEX)
        val i = floatCount
        data[i] = x
        data[i + 1] = y
        data[i + 2] = z
        data[i + 3] = nx
        data[i + 4] = ny
        data[i + 5] = nz
        data[i + 6] = r
        data[i + 7] = g
        data[i + 8] = b
        data[i + 9] = emissive
        floatCount = i + FLOATS_PER_VERTEX
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f
    ) {
        addVertex(x1, y1, z1, nx, ny, nz, r, g, b, emissive)
        addVertex(x2, y2, z2, nx, ny, nz, r, g, b, emissive)
        addVertex(x3, y3, z3, nx, ny, nz, r, g, b, emissive)
        addVertex(x1, y1, z1, nx, ny, nz, r, g, b, emissive)
        addVertex(x3, y3, z3, nx, ny, nz, r, g, b, emissive)
        addVertex(x4, y4, z4, nx, ny, nz, r, g, b, emissive)
    }

    fun addTriangle(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f
    ) {
        addVertex(x1, y1, z1, nx, ny, nz, r, g, b, emissive)
        addVertex(x2, y2, z2, nx, ny, nz, r, g, b, emissive)
        addVertex(x3, y3, z3, nx, ny, nz, r, g, b, emissive)
    }

    /**
     * Adds an axis-aligned box in local coordinates, then rotates around Y by yawRad and translates to (cx, cy, cz).
     */
    fun addOrientedBox(
        cx: Float, cy: Float, cz: Float,
        halfW: Float, halfH: Float, halfL: Float,
        yawRad: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f
    ) {
        val c = cos(yawRad)
        val s = sin(yawRad)

        // Transform local (lx, ly, lz) -> world (X forward along yaw, Z perpendicular)
        // Here local +X is forward, local +Y is up, local +Z is right
        fun tx(lx: Float, lz: Float) = cx + lx * c - lz * s
        fun tz(lx: Float, lz: Float) = cz + lx * s + lz * c
        fun ntx(nx: Float, nz: Float) = nx * c - nz * s
        fun ntz(nx: Float, nz: Float) = nx * s + nz * c

        val y0 = cy - halfH
        val y1 = cy + halfH

        // Top (+Y)
        addQuad(
            tx(-halfL, -halfW), y1, tz(-halfL, -halfW),
            tx(halfL, -halfW), y1, tz(halfL, -halfW),
            tx(halfL, halfW), y1, tz(halfL, halfW),
            tx(-halfL, halfW), y1, tz(-halfL, halfW),
            0f, 1f, 0f, r, g, b, emissive
        )
        // Front (+X)
        val fnx = ntx(1f, 0f)
        val fnz = ntz(1f, 0f)
        addQuad(
            tx(halfL, -halfW), y0, tz(halfL, -halfW),
            tx(halfL, halfW), y0, tz(halfL, halfW),
            tx(halfL, halfW), y1, tz(halfL, halfW),
            tx(halfL, -halfW), y1, tz(halfL, -halfW),
            fnx, 0f, fnz, r * 0.92f, g * 0.92f, b * 0.92f, emissive
        )
        // Back (-X)
        addQuad(
            tx(-halfL, halfW), y0, tz(-halfL, halfW),
            tx(-halfL, -halfW), y0, tz(-halfL, -halfW),
            tx(-halfL, -halfW), y1, tz(-halfL, -halfW),
            tx(-halfL, halfW), y1, tz(-halfL, halfW),
            -fnx, 0f, -fnz, r * 0.85f, g * 0.85f, b * 0.85f, emissive
        )
        // Right (+Z)
        val rnx = ntx(0f, 1f)
        val rnz = ntz(0f, 1f)
        addQuad(
            tx(halfL, halfW), y0, tz(halfL, halfW),
            tx(-halfL, halfW), y0, tz(-halfL, halfW),
            tx(-halfL, halfW), y1, tz(-halfL, halfW),
            tx(halfL, halfW), y1, tz(halfL, halfW),
            rnx, 0f, rnz, r * 0.88f, g * 0.88f, b * 0.88f, emissive
        )
        // Left (-Z)
        addQuad(
            tx(-halfL, -halfW), y0, tz(-halfL, -halfW),
            tx(halfL, -halfW), y0, tz(halfL, -halfW),
            tx(halfL, -halfW), y1, tz(halfL, -halfW),
            tx(-halfL, -halfW), y1, tz(-halfL, -halfW),
            -rnx, 0f, -rnz, r * 0.88f, g * 0.88f, b * 0.88f, emissive
        )
    }

    fun addAxisBox(
        minX: Float, maxX: Float,
        minY: Float, maxY: Float,
        minZ: Float, maxZ: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f
    ) {
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        addOrientedBox(
            cx, cy, cz,
            (maxZ - minZ) * 0.5f,
            (maxY - minY) * 0.5f,
            (maxX - minX) * 0.5f,
            0f, r, g, b, emissive
        )
    }

    fun addCylinder(
        cx: Float, baseY: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float,
        segments: Int,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f
    ) {
        val topY = baseY + height
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0)
            val s0 = sin(a0)
            val c1 = cos(a1)
            val s1 = sin(a1)
            val nx = cos((a0 + a1) * 0.5f)
            val nz = sin((a0 + a1) * 0.5f)

            addQuad(
                cx + c0 * radiusBottom, baseY, cz + s0 * radiusBottom,
                cx + c1 * radiusBottom, baseY, cz + s1 * radiusBottom,
                cx + c1 * radiusTop, topY, cz + s1 * radiusTop,
                cx + c0 * radiusTop, topY, cz + s0 * radiusTop,
                nx, 0.15f, nz, r, g, b, emissive
            )
            // Top cap
            if (radiusTop > 0.05f) {
                addTriangle(
                    cx, topY, cz,
                    cx + c0 * radiusTop, topY, cz + s0 * radiusTop,
                    cx + c1 * radiusTop, topY, cz + s1 * radiusTop,
                    0f, 1f, 0f, r * 1.05f, g * 1.05f, b * 1.05f, emissive
                )
            }
        }
    }

    fun toDirectFloatBuffer(): FloatBuffer {
        val bb = ByteBuffer.allocateDirect(floatCount * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(data, 0, floatCount)
        fb.position(0)
        return fb
    }

    fun copyInto(target: FloatBuffer): FloatBuffer {
        target.clear()
        if (target.capacity() < floatCount) {
            return toDirectFloatBuffer()
        }
        target.put(data, 0, floatCount)
        target.flip()
        return target
    }
}

class StaticCityMeshes(
    val staticBuffer: FloatBuffer,
    val staticVertexCount: Int,
    val nightGlowBuffer: FloatBuffer,
    val nightGlowVertexCount: Int
)

object City3DSceneBuilder {

    fun buildStaticCity(): StaticCityMeshes {
        val world = MeshBuilder(120_000)
        val glow = MeshBuilder(40_000)

        // 1. Ground plane (extended beyond WORLD_SIZE so horizon looks vast)
        world.addQuad(
            -600f, -0.15f, -600f,
            3000f, -0.15f, -600f,
            3000f, -0.15f, 3000f,
            -600f, -0.15f, 3000f,
            0f, 1f, 0f,
            0.13f, 0.21f, 0.15f
        )

        // 2. Urban concrete plaza districts & sidewalks
        val rng = Random(2026)
        var gx = 100f
        while (gx < JakartaCityMap.WORLD_SIZE - 140f) {
            var gy = 100f
            while (gy < JakartaCityMap.WORLD_SIZE - 140f) {
                if (!isPointNearAnyRoad(gx + 130f, gy + 110f, 92f)) {
                    // Concrete block pad
                    world.addAxisBox(
                        gx, gx + 250f,
                        -0.05f, 0.45f,
                        gy, gy + 210f,
                        0.23f, 0.26f, 0.30f
                    )
                    // 2-3 procedural skyscrapers or ruko per clear block
                    val count = 2 + rng.nextInt(2)
                    for (b in 0 until count) {
                        val bx = gx + 35f + (b % 2) * 115f + rng.nextFloat() * 30f
                        val bz = gy + 35f + (b / 2) * 95f + rng.nextFloat() * 25f
                        if (isPointNearAnyRoad(bx, bz, 62f)) continue
                        val bw = 36f + rng.nextFloat() * 24f
                        val bd = 34f + rng.nextFloat() * 24f
                        val nearBusiness = hypot(bx - 1180f, bz - 1420f) < 620f || hypot(bx - 740f, bz - 1580f) < 420f
                        val bh = if (nearBusiness) 70f + rng.nextFloat() * 140f else 24f + rng.nextFloat() * 62f
                        addBuildingWithWindows(world, glow, bx, bz, bw, bd, bh, rng)
                    }
                }
                gy += 310f
            }
            gx += 310f
        }

        // 3. Roads, curbs, lane markings, crosswalks, barriers, and streetlamps
        JakartaCityMap.edges.forEach { edge ->
            val a = JakartaCityMap.nodeById[edge.fromId] ?: return@forEach
            val b = JakartaCityMap.nodeById[edge.toId] ?: return@forEach
            val dx = b.x - a.x
            val dz = b.y - a.y
            val length = hypot(dx, dz)
            if (length < 1f) return@forEach
            val yaw = atan2(dz, dx)
            val cx = (a.x + b.x) * 0.5f
            val cz = (a.y + b.y) * 0.5f
            val halfW = if (edge.lanes >= 3) 30f else 22f
            val halfL = length * 0.5f

            // Sidewalk / Shoulder slab
            world.addOrientedBox(
                cx, 0.12f, cz,
                halfW + 5.5f, 0.14f, halfL,
                yaw,
                0.38f, 0.41f, 0.46f
            )
            // Main asphalt surface
            world.addOrientedBox(
                cx, 0.25f, cz,
                halfW, 0.08f, halfL,
                yaw,
                0.14f, 0.16f, 0.20f
            )

            // Edge white lines
            val edgeOffset = halfW - 1.6f
            val rx = -sin(yaw)
            val rz = cos(yaw)
            world.addOrientedBox(
                cx + rx * edgeOffset, 0.34f, cz + rz * edgeOffset,
                0.65f, 0.03f, halfL - 18f,
                yaw,
                0.86f, 0.89f, 0.94f
            )
            world.addOrientedBox(
                cx - rx * edgeOffset, 0.34f, cz - rz * edgeOffset,
                0.65f, 0.03f, halfL - 18f,
                yaw,
                0.86f, 0.89f, 0.94f
            )

            // Center dashed divider (or amber toll divider)
            val dashStep = 34f
            var d = -halfL + 40f
            while (d < halfL - 40f) {
                val mx = cx + cos(yaw) * d
                val mz = cz + sin(yaw) * d
                world.addOrientedBox(
                    mx, 0.35f, mz,
                    0.75f, 0.03f, 8.5f,
                    yaw,
                    if (edge.isToll) 0.96f else 0.92f,
                    if (edge.isToll) 0.72f else 0.94f,
                    if (edge.isToll) 0.15f else 0.96f
                )
                d += dashStep
            }

            // Zebra crossings near both ends
            for (endSign in listOf(-1f, 1f)) {
                val zDist = endSign * (halfL - 36f)
                val zx = cx + cos(yaw) * zDist
                val zz = cz + sin(yaw) * zDist
                var stripe = -halfW + 4.5f
                while (stripe <= halfW - 4.5f) {
                    world.addOrientedBox(
                        zx + rx * stripe, 0.36f, zz + rz * stripe,
                        1.4f, 0.03f, 5.2f,
                        yaw,
                        0.92f, 0.94f, 0.96f
                    )
                    stripe += 5.2f
                }
            }

            // Streetlamps & Trees along road edges
            val lampStep = 140f
            var s = -halfL + 70f
            var idx = 0
            while (s < halfL - 70f) {
                val side = if (idx % 2 == 0) 1f else -1f
                val lx = cx + cos(yaw) * s + rx * (halfW + 3.5f) * side
                val lz = cz + sin(yaw) * s + rz * (halfW + 3.5f) * side
                // Pole
                world.addCylinder(lx, 0.25f, lz, 0.7f, 0.5f, 22f, 6, 0.35f, 0.39f, 0.45f)
                // Overhang arm pointing inward
                val armX = lx - rx * 3.8f * side
                val armZ = lz - rz * 3.8f * side
                world.addOrientedBox(
                    (lx + armX) * 0.5f, 22.0f, (lz + armZ) * 0.5f,
                    3.8f, 0.4f, 0.45f,
                    yaw,
                    0.35f, 0.39f, 0.45f
                )
                // Glowing lamp bulb
                glow.addOrientedBox(
                    armX, 21.3f, armZ,
                    1.1f, 0.45f, 1.3f,
                    yaw,
                    1.0f, 0.85f, 0.45f,
                    emissive = 1.0f
                )

                // Alternating Indonesian roadside trees
                val tx = cx + cos(yaw) * (s + 48f) - rx * (halfW + 7.5f) * side
                val tz = cz + sin(yaw) * (s + 48f) - rz * (halfW + 7.5f) * side
                if (s + 48f < halfL - 55f) {
                    world.addCylinder(tx, 0f, tz, 1.4f, 1.0f, 9f, 6, 0.42f, 0.28f, 0.18f)
                    world.addCylinder(tx, 8f, tz, 6.5f, 2.2f, 9.5f, 7, 0.12f, 0.48f, 0.22f)
                }

                // Red-white barrier segments on Toll roads
                if (edge.isToll) {
                    val bx = cx + cos(yaw) * s + rx * (halfW + 1.4f) * side
                    val bz = cz + sin(yaw) * s + rz * (halfW + 1.4f) * side
                    val isRed = idx % 2 == 0
                    world.addOrientedBox(
                        bx, 1.6f, bz,
                        0.7f, 1.3f, 12f,
                        yaw,
                        if (isRed) 0.88f else 0.94f,
                        if (isRed) 0.16f else 0.94f,
                        if (isRed) 0.16f else 0.94f
                    )
                }
                s += lampStep
                idx++
            }
        }

        // 4. Intersection pads & Iconic 3D Jakarta Landmarks
        JakartaCityMap.nodes.forEach { node ->
            world.addCylinder(node.x, 0f, node.y, 33f, 33f, 0.33f, 14, 0.14f, 0.16f, 0.20f)
            addLandmark3D(world, glow, node)
        }

        return StaticCityMeshes(
            staticBuffer = world.toDirectFloatBuffer(),
            staticVertexCount = world.floatCount / FLOATS_PER_VERTEX,
            nightGlowBuffer = glow.toDirectFloatBuffer(),
            nightGlowVertexCount = glow.floatCount / FLOATS_PER_VERTEX
        )
    }

    private fun addBuildingWithWindows(
        world: MeshBuilder,
        glow: MeshBuilder,
        cx: Float, cz: Float,
        w: Float, d: Float, h: Float,
        rng: Random
    ) {
        val tone = 0.18f + rng.nextFloat() * 0.22f
        val blueShift = rng.nextFloat() * 0.12f
        world.addAxisBox(
            cx - w * 0.5f, cx + w * 0.5f,
            0f, h,
            cz - d * 0.5f, cz + d * 0.5f,
            tone, tone + blueShift * 0.5f, tone + blueShift
        )
        // Crown / roof rim
        world.addAxisBox(
            cx - w * 0.45f, cx + w * 0.45f,
            h, h + 3.5f,
            cz - d * 0.45f, cz + d * 0.45f,
            tone * 0.8f, tone * 0.85f, tone * 0.95f
        )

        // Lit horizontal window bands on all 4 facades
        val warm = rng.nextBoolean()
        val wr = if (warm) 1.0f else 0.55f
        val wg = if (warm) 0.84f else 0.88f
        val wb = if (warm) 0.48f else 1.0f
        var wy = 10f
        while (wy < h - 6f) {
            if (rng.nextFloat() > 0.22f) {
                glow.addAxisBox(
                    cx - w * 0.505f, cx + w * 0.505f,
                    wy, wy + 3.2f,
                    cz - d * 0.36f, cz + d * 0.36f,
                    wr, wg, wb, emissive = 1f
                )
                glow.addAxisBox(
                    cx - w * 0.36f, cx + w * 0.36f,
                    wy, wy + 3.2f,
                    cz - d * 0.505f, cz + d * 0.505f,
                    wr, wg, wb, emissive = 1f
                )
            }
            wy += 11f
        }
    }

    private fun addLandmark3D(world: MeshBuilder, glow: MeshBuilder, node: CityNode) {
        when (node.id) {
            "monas" -> {
                // Tugu Monas placed beside center plaza (offset so road passes smoothly)
                val mx = node.x + 56f
                val mz = node.y - 56f
                world.addAxisBox(mx - 24f, mx + 24f, 0f, 14f, mz - 24f, mz + 24f, 0.88f, 0.89f, 0.92f)
                world.addAxisBox(mx - 14f, mx + 14f, 14f, 22f, mz - 14f, mz + 14f, 0.93f, 0.94f, 0.96f)
                world.addCylinder(mx, 22f, mz, 8.5f, 4.2f, 140f, 8, 0.95f, 0.95f, 0.97f)
                glow.addCylinder(mx, 162f, mz, 4.5f, 0.5f, 16f, 8, 1.0f, 0.78f, 0.14f, emissive = 1f)
            }
            "bundaran_hi" -> {
                val bx = node.x + 48f
                val bz = node.y + 48f
                world.addCylinder(bx, 0f, bz, 26f, 26f, 3.2f, 16, 0.78f, 0.80f, 0.84f)
                glow.addCylinder(bx, 3.2f, bz, 20f, 20f, 1.4f, 16, 0.18f, 0.78f, 0.96f, emissive = 1f)
                world.addCylinder(bx, 3.2f, bz, 2.2f, 1.4f, 26f, 8, 0.92f, 0.93f, 0.96f)
            }
            "senayan" -> {
                val sx = node.x - 68f
                val sz = node.y - 58f
                world.addCylinder(sx, 0f, sz, 48f, 54f, 24f, 16, 0.62f, 0.68f, 0.74f)
                glow.addCylinder(sx, 24f, sz, 52f, 44f, 4f, 16, 0.25f, 0.88f, 0.98f, emissive = 1f)
            }
            "soetta" -> {
                val ax = node.x - 62f
                val az = node.y - 62f
                // Terminal roof & ATC tower
                world.addAxisBox(ax - 44f, ax + 44f, 0f, 22f, az - 28f, az + 28f, 0.76f, 0.80f, 0.86f)
                world.addCylinder(ax + 48f, 0f, az, 6f, 4.5f, 82f, 8, 0.86f, 0.88f, 0.92f)
                glow.addCylinder(ax + 48f, 82f, az, 9f, 7f, 8f, 8, 0.25f, 0.90f, 1.0f, emissive = 1f)
            }
            else -> {
                when (node.type) {
                    CityLandmarkType.SPBU -> {
                        val px = node.x + 44f
                        val pz = node.y - 44f
                        // SPBU Canopy (Red/Emerald Indonesian Fuel & EV Station)
                        world.addCylinder(px - 16f, 0f, pz, 2.2f, 2.2f, 18f, 6, 0.92f, 0.92f, 0.94f)
                        world.addCylinder(px + 16f, 0f, pz, 2.2f, 2.2f, 18f, 6, 0.92f, 0.92f, 0.94f)
                        world.addAxisBox(px - 24f, px + 24f, 17.5f, 22f, pz - 16f, pz + 16f, 0.88f, 0.16f, 0.18f)
                        glow.addAxisBox(px - 23f, px + 23f, 19f, 20.5f, pz - 16.5f, pz + 16.5f, 0.10f, 0.92f, 0.56f, emissive = 1f)
                    }
                    CityLandmarkType.STATION, CityLandmarkType.MALL, CityLandmarkType.HUB -> {
                        val lx = node.x + 54f
                        val lz = node.y + 54f
                        world.addAxisBox(lx - 26f, lx + 26f, 0f, 26f, lz - 22f, lz + 22f, 0.34f, 0.38f, 0.46f)
                        glow.addAxisBox(lx - 24f, lx + 24f, 22f, 25f, lz - 22.5f, lz + 22.5f, 0.98f, 0.72f, 0.20f, emissive = 1f)
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun isPointNearAnyRoad(x: Float, y: Float, margin: Float): Boolean {
        for (edge in JakartaCityMap.edges) {
            val a = JakartaCityMap.nodeById[edge.fromId] ?: continue
            val b = JakartaCityMap.nodeById[edge.toId] ?: continue
            val dx = b.x - a.x
            val dy = b.y - a.y
            val lenSq = dx * dx + dy * dy
            if (lenSq <= 0f) continue
            val t = (((x - a.x) * dx + (y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
            val px = a.x + t * dx
            val py = a.y + t * dy
            if (hypot(x - px, y - py) < margin) return true
        }
        return false
    }

    /**
     * Appends the player's 3D Taxi Car (body, cabin, glass, wheels, rims, roof sign, headlights, brake lights, blinkers).
     */
    fun appendPlayerTaxi(
        builder: MeshBuilder,
        x: Float,
        z: Float,
        yawRad: Float,
        vehicle: FleetVehicle,
        brakePressed: Boolean,
        reverseGear: Boolean,
        leftBlinkerLit: Boolean,
        rightBlinkerLit: Boolean,
        headlightsOn: Boolean,
        highBeamOn: Boolean,
        steeringAngle: Float,
        cockpitHoodOnly: Boolean
    ) {
        val paint = parseHexColor(vehicle.paintColorHex)
        val r = paint.red
        val g = paint.green
        val b = paint.blue

        val rimColor = when (RimStyle.fromRaw(vehicle.rimStyle)) {
            RimStyle.GOLD -> Triple(0.96f, 0.76f, 0.16f)
            RimStyle.SPORT -> Triple(0.78f, 0.82f, 0.88f)
            RimStyle.AERO -> Triple(0.22f, 0.82f, 0.95f)
            RimStyle.STANDAR -> Triple(0.55f, 0.58f, 0.62f)
        }
        val beam = HeadlightColor.fromRaw(vehicle.headlightColor).beamColor

        if (cockpitHoodOnly) {
            // Render visible hood ahead of windshield for Cockpit & Hood views
            builder.addOrientedBox(
                x + cos(yawRad) * 8.2f, 3.25f, z + sin(yawRad) * 8.2f,
                4.9f, 0.55f, 4.4f,
                yawRad,
                r, g, b
            )
            // Subtle glossy hood ridge accent
            builder.addOrientedBox(
                x + cos(yawRad) * 8.6f, 3.85f, z + sin(yawRad) * 8.6f,
                2.5f, 0.12f, 3.6f,
                yawRad,
                (r * 1.12f).coerceAtMost(1f), (g * 1.12f).coerceAtMost(1f), (b * 1.12f).coerceAtMost(1f)
            )
        } else {
            // Ground shadow
            builder.addOrientedBox(x, 0.36f, z, 6.2f, 0.05f, 12.6f, yawRad, 0.04f, 0.05f, 0.07f)

            // Lower chassis
            builder.addOrientedBox(x, 3.0f, z, 5.5f, 1.8f, 11.4f, yawRad, r, g, b)

            // Upper cabin
            val cabinX = x - cos(yawRad) * 1.1f
            val cabinZ = z - sin(yawRad) * 1.1f
            builder.addOrientedBox(cabinX, 5.8f, cabinZ, 4.6f, 1.45f, 5.8f, yawRad, r * 0.95f, g * 0.95f, b * 0.95f)

            // Dark cabin glass band
            builder.addOrientedBox(cabinX, 5.7f, cabinZ, 4.72f, 1.05f, 6.0f, yawRad, 0.08f, 0.12f, 0.18f)

            // Bumpers
            val fx = x + cos(yawRad) * 11.5f
            val fz = z + sin(yawRad) * 11.5f
            val bx = x - cos(yawRad) * 11.5f
            val bz = z - sin(yawRad) * 11.5f
            builder.addOrientedBox(fx, 1.9f, fz, 5.4f, 0.65f, 0.6f, yawRad, 0.12f, 0.14f, 0.18f)
            builder.addOrientedBox(bx, 1.9f, bz, 5.4f, 0.65f, 0.6f, yawRad, 0.12f, 0.14f, 0.18f)

            // 4 Wheels & Rims
            val wheelOffsets = listOf(
                Triple(7.2f, -5.6f, steeringAngle * 0.35f),
                Triple(7.2f, 5.6f, steeringAngle * 0.35f),
                Triple(-7.2f, -5.6f, 0f),
                Triple(-7.2f, 5.6f, 0f)
            )
            wheelOffsets.forEach { (lx, lz, steer) ->
                val wx = x + lx * cos(yawRad) - lz * sin(yawRad)
                val wz = z + lx * sin(yawRad) + lz * cos(yawRad)
                builder.addOrientedBox(wx, 1.65f, wz, 0.95f, 1.6f, 1.6f, yawRad + steer, 0.07f, 0.08f, 0.10f)
                builder.addOrientedBox(wx, 1.65f, wz, 1.04f, 0.88f, 0.88f, yawRad + steer, rimColor.first, rimColor.second, rimColor.third)
            }

            // Roof Accessory
            when (RoofAccessory.fromRaw(vehicle.roofAccessory)) {
                RoofAccessory.TAXI_LAMP -> builder.addOrientedBox(
                    cabinX + cos(yawRad) * 1.2f, 7.85f, cabinZ + sin(yawRad) * 1.2f,
                    2.2f, 0.62f, 0.9f,
                    yawRad,
                    0.98f, 0.74f, 0.12f,
                    emissive = 1.0f
                )
                RoofAccessory.LED_BAR -> builder.addOrientedBox(
                    cabinX + cos(yawRad) * 2.2f, 7.65f, cabinZ + sin(yawRad) * 2.2f,
                    3.8f, 0.35f, 0.55f,
                    yawRad,
                    0.22f, 0.88f, 0.98f,
                    emissive = 1.0f
                )
                RoofAccessory.ROOF_RACK -> builder.addOrientedBox(
                    cabinX, 7.55f, cabinZ,
                    3.6f, 0.25f, 4.6f,
                    yawRad,
                    0.75f, 0.78f, 0.84f
                )
                RoofAccessory.NONE -> Unit
            }

            // Headlights & Taillights
            val rx = -sin(yawRad)
            val rz = cos(yawRad)
            val hEmissive = if (headlightsOn) 1f else 0.15f
            for (side in listOf(-3.9f, 3.9f)) {
                builder.addOrientedBox(
                    fx + rx * side, 2.95f, fz + rz * side,
                    1.0f, 0.45f, 0.35f, yawRad,
                    beam.red, beam.green, beam.blue, emissive = hEmissive
                )
                val br = if (brakePressed) 1.0f else 0.62f
                builder.addOrientedBox(
                    bx + rx * side, 3.05f, bz + rz * side,
                    1.05f, 0.48f, 0.35f, yawRad,
                    br, if (reverseGear) 0.88f else 0.08f, if (reverseGear) 0.88f else 0.08f,
                    emissive = if (brakePressed || reverseGear) 1f else 0.35f
                )
            }

            // Left / Right Amber Turn Signals
            if (leftBlinkerLit) {
                builder.addOrientedBox(fx - rx * 4.8f, 2.95f, fz - rz * 4.8f, 0.55f, 0.45f, 0.4f, yawRad, 1f, 0.68f, 0.05f, 1f)
                builder.addOrientedBox(bx - rx * 4.8f, 3.05f, bz - rz * 4.8f, 0.55f, 0.45f, 0.4f, yawRad, 1f, 0.68f, 0.05f, 1f)
            }
            if (rightBlinkerLit) {
                builder.addOrientedBox(fx + rx * 4.8f, 2.95f, fz + rz * 4.8f, 0.55f, 0.45f, 0.4f, yawRad, 1f, 0.68f, 0.05f, 1f)
                builder.addOrientedBox(bx + rx * 4.8f, 3.05f, bz + rz * 4.8f, 0.55f, 0.45f, 0.4f, yawRad, 1f, 0.68f, 0.05f, 1f)
            }
        }

        // Ground Headlight Illumination Cone (visible in ALL camera modes including Cockpit!)
        if (headlightsOn) {
            val coneLen = if (highBeamOn) 135f else 82f
            val coneSpread = if (highBeamOn) 34f else 22f
            val rx = -sin(yawRad)
            val rz = cos(yawRad)
            val startX = x + cos(yawRad) * 12f
            val startZ = z + sin(yawRad) * 12f
            val endX = x + cos(yawRad) * (12f + coneLen)
            val endZ = z + sin(yawRad) * (12f + coneLen)
            val alphaMult = if (highBeamOn) 0.42f else 0.28f
            builder.addQuad(
                startX - rx * 4.2f, 0.39f, startZ - rz * 4.2f,
                startX + rx * 4.2f, 0.39f, startZ + rz * 4.2f,
                endX + rx * coneSpread, 0.39f, endZ + rz * coneSpread,
                endX - rx * coneSpread, 0.39f, endZ - rz * coneSpread,
                0f, 1f, 0f,
                beam.red * alphaMult, beam.green * alphaMult, beam.blue * alphaMult,
                emissive = 1f
            )
        }
    }

    fun appendTrafficVehicle(
        builder: MeshBuilder,
        id: Int,
        x: Float,
        z: Float,
        yawRad: Float,
        r: Float,
        g: Float,
        b: Float,
        isNightOrRain: Boolean
    ) {
        val isBus = id % 4 == 0
        if (isBus) {
            // TransJakarta-inspired City Bus!
            builder.addOrientedBox(x, 0.37f, z, 6.8f, 0.05f, 20f, yawRad, 0.04f, 0.05f, 0.07f)
            builder.addOrientedBox(x, 6.8f, z, 6.2f, 6.0f, 19.2f, yawRad, 0.14f, 0.46f, 0.86f)
            builder.addOrientedBox(x, 9.2f, z, 6.3f, 2.2f, 17.5f, yawRad, 0.08f, 0.13f, 0.20f)
            builder.addOrientedBox(x, 12.6f, z, 5.8f, 0.6f, 18.8f, yawRad, 0.92f, 0.94f, 0.97f)
        } else {
            // Sedan / MPV Traffic
            builder.addOrientedBox(x, 0.37f, z, 5.6f, 0.05f, 11.4f, yawRad, 0.04f, 0.05f, 0.07f)
            builder.addOrientedBox(x, 2.8f, z, 5.0f, 1.7f, 10.4f, yawRad, r, g, b)
            builder.addOrientedBox(x - cos(yawRad), 5.3f, z - sin(yawRad), 4.2f, 1.2f, 5.2f, yawRad, 0.09f, 0.13f, 0.19f)
        }

        val halfLen = if (isBus) 19.3f else 10.5f
        val rx = -sin(yawRad)
        val rz = cos(yawRad)
        val fx = x + cos(yawRad) * halfLen
        val fz = z + sin(yawRad) * halfLen
        val bx = x - cos(yawRad) * halfLen
        val bz = z - sin(yawRad) * halfLen
        for (side in listOf(-3.4f, 3.4f)) {
            builder.addOrientedBox(
                fx + rx * side, 2.8f, fz + rz * side,
                0.9f, 0.45f, 0.3f, yawRad,
                1f, 0.95f, 0.78f,
                emissive = if (isNightOrRain) 1f else 0.25f
            )
            builder.addOrientedBox(
                bx + rx * side, 2.8f, bz + rz * side,
                0.9f, 0.45f, 0.3f, yawRad,
                0.96f, 0.12f, 0.12f,
                emissive = 1f
            )
        }
    }

    fun appendRouteAndBeacons(
        builder: MeshBuilder,
        carX: Float,
        carZ: Float,
        route: List<CityNode>,
        tripPhase: TripPhase,
        pulsePhase: Float
    ) {
        if (route.isEmpty()) return

        // Glowing 3D guidance ribbon & floating chevron arrows along GPS route
        var px = carX
        var pz = carZ
        val isPickup = tripPhase == TripPhase.GOING_TO_PICKUP
        val arrowR = if (isPickup) 0.10f else 0.15f
        val arrowG = if (isPickup) 0.92f else 0.85f
        val arrowB = if (isPickup) 0.56f else 1.0f

        route.forEach { wp ->
            val dx = wp.x - px
            val dz = wp.y - pz
            val segLen = hypot(dx, dz)
            if (segLen > 12f) {
                val yaw = atan2(dz, dx)
                val step = 42f
                var d = 24f
                while (d < segLen - 12f) {
                    val ax = px + cos(yaw) * d
                    val az = pz + sin(yaw) * d
                    builder.addOrientedBox(
                        ax, 0.55f, az,
                        2.8f, 0.12f, 6.5f,
                        yaw,
                        arrowR, arrowG, arrowB,
                        emissive = 1.0f
                    )
                    d += step
                }
            }
            px = wp.x
            pz = wp.y
        }

        // Destination Beacon Pillar + Passenger at Pickup
        val dest = route.last()
        val pulseR = 24f + sin(pulsePhase) * 4f
        val pr = if (isPickup) 0.10f else 0.96f
        val pg = if (isPickup) 0.94f else 0.68f
        val pb = if (isPickup) 0.55f else 0.12f

        // Ground ring
        builder.addCylinder(dest.x, 0.38f, dest.y, pulseR, pulseR, 0.35f, 16, pr, pg, pb, emissive = 1f)
        // Tall vertical light beacon
        builder.addCylinder(dest.x, 0.5f, dest.y, 2.2f, 0.8f, 95f, 8, pr, pg, pb, emissive = 1f)

        // Waiting 3D Passenger figure beside pickup point
        if (isPickup) {
            val paxX = dest.x + 14f
            val paxZ = dest.y + 12f
            builder.addCylinder(paxX, 0.4f, paxZ, 1.8f, 1.8f, 5.2f, 8, 0.18f, 0.55f, 0.95f)
            builder.addCylinder(paxX, 5.8f, paxZ, 1.4f, 1.4f, 2.2f, 8, 0.96f, 0.80f, 0.66f)
        }
    }
}
