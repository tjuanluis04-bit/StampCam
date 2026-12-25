package com.stampcam.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stampcam.app.camera.CameraEngine
import com.stampcam.app.ui.AppColors
import com.stampcam.app.ui.CameraScreen
import com.stampcam.app.ui.CameraViewModel
import com.stampcam.app.ui.StampCamTheme

class MainActivity : ComponentActivity() {
    private val engine: CameraEngine
        get() = (application as StampCamApp).engine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent {
            StampCamTheme { AppRoot() }
        }
    }

    override fun onStart() {
        super.onStart()
        engine.onUiVisibility(true)
    }

    override fun onStop() {
        if (!isChangingConfigurations) engine.onUiVisibility(false)
        super.onStop()
    }

    override fun onDestroy() {
        if (!isChangingConfigurations) engine.onUiDestroyed()
        super.onDestroy()
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    var camera by remember { mutableStateOf(granted(Manifest.permission.CAMERA)) }
    var mic by remember { mutableStateOf(granted(Manifest.permission.RECORD_AUDIO)) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        camera = granted(Manifest.permission.CAMERA)
        mic = granted(Manifest.permission.RECORD_AUDIO)
    }
    // Si el usuario concede el permiso desde Ajustes, al volver se actualiza solo.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        camera = granted(Manifest.permission.CAMERA)
        mic = granted(Manifest.permission.RECORD_AUDIO)
    }
    val request = {
        // Las notificaciones permiten detener la grabación desde la pantalla de bloqueo.
        val permissions = if (Build.VERSION.SDK_INT >= 33) {
            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        }
        launcher.launch(permissions)
    }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("stampcam", Context.MODE_PRIVATE)
        val askNotifications = Build.VERSION.SDK_INT >= 33 &&
            !granted(Manifest.permission.POST_NOTIFICATIONS) &&
            !prefs.getBoolean("asked_notifications", false)
        if (!camera || askNotifications) {
            prefs.edit().putBoolean("asked_notifications", true).apply()
            request()
        }
    }

    if (camera) {
        val vm: CameraViewModel = viewModel()
        CameraScreen(vm, mic)
    } else {
        PermissionScreen(
            onRequest = { request() },
            onSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                context.startActivity(intent)
            }
        )
    }
}

@Composable
private fun PermissionScreen(onRequest: () -> Unit, onSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AppColors.Bg).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(96.dp).clip(CircleShape).background(AppColors.SurfaceHi),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.PhotoCamera, null, tint = AppColors.Accent, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(28.dp))
        Text("Necesito tu cámara", color = AppColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(
            "StampCam usa la cámara para tomar fotos y grabar video con la fecha y la hora incrustadas. " +
                "El micrófono solo se usa para el audio de tus videos.",
            color = AppColors.TextDim, fontSize = 15.sp, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onRequest,
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Accent, contentColor = AppColors.OnAccent)
        ) {
            Text("Conceder permiso", fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = onSettings) {
            Text("Abrir ajustes", color = AppColors.TextDim)
        }
    }
}
