package com.example.sim3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.city.JakartaCityMap
import com.example.data.model.CameraMode
import com.example.data.model.FleetVehicle
import com.example.data.model.GearMode
import com.example.data.model.TimePhase
import com.example.data.model.WeatherType
import com.example.ui.viewmodel.SimWorldState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class Taxi3DGLRenderer : GLSurfaceView.Renderer {

    @Volatile
    private var latestWorld: SimWorldState = SimWorldState()

    @Volatile
    private var latestVehicle: FleetVehicle = FleetVehicle()

    private var programId = 0
    private var uMvpHandle = 0
    private var uLightDirHandle = 0
    private var uSunColorHandle = 0
    private var uAmbientColorHandle = 0
    private var uFogColorHandle = 0
    private var uFogDensityHandle = 0
    private var uEmissiveBoostHandle = 0
    private var aPosHandle = 0
    private var aNormalHandle = 0
    private var aColorHandle = 0
    private var aEmissiveHandle = 0

    private lateinit var cityMeshes: StaticCityMeshes
    private val dynamicMeshBuilder = MeshBuilder(16384)
    private var dynamicBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(16384 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var smoothCamX = 1180f
    private var smoothCamY = 14f
    private var smoothCamZ = 1108f
    private var smoothLookX = 1180f
    private var smoothLookY = 5f
    private var smoothLookZ = 1050f
    private var cameraInitialized = false
    private var animTime = 0f
    private var lastFrameNs = System.nanoTime()

    fun updateSceneState(world: SimWorldState, vehicle: FleetVehicle) {
        latestWorld = world
        latestVehicle = vehicle
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        programId = buildShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvpHandle = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uLightDirHandle = GLES20.glGetUniformLocation(programId, "uLightDir")
        uSunColorHandle = GLES20.glGetUniformLocation(programId, "uSunColor")
        uAmbientColorHandle = GLES20.glGetUniformLocation(programId, "uAmbientColor")
        uFogColorHandle = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensityHandle = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uEmissiveBoostHandle = GLES20.glGetUniformLocation(programId, "uEmissiveBoost")

        aPosHandle = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormalHandle = GLES20.glGetAttribLocation(programId, "aNormal")
        aColorHandle = GLES20.glGetAttribLocation(programId, "aColor")
        aEmissiveHandle = GLES20.glGetAttribLocation(programId, "aEmissive")

        cityMeshes = City3DSceneBuilder.buildStaticCity()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 64f, aspect, 1.4f, 1550f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
        lastFrameNs = nowNs
        animTime += dt

        val world = latestWorld
        val vehicle = latestVehicle

        // Compute sky/fog/lighting from TimePhase + Weather + Lightning
        val flash = world.lightningFlashAlpha
        val rain = world.weather.rainIntensity
        var skyR: Float
        var skyG: Float
        var skyB: Float
        var sunR: Float
        var sunG: Float
        var sunB: Float
        var ambR: Float
        var ambG: Float
        var ambB: Float
        var nightGlow: Float

        when (world.timePhase) {
            TimePhase.PAGI -> {
                skyR = 0.45f; skyG = 0.68f; skyB = 0.88f
                sunR = 0.96f; sunG = 0.88f; sunB = 0.74f
                ambR = 0.44f; ambG = 0.48f; ambB = 0.56f
                nightGlow = 0.35f
            }
            TimePhase.SIANG -> {
                skyR = 0.38f; skyG = 0.67f; skyB = 0.94f
                sunR = 1.0f; sunG = 0.98f; sunB = 0.92f
                ambR = 0.50f; ambG = 0.54f; ambB = 0.60f
                nightGlow = 0.16f
            }
            TimePhase.SENJA -> {
                skyR = 0.62f; skyG = 0.34f; skyB = 0.32f
                sunR = 0.98f; sunG = 0.56f; sunB = 0.28f
                ambR = 0.36f; ambG = 0.28f; ambB = 0.36f
                nightGlow = 0.85f
            }
            TimePhase.MALAM -> {
                skyR = 0.04f; skyG = 0.07f; skyB = 0.14f
                sunR = 0.24f; sunG = 0.30f; sunB = 0.48f
                ambR = 0.14f; ambG = 0.18f; ambB = 0.28f
                nightGlow = 1.0f
            }
        }

        if (world.weather == WeatherType.BERAWAN) {
            skyR *= 0.80f; skyG *= 0.82f; skyB *= 0.86f
        }
        if (rain > 0f) {
            val stormFactor = 1f - rain * 0.42f
            skyR = skyR * stormFactor + 0.12f * rain
            skyG = skyG * stormFactor + 0.15f * rain
            skyB = skyB * stormFactor + 0.20f * rain
            sunR *= (1f - rain * 0.55f)
            sunG *= (1f - rain * 0.55f)
            sunB *= (1f - rain * 0.45f)
        }
        if (flash > 0.02f) {
            skyR = (skyR + flash * 0.65f).coerceAtMost(1f)
            skyG = (skyG + flash * 0.68f).coerceAtMost(1f)
            skyB = (skyB + flash * 0.78f).coerceAtMost(1f)
        }

        GLES20.glClearColor(skyR, skyG, skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Update 3D camera position based on CameraMode
        val yaw = world.carHeadingRad
        val fwdX = cos(yaw)
        val fwdZ = sin(yaw)
        val rightX = -fwdZ
        val rightZ = fwdX
        val speedNorm = (world.speedKmh / 120f).coerceIn(0f, 1f)
        val turnBank = world.steeringInput * 1.4f

        val targetCamX: Float
        val targetCamY: Float
        val targetCamZ: Float
        val targetLookX: Float
        val targetLookY: Float
        val targetLookZ: Float

        when (world.cameraMode) {
            CameraMode.COCKPIT -> {
                // Realistic driver eye position behind windshield looking over taxi hood
                targetCamX = world.carX + fwdX * 1.2f - rightX * 1.3f
                targetCamY = 6.15f
                targetCamZ = world.carY + fwdZ * 1.2f - rightZ * 1.3f
                targetLookX = targetCamX + fwdX * 65f + rightX * turnBank * 2.2f
                targetLookY = 4.9f - (if (world.brakePressed) 0.4f else 0f)
                targetLookZ = targetCamZ + fwdZ * 65f + rightZ * turnBank * 2.2f
            }
            CameraMode.HOOD -> {
                targetCamX = world.carX + fwdX * 5.0f
                targetCamY = 4.9f
                targetCamZ = world.carY + fwdZ * 5.0f
                targetLookX = world.carX + fwdX * 70f
                targetLookY = 4.4f
                targetLookZ = world.carY + fwdZ * 70f
            }
            CameraMode.CHASE_CLOSE -> {
                val dist = 27f + speedNorm * 4.5f
                targetCamX = world.carX - fwdX * dist + rightX * turnBank * 1.8f
                targetCamY = 12.6f
                targetCamZ = world.carY - fwdZ * dist + rightZ * turnBank * 1.8f
                targetLookX = world.carX + fwdX * 26f
                targetLookY = 5.0f
                targetLookZ = world.carY + fwdZ * 26f
            }
            CameraMode.ORBIT_FAR -> {
                val dist = 50f + speedNorm * 6f
                targetCamX = world.carX - fwdX * dist
                targetCamY = 24f
                targetCamZ = world.carY - fwdZ * dist
                targetLookX = world.carX + fwdX * 22f
                targetLookY = 4.5f
                targetLookZ = world.carY + fwdZ * 22f
            }
        }

        if (!cameraInitialized || world.cameraMode == CameraMode.COCKPIT || world.cameraMode == CameraMode.HOOD) {
            smoothCamX = targetCamX
            smoothCamY = targetCamY
            smoothCamZ = targetCamZ
            smoothLookX = targetLookX
            smoothLookY = targetLookY
            smoothLookZ = targetLookZ
            cameraInitialized = true
        } else {
            val lerpAlpha = (dt * 9.5f).coerceIn(0.05f, 1f)
            smoothCamX += (targetCamX - smoothCamX) * lerpAlpha
            smoothCamY += (targetCamY - smoothCamY) * lerpAlpha
            smoothCamZ += (targetCamZ - smoothCamZ) * lerpAlpha
            smoothLookX += (targetLookX - smoothLookX) * lerpAlpha
            smoothLookY += (targetLookY - smoothLookY) * lerpAlpha
            smoothLookZ += (targetLookZ - smoothLookZ) * lerpAlpha
        }

        Matrix.setLookAtM(
            viewMatrix, 0,
            smoothCamX, smoothCamY, smoothCamZ,
            smoothLookX, smoothLookY, smoothLookZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(programId)
        GLES20.glUniformMatrix4fv(uMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(uLightDirHandle, 0.45f, 0.78f, 0.42f)
        GLES20.glUniform3f(uSunColorHandle, sunR, sunG, sunB)
        GLES20.glUniform3f(uAmbientColorHandle, ambR, ambG, ambB)
        GLES20.glUniform3f(uFogColorHandle, skyR, skyG, skyB)
        GLES20.glUniform1f(uFogDensityHandle, 0.00105f + rain * 0.00115f)

        // 1. Draw static city roads, buildings, landmarks, trees
        GLES20.glUniform1f(uEmissiveBoostHandle, 1f)
        drawBuffer(cityMeshes.staticBuffer, cityMeshes.staticVertexCount)

        // 2. Draw city night windows & streetlamp bulbs (glow scales with dusk/night!)
        GLES20.glUniform1f(uEmissiveBoostHandle, nightGlow)
        drawBuffer(cityMeshes.nightGlowBuffer, cityMeshes.nightGlowVertexCount)

        // 3. Build & draw dynamic entities (Player Taxi, AI Traffic, GPS arrows, Passenger Beacons)
        dynamicMeshBuilder.clear()
        val blinkPhaseOn = ((animTime * 2.2f).toInt() % 2) == 0
        val leftBlink = blinkPhaseOn && (world.leftBlinker || world.hazardOn)
        val rightBlink = blinkPhaseOn && (world.rightBlinker || world.hazardOn)
        val isNightOrRain = world.timePhase == TimePhase.MALAM ||
            world.timePhase == TimePhase.SENJA ||
            rain > 0.25f
        val headlightsActive = world.headlightsOn || isNightOrRain

        City3DSceneBuilder.appendPlayerTaxi(
            builder = dynamicMeshBuilder,
            x = world.carX,
            z = world.carY,
            yawRad = world.carHeadingRad,
            vehicle = vehicle,
            brakePressed = world.brakePressed,
            reverseGear = world.gear == GearMode.R,
            leftBlinkerLit = leftBlink,
            rightBlinkerLit = rightBlink,
            headlightsOn = headlightsActive,
            highBeamOn = world.highBeamOn,
            steeringAngle = world.steeringInput,
            cockpitHoodOnly = (world.cameraMode == CameraMode.COCKPIT || world.cameraMode == CameraMode.HOOD)
        )

        world.trafficCars.forEach { tCar ->
            val (pos, angle) = JakartaCityMap.trafficPositionAndAngle(tCar)
            City3DSceneBuilder.appendTrafficVehicle(
                builder = dynamicMeshBuilder,
                id = tCar.id,
                x = pos.x,
                z = pos.y,
                yawRad = angle,
                r = tCar.color.red,
                g = tCar.color.green,
                b = tCar.color.blue,
                isNightOrRain = isNightOrRain
            )
        }

        City3DSceneBuilder.appendRouteAndBeacons(
            builder = dynamicMeshBuilder,
            carX = world.carX,
            carZ = world.carY,
            route = world.gpsRoute,
            tripPhase = world.tripPhase,
            pulsePhase = animTime * 4.5f
        )

        dynamicBuffer = dynamicMeshBuilder.copyInto(dynamicBuffer)
        GLES20.glUniform1f(uEmissiveBoostHandle, 1f)
        drawBuffer(dynamicBuffer, dynamicMeshBuilder.floatCount / FLOATS_PER_VERTEX)
    }

    private fun drawBuffer(buffer: FloatBuffer, vertexCount: Int) {
        if (vertexCount <= 0) return
        val strideBytes = FLOATS_PER_VERTEX * 4

        buffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosHandle)
        GLES20.glVertexAttribPointer(aPosHandle, 3, GLES20.GL_FLOAT, false, strideBytes, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormalHandle)
        GLES20.glVertexAttribPointer(aNormalHandle, 3, GLES20.GL_FLOAT, false, strideBytes, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(aColorHandle)
        GLES20.glVertexAttribPointer(aColorHandle, 3, GLES20.GL_FLOAT, false, strideBytes, buffer)

        buffer.position(9)
        GLES20.glEnableVertexAttribArray(aEmissiveHandle)
        GLES20.glVertexAttribPointer(aEmissiveHandle, 1, GLES20.GL_FLOAT, false, strideBytes, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(aPosHandle)
        GLES20.glDisableVertexAttribArray(aNormalHandle)
        GLES20.glDisableVertexAttribArray(aColorHandle)
        GLES20.glDisableVertexAttribArray(aEmissiveHandle)
    }

    private fun buildShaderProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute float aEmissive;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying float vEmissive;
            varying float vDepth;
            void main() {
                gl_Position = uMvpMatrix * aPosition;
                vNormal = aNormal;
                vColor = aColor;
                vEmissive = aEmissive;
                vDepth = gl_Position.w;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uSunColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uEmissiveBoost;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying float vEmissive;
            varying float vDepth;
            void main() {
                float diff = max(dot(normalize(vNormal), normalize(uLightDir)), 0.0);
                vec3 litColor = vColor * (uAmbientColor + uSunColor * diff);
                vec3 emissiveColor = vColor * (0.25 + 0.75 * uEmissiveBoost);
                vec3 surfaceColor = mix(litColor, emissiveColor, clamp(vEmissive * uEmissiveBoost, 0.0, 1.0));
                float fogAmount = 1.0 - exp(-pow(vDepth * uFogDensity, 1.5));
                vec3 finalColor = mix(surfaceColor, uFogColor, clamp(fogAmount, 0.0, 0.96));
                gl_FragColor = vec4(finalColor, 1.0);
            }
        """
    }
}
