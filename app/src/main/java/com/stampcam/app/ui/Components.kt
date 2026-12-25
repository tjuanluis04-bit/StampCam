package com.stampcam.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stampcam.app.stamp.LogoPosition
import com.stampcam.app.stamp.StampPosition
import com.stampcam.app.stamp.StampRenderer
import com.stampcam.app.stamp.StampSettings
import kotlinx.coroutines.delay

/** Botón circular (o píldora si lleva texto) para la barra superior y los controles. */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = Color.White,
    background: Color = AppColors.Scrim,
    iconRotation: Float = 0f,
    label: String? = null,
    enabled: Boolean = true
) {
    val shape = if (label == null) CircleShape else RoundedCornerShape(50)
    Box(
        modifier
            .then(if (label == null) Modifier.size(size) else Modifier.padding(0.dp))
            .clip(shape)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.padding(
                horizontal = if (label == null) 0.dp else 12.dp,
                vertical = if (label == null) 0.dp else 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, description, tint = tint, modifier = Modifier.size(22.dp).rotate(iconRotation))
            if (label != null) {
                Text(label, color = tint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Chip tipo píldora seleccionable. */
@Composable
fun PillChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) AppColors.Accent else AppColors.SurfaceHi)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) AppColors.OnAccent else AppColors.Text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        color = AppColors.TextDim,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp)
    )
}

/**
 * Miniatura que dibuja el sello real (misma función que usan la foto y el video) sobre un
 * fondo oscuro. Con [sample] muestra un texto fijo; sin él, la fecha y hora actuales.
 */
@Composable
fun StampSwatch(
    settings: StampSettings,
    modifier: Modifier = Modifier,
    sample: String? = null,
    bottomReserve: Float = 0f
) {
    val context = LocalContext.current
    val renderer = remember { StampRenderer(context) }
    Canvas(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF454B59), Color(0xFF1A1D24))))
    ) {
        drawIntoCanvas { c ->
            val lines = if (sample != null) {
                listOf(if (settings.uppercase) sample.uppercase() else sample)
            } else {
                renderer.linesFor(settings, System.currentTimeMillis())
            }
            val usable = size.height * (1f - bottomReserve)
            renderer.drawFit(
                c.nativeCanvas, settings, lines,
                size.width / 2f, usable / 2f, size.width * 0.86f, usable * 0.78f
            )
        }
    }
}

/** Mini teléfono con 6 zonas para elegir la esquina del sello. */
@Composable
fun PositionPicker(selected: StampPosition, onSelect: (StampPosition) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Canvas(
        modifier
            .clip(shape)
            .background(AppColors.SurfaceHi)
            .border(1.5.dp, AppColors.Line, shape)
            .pointerInput(Unit) {
                detectTapGestures { o ->
                    val col = (o.x / (size.width / 3f)).toInt().coerceIn(0, 2)
                    val row = (o.y / (size.height / 2f)).toInt().coerceIn(0, 1)
                    val hit = StampPosition.entries.first {
                        it.horizontal == col - 1 && (it.vertical < 0) == (row == 0)
                    }
                    onSelect(hit)
                }
            }
    ) {
        val cw = size.width / 3f
        val ch = size.height / 2f
        val inset = 7.dp.toPx()
        for (p in StampPosition.entries) {
            val col = p.horizontal + 1
            val row = if (p.vertical < 0) 0 else 1
            if (p == selected) {
                drawRoundRect(
                    color = AppColors.Accent,
                    topLeft = Offset(col * cw + inset, row * ch + inset),
                    size = Size(cw - inset * 2f, ch - inset * 2f),
                    cornerRadius = CornerRadius(10.dp.toPx())
                )
            } else {
                drawCircle(Color(0x40FFFFFF), 4.dp.toPx(), Offset(col * cw + cw / 2f, row * ch + ch / 2f))
            }
        }
    }
}

/** Mini teléfono con 9 zonas para colocar el logo. */
@Composable
fun LogoPositionPicker(selected: LogoPosition, onSelect: (LogoPosition) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Canvas(
        modifier
            .clip(shape)
            .background(AppColors.SurfaceHi)
            .border(1.5.dp, AppColors.Line, shape)
            .pointerInput(Unit) {
                detectTapGestures { o ->
                    val col = (o.x / (size.width / 3f)).toInt().coerceIn(0, 2)
                    val row = (o.y / (size.height / 3f)).toInt().coerceIn(0, 2)
                    onSelect(LogoPosition.entries.first { it.horizontal == col - 1 && it.vertical == row - 1 })
                }
            }
    ) {
        val cw = size.width / 3f
        val ch = size.height / 3f
        val inset = 5.dp.toPx()
        for (p in LogoPosition.entries) {
            val col = p.horizontal + 1
            val row = p.vertical + 1
            if (p == selected) {
                drawRoundRect(
                    color = AppColors.Accent,
                    topLeft = Offset(col * cw + inset, row * ch + inset),
                    size = Size(cw - inset * 2f, ch - inset * 2f),
                    cornerRadius = CornerRadius(8.dp.toPx())
                )
            } else {
                drawCircle(Color(0x40FFFFFF), 3.dp.toPx(), Offset(col * cw + cw / 2f, row * ch + ch / 2f))
            }
        }
    }
}

/** Animación del giro de los iconos para que queden derechos al girar el teléfono. */
@Composable
fun rememberIconRotation(deviceDegrees: Int): Float {
    var target by remember { mutableLongStateOf(0L) }
    LaunchedEffect(deviceDegrees) {
        val wanted = (-deviceDegrees).toLong()
        var delta = (wanted - target) % 360L
        if (delta > 180L) delta -= 360L
        if (delta < -180L) delta += 360L
        target += delta
    }
    val animated = androidx.compose.animation.core.animateFloatAsState(
        targetValue = target.toFloat(),
        animationSpec = androidx.compose.animation.core.tween(260),
        label = "iconRotation"
    )
    return animated.value
}
