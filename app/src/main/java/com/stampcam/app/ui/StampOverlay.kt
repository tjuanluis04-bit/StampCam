package com.stampcam.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.stampcam.app.stamp.StampRenderer
import com.stampcam.app.stamp.StampSettings
import kotlinx.coroutines.delay

/**
 * Vista previa en vivo del sello. Usa exactamente el mismo dibujo que la foto y el video,
 * así lo que ves es lo que se guarda (incluida la rotación si giras el teléfono).
 */
@Composable
fun StampPreviewOverlay(settings: StampSettings, degrees: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val renderer = remember { StampRenderer(context) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            val t = System.currentTimeMillis()
            now = t
            delay(1000L - (t % 1000L) + 5L)
        }
    }

    Canvas(modifier) {
        if (settings.enabled || settings.logoId.isNotEmpty()) {
            val time = now
            drawIntoCanvas { c ->
                renderer.drawOnFrame(c.nativeCanvas, settings, 0f, 0f, size.width, size.height, degrees, false, time)
            }
        }
    }
}

@Composable
fun GridLines(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Color(0x59FFFFFF)
        val w = 1.dp.toPx()
        for (i in 1..2) {
            val x = size.width * i / 3f
            val y = size.height * i / 3f
            drawLine(c, Offset(x, 0f), Offset(x, size.height), w)
            drawLine(c, Offset(0f, y), Offset(size.width, y), w)
        }
    }
}

/** Anillo de enfoque que aparece donde tocas la pantalla. */
@Composable
fun FocusRing(point: Offset?, tick: Int, modifier: Modifier = Modifier) {
    if (point == null) return
    val progress = remember(tick) { Animatable(0f) }
    LaunchedEffect(tick) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900))
    }
    val base = with(LocalDensity.current) { 42.dp.toPx() }
    val stroke = with(LocalDensity.current) { 2.dp.toPx() }
    Canvas(modifier) {
        val p = progress.value
        val alpha = if (p < 0.7f) 1f else (1f - (p - 0.7f) / 0.3f).coerceIn(0f, 1f)
        val radius = base * (1.35f - 0.35f * (p * 3f).coerceAtMost(1f))
        drawCircle(Color.White.copy(alpha = alpha), radius, point, style = Stroke(stroke))
        drawCircle(Color.White.copy(alpha = alpha * 0.9f), stroke * 1.4f, point)
    }
}
