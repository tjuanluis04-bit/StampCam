package com.stampcam.app.stamp

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Dibuja el sello (fecha/hora) en cualquier Canvas: fotos (Bitmap), video (OverlayEffect)
 * y vista previa (Compose). Reutiliza Paint internos: usa una instancia por hilo.
 */
class StampRenderer(private val context: Context) {

    private class Block(
        val lines: List<String>,
        val widths: FloatArray,
        val heights: FloatArray,
        val scales: FloatArray,
        val width: Float,
        val height: Float,
        val textSize: Float,
        val gap: Float
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fallback = Paint(Paint.ANTI_ALIAS_FLAG)
    private val platePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()
    private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val logoRect = RectF()
    private val stampBounds = RectF()
    private val monoBold: Typeface = Typeface.create("monospace", Typeface.BOLD)

    private var cachedSig = ""
    private var cachedSecond = Long.MIN_VALUE
    private var cachedLines: List<String> = emptyList()

    // ---------------------------------------------------------------- texto

    /** Líneas de texto del sello para el instante dado (se cachean por segundo). */
    fun linesFor(s: StampSettings, nowMillis: Long): List<String> {
        val sig = "${s.showDate}${s.showTime}${s.dateFormat}${s.timeFormat}${s.twoLines}${s.uppercase}${s.customText}"
        val second = nowMillis / 1000L
        if (second == cachedSecond && sig == cachedSig) return cachedLines
        val locale = Locale.getDefault()
        val date = Date(nowMillis)
        val d = if (s.showDate) SimpleDateFormat(s.dateFormat.pattern, locale).format(date) else null
        val t = if (s.showTime) SimpleDateFormat(s.timeFormat.pattern, locale).format(date) else null
        val out = ArrayList<String>(3)
        if (d != null && t != null) {
            if (s.twoLines) {
                out.add(d)
                out.add(t)
            } else {
                out.add("$d  $t")
            }
        } else if (d != null) {
            out.add(d)
        } else if (t != null) {
            out.add(t)
        }
        val extra = s.customText.trim()
        if (extra.isNotEmpty()) out.add(extra)
        val result: List<String> = if (s.uppercase) out.map { it.uppercase(locale) } else out
        cachedSig = sig
        cachedSecond = second
        cachedLines = result
        return result
    }

    private fun hasExtra(s: StampSettings, lines: List<String>): Boolean =
        s.customText.trim().isNotEmpty() && lines.size > 1

    // ------------------------------------------------------------ API pública

    /** Dibuja el sello y el logo (si hay) dentro de un encuadre de w x h píxeles. */
    fun draw(canvas: Canvas, s: StampSettings, w: Float, h: Float, nowMillis: Long) {
        val stamp = if (s.enabled) drawStamp(canvas, s, w, h, nowMillis) else null
        if (s.logoId.isNotEmpty()) drawLogo(canvas, s, w, h, stamp)
    }

    /** Dibuja la fecha/hora en la esquina elegida y devuelve el área que ocupa. */
    private fun drawStamp(canvas: Canvas, s: StampSettings, w: Float, h: Float, nowMillis: Long): RectF? {
        val lines = linesFor(s, nowMillis)
        if (lines.isEmpty()) return null
        val extra = hasExtra(s, lines)
        val base = min(w, h)
        var ts = base * s.sizePercent / 100f
        val margin = base * 0.035f
        var block = measure(s, lines, ts, extra)
        var pad = padFor(s, ts)
        val avail = w - 2f * margin
        if (avail > 0f && block.width + 2f * pad > avail) {
            ts *= avail / (block.width + 2f * pad)
            block = measure(s, lines, ts, extra)
            pad = padFor(s, ts)
        }
        val bw = block.width + 2f * pad
        val bh = block.height + 2f * pad
        val x = when (s.position.horizontal) {
            -1 -> margin
            0 -> (w - bw) / 2f
            else -> w - margin - bw
        }
        val y = if (s.position.vertical < 0) margin else h - margin - bh
        paintBlock(canvas, s, block, x, y, pad, s.position.horizontal)
        stampBounds.set(x, y, x + bw, y + bh)
        return stampBounds
    }

    /** Dibuja el logo; si comparte esquina con la fecha, se apila junto a ella sin taparla. */
    private fun drawLogo(canvas: Canvas, s: StampSettings, w: Float, h: Float, stamp: RectF?) {
        val logo = LogoStore.bitmap(context, s.logoId) ?: return
        val base = min(w, h)
        var lw = base * s.logoSize / 100f
        var lh = lw * logo.height / logo.width
        val maxH = h * 0.45f
        if (lh > maxH) {
            lw *= maxH / lh
            lh = maxH
        }
        val margin = base * 0.035f
        val pos = s.logoPosition
        val x = when (pos.horizontal) {
            -1 -> margin
            0 -> (w - lw) / 2f
            else -> w - margin - lw
        }
        var y = when (pos.vertical) {
            -1 -> margin
            0 -> (h - lh) / 2f
            else -> h - margin - lh
        }
        if (stamp != null && pos.horizontal == s.position.horizontal && pos.vertical == s.position.vertical) {
            val gap = base * 0.015f
            y = if (pos.vertical > 0) stamp.top - gap - lh else stamp.bottom + gap
        }
        val opacity = s.logoOpacity.coerceIn(0.05f, 1f)
        if (s.logoShadow) {
            val mask = LogoStore.shadowMask(context, s.logoId)
            if (mask != null) {
                logoPaint.color = Color.BLACK
                logoPaint.alpha = (255f * 0.14f * opacity).toInt()
                for (k in 1..3) {
                    val off = lw * 0.004f * k
                    logoRect.set(x + off, y + off, x + off + lw, y + off + lh)
                    canvas.drawBitmap(mask, null, logoRect, logoPaint)
                }
            }
        }
        logoPaint.color = Color.WHITE
        logoPaint.alpha = (255f * opacity).toInt()
        logoRect.set(x, y, x + lw, y + lh)
        canvas.drawBitmap(logo, null, logoRect, logoPaint)
    }

    /**
     * Dibuja el sello sobre un buffer de cámara que luego se recorta, gira (horario) y opcionalmente
     * se espeja, en ese orden (contrato de CameraX OverlayEffect.Frame). El sello queda derecho y
     * anclado a la esquina elegida del resultado final.
     * También sirve para la vista previa: recorte = vista completa y rotación = giro del teléfono.
     */
    fun drawOnFrame(
        canvas: Canvas, s: StampSettings,
        cropLeft: Float, cropTop: Float, cropW: Float, cropH: Float,
        rotation: Int, mirror: Boolean, nowMillis: Long
    ) {
        if (!s.enabled && s.logoId.isEmpty()) return
        val r = ((rotation % 360) + 360) % 360
        val upW = if (r == 90 || r == 270) cropH else cropW
        val upH = if (r == 90 || r == 270) cropW else cropH
        canvas.save()
        canvas.translate(cropLeft, cropTop)
        when (r) {
            90 -> {
                canvas.translate(0f, cropH)
                canvas.rotate(-90f)
            }
            180 -> {
                canvas.translate(cropW, cropH)
                canvas.rotate(180f)
            }
            270 -> {
                canvas.translate(cropW, 0f)
                canvas.rotate(90f)
            }
        }
        if (mirror) {
            canvas.translate(upW, 0f)
            canvas.scale(-1f, 1f)
        }
        draw(canvas, s, upW, upH, nowMillis)
        canvas.restore()
    }

    /** Dibuja líneas de muestra centradas y ajustadas a una caja (miniaturas de estilos). */
    fun drawFit(
        canvas: Canvas, s: StampSettings, lines: List<String>,
        cx: Float, cy: Float, maxW: Float, maxH: Float
    ) {
        if (lines.isEmpty() || maxW <= 0f || maxH <= 0f) return
        val extra = hasExtra(s, lines)
        var ts = maxH / (lines.size * 1.3f + 0.5f)
        var block = measure(s, lines, ts, extra)
        var pad = padFor(s, ts)
        val fit = min(maxW / (block.width + 2f * pad), maxH / (block.height + 2f * pad))
        if (fit < 1f) {
            ts *= fit
            block = measure(s, lines, ts, extra)
            pad = padFor(s, ts)
        }
        val bw = block.width + 2f * pad
        val bh = block.height + 2f * pad
        paintBlock(canvas, s, block, cx - bw / 2f, cy - bh / 2f, pad, 0)
    }

    // --------------------------------------------------------------- medición

    private fun padFor(s: StampSettings, ts: Float): Float =
        if (s.background != StampBackground.NONE) ts * 0.4f else 0f

    private fun configureText(p: Paint, font: StampFont, size: Float) {
        p.typeface = StampFonts.typeface(context, font)
        p.textSize = size
        p.letterSpacing = 0.02f
    }

    private fun measure(s: StampSettings, lines: List<String>, ts: Float, extra: Boolean): Block {
        val font = StampFonts.byId(s.fontId)
        val n = lines.size
        val widths = FloatArray(n)
        val heights = FloatArray(n)
        val scales = FloatArray(n)
        for (i in 0 until n) {
            val sc = if (extra && i == n - 1) 0.8f else 1f
            scales[i] = sc
            val size = ts * sc
            if (font.kind == FontKind.SEGMENT) {
                val dh = size * SEG_SCALE
                widths[i] = segWidth(lines[i], dh)
                heights[i] = dh
            } else {
                configureText(paint, font, size)
                widths[i] = paint.measureText(lines[i])
                val fm = paint.fontMetrics
                heights[i] = fm.descent - fm.ascent
            }
        }
        var w = 0f
        var h = 0f
        for (i in 0 until n) {
            w = max(w, widths[i])
            h += heights[i]
        }
        val gap = ts * 0.1f
        h += gap * (n - 1)
        return Block(lines, widths, heights, scales, w, h, ts, gap)
    }

    // ----------------------------------------------------------------- pintado

    private fun luminance(c: Int): Float =
        (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f

    private fun contrast(c: Int): Int = if (luminance(c) > 0.6f) 0xFF111111.toInt() else Color.WHITE

    private fun pass(style: Paint.Style, color: Int, alpha: Float, shader: Shader?, strokeWidth: Float) {
        paint.reset()
        paint.isAntiAlias = true
        paint.style = style
        paint.color = color
        paint.alpha = (255f * alpha).toInt().coerceIn(0, 255)
        paint.shader = shader
        if (style == Paint.Style.STROKE) {
            paint.strokeWidth = strokeWidth
            paint.strokeJoin = Paint.Join.ROUND
            paint.strokeCap = Paint.Cap.ROUND
        }
    }

    private fun paintBlock(
        canvas: Canvas, s: StampSettings, b: Block,
        x: Float, y: Float, pad: Float, hAlign: Int
    ) {
        val font = StampFonts.byId(s.fontId)
        val opacity = s.opacity.coerceIn(0.05f, 1f)
        val gradient = StampColors.gradientById(s.gradientId)
        val solid = s.background == StampBackground.SOLID
        val baseColor = if (gradient != null) gradient.colors[0] else s.color
        val textColor = if (solid) contrast(baseColor) else s.color
        val bw = b.width + pad * 2f
        val bh = b.height + pad * 2f
        val tx = x + pad
        val ty = y + pad
        val ts = b.textSize

        // 1) placa de fondo
        if (s.background != StampBackground.NONE) {
            platePaint.reset()
            platePaint.isAntiAlias = true
            platePaint.style = Paint.Style.FILL
            when (s.background) {
                StampBackground.SOFT_DARK -> {
                    platePaint.color = Color.BLACK
                    platePaint.alpha = (255f * 0.55f * opacity).toInt()
                }
                StampBackground.SOFT_LIGHT -> {
                    platePaint.color = Color.WHITE
                    platePaint.alpha = (255f * 0.78f * opacity).toInt()
                }
                else -> {
                    if (gradient != null) {
                        platePaint.shader = LinearGradient(x, y, x + bw, y + bh, gradient.colors, null, Shader.TileMode.CLAMP)
                    } else {
                        platePaint.color = baseColor
                    }
                    platePaint.alpha = (255f * opacity).toInt()
                }
            }
            val r = ts * 0.32f
            rect.set(x, y, x + bw, y + bh)
            canvas.drawRoundRect(rect, r, r, platePaint)
        }

        // 2) sombra
        if (s.shadow && !solid) {
            for (k in 1..3) {
                val off = ts * 0.04f * k
                pass(Paint.Style.FILL, Color.BLACK, 0.22f * opacity, null, 0f)
                drawLines(canvas, font, b, tx + off, ty + off, hAlign, false)
            }
        }

        // 3) resplandor (halo por capas, igual en preview, foto y video)
        if (s.glow) {
            val glowColor = if (solid) textColor else baseColor
            for (i in GLOW_W.indices) {
                pass(Paint.Style.STROKE, glowColor, GLOW_A[i] * opacity, null, ts * GLOW_W[i])
                drawLines(canvas, font, b, tx, ty, hAlign, false)
            }
        }

        // 4) contorno
        if (s.outline) {
            val oc = if (gradient != null && !solid) Color.BLACK else contrast(textColor)
            pass(Paint.Style.STROKE, oc, opacity, null, ts * 0.15f)
            drawLines(canvas, font, b, tx, ty, hAlign, false)
        }

        // 5) relleno (color o degradado)
        val shader: Shader? = if (gradient != null && !solid) {
            LinearGradient(tx, ty, tx + b.width, ty + b.height, gradient.colors, null, Shader.TileMode.CLAMP)
        } else {
            null
        }
        pass(Paint.Style.FILL, textColor, opacity, shader, 0f)
        drawLines(canvas, font, b, tx, ty, hAlign, true)
    }

    private fun drawLines(
        canvas: Canvas, font: StampFont, b: Block,
        ox: Float, oy: Float, hAlign: Int, main: Boolean
    ) {
        var top = oy
        for (i in b.lines.indices) {
            val lw = b.widths[i]
            val lx = ox + when (hAlign) {
                -1 -> 0f
                0 -> (b.width - lw) / 2f
                else -> b.width - lw
            }
            val size = b.textSize * b.scales[i]
            if (font.kind == FontKind.SEGMENT) {
                drawSegments(canvas, b.lines[i], lx, top + b.heights[i], size * SEG_SCALE, font, main)
            } else {
                configureText(paint, font, size)
                val fm = paint.fontMetrics
                canvas.drawText(b.lines[i], lx, top - fm.ascent, paint)
            }
            top += b.heights[i] + b.gap
        }
    }

    // ------------------------------------------------- fuente de 7 segmentos

    private fun segMask(c: Char): Int = when (c) {
        '0', 'O' -> 0x3F
        '1' -> 0x06
        '2', 'Z' -> 0x5B
        '3' -> 0x4F
        '4' -> 0x66
        '5', 'S' -> 0x6D
        '6' -> 0x7D
        '7' -> 0x07
        '8' -> 0x7F
        '9' -> 0x6F
        'A' -> 0x77
        'B' -> 0x7C
        'C' -> 0x39
        'D' -> 0x5E
        'E' -> 0x79
        'F' -> 0x71
        'G' -> 0x3D
        'H' -> 0x76
        'I' -> 0x30
        'J' -> 0x1E
        'L' -> 0x38
        'N' -> 0x54
        'P' -> 0x73
        'Q' -> 0x67
        'R' -> 0x50
        'T' -> 0x78
        'U', 'V' -> 0x3E
        'Y' -> 0x6E
        else -> -1
    }

    private fun isPunct(c: Char): Boolean =
        c == ':' || c == '.' || c == '-' || c == '/' || c == '\'' || c == '\u2019'

    private fun prepFallback(dh: Float) {
        fallback.typeface = monoBold
        fallback.textSize = dh / 0.72f
    }

    private fun cellWidth(c: Char, dw: Float, dh: Float): Float = when {
        segMask(c) >= 0 -> dw
        c == ':' || c == '.' -> dw * 0.42f
        c == '-' -> dw * 0.72f
        c == '/' -> dw * 0.62f
        c == '\'' || c == '\u2019' -> dw * 0.38f
        c == ' ' -> dw * 0.5f
        else -> {
            prepFallback(dh)
            fallback.measureText(c.toString())
        }
    }

    private fun segWidth(text: String, dh: Float): Float {
        val dw = dh * 0.56f
        val sp = dh * 0.16f
        var w = 0f
        for (i in text.indices) {
            w += cellWidth(text[i].uppercaseChar(), dw, dh)
            if (i < text.length - 1) w += sp
        }
        return w
    }

    private fun hexH(canvas: Canvas, xa: Float, xb: Float, yc: Float, t: Float) {
        val h = t / 2f
        path.reset()
        path.moveTo(xa, yc)
        path.lineTo(xa + h, yc - h)
        path.lineTo(xb - h, yc - h)
        path.lineTo(xb, yc)
        path.lineTo(xb - h, yc + h)
        path.lineTo(xa + h, yc + h)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun hexV(canvas: Canvas, xc: Float, ya: Float, yb: Float, t: Float) {
        val h = t / 2f
        path.reset()
        path.moveTo(xc, ya)
        path.lineTo(xc + h, ya + h)
        path.lineTo(xc + h, yb - h)
        path.lineTo(xc, yb)
        path.lineTo(xc - h, yb - h)
        path.lineTo(xc - h, ya + h)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawMask(canvas: Canvas, mask: Int, x0: Float, dw: Float, dh: Float, t: Float) {
        val g = t * 0.14f
        val h = t / 2f
        val l = x0
        val r = x0 + dw
        val top = -dh
        val mid = -dh / 2f
        if (mask and 1 != 0) hexH(canvas, l + h + g, r - h - g, top + h, t)
        if (mask and 2 != 0) hexV(canvas, r - h, top + h + g, mid - g, t)
        if (mask and 4 != 0) hexV(canvas, r - h, mid + g, -h - g, t)
        if (mask and 8 != 0) hexH(canvas, l + h + g, r - h - g, -h, t)
        if (mask and 16 != 0) hexV(canvas, l + h, mid + g, -h - g, t)
        if (mask and 32 != 0) hexV(canvas, l + h, top + h + g, mid - g, t)
        if (mask and 64 != 0) hexH(canvas, l + h + g, r - h - g, mid, t)
    }

    private fun dot(canvas: Canvas, cx: Float, cy: Float, t: Float) {
        canvas.drawRect(cx - t / 2f, cy - t / 2f, cx + t / 2f, cy + t / 2f, paint)
    }

    private fun drawPunct(canvas: Canvas, c: Char, x0: Float, w: Float, dh: Float, t: Float) {
        val cx = x0 + w / 2f
        when (c) {
            ':' -> {
                dot(canvas, cx, -dh * 0.7f, t)
                dot(canvas, cx, -dh * 0.3f, t)
            }
            '.' -> dot(canvas, cx, -t / 2f, t)
            '-' -> hexH(canvas, x0 + t * 0.2f, x0 + w - t * 0.2f, -dh / 2f, t)
            '/' -> {
                path.reset()
                path.moveTo(x0, 0f)
                path.lineTo(x0 + t * 1.1f, 0f)
                path.lineTo(x0 + w, -dh)
                path.lineTo(x0 + w - t * 1.1f, -dh)
                path.close()
                canvas.drawPath(path, paint)
            }
            else -> {
                path.reset()
                path.moveTo(cx - t * 0.1f, -dh)
                path.lineTo(cx + t * 0.7f, -dh)
                path.lineTo(cx + t * 0.2f, -dh * 0.62f)
                path.lineTo(cx - t * 0.6f, -dh * 0.62f)
                path.close()
                canvas.drawPath(path, paint)
            }
        }
    }

    private fun drawSegments(
        canvas: Canvas, text: String, left: Float, baseline: Float,
        dh: Float, font: StampFont, main: Boolean
    ) {
        val dw = dh * 0.56f
        val sp = dh * 0.16f
        val t = dh * 0.15f
        val baseAlpha = paint.alpha
        canvas.save()
        canvas.translate(left, baseline)
        if (font.slant != 0f) canvas.skew(-font.slant, 0f)
        var x = 0f
        for (raw in text) {
            val c = raw.uppercaseChar()
            val w = cellWidth(c, dw, dh)
            val mask = segMask(c)
            if (mask >= 0) {
                if (font.ghost && main) {
                    paint.alpha = (baseAlpha * 0.13f).toInt()
                    drawMask(canvas, 0x7F, x, dw, dh, t)
                    paint.alpha = baseAlpha
                }
                drawMask(canvas, mask, x, dw, dh, t)
            } else if (isPunct(c)) {
                drawPunct(canvas, c, x, w, dh, t)
            } else if (c != ' ') {
                fallback.set(paint)
                prepFallback(dh)
                canvas.drawText(c.toString(), x, 0f, fallback)
            }
            x += w + sp
        }
        canvas.restore()
    }

    companion object {
        private const val SEG_SCALE = 0.85f
        private val GLOW_W = floatArrayOf(0.55f, 0.34f, 0.18f)
        private val GLOW_A = floatArrayOf(0.10f, 0.16f, 0.26f)
    }
}
