package com.stampcam.app.ui

import android.app.Application
import android.net.Uri
import android.view.OrientationEventListener
import android.view.Surface
import androidx.camera.core.ImageCapture
import androidx.camera.core.MeteringPoint
import androidx.camera.core.Preview
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stampcam.app.StampCamApp
import com.stampcam.app.camera.CaptureMode
import com.stampcam.app.camera.LastMedia
import com.stampcam.app.camera.MediaLoader
import com.stampcam.app.stamp.LogoStore
import com.stampcam.app.stamp.StampPreset
import com.stampcam.app.stamp.StampSettings
import com.stampcam.app.stamp.StampStore
import com.stampcam.app.stamp.VideoQualityOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TimerOption(val seconds: Int, val label: String) {
    OFF(0, "Off"), S3(3, "3s"), S10(10, "10s");

    fun next(): TimerOption = entries[(ordinal + 1) % entries.size]
}

enum class PanelTab(val label: String) {
    STYLES("Estilos"), FONT("Fuente"), COLOR("Color"), POSITION("Posición"),
    FORMAT("Formato"), EFFECTS("Efectos"), LOGO("Logo"), SETTINGS("Ajustes")
}

class CameraViewModel(private val app: Application) : AndroidViewModel(app) {

    private val store = StampStore(app)
    private val engine = (app as StampCamApp).engine

    // ---- sello y logo
    var settings by mutableStateOf(store.load())
        private set
    var logos by mutableStateOf<List<String>>(emptyList())
        private set

    // ---- cámara
    var mode by mutableStateOf(if (engine.recording) CaptureMode.VIDEO else CaptureMode.PHOTO)
        private set
    var front by mutableStateOf(false)
        private set
    var flashMode by mutableIntStateOf(ImageCapture.FLASH_MODE_OFF)
        private set
    var torchOn by mutableStateOf(false)
        private set
    var hasFlash by mutableStateOf(false)
        private set
    var timer by mutableStateOf(TimerOption.OFF)
        private set
    var zoom by mutableFloatStateOf(1f)
        private set

    // ---- captura
    var countdown by mutableIntStateOf(0)
        private set
    var busy by mutableStateOf(false)
        private set
    var flashPulse by mutableIntStateOf(0)
        private set
    val recording: Boolean get() = engine.recording
    val recordSeconds: Long get() = engine.recordSeconds

    // ---- orientación física del teléfono (0, 90, 180, 270 en sentido horario)
    var deviceDegrees by mutableIntStateOf(0)
        private set
    var stampDegrees by mutableIntStateOf(0)
        private set

    // ---- interfaz
    var panelOpen by mutableStateOf(false)
    var panelTab by mutableStateOf(PanelTab.STYLES)
    var viewerOpen by mutableStateOf(false)
    var blackout by mutableStateOf(false)
    var last by mutableStateOf<LastMedia?>(null)
        private set
    var message by mutableStateOf<String?>(null)
        private set

    private var countdownJob: Job? = null
    private var messageJob: Job? = null

    init {
        engine.stamp = settings
        engine.onRecordingFinished = { uri, error -> onVideoFinished(uri, error) }
        refreshLast(null, false)
        refreshLogos()
    }

    // ------------------------------------------------------------ sello y ajustes

    fun update(change: (StampSettings) -> StampSettings) {
        val next = change(settings)
        settings = next
        engine.stamp = next
        store.save(next)
    }

    fun applyPreset(preset: StampPreset) = update { preset.change(it) }

    fun toggleSound() {
        update { it.copy(sound = !it.sound) }
        toast(if (settings.sound) "Sonido activado" else "Sonido desactivado")
    }

    // ------------------------------------------------------------------- logos

    fun selectLogo(id: String) = update { it.copy(logoId = id) }

