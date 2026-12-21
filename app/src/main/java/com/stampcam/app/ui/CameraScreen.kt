package com.stampcam.app.ui

import android.content.Context
import android.content.Intent
import android.view.OrientationEventListener
import androidx.activity.compose.BackHandler
import androidx.camera.core.ImageCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Observer
import com.stampcam.app.camera.CaptureMode
import com.stampcam.app.camera.LastMedia
import com.stampcam.app.stamp.VideoQualityOption

@Composable
fun CameraScreen(vm: CameraViewModel, micGranted: Boolean) {
    val context = LocalContext.current
    val owner = remember(context) { context.findActivity() }
    val haptics = LocalHapticFeedback.current

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var streaming by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var focusTick by remember { mutableIntStateOf(0) }
    val shutterFlash = remember { Animatable(0f) }
    val iconRot = rememberIconRotation(vm.deviceDegrees)

    // Reenlaza la cámara cuando cambia el modo, el lente o la calidad de video.
    LaunchedEffect(vm.mode, vm.front, vm.settings.videoQuality) {
        streaming = false
        vm.bindCamera(owner, previewView.surfaceProvider)
    }

    DisposableEffect(previewView, owner) {
        val observer = Observer<PreviewView.StreamState> { streaming = it == PreviewView.StreamState.STREAMING }
        previewView.previewStreamState.observe(owner, observer)
        onDispose { previewView.previewStreamState.removeObserver(observer) }
    }

    DisposableEffect(context) {
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                vm.onOrientation(orientation)
            }
        }
        if (listener.canDetectOrientation()) listener.enable()
        onDispose { listener.disable() }
    }

    LaunchedEffect(vm.flashPulse) {
        if (vm.flashPulse > 0) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            shutterFlash.snapTo(0.8f)
            shutterFlash.animateTo(0f, tween(240))
        }
    }

    val toastText = vm.message
    var shownToast by remember { mutableStateOf("") }
    LaunchedEffect(toastText) { if (toastText != null) shownToast = toastText }

    BackHandler(enabled = vm.panelOpen) { vm.panelOpen = false }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val photo = vm.mode == CaptureMode.PHOTO
        val ratio = if (photo) 3f / 4f else 9f / 16f
        val previewTop = if (photo) topInset + 56.dp else 0.dp
        val previewH = (maxWidth / ratio).coerceAtMost(maxHeight - previewTop)
        val previewW = previewH * ratio

        // Al abrir el panel, el visor se encoge para que el sello siga a la vista.
        val panelTotal = PanelContentHeight + PanelChromeHeight + bottomInset
        val targetScale = if (vm.panelOpen) {
            ((maxHeight - panelTotal - previewTop - 8.dp) / previewH).coerceIn(0.35f, 1f)
        } else {
            1f
        }
        val previewScale by animateFloatAsState(targetScale, tween(300), label = "previewScale")
        val cover by animateFloatAsState(if (streaming) 0f else 1f, tween(260), label = "cover")

        // ---------------------------------------------------------- visor
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = previewTop)
                .size(previewW, previewH)
                .graphicsLayer {
                    scaleX = previewScale
                    scaleY = previewScale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .clip(RoundedCornerShape(if (photo) 22.dp else 0.dp))
        ) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = cover)))
            if (vm.settings.grid) GridLines(Modifier.fillMaxSize())
            StampPreviewOverlay(vm.settings, vm.stampDegrees, Modifier.fillMaxSize())
            FocusRing(focusPoint, focusTick, Modifier.fillMaxSize())
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { o ->
                            focusPoint = o
                            focusTick++
                            vm.focus(previewView.meteringPointFactory.createPoint(o.x, o.y))
                        }
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            if (zoomChange != 1f) vm.zoomBy(zoomChange)
                        }
                    }
            )
            AnimatedContent(
                targetState = vm.countdown,
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(initialScale = 1.5f)) togetherWith
                        (fadeOut(tween(150)) + scaleOut(targetScale = 0.7f))
                },
                modifier = Modifier.align(Alignment.Center),
                label = "countdown"
            ) { n ->
                if (n > 0) {
                    Text("$n", color = Color.White, fontSize = 120.sp, fontWeight = FontWeight.Light)
                }
            }
        }

        // --------------------------------------------------- degradados
        if (!photo) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(topInset + 120.dp)
                    .background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent)))
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(bottomInset + 250.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA000000))))
            )
        }

        // ------------------------------------------------------ controles
        TopBar(vm, iconRot, Modifier.align(Alignment.TopCenter))

        AnimatedVisibility(
            visible = !vm.panelOpen,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            BottomControls(vm, micGranted, iconRot)
        }

        AnimatedVisibility(
            visible = vm.panelOpen,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            StylePanel(vm)
        }

        // ------------------------------------------------------- avisos
        AnimatedVisibility(
            visible = toastText != null,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = topInset + 64.dp),
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut()
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xE6101216))
                    .border(1.dp, AppColors.Line, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(shownToast, color = Color.White, fontSize = 13.sp)
            }
        }

        if (shutterFlash.value > 0.01f) {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = shutterFlash.value)))
        }
    }
}

