package com.stampcam.app

import android.app.Application
import com.stampcam.app.camera.CameraEngine
import com.stampcam.app.stamp.LogoStore
import com.stampcam.app.stamp.StampFonts

class StampCamApp : Application() {
    /** Única cámara de la app: sigue viva mientras graba aunque la pantalla se apague. */
    val engine: CameraEngine by lazy { CameraEngine(this) }

    override fun onCreate() {
        super.onCreate()
        StampFonts.init(this)
        LogoStore.seedBundled(this)
    }
}
