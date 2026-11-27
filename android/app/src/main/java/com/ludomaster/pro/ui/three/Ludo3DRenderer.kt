package com.ludomaster.pro.ui.three

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.ludomaster.pro.domain.GameState
import com.ludomaster.pro.domain.GraphicsQuality
import com.ludomaster.pro.domain.LudoBoardGeometry
import com.ludomaster.pro.domain.PlayerColor
import com.ludomaster.pro.domain.TurnPhase
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time OpenGL ES 2.0 3D Ludo renderer with specular directional lighting,
 * beveled 3D board tiles, raised home yards, multi-part 3D pawns, animated 3D die,
 * Smart Move glowing halo, and ray-plane touch picking.
 */
class Ludo3DRenderer(
    private val onSelectToken: (String) -> Unit,
    private val onRollDice: () -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    var gameState: GameState? = null
    @Volatile
    var isRolling: Boolean = false
    @Volatile
    var animationsEnabled: Boolean = true
    @Volatile
    var smartMoveEnabled: Boolean = true
    @Volatile
    var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile
    var cameraAngleIndex: Int = 0 // 0 = Portrait 3D, 1 = Isometric, 2 = Top-Down

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val invVpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var viewportW = 1
    private var viewportH = 1

    private var programId = 0
    private var uMvpHandle = 0
    private var uModelHandle = 0
    private var uColorHandle = 0
    private var uLightDirHandle = 0
    private var uCamPosHandle = 0
    private var uSpecularHandle = 0
    private var aPosHandle = 0
    private var aNormHandle = 0

    private lateinit var unitCube: MeshData
    private lateinit var unitCylinder: MeshData
    private lateinit var unitSphere: MeshData
    private lateinit var unitRing: MeshData

    private val pawnSmoothPos = mutableMapOf<String, FloatArray>()
    private var dieRotX = 0f
    private var dieRotY = 0f
    private var dieRotZ = 0f
    private var lastFrameNanos = System.nanoTime()
    private var camYaw = 0f
    private var camPitch = 0.72f

    private val cellSize = 0.88f
    private val boardSpan = 15f * cellSize
    private val dieCenterZ = boardSpan * 0.5f + 1.55f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.024f, 0.078f, 0.20f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vShader)
            GLES20.glAttachShader(it, fShader)
            GLES20.glLinkProgram(it)
        }

        uMvpHandle = GLES20.glGetUniformLocation(programId, "uMvp")
        uModelHandle = GLES20.glGetUniformLocation(programId, "uModel")
        uColorHandle = GLES20.glGetUniformLocation(programId, "uColor")
        uLightDirHandle = GLES20.glGetUniformLocation(programId, "uLightDir")
        uCamPosHandle = GLES20.glGetUniformLocation(programId, "uCamPos")
        uSpecularHandle = GLES20.glGetUniformLocation(programId, "uSpecular")
        aPosHandle = GLES20.glGetAttribLocation(programId, "aPos")
        aNormHandle = GLES20.glGetAttribLocation(programId, "aNorm")

        unitCube = buildUnitCube()
        unitCylinder = buildCylinder(20)
        unitSphere = buildSphere(14, 16)
        unitRing = buildRing(28, 0.72f, 1.0f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportW, viewportH)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.5f, 100f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now
        val animOn = animationsEnabled
        val timeSec = now / 1_000_000_000f
        val pulse = 0.5f + 0.5f * sin(timeSec * 5f)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(programId)

        val targetYaw = when (cameraAngleIndex) {
            1 -> 0.52f
            else -> 0f
        }
        val targetPitch = when (cameraAngleIndex) {
            1 -> 0.72f
            2 -> 0.22f
            else -> 0.62f
        }
        val lerpAlpha = if (animOn) (dt * 7f).coerceAtMost(1f) else 1f
        camYaw += (targetYaw - camYaw) * lerpAlpha
        camPitch += (targetPitch - camPitch) * lerpAlpha

        val aspect = viewportW.toFloat() / viewportH.toFloat()
        val radius = 22.4f + if (aspect < 0.9f) (0.9f - aspect) * 14f else 0f
        val targetZ = 0.55f
        val camX = sin(camPitch) * sin(camYaw) * radius
        val camY = cos(camPitch) * radius
        val camZ = sin(camPitch) * cos(camYaw) * radius + targetZ

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 0.25f, targetZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.invertM(invVpMatrix, 0, vpMatrix, 0)

        GLES20.glUniform3f(uLightDirHandle, 0.45f, 0.85f, 0.50f)
        GLES20.glUniform3f(uCamPosHandle, camX, camY, camZ)

        // 1. 3D Board Chassis
        drawBox(0f, -0.25f, 0f, boardSpan + 1.4f, 0.5f, boardSpan + 1.4f, 0.04f, 0.11f, 0.27f, 0.2f)
        drawBox(0f, 0.02f, 0f, boardSpan + 0.75f, 0.14f, boardSpan + 0.75f, 0.07f, 0.20f, 0.46f, 0.25f)

        // 2. 52 Outer Track Tiles
        LudoBoardGeometry.OUTER_TRACK.forEachIndexed { idx, coord ->
            val (r, g, b) = when (idx) {
                0 -> Triple(0.86f, 0.15f, 0.15f)
                13 -> Triple(0.09f, 0.64f, 0.29f)
                26 -> Triple(0.92f, 0.70f, 0.03f)
                39 -> Triple(0.15f, 0.39f, 0.92f)
                in LudoBoardGeometry.STAR_TRACK_INDICES -> Triple(0.87f, 0.90f, 0.94f)
                else -> Triple(0.97f, 0.98f, 0.99f)
            }
            val (wx, wz) = gridToWorld(coord.row, coord.col)
            drawBox(wx, 0.16f, wz, cellSize * 0.91f, 0.14f, cellSize * 0.91f, r, g, b, 0.35f)
            if (idx in LudoBoardGeometry.SAFE_TRACK_INDICES) {
                val isStart = idx in setOf(0, 13, 26, 39)
                drawCylinder(
                    wx, 0.245f, wz,
                    0.20f, 0.03f,
                    if (isStart) 1f else 0.96f,
                    if (isStart) 1f else 0.65f,
                    if (isStart) 1f else 0.08f,
                    0.7f
                )
            }
        }

        // 3. Home Columns
        PlayerColor.entries.forEach { color ->
            val (r, g, b) = rgbFor(color)
            LudoBoardGeometry.HOME_COLUMNS.getValue(color).forEach { coord ->
                val (wx, wz) = gridToWorld(coord.row, coord.col)
                drawBox(wx, 0.16f, wz, cellSize * 0.91f, 0.14f, cellSize * 0.91f, r, g, b, 0.4f)
            }
        }

        // 4. Four Corner Raised 6x6 Home Yards
        val yardSize = 6f * cellSize - 0.08f
        val yardCenters = mapOf(
            PlayerColor.RED to Pair(2.5f, 2.5f),
            PlayerColor.GREEN to Pair(2.5f, 11.5f),
            PlayerColor.YELLOW to Pair(11.5f, 11.5f),
            PlayerColor.BLUE to Pair(11.5f, 2.5f)
        )
        yardCenters.forEach { (color, rc) ->
            val (wx, wz) = gridToWorld(rc.first, rc.second)
            val (r, g, b) = rgbFor(color)
            drawBox(wx, 0.16f, wz, yardSize, 0.18f, yardSize, r, g, b, 0.3f)
            drawBox(wx, 0.27f, wz, yardSize * 0.72f, 0.08f, yardSize * 0.72f, 0.97f, 0.98f, 0.99f, 0.25f)
            LudoBoardGeometry.YARD_SLOTS.getValue(color).forEach { slot ->
                val (sx, sz) = gridToWorld(slot.row, slot.col)
                drawCylinder(sx, 0.32f, sz, 0.38f, 0.03f, r, g, b, 0.5f)
            }
        }

        // 5. Center Crown Pedestal
        drawBox(0f, 0.18f, 0f, 3f * cellSize - 0.06f, 0.16f, 3f * cellSize - 0.06f, 0.95f, 0.75f, 0.15f, 0.65f)
        drawCylinder(0f, 0.31f, 0f, 0.45f, 0.12f, 0.98f, 0.98f, 0.98f, 0.4f)
        drawSphere(0f, 0.54f, 0f, 0.22f, 0.98f, 0.78f, 0.14f, 0.9f)

        // 6. 3D Pawns
        val state = gameState
        if (state != null) {
            val activePlayer = state.players[state.currentTurnIndex]
            val activeColors = state.players.map { it.color }.toSet()
            val allTokens = activeColors.flatMap { c ->
                state.tokens.getValue(c).map { t ->
                    t to LudoBoardGeometry.getTokenCoord(c, t.slotIndex, t.progress)
                }
            }
            val grouped = allTokens.groupBy { "${it.second.row},${it.second.col}" }

            allTokens.forEach { (token, coord) ->
                val key = "${coord.row},${coord.col}"
                val peers = grouped.getValue(key)
                val posInGroup = peers.indexOfFirst { it.first.id == token.id }
                val total = peers.size

                val (wx, wz) = gridToWorld(coord.row, coord.col)
                val angle = if (total > 1) (posInGroup.toFloat() / total) * (2f * PI.toFloat()) else 0f
                val spread = if (total > 1) 0.20f else 0f
                val tx = wx + cos(angle) * spread
                val tz = wz + sin(angle) * spread
                val ty = if (token.progress < 0) 0.34f else 0.24f

                val cur = pawnSmoothPos.getOrPut(token.id) { floatArrayOf(tx, ty, tz) }
                val moveAlpha = if (animOn) (dt * 14f).coerceAtMost(1f) else 1f
                val dx = tx - cur[0]
                val dz = tz - cur[2]
                cur[0] += dx * moveAlpha
                cur[1] += (ty - cur[1]) * moveAlpha
                cur[2] += dz * moveAlpha
                val dist = sqrt(dx * dx + dz * dz)
                val hopY = if (animOn && dist > 0.04f) min(0.45f, dist * 0.6f) else 0f

                val isValid = !activePlayer.isComputer &&
                    state.turnPhase == TurnPhase.WAITING_MOVE &&
                    token.id in state.validTokenIds
                val isRecommended = isValid && smartMoveEnabled && state.recommendedTokenId == token.id
                val hoverLift = if (isValid && animOn) 0.06f + pulse * 0.06f else 0f
                val sc = if (total > 1) 0.84f else 1.0f

                drawPawn3D(
                    x = cur[0],
                    y = cur[1] + hopY + hoverLift,
                    z = cur[2],
                    scale = if (isRecommended) sc * 1.1f else sc,
                    color = token.color,
                    showValidRing = isValid,
                    showSmartHalo = isRecommended,
                    pulse = pulse
                )
            }

            // 7. 3D Die on Pedestal
            val (ar, ag, ab) = rgbFor(activePlayer.color)
            drawCylinder(0f, 0.16f, dieCenterZ, 1.08f, 0.32f, 0.06f, 0.16f, 0.38f, 0.5f)
            drawRing(0f, 0.34f, dieCenterZ, 1.04f, ar, ag, ab)

            if (isRolling && animOn) {
                dieRotX += dt * 760f
                dieRotY += dt * 920f
                dieRotZ += dt * 520f
            } else {
                val valFace = state.diceValue ?: 1
                val (tx, ty, tz) = targetEulerForDie(valFace)
                val da = if (animOn) (dt * 12f).coerceAtMost(1f) else 1f
                dieRotX += (tx - dieRotX) * da
                dieRotY += (ty - dieRotY) * da
                dieRotZ += (tz - dieRotZ) * da
            }

            val dieLift = if (isRolling && animOn) abs(sin(timeSec * 14f)) * 0.45f else 0f
            drawDieCube(0f, 0.85f + dieLift, dieCenterZ, dieRotX, dieRotY, dieRotZ)
        }
    }

    fun handleTouch(touchX: Float, touchY: Float) {
        val state = gameState ?: return
        val activePlayer = state.players[state.currentTurnIndex]
        if (activePlayer.isComputer) return

        val ndcX = (touchX / viewportW) * 2f - 1f
        val ndcY = 1f - (touchY / viewportH) * 2f

        val nearPt = FloatArray(4)
        val farPt = FloatArray(4)
        Matrix.multiplyMV(nearPt, 0, invVpMatrix, 0, floatArrayOf(ndcX, ndcY, -1f, 1f), 0)
        Matrix.multiplyMV(farPt, 0, invVpMatrix, 0, floatArrayOf(ndcX, ndcY, 1f, 1f), 0)
        if (abs(nearPt[3]) < 1e-5f || abs(farPt[3]) < 1e-5f) return

        val nx = nearPt[0] / nearPt[3]
        val ny = nearPt[1] / nearPt[3]
        val nz = nearPt[2] / nearPt[3]
        val fx = farPt[0] / farPt[3]
        val fy = farPt[1] / farPt[3]
        val fz = farPt[2] / farPt[3]

        val dy = fy - ny
        if (abs(dy) < 1e-4f) return
        val t = (0.35f - ny) / dy
        if (t < 0f) return
        val hitX = nx + (fx - nx) * t
        val hitZ = nz + (fz - nz) * t

        // Check 3D Die Pedestal hit first
        if (state.turnPhase == TurnPhase.WAITING_ROLL && !isRolling) {
            val dDie = sqrt((hitX - 0f) * (hitX - 0f) + (hitZ - dieCenterZ) * (hitZ - dieCenterZ))
            if (dDie <= 1.55f) {
                onRollDice()
                return
            }
        }

        // Check valid 3D pawn hits
        if (state.turnPhase == TurnPhase.WAITING_MOVE) {
            var bestId: String? = null
            var bestDist = 0.72f
            for (tid in state.validTokenIds) {
                val pos = pawnSmoothPos[tid] ?: continue
                val d = sqrt((hitX - pos[0]) * (hitX - pos[0]) + (hitZ - pos[2]) * (hitZ - pos[2]))
                if (d < bestDist) {
                    bestDist = d
                    bestId = tid
                }
            }
            if (bestId != null) {
                onSelectToken(bestId)
            }
        }
    }

    private fun gridToWorld(row: Float, col: Float): Pair<Float, Float> {
        return ((col - 7f) * cellSize) to ((row - 7f) * cellSize)
    }

    private fun rgbFor(color: PlayerColor): Triple<Float, Float, Float> = when (color) {
        PlayerColor.RED -> Triple(0.92f, 0.22f, 0.22f)
        PlayerColor.GREEN -> Triple(0.12f, 0.74f, 0.34f)
        PlayerColor.YELLOW -> Triple(0.96f, 0.78f, 0.08f)
        PlayerColor.BLUE -> Triple(0.20f, 0.48f, 0.96f)
    }

    private fun targetEulerForDie(value: Int): Triple<Float, Float, Float> = when (value) {
        1 -> Triple(0f, 0f, 0f)
        2 -> Triple(-90f, 0f, 0f)
        3 -> Triple(0f, 0f, 90f)
        4 -> Triple(0f, 0f, -90f)
        5 -> Triple(90f, 0f, 0f)
        else -> Triple(180f, 0f, 0f)
    }

    private fun drawPawn3D(
        x: Float,
        y: Float,
        z: Float,
        scale: Float,
        color: PlayerColor,
        showValidRing: Boolean,
        showSmartHalo: Boolean,
        pulse: Float
    ) {
        val (r, g, b) = rgbFor(color)
        drawCylinder(x, y + 0.05f * scale, z, 0.26f * scale, 0.10f * scale, r * 0.85f, g * 0.85f, b * 0.85f, 0.7f)
        drawCylinder(x, y + 0.26f * scale, z, 0.14f * scale, 0.36f * scale, r, g, b, 0.85f)
        drawCylinder(x, y + 0.46f * scale, z, 0.17f * scale, 0.05f * scale, 0.98f, 0.82f, 0.18f, 0.9f)
        drawSphere(x, y + 0.62f * scale, z, 0.17f * scale, r, g, b, 1.0f)

        if (showValidRing) {
            drawRing(x, y + 0.02f, z, (0.36f + pulse * 0.05f) * scale, 1f, 1f, 1f)
        }
        if (showSmartHalo) {
            drawRing(x, y + 0.04f, z, (0.43f + pulse * 0.06f) * scale, 0.98f, 0.82f, 0.15f)
        }
    }

    private fun drawDieCube(x: Float, y: Float, z: Float, rx: Float, ry: Float, rz: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, rx, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, ry, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, rz, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, 0.95f, 0.95f, 0.95f)
        renderMesh(unitCube, 0.98f, 0.98f, 0.99f, 0.9f)

        // Draw dark pip dots on faces relative to rotated cube matrix
        val savedModel = modelMatrix.clone()
        val drawFacePip = { px: Float, py: Float, pz: Float ->
            modelMatrix.copyFrom(savedModel)
            Matrix.translateM(modelMatrix, 0, px, py, pz)
            Matrix.scaleM(modelMatrix, 0, 0.09f, 0.09f, 0.09f)
            renderMesh(unitSphere, 0.06f, 0.09f, 0.16f, 0.2f)
        }

        val d = 0.25f
        val s = 0.505f
        // 1 (top +Y)
        drawFacePip(0f, s, 0f)
        // 6 (bottom -Y)
        listOf(-d, d).forEach { u -> listOf(-d, 0f, d).forEach { v -> drawFacePip(u, -s, v) } }
        // 2 (front +Z)
        drawFacePip(-d, -d, s); drawFacePip(d, d, s)
        // 5 (back -Z)
        drawFacePip(-d, -d, -s); drawFacePip(d, -d, -s); drawFacePip(0f, 0f, -s); drawFacePip(-d, d, -s); drawFacePip(d, d, -s)
        // 3 (right +X)
        drawFacePip(s, -d, -d); drawFacePip(s, 0f, 0f); drawFacePip(s, d, d)
        // 4 (left -X)
        drawFacePip(-s, -d, -d); drawFacePip(-s, d, -d); drawFacePip(-s, -d, d); drawFacePip(-s, d, d)
    }

    private fun FloatArray.copyFrom(src: FloatArray) {
        System.arraycopy(src, 0, this, 0, size)
    }

    private fun drawBox(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, spec: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        renderMesh(unitCube, r, g, b, spec)
    }

    private fun drawCylinder(x: Float, y: Float, z: Float, rad: Float, h: Float, r: Float, g: Float, b: Float, spec: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, rad, h, rad)
        renderMesh(unitCylinder, r, g, b, spec)
    }

    private fun drawSphere(x: Float, y: Float, z: Float, rad: Float, r: Float, g: Float, b: Float, spec: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, rad, rad, rad)
        renderMesh(unitSphere, r, g, b, spec)
    }

    private fun drawRing(x: Float, y: Float, z: Float, rad: Float, r: Float, g: Float, b: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, rad, 1f, rad)
        renderMesh(unitRing, r, g, b, 0.4f)
    }

    private fun renderMesh(mesh: MeshData, r: Float, g: Float, b: Float, spec: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelHandle, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(uColorHandle, r, g, b)
        GLES20.glUniform1f(uSpecularHandle, spec)

        mesh.posBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosHandle)
        GLES20.glVertexAttribPointer(aPosHandle, 3, GLES20.GL_FLOAT, false, 0, mesh.posBuffer)

        mesh.normBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aNormHandle)
        GLES20.glVertexAttribPointer(aNormHandle, 3, GLES20.GL_FLOAT, false, 0, mesh.normBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private class MeshData(val posBuffer: FloatBuffer, val normBuffer: FloatBuffer, val vertexCount: Int)

    private fun toFloatBuffer(arr: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(arr)
            position(0)
        }

    private fun buildUnitCube(): MeshData {
        val h = 0.5f
        val pos = mutableListOf<Float>()
        val norm = mutableListOf<Float>()
        fun addFace(nx: Float, ny: Float, nz: Float, pts: Array<FloatArray>) {
            val idx = intArrayOf(0, 1, 2, 0, 2, 3)
            for (i in idx) {
                pos.add(pts[i][0]); pos.add(pts[i][1]); pos.add(pts[i][2])
                norm.add(nx); norm.add(ny); norm.add(nz)
            }
        }
        addFace(0f, 1f, 0f, arrayOf(floatArrayOf(-h, h, h), floatArrayOf(h, h, h), floatArrayOf(h, h, -h), floatArrayOf(-h, h, -h)))
        addFace(0f, -1f, 0f, arrayOf(floatArrayOf(-h, -h, -h), floatArrayOf(h, -h, -h), floatArrayOf(h, -h, h), floatArrayOf(-h, -h, h)))
        addFace(0f, 0f, 1f, arrayOf(floatArrayOf(-h, -h, h), floatArrayOf(h, -h, h), floatArrayOf(h, h, h), floatArrayOf(-h, h, h)))
        addFace(0f, 0f, -1f, arrayOf(floatArrayOf(h, -h, -h), floatArrayOf(-h, -h, -h), floatArrayOf(-h, h, -h), floatArrayOf(h, h, -h)))
        addFace(1f, 0f, 0f, arrayOf(floatArrayOf(h, -h, h), floatArrayOf(h, -h, -h), floatArrayOf(h, h, -h), floatArrayOf(h, h, h)))
        addFace(-1f, 0f, 0f, arrayOf(floatArrayOf(-h, -h, -h), floatArrayOf(-h, -h, h), floatArrayOf(-h, h, h), floatArrayOf(-h, h, -h)))
        return MeshData(toFloatBuffer(pos.toFloatArray()), toFloatBuffer(norm.toFloatArray()), pos.size / 3)
    }

    private fun buildCylinder(seg: Int): MeshData {
        val pos = mutableListOf<Float>()
        val norm = mutableListOf<Float>()
        val h = 0.5f
        for (i in 0 until seg) {
            val a0 = (i.toFloat() / seg) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / seg) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            // Top cap
            pos.addAll(listOf(0f, h, 0f, c1, h, s1, c0, h, s0))
            norm.addAll(listOf(0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f))
            // Side quad
            pos.addAll(listOf(c0, -h, s0, c0, h, s0, c1, h, s1))
            norm.addAll(listOf(c0, 0f, s0, c0, 0f, s0, c1, 0f, s1))
            pos.addAll(listOf(c0, -h, s0, c1, h, s1, c1, -h, s1))
            norm.addAll(listOf(c0, 0f, s0, c1, 0f, s1, c1, 0f, s1))
        }
        return MeshData(toFloatBuffer(pos.toFloatArray()), toFloatBuffer(norm.toFloatArray()), pos.size / 3)
    }

    private fun buildSphere(stacks: Int, slices: Int): MeshData {
        val pos = mutableListOf<Float>()
        val norm = mutableListOf<Float>()
        for (i in 0 until stacks) {
            val lat0 = PI.toFloat() * (-0.5f + i.toFloat() / stacks)
            val lat1 = PI.toFloat() * (-0.5f + (i + 1).toFloat() / stacks)
            val y0 = sin(lat0); val r0 = cos(lat0)
            val y1 = sin(lat1); val r1 = cos(lat1)
            for (j in 0 until slices) {
                val lon0 = 2f * PI.toFloat() * j / slices
                val lon1 = 2f * PI.toFloat() * (j + 1) / slices
                val x00 = r0 * cos(lon0); val z00 = r0 * sin(lon0)
                val x01 = r0 * cos(lon1); val z01 = r0 * sin(lon1)
                val x10 = r1 * cos(lon0); val z10 = r1 * sin(lon0)
                val x11 = r1 * cos(lon1); val z11 = r1 * sin(lon1)
                pos.addAll(listOf(x00, y0, z00, x10, y1, z10, x11, y1, z11))
                norm.addAll(listOf(x00, y0, z00, x10, y1, z10, x11, y1, z11))
                pos.addAll(listOf(x00, y0, z00, x11, y1, z11, x01, y0, z01))
                norm.addAll(listOf(x00, y0, z00, x11, y1, z11, x01, y0, z01))
            }
        }
        return MeshData(toFloatBuffer(pos.toFloatArray()), toFloatBuffer(norm.toFloatArray()), pos.size / 3)
    }

    private fun buildRing(seg: Int, innerR: Float, outerR: Float): MeshData {
        val pos = mutableListOf<Float>()
        val norm = mutableListOf<Float>()
        for (i in 0 until seg) {
            val a0 = (i.toFloat() / seg) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / seg) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            pos.addAll(listOf(c0 * innerR, 0f, s0 * innerR, c1 * outerR, 0f, s1 * outerR, c0 * outerR, 0f, s0 * outerR))
            norm.addAll(listOf(0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f))
            pos.addAll(listOf(c0 * innerR, 0f, s0 * innerR, c1 * innerR, 0f, s1 * innerR, c1 * outerR, 0f, s1 * outerR))
            norm.addAll(listOf(0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f))
        }
        return MeshData(toFloatBuffer(pos.toFloatArray()), toFloatBuffer(norm.toFloatArray()), pos.size / 3)
    }

    private fun compileShader(type: Int, src: String): Int {
        val id = GLES20.glCreateShader(type)
        GLES20.glShaderSource(id, src)
        GLES20.glCompileShader(id)
        return id
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vWorldNorm = normalize(mat3(uModel) * aNorm);
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uColor;
            uniform vec3 uLightDir;
            uniform vec3 uCamPos;
            uniform float uSpecular;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            void main() {
                vec3 N = normalize(vWorldNorm);
                vec3 L = normalize(uLightDir);
                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 H = normalize(L + V);
                float diff = max(dot(N, L), 0.0);
                float spec = pow(max(dot(N, H), 0.0), 32.0) * uSpecular;
                vec3 hemi = mix(vec3(0.18, 0.25, 0.42), vec3(0.85, 0.92, 1.0), N.y * 0.5 + 0.5);
                vec3 col = uColor * (0.42 * hemi + 0.72 * diff) + vec3(1.0, 0.97, 0.9) * spec * 0.45;
                gl_FragColor = vec4(col, 1.0);
            }
        """
    }
}