// ============================================================== barra superior

private fun flashIcon(photo: Boolean, flashMode: Int, torchOn: Boolean): ImageVector =
    if (photo) {
        when (flashMode) {
            ImageCapture.FLASH_MODE_AUTO -> Icons.Rounded.FlashAuto
            ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
            else -> Icons.Rounded.FlashOff
        }
    } else if (torchOn) {
        Icons.Rounded.FlashOn
    } else {
        Icons.Rounded.FlashOff
    }

@Composable
private fun TopBar(vm: CameraViewModel, iconRot: Float, modifier: Modifier = Modifier) {
    val s = vm.settings
    val photo = vm.mode == CaptureMode.PHOTO
    val locked = vm.busy || vm.countdown > 0
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (vm.recording) RecordingPill(vm.recordSeconds)

        if (vm.hasFlash) {
            val active = if (photo) vm.flashMode != ImageCapture.FLASH_MODE_OFF else vm.torchOn
            RoundIconButton(
                flashIcon(photo, vm.flashMode, vm.torchOn), "Flash",
                onClick = vm::cycleFlash,
                tint = if (active) AppColors.Accent else Color.White,
                iconRotation = iconRot, enabled = !locked
            )
        }
        if (!vm.recording) {
            if (photo) {
                RoundIconButton(
                    Icons.Rounded.Timer, "Temporizador",
                    onClick = vm::cycleTimer,
                    tint = if (vm.timer != TimerOption.OFF) AppColors.Accent else Color.White,
                    iconRotation = iconRot,
                    label = if (vm.timer != TimerOption.OFF) vm.timer.label else null,
                    enabled = !locked
                )
            } else {
                QualityChip(s.videoQuality, vm::cycleQuality)
            }
            RoundIconButton(
                Icons.Rounded.GridOn, "Cuadrícula",
                onClick = { vm.update { it.copy(grid = !it.grid) } },
                tint = if (s.grid) AppColors.Accent else Color.White,
                iconRotation = iconRot
            )
        }

        Spacer(Modifier.weight(1f))

        StampTogglePill(s.enabled, compact = vm.recording) { vm.update { it.copy(enabled = !it.enabled) } }
        RoundIconButton(
            Icons.Rounded.Palette, "Estilo del sello",
            onClick = { vm.panelOpen = true },
            tint = AppColors.OnAccent, background = AppColors.Accent,
            label = if (vm.recording) null else "Estilo"
        )
    }
}

