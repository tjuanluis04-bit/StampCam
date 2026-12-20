package com.stampcam.app.camera

import android.annotation.SuppressLint
import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.PorterDuff
import android.media.MediaActionSound
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.util.Log
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraEffect
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.MeteringPoint
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.effects.OverlayEffect
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.stampcam.app.stamp.StampRenderer
import com.stampcam.app.stamp.StampSettings
import com.stampcam.app.stamp.VideoQualityOption
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

enum class CaptureMode { PHOTO, VIDEO }

/**
 * Encapsula CameraX: vista previa, foto (con el sello pintado sobre los píxeles) y video
 * (con el sello mezclado en cada fotograma mediante OverlayEffect).
 */
class CameraEngine(private val app: Application) {

    private val mainExecutor = ContextCompat.getMainExecutor(app)
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val overlayThread = HandlerThread("stamp-overlay").apply { start() }
    private val overlayHandler = Handler(overlayThread.looper)

    // Cada hilo usa su propio renderizador (los Paint no son thread-safe).
    private val photoRenderer = StampRenderer(app)
    private val videoRenderer = StampRenderer(app)

    private val sound = MediaActionSound().apply {
        load(MediaActionSound.SHUTTER_CLICK)
        load(MediaActionSound.START_VIDEO_RECORDING)
        load(MediaActionSound.STOP_VIDEO_RECORDING)
    }

    /** Ajustes vigentes del sello; los lee el hilo de video en cada fotograma. */
    @Volatile
    var stamp: StampSettings = StampSettings()

    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var overlay: OverlayEffect? = null
    private var recording: Recording? = null

    // ------------------------------------------------------------------ enlace

