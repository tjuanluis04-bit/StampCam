package com.stampcam.app.ui

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.stampcam.app.camera.MediaEntry
import com.stampcam.app.camera.MediaLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Visor a pantalla completa: deslizar, hacer zoom, reproducir, compartir y borrar capturas. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaViewer(onClose: () -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<MediaEntry>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    var zoomed by remember { mutableStateOf(false) }
    val pager = rememberPagerState(pageCount = { items?.size ?: 0 })

    LaunchedEffect(reload) {
        items = withContext(Dispatchers.IO) { MediaLoader.all(context) }
    }
    // En el visor se puede girar el teléfono para ver fotos y videos horizontales.
    DisposableEffect(Unit) {
        val previous = activity.requestedOrientation
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR
        onDispose { activity.requestedOrientation = previous }
    }
    LaunchedEffect(pager.currentPage) { zoomed = false }
    BackHandler(onBack = onClose)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        val list = items
        if (list != null && list.isEmpty()) {
            Text("Aún no hay capturas", color = AppColors.TextDim, fontSize = 15.sp)
        }
        if (!list.isNullOrEmpty()) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = !zoomed,
                key = { index -> list.getOrNull(index)?.uri?.toString() ?: index }
            ) { page ->
                val item = list.getOrNull(page)
                if (item != null) {
                    if (item.isVideo) {
                        VideoPage(item.uri, active = page == pager.currentPage)
                    } else {
                        PhotoPage(item.uri, onZoom = { zoomed = it })
                    }
                }
            }
        }

        Row(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Color(0x80000000))
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RoundIconButton(Icons.Rounded.Close, "Cerrar", onClick = onClose)
            if (!list.isNullOrEmpty()) {
                val index = pager.currentPage.coerceIn(0, list.lastIndex)
                Text(
                    "${index + 1} de ${list.size}",
                    color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Spacer(Modifier.weight(1f))
                RoundIconButton(Icons.Rounded.Share, "Compartir", onClick = { share(context, list[index]) })
                RoundIconButton(
                    Icons.Rounded.PhotoLibrary, "Abrir en la galería",
                    onClick = { openExternal(context, list[index]) }
                )
                RoundIconButton(Icons.Rounded.Delete, "Borrar", onClick = { confirmDelete = true })
            }
        }
    }

    if (confirmDelete) {
        val target = items?.getOrNull(pager.currentPage)
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (target?.isVideo == true) "¿Borrar este video?" else "¿Borrar esta foto?") },
            text = { Text("Se eliminará también de la galería del teléfono.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    if (target != null) {
                        scope.launch {
                            val deleted = withContext(Dispatchers.IO) { MediaLoader.delete(context, target.uri) }
                            if (deleted) {
                                reload++
                                onChanged()
                            } else {
                                Toast.makeText(context, "No se pudo borrar; hazlo desde la galería", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }) { Text("Borrar", color = AppColors.Rec) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun PhotoPage(uri: Uri, onZoom: (Boolean) -> Unit) {
    val context = LocalContext.current
    var image by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
    var scale by remember(uri) { mutableFloatStateOf(1f) }
    var offset by remember(uri) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(uri) {
        image = withContext(Dispatchers.IO) { MediaLoader.loadImage(context, uri, 2200)?.asImageBitmap() }
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(uri) {
                detectTapGestures(onDoubleTap = {
                    scale = if (scale > 1f) 1f else 2.5f
                    offset = Offset.Zero
                    onZoom(scale > 1f)
                })
            }
            .pointerInput(uri) {
                // Con un dedo y sin zoom no se consume nada, para que funcione el deslizamiento.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        if (fingers >= 2 || scale > 1f) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, 5f)
                            offset = if (scale > 1f) offset + event.calculatePan() else Offset.Zero
                            onZoom(scale > 1f)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        image?.let {
            Image(
                bitmap = it,
                contentDescription = "Foto",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        }
    }
}

@Composable
private fun VideoPage(uri: Uri, active: Boolean) {
    val context = LocalContext.current
    if (!active) {
        var thumb by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(uri) {
            thumb = withContext(Dispatchers.IO) { MediaLoader.thumbnail(context, uri, 1080)?.asImageBitmap() }
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            thumb?.let { Image(it, "Video", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(72.dp))
        }
        return
    }

    var videoView by remember(uri) { mutableStateOf<VideoView?>(null) }
    var playing by remember(uri) { mutableStateOf(false) }
    var positionMs by remember(uri) { mutableIntStateOf(0) }
    var totalMs by remember(uri) { mutableIntStateOf(0) }

    LaunchedEffect(videoView) {
        while (true) {
            videoView?.let {
                positionMs = it.currentPosition
                playing = it.isPlaying
            }
            delay(200)
        }
    }

    fun toggle() {
        val v = videoView ?: return
        if (v.isPlaying) v.pause() else v.start()
        playing = v.isPlaying
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoURI(uri)
                    setOnPreparedListener { media ->
                        totalMs = media.duration
                        start()
                    }
                    videoView = this
                }
            },
            onRelease = { it.stopPlayback() }
        )
        Box(Modifier.fillMaxSize().pointerInput(uri) { detectTapGestures { toggle() } })

        if (!playing) {
            Box(
                Modifier.size(76.dp).clip(CircleShape).background(Color(0x99000000)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, "Reproducir", tint = Color.White, modifier = Modifier.size(44.dp))
            }
        }

        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0x80000000))
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RoundIconButton(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (playing) "Pausa" else "Reproducir",
                onClick = { toggle() }
            )
            Text(formatMs(positionMs), color = Color.White, fontSize = 13.sp)
            Slider(
                value = positionMs.toFloat(),
                onValueChange = {
                    positionMs = it.toInt()
                    videoView?.seekTo(it.toInt())
                },
                valueRange = 0f..totalMs.coerceAtLeast(1).toFloat(),
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = AppColors.Accent,
                    activeTrackColor = AppColors.Accent,
                    inactiveTrackColor = AppColors.SurfaceHi
                )
            )
            Text(formatMs(totalMs), color = Color.White, fontSize = 13.sp)
        }
    }
}

private fun formatMs(ms: Int): String = "%d:%02d".format(ms / 60000, (ms / 1000) % 60)

private fun share(context: Context, item: MediaEntry) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = if (item.isVideo) "video/mp4" else "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, item.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir"))
}

private fun openExternal(context: Context, item: MediaEntry) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(item.uri, if (item.isVideo) "video/*" else "image/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "No hay una app para abrirlo", Toast.LENGTH_SHORT).show()
    }
}