@Composable
private fun RecordingPill(seconds: Long) {
    val pulse = rememberInfiniteTransition(label = "rec").animateFloat(
        initialValue = 1f, targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "recDot"
    )
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xCC000000))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(10.dp).alpha(pulse.value).clip(CircleShape).background(AppColors.Rec))
        Text(
            "%02d:%02d".format(seconds / 60, seconds % 60),
            color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun QualityChip(quality: VideoQualityOption, onClick: () -> Unit) {
    val label = when (quality) {
        VideoQualityOption.HD -> "HD"
        VideoQualityOption.FHD -> "FHD"
        VideoQualityOption.UHD -> "4K"
    }
    Box(
        Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(AppColors.Scrim)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StampTogglePill(on: Boolean, compact: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(AppColors.Scrim)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(if (on) AppColors.Accent else Color(0xFF777C86)))
        if (!compact) Text("Sello", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ============================================================ controles inferiores

@Composable
private fun BottomControls(vm: CameraViewModel, micGranted: Boolean, iconRot: Float) {
    val context = LocalContext.current
    val locked = vm.recording || vm.busy || vm.countdown > 0
    var flips by remember { mutableIntStateOf(0) }
    val flipAngle by animateFloatAsState(flips * 180f, tween(350), label = "flip")

    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AnimatedVisibility(visible = vm.zoom > 1.05f) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x99000000))
                    .clickable { vm.resetZoom() }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("%.1f×".format(vm.zoom), color = AppColors.Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        ModeSelector(vm.mode, enabled = !locked, onSelect = vm::setMode)

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(Modifier.size(60.dp).alpha(if (vm.recording) 0f else 1f), contentAlignment = Alignment.Center) {
                GalleryThumb(vm.last, iconRot, enabled = !vm.recording) { vm.last?.let { openMedia(context, it) } }
            }
            ShutterButton(
                mode = vm.mode,
                active = vm.recording || vm.countdown > 0,
                enabled = vm.mode == CaptureMode.VIDEO || !vm.busy,
                onClick = { vm.onShutter(micGranted) }
            )
            Box(Modifier.size(60.dp).alpha(if (vm.recording) 0f else 1f), contentAlignment = Alignment.Center) {
                RoundIconButton(
                    Icons.Rounded.FlipCameraAndroid, "Cambiar cámara",
                    onClick = {
                        flips++
                        vm.toggleLens()
                    },
                    size = 52.dp, background = Color(0x66000000),
                    iconRotation = flipAngle + iconRot, enabled = !locked
                )
            }
        }
    }
}

@Composable
private fun ModeSelector(mode: CaptureMode, enabled: Boolean, onSelect: (CaptureMode) -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x66000000))
            .padding(4.dp)
    ) {
        CaptureMode.entries.forEach { m ->
            val selected = m == mode
            val bg by animateColorAsState(if (selected) AppColors.Accent else Color.Transparent, label = "modeBg")
            val fg by animateColorAsState(if (selected) AppColors.OnAccent else Color(0xFFE6E8EC), label = "modeFg")
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .clickable(enabled = enabled) { onSelect(m) }
                    .padding(horizontal = 22.dp, vertical = 8.dp)
            ) {
                Text(
                    if (m == CaptureMode.PHOTO) "FOTO" else "VIDEO",
                    color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun ShutterButton(mode: CaptureMode, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(stiffness = 600f), label = "press")
    val innerSize by animateDpAsState(if (active) 30.dp else 66.dp, tween(220), label = "inner")
    val corner by animateDpAsState(if (active) 8.dp else 33.dp, tween(220), label = "corner")
    val innerColor by animateColorAsState(
        if (mode == CaptureMode.VIDEO) AppColors.Rec else Color.White, tween(220), label = "innerColor"
    )
    Box(
        Modifier
            .size(84.dp)
            .scale(pressScale)
            .clip(CircleShape)
            .border(4.dp, Color.White, CircleShape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(innerSize).clip(RoundedCornerShape(corner)).background(innerColor))
    }
}

@Composable
private fun GalleryThumb(last: LastMedia?, rotation: Float, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .size(52.dp)
            .graphicsLayer { rotationZ = rotation }
            .clip(shape)
            .background(AppColors.SurfaceHi)
            .border(1.5.dp, Color(0x66FFFFFF), shape)
            .clickable(enabled = enabled && last != null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = last?.thumb
        if (bitmap != null) {
            val image = remember(bitmap) { bitmap.asImageBitmap() }
            Image(
                bitmap = image, contentDescription = "Última captura",
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )
        }
        if (last?.isVideo == true) {
            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

private fun openMedia(context: Context, media: LastMedia) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(media.uri, if (media.isVideo) "video/*" else "image/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        // No hay visor instalado: no pasa nada.
    }
}
