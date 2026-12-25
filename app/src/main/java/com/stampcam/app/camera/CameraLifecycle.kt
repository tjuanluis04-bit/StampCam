package com.stampcam.app.camera

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry

/**
 * Ciclo de vida propio de la cámara. Permite que siga encendida mientras graba aunque la
 * pantalla esté apagada (Activity detenida) y que se cierre cuando nada la necesita.
 */
class CameraLifecycle : LifecycleOwner {
    private val registry = LifecycleRegistry(this)

    override val lifecycle: Lifecycle
        get() = registry

    init {
        registry.currentState = Lifecycle.State.CREATED
    }

    fun activate(on: Boolean) {
        val target = if (on) Lifecycle.State.RESUMED else Lifecycle.State.CREATED
        if (registry.currentState != target) registry.currentState = target
    }
}