    fun importLogo(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val id = LogoStore.add(app, uri)
                val list = LogoStore.list(app)
                val transparent = LogoStore.bitmap(app, id)?.hasAlpha() == true
                withContext(Dispatchers.Main) {
                    logos = list
                    selectLogo(id)
                    toast(if (transparent) "Logo añadido" else "Este PNG no tiene fondo transparente")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { toast(e.message ?: "No se pudo importar el logo") }
            }
        }
    }

    fun removeLogo(id: String) {
        if (settings.logoId == id) selectLogo("")
        viewModelScope.launch(Dispatchers.IO) {
            LogoStore.delete(app, id)
            val list = LogoStore.list(app)
            withContext(Dispatchers.Main) { logos = list }
        }
    }

    private fun refreshLogos() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = LogoStore.list(app)
            withContext(Dispatchers.Main) { logos = list }
        }
    }

    // ----------------------------------------------------------------- cámara

    fun bindCamera(surfaceProvider: Preview.SurfaceProvider) {
        if (!recording) zoom = 1f
        engine.bind(
            surfaceProvider, mode, front, settings.videoQuality, flashMode, surfaceRotation(deviceDegrees),
            onBound = { flash ->
                hasFlash = flash
                if (flash && torchOn && mode == CaptureMode.VIDEO) engine.setTorch(true)
            },
            onFailed = { toast(it) }
        )
    }

    private fun locked(): Boolean = recording || busy || countdown > 0

    fun selectMode(next: CaptureMode) {
        if (locked() || next == mode) return
        mode = next
        torchOn = false
    }

    fun toggleLens() {
        if (locked()) return
        front = !front
        torchOn = false
    }

    fun cycleFlash() {
        if (mode == CaptureMode.PHOTO) {
            flashMode = when (flashMode) {
                ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
                ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                else -> ImageCapture.FLASH_MODE_OFF
            }
            engine.setFlashMode(flashMode)
        } else {
            torchOn = !torchOn
            engine.setTorch(torchOn)
        }
    }

    fun cycleTimer() {
        if (!locked()) timer = timer.next()
    }

    fun cycleQuality() {
        if (recording) return
        update {
            it.copy(
                videoQuality = when (it.videoQuality) {
                    VideoQualityOption.HD -> VideoQualityOption.FHD
                    VideoQualityOption.FHD -> VideoQualityOption.UHD
                    VideoQualityOption.UHD -> VideoQualityOption.HD
                }
            )
        }
    }

    fun zoomBy(factor: Float) {
        zoom = engine.setZoom(zoom * factor)
    }

    fun resetZoom() {
        zoom = engine.setZoom(1f)
    }

    fun focus(point: MeteringPoint) = engine.focus(point)

    // ------------------------------------------------------------ orientación

    fun onOrientation(raw: Int) {
        if (raw == OrientationEventListener.ORIENTATION_UNKNOWN) return
        val snapped = when {
            raw >= 315 || raw < 45 -> 0
            raw < 135 -> 90
            raw < 225 -> 180
            else -> 270
        }
        if (snapped == deviceDegrees) return
        deviceDegrees = snapped
        if (!recording) {
            stampDegrees = snapped
            engine.setTargetRotation(surfaceRotation(snapped))
        }
    }

    private fun surfaceRotation(degrees: Int): Int = when (degrees) {
        90 -> Surface.ROTATION_270
        180 -> Surface.ROTATION_180
        270 -> Surface.ROTATION_90
        else -> Surface.ROTATION_0
    }

    // ---------------------------------------------------------------- disparo

    fun onShutter(micGranted: Boolean) {
        if (mode == CaptureMode.PHOTO) {
            if (countdown > 0) {
                countdownJob?.cancel()
                countdown = 0
                return
            }
            if (busy) return
            if (timer.seconds > 0) startCountdown() else capturePhoto()
        } else {
            if (recording) engine.stopRecording() else startVideo(micGranted)
        }
    }

    private fun startCountdown() {
        countdownJob = viewModelScope.launch {
            var left = timer.seconds
            while (left > 0) {
                countdown = left
                delay(1000)
                left--
            }
            countdown = 0
            capturePhoto()
        }
    }

    private fun capturePhoto() {
        busy = true
        flashPulse++
        engine.setTargetRotation(surfaceRotation(deviceDegrees))
        engine.takePhoto(
            done = { uri ->
                busy = false
                toast("Foto guardada en la galería")
                refreshLast(uri, false)
            },
            fail = {
                busy = false
                toast(it)
            }
        )
    }

    private fun startVideo(micGranted: Boolean) {
        stampDegrees = deviceDegrees
        val started = engine.startRecording(
            withAudio = micGranted,
            surfaceRotation = surfaceRotation(deviceDegrees),
            background = settings.screenOffRecording
        )
        if (!started) {
            toast("La cámara aún no está lista")
        } else if (!micGranted) {
            toast("Grabando sin audio (permiso de micrófono denegado)")
        }
    }

    private fun onVideoFinished(uri: Uri?, error: String?) {
        blackout = false
        stampDegrees = deviceDegrees
        engine.setTargetRotation(surfaceRotation(deviceDegrees))
        if (uri != null) {
            toast("Video guardado en la galería")
            refreshLast(uri, true)
        } else {
            toast(error ?: "No se pudo guardar el video")
        }
    }

    // ------------------------------------------------------------- utilidades

    fun toast(text: String) {
        message = text
        messageJob?.cancel()
        messageJob = viewModelScope.launch {
            delay(2400)
            message = null
        }
    }

    /** Actualiza la miniatura (p. ej. después de borrar desde el visor o la galería). */
    fun reloadLast() = refreshLast(null, false)

    private fun refreshLast(uri: Uri?, isVideo: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val media = if (uri != null) MediaLoader.fromUri(app, uri, isVideo) else MediaLoader.latest(app)
            withContext(Dispatchers.Main) { last = media }
        }
    }

    override fun onCleared() {
        engine.onRecordingFinished = null
    }
}
