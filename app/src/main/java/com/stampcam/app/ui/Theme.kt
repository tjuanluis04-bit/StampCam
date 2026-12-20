package com.stampcam.app.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    val Bg = Color(0xFF0B0C0F)
    val Surface = Color(0xFF15171C)
    val SurfaceHi = Color(0xFF21242C)
    val Line = Color(0x26FFFFFF)
    val Text = Color(0xFFF2F3F5)
    val TextDim = Color(0xFF9AA0AB)
    val Accent = Color(0xFFFF8A1F)
    val OnAccent = Color(0xFF1A0E00)
    val Rec = Color(0xFFFF3B30)
    val Scrim = Color(0x66000000)
}

@Composable
fun StampCamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = AppColors.Accent,
            onPrimary = AppColors.OnAccent,
            background = AppColors.Bg,
            onBackground = AppColors.Text,
            surface = AppColors.Surface,
            onSurface = AppColors.Text,
            surfaceVariant = AppColors.SurfaceHi,
            onSurfaceVariant = AppColors.TextDim,
            outline = AppColors.Line
        ),
        content = content
    )
}

/** Busca la Activity real detrás de cualquier ContextWrapper. */
fun Context.findActivity(): ComponentActivity {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is ComponentActivity) return c
        c = c.baseContext
    }
    error("No se encontró la Activity")
}
