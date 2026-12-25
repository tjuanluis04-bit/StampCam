package com.stampcam.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay

/**
 * "Pantalla negra": brillo al mínimo y sin barras mientras se sigue grabando, ideal para
 * ahorrar batería sin bloquear el teléfono. Dos toques para volver.
 */
@Composable
fun Blackout(onExit: () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var taps by remember { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf(true) }

    DisposableEffect(activity) {
        val window = activity.window
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val previous = window.attributes.screenBrightness
        window.attributes = window.attributes.apply { screenBrightness = 0.01f }
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            window.attributes = window.attributes.apply { screenBrightness = previous }
            bars.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    LaunchedEffect(taps) {
        hint = true
        delay(2500)
        hint = false
    }
    BackHandler(onBack = onExit)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onExit() }, onTap = { taps++ })
            },
        contentAlignment = Alignment.Center
    ) {
        if (hint) Text("Grabando. Toca dos veces para volver", color = Color(0xFF6B6F78), fontSize = 14.sp)
    }
}
