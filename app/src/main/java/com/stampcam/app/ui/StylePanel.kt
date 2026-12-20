package com.stampcam.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stampcam.app.stamp.DateFormatOption
import com.stampcam.app.stamp.StampBackground
import com.stampcam.app.stamp.StampColors
import com.stampcam.app.stamp.StampFonts
import com.stampcam.app.stamp.StampGradient
import com.stampcam.app.stamp.StampPresets
import com.stampcam.app.stamp.TimeFormatOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val PanelContentHeight = 214.dp
/** Cabecera (52) + pestañas (52) del panel, sin contar la barra de navegación. */
val PanelChromeHeight = 104.dp

@Composable
fun StylePanel(vm: CameraViewModel, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(AppColors.Surface)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
    ) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Sello de fecha y hora",
                color = AppColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { vm.panelOpen = false }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Listo", color = AppColors.Accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
        LazyRow(
            Modifier.height(52.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(PanelTab.entries) { tab ->
                PillChip(tab.label, tab == vm.panelTab, { vm.panelTab = tab })
            }
        }
        Box(Modifier.fillMaxWidth().height(PanelContentHeight)) {
            when (vm.panelTab) {
                PanelTab.STYLES -> StylesTab(vm)
                PanelTab.FONT -> FontTab(vm)
                PanelTab.COLOR -> ColorTab(vm)
                PanelTab.POSITION -> PositionTab(vm)
                PanelTab.FORMAT -> FormatTab(vm)
                PanelTab.EFFECTS -> EffectsTab(vm)
            }
        }
    }
}

// ---------------------------------------------------------------- estilos