    fun bind(
        owner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
        mode: CaptureMode,
        front: Boolean,
        quality: VideoQualityOption,
        flashMode: Int,
        surfaceRotation: Int,
        onBound: (Boolean) -> Unit,
        onFailed: (String) -> Unit
    ) {
        val future = ProcessCameraProvider.getInstance(app)
        future.addListener({
            try {
                val provider = future.get()
                provider.unbindAll()
                closeOverlay()
                imageCapture = null
                videoCapture = null

                val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                val photo = mode == CaptureMode.PHOTO
                val ratio = if (photo) {
                    AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                } else {
                    AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                }

                val preview = Preview.Builder()
                    .setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(ratio).build())
                    .build()
                preview.setSurfaceProvider(surfaceProvider)

                val bound: Camera
                if (photo) {
                    // Tope ~12 MP: calidad de sobra y sin riesgo de quedarse sin memoria al estampar.
                    val captureSelector = ResolutionSelector.Builder()
                        .setAspectRatioStrategy(ratio)
                        .setResolutionStrategy(
                            ResolutionStrategy(Size(4000, 3000), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)
                        )
                        .build()
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setResolutionSelector(captureSelector)
                        .setFlashMode(flashMode)
                        .setTargetRotation(surfaceRotation)
                        .build()
                    imageCapture = capture
                    bound = provider.bindToLifecycle(owner, selector, preview, capture)
                } else {
                    val qualitySelector = QualitySelector.from(
                        quality.toQuality(),
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                    )
                    val recorder = Recorder.Builder().setQualitySelector(qualitySelector).build()
                    val video = VideoCapture.Builder(recorder).setTargetRotation(surfaceRotation).build()
                    videoCapture = video
                    val effect = buildOverlay()
                    overlay = effect
                    val group = UseCaseGroup.Builder()
                        .addUseCase(preview)
                        .addUseCase(video)
                        .addEffect(effect)
                        .build()
                    bound = provider.bindToLifecycle(owner, selector, group)
                }
                camera = bound
                onBound(bound.cameraInfo.hasFlashUnit())
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo enlazar la cámara", e)
                onFailed(e.message ?: "No se pudo iniciar la cámara")
            }
        }, mainExecutor)
    }

    private fun VideoQualityOption.toQuality(): Quality = when (this) {
        VideoQualityOption.HD -> Quality.HD
        VideoQualityOption.FHD -> Quality.FHD
        VideoQualityOption.UHD -> Quality.UHD
    }

    // --------------------------------------------------- sello en cada fotograma

    private fun buildOverlay(): OverlayEffect {
        val effect = OverlayEffect(CameraEffect.VIDEO_CAPTURE, 0, overlayHandler) { t ->
            Log.e(TAG, "Error en el overlay de video", t)
        }
        var drawn = false
        effect.setOnDrawListener { frame ->
            val s = stamp
            if (s.enabled) {
                val canvas = frame.overlayCanvas
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                val crop = frame.cropRect
                videoRenderer.drawOnFrame(
                    canvas, s,
                    crop.left.toFloat(), crop.top.toFloat(),
                    crop.width().toFloat(), crop.height().toFloat(),
                    frame.rotationDegrees, frame.isMirroring,
                    System.currentTimeMillis()
                )
                drawn = true
            } else if (drawn) {
                // Si apagas el sello a media grabación, se borra una sola vez.
                frame.overlayCanvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                drawn = false
            }
            true
        }
        return effect
    }

    private fun closeOverlay() {
        overlay?.let {
            try {
                it.clearOnDrawListener()
                it.close()
            } catch (e: Exception) {
                Log.w(TAG, "Cerrando overlay", e)
            }
        }
        overlay = null
    }

    // ---------------------------------------------------------------- controles

    fun setFlashMode(mode: Int) {
        imageCapture?.flashMode = mode
    }

    fun setTorch(on: Boolean) {
        camera?.cameraControl?.enableTorch(on)
    }

    fun setTargetRotation(surfaceRotation: Int) {
        imageCapture?.targetRotation = surfaceRotation
        if (recording == null) videoCapture?.targetRotation = surfaceRotation
    }

    /** Aplica el zoom y devuelve el valor realmente aplicado. */
    fun setZoom(ratio: Float): Float {
        val cam = camera ?: return 1f
        val state = cam.cameraInfo.zoomState.value
        val min = state?.minZoomRatio ?: 1f
        val max = (state?.maxZoomRatio ?: 1f).coerceAtMost(10f)
        val value = ratio.coerceIn(min, max.coerceAtLeast(min))
        cam.cameraControl.setZoomRatio(value)
        return value
    }

    fun focus(point: MeteringPoint) {
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        camera?.cameraControl?.startFocusAndMetering(action)
    }

    // --------------------------------------------------------------------- foto

    fun takePhoto(done: (Uri) -> Unit, fail: (String) -> Unit) {
        val capture = imageCapture
        if (capture == null) {
            fail("La cámara aún no está lista")
            return
        }
        val shotTime = System.currentTimeMillis()
        val settings = stamp
        sound.play(MediaActionSound.SHUTTER_CLICK)
        capture.takePicture(ioExecutor, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                try {
                    val uri = saveStampedPhoto(image, settings, shotTime)
                    mainExecutor.execute { done(uri) }
                } catch (t: Throwable) {
                    Log.e(TAG, "No se pudo guardar la foto", t)
                    mainExecutor.execute { fail("No se pudo guardar la foto") }
                }
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e(TAG, "Fallo al capturar", exception)
                mainExecutor.execute { fail("Error al capturar la foto") }
            }
        })
    }

    private fun saveStampedPhoto(image: ImageProxy, settings: StampSettings, shotTime: Long): Uri {
        val rotation = image.imageInfo.rotationDegrees
        val bytes = try {
            val buffer = image.planes[0].buffer
            ByteArray(buffer.remaining()).also { buffer.get(it) }
        } finally {
            image.close()
        }

        val options = BitmapFactory.Options().apply {
            inMutable = true
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw IOException("No se pudo decodificar la foto")

        if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            bitmap = rotated
        }
        if (!bitmap.isMutable) {
            bitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true) ?: throw IOException("Sin memoria")
        }

        // El sello se pinta ya con la foto derecha, en la esquina elegida del resultado final.
        photoRenderer.draw(Canvas(bitmap), settings, bitmap.width.toFloat(), bitmap.height.toFloat(), shotTime)

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "STAMP_${stampName(shotTime)}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, MediaLoader.PHOTO_DIR)
            put(MediaStore.Images.Media.DATE_TAKEN, shotTime)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = app.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("MediaStore no disponible")
        try {
            val out = resolver.openOutputStream(uri) ?: throw IOException("No se pudo abrir el archivo")
            out.use {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)) throw IOException("Fallo al comprimir")
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        } finally {
            bitmap.recycle()
        }
        return uri
    }

    // -------------------------------------------------------------------- video

    @SuppressLint("MissingPermission")
    fun startRecording(
        withAudio: Boolean,
        surfaceRotation: Int,
        onStatus: (Long) -> Unit,
        done: (Uri?, String?) -> Unit
    ): Boolean {
        val video = videoCapture ?: return false
        video.targetRotation = surfaceRotation

        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "STAMP_${stampName(System.currentTimeMillis())}.mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, MediaLoader.VIDEO_DIR)
        }
        val output = MediaStoreOutputOptions.Builder(
            app.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(values).build()

        var pending = video.output.prepareRecording(app, output)
        if (withAudio) pending = pending.withAudioEnabled()

        recording = pending.start(mainExecutor) { event ->
            when (event) {
                is VideoRecordEvent.Status ->
                    onStatus(event.recordingStats.recordedDurationNanos / 1_000_000_000L)
                is VideoRecordEvent.Finalize -> {
                    recording = null
                    sound.play(MediaActionSound.STOP_VIDEO_RECORDING)
                    if (event.hasError()) {
                        val tooShort = event.error == VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA
                        done(null, if (tooShort) "El video es demasiado corto" else "No se pudo guardar el video")
                    } else {
                        done(event.outputResults.outputUri, null)
                    }
                }
                else -> Unit
            }
        }
        sound.play(MediaActionSound.START_VIDEO_RECORDING)
        return true
    }

    fun stopRecording() {
        recording?.stop()
    }

    // ------------------------------------------------------------------ cierre

    fun release() {
        recording?.stop()
        closeOverlay()
        overlayThread.quitSafely()
        ioExecutor.shutdown()
        sound.release()
    }

    private fun stampName(millis: Long): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(millis))

    private companion object {
        const val TAG = "StampCam"
    }
}
