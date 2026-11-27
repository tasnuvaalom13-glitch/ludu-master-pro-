package com.ludomaster.pro.ui.three

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.ludomaster.pro.domain.GameState
import com.ludomaster.pro.domain.GraphicsQuality

@SuppressLint("ClickableViewAccessibility")
@Composable
fun Ludo3DBoardView(
    gameState: GameState,
    isRolling: Boolean,
    animationsEnabled: Boolean,
    smartMoveEnabled: Boolean,
    graphicsQuality: GraphicsQuality,
    cameraAngleIndex: Int,
    onSelectToken: (String) -> Unit,
    onRollDice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val renderer = remember {
        Ludo3DRenderer(onSelectToken = onSelectToken, onRollDice = onRollDice)
    }

    renderer.gameState = gameState
    renderer.isRolling = isRolling
    renderer.animationsEnabled = animationsEnabled
    renderer.smartMoveEnabled = smartMoveEnabled
    renderer.graphicsQuality = graphicsQuality
    renderer.cameraAngleIndex = cameraAngleIndex

    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_UP) {
                    val tx = event.x
                    val ty = event.y
                    queueEvent { renderer.handleTouch(tx, ty) }
                }
                true
            }
        }
    }

    DisposableEffect(glView) {
        glView.onResume()
        onDispose {
            glView.onPause()
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}