@Composable
private fun StylesTab(vm: CameraViewModel) {
    val s = vm.settings
    LazyRow(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(StampPresets.all) { preset ->
            val selected = s.presetId == preset.id
            Column(
                Modifier.width(132.dp).clickable { vm.applyPreset(preset) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StampSwatch(
                    preset.change(s),
                    Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) AppColors.Accent else AppColors.Line,
                            RoundedCornerShape(14.dp)
                        )
                )
                Text(
                    preset.label,
                    color = if (selected) AppColors.Accent else AppColors.Text,
                    fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

// ----------------------------------------------------------------- fuentes

@Composable
private fun FontTab(vm: CameraViewModel) {
    val s = vm.settings
    val tileColor = if (Color(s.color).luminance() < 0.18f) -1 else s.color
    LazyHorizontalGrid(
        rows = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(StampFonts.all) { font ->
            val selected = s.fontId == font.id
            val tile = s.copy(
                fontId = font.id, color = tileColor, uppercase = false,
                background = StampBackground.NONE, shadow = false, outline = false, glow = false
            )
            Box(
                Modifier
                    .width(122.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        if (selected) 2.dp else 1.dp,
                        if (selected) AppColors.Accent else AppColors.Line,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { vm.update { it.copy(fontId = font.id) } }
            ) {
                StampSwatch(tile, Modifier.fillMaxSize(), sample = "12:45:30", bottomReserve = 0.3f)
                Text(
                    font.label,
                    color = if (selected) AppColors.Accent else AppColors.TextDim,
                    fontSize = 11.sp, maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 6.dp)
                )
            }
        }
    }
}

// ------------------------------------------------------------------ colores

@Composable
private fun ColorTab(vm: CameraViewModel) {
    val s = vm.settings
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SectionLabel("Color")
        LazyHorizontalGrid(
            rows = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth().height(94.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(StampColors.solids) { argb ->
                val selected = s.gradientId.isEmpty() && s.color == argb
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            if (selected) 3.dp else 1.dp,
                            if (selected) AppColors.Accent else Color(0x33FFFFFF),
                            CircleShape
                        )
                        .clickable { vm.update { it.copy(color = argb, gradientId = "") } }
                )
            }
        }
        SectionLabel("Degradado")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(StampColors.gradients) { g ->
                GradientSwatch(g, s.gradientId == g.id) {
                    vm.update { it.copy(gradientId = if (it.gradientId == g.id) "" else g.id) }
                }
            }
        }
        SectionLabel("Opacidad")
        Slider(
            value = s.opacity,
            onValueChange = { v -> vm.update { it.copy(opacity = v) } },
            valueRange = 0.2f..1f,
            colors = sliderColors(),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun GradientSwatch(g: StampGradient, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(
            Modifier
                .width(64.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.horizontalGradient(g.colors.map { Color(it) }))
                .border(
                    if (selected) 3.dp else 1.dp,
                    if (selected) AppColors.Accent else Color(0x33FFFFFF),
                    RoundedCornerShape(10.dp)
                )
        )
        Text(
            g.label,
            color = if (selected) AppColors.Accent else AppColors.TextDim,
            fontSize = 10.sp, modifier = Modifier.padding(top = 3.dp)
        )
    }
}

// ----------------------------------------------------------------- posición

@Composable
private fun PositionTab(vm: CameraViewModel) {
    val s = vm.settings
    Row(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PositionPicker(
            s.position, { p -> vm.update { it.copy(position = p) } },
            Modifier.width(112.dp).fillMaxHeight()
        )
        Column(Modifier.weight(1f)) {
            Text("Tamaño", color = AppColors.TextDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
            Slider(
                value = s.sizePercent,
                onValueChange = { v -> vm.update { it.copy(sizePercent = v) } },
                valueRange = 2f..8f,
                colors = sliderColors()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip("Chico", s.sizePercent < 3f, { vm.update { it.copy(sizePercent = 2.6f) } })
                PillChip("Medio", s.sizePercent in 3f..4.4f, { vm.update { it.copy(sizePercent = 3.6f) } })
                PillChip("Grande", s.sizePercent > 4.4f, { vm.update { it.copy(sizePercent = 5.6f) } })
            }
            Text(
                "Toca una esquina del teléfono para mover el sello.",
                color = AppColors.TextDim, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

// ------------------------------------------------------------------ formato

@Composable
private fun FormatTab(vm: CameraViewModel) {
    val s = vm.settings
    val now = Date()
    val locale = Locale.getDefault()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SectionLabel("Mostrar")
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PillChip("Fecha", s.showDate, { vm.update { it.copy(showDate = !it.showDate) } }) }
            item { PillChip("Hora", s.showTime, { vm.update { it.copy(showTime = !it.showTime) } }) }
            item { PillChip("Dos líneas", s.twoLines, { vm.update { it.copy(twoLines = !it.twoLines) } }) }
            item { PillChip("MAYÚSCULAS", s.uppercase, { vm.update { it.copy(uppercase = !it.uppercase) } }) }
        }
        SectionLabel("Formato de fecha")
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DateFormatOption.entries) { f ->
                val text = try { SimpleDateFormat(f.pattern, locale).format(now) } catch (e: Exception) { f.pattern }
                PillChip(text, s.dateFormat == f, { vm.update { it.copy(dateFormat = f) } })
            }
        }
        SectionLabel("Formato de hora")
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(TimeFormatOption.entries) { f ->
                val text = try { SimpleDateFormat(f.pattern, locale).format(now) } catch (e: Exception) { f.pattern }
                PillChip(text, s.timeFormat == f, { vm.update { it.copy(timeFormat = f) } })
            }
        }
        SectionLabel("Texto extra (opcional)")
        OutlinedTextField(
            value = s.customText,
            onValueChange = { v -> vm.update { it.copy(customText = v.take(40)) } },
            singleLine = true,
            placeholder = { Text("Ej: Obra Norte · Turno 2", color = AppColors.TextDim, fontSize = 14.sp) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = AppColors.Text,
                unfocusedTextColor = AppColors.Text,
                focusedBorderColor = AppColors.Accent,
                unfocusedBorderColor = AppColors.Line,
                cursorColor = AppColors.Accent
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 12.dp)
        )
    }
}

// ------------------------------------------------------------------ efectos

@Composable
private fun EffectsTab(vm: CameraViewModel) {
    val s = vm.settings
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SectionLabel("Efectos")
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PillChip("Sombra", s.shadow, { vm.update { it.copy(shadow = !it.shadow) } }) }
            item { PillChip("Contorno", s.outline, { vm.update { it.copy(outline = !it.outline) } }) }
            item { PillChip("Resplandor", s.glow, { vm.update { it.copy(glow = !it.glow) } }) }
        }
        SectionLabel("Fondo del texto")
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StampBackground.entries) { b ->
                PillChip(b.label, s.background == b, { vm.update { it.copy(background = b) } })
            }
        }
        SectionLabel("Visor")
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PillChip("Cuadrícula", s.grid, { vm.update { it.copy(grid = !it.grid) } }) }
            item { PillChip("Sello activado", s.enabled, { vm.update { it.copy(enabled = !it.enabled) } }) }
        }
    }
}

@Composable
private fun sliderColors() = SliderDefaults.colors(
    thumbColor = AppColors.Accent,
    activeTrackColor = AppColors.Accent,
    inactiveTrackColor = AppColors.SurfaceHi
)
