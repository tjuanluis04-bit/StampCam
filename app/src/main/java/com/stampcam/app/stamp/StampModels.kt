package com.stampcam.app.stamp

import android.content.Context
import android.graphics.Typeface
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/** Posición del sello dentro del encuadre. horizontal: -1 izq, 0 centro, 1 der. vertical: -1 arriba, 1 abajo. */
enum class StampPosition(val horizontal: Int, val vertical: Int) {
    TOP_START(-1, -1), TOP_CENTER(0, -1), TOP_END(1, -1),
    BOTTOM_START(-1, 1), BOTTOM_CENTER(0, 1), BOTTOM_END(1, 1)
}

/** Posición del logo: las 9 zonas del encuadre. */
enum class LogoPosition(val horizontal: Int, val vertical: Int) {
    TOP_START(-1, -1), TOP_CENTER(0, -1), TOP_END(1, -1),
    CENTER_START(-1, 0), CENTER(0, 0), CENTER_END(1, 0),
    BOTTOM_START(-1, 1), BOTTOM_CENTER(0, 1), BOTTOM_END(1, 1)
}

enum class DateFormatOption(val pattern: String) {
    DMY("dd/MM/yyyy"),
    MDY("MM/dd/yyyy"),
    YMD("yyyy-MM-dd"),
    DOTS("dd.MM.yy"),
    SHORT("d MMM yyyy"),
    WEEKDAY("EEE, d MMM yyyy"),
    LONG("EEEE, d MMMM yyyy"),
    FILM("''yy MM dd")
}

enum class TimeFormatOption(val pattern: String) {
    H24_SEC("HH:mm:ss"),
    H24("HH:mm"),
    H12_SEC("hh:mm:ss a"),
    H12("hh:mm a")
}

enum class StampBackground(val label: String) {
    NONE("Ninguno"), SOFT_DARK("Oscuro"), SOFT_LIGHT("Claro"), SOLID("Sólido")
}

enum class VideoQualityOption(val label: String) {
    HD("HD 720p"), FHD("Full HD"), UHD("4K")
}

enum class FontKind { SYSTEM, SEGMENT, ASSET }

data class StampFont(
    val id: String,
    val label: String,
    val kind: FontKind = FontKind.SYSTEM,
    val family: String = "sans-serif",
    val style: Int = Typeface.NORMAL,
    val ghost: Boolean = false,
    val slant: Float = 0f,
    val assetPath: String = "",
    val weight: Int = 0
)

data class StampGradient(val id: String, val label: String, val colors: IntArray)

data class StampSettings(
    val enabled: Boolean = true,
    val grid: Boolean = false,
    val sound: Boolean = true,
    val screenOffRecording: Boolean = true,
    val videoQuality: VideoQualityOption = VideoQualityOption.FHD,
    val presetId: String = "classic",
    val fontId: String = "sans_medium",
    val color: Int = -1, // blanco
    val gradientId: String = "",
    val opacity: Float = 1f,
    val position: StampPosition = StampPosition.BOTTOM_END,
    val sizePercent: Float = 3.6f,
    val showDate: Boolean = true,
    val showTime: Boolean = true,
    val dateFormat: DateFormatOption = DateFormatOption.DMY,
    val timeFormat: TimeFormatOption = TimeFormatOption.H24_SEC,
    val twoLines: Boolean = false,
    val uppercase: Boolean = false,
    val customText: String = "",
    val background: StampBackground = StampBackground.NONE,
    val shadow: Boolean = true,
    val outline: Boolean = false,
    val glow: Boolean = false,
    val logoId: String = "",
    val logoPosition: LogoPosition = LogoPosition.TOP_END,
    val logoSize: Float = 32f,
    val logoOpacity: Float = 1f,
    val logoShadow: Boolean = true
) {
    fun toJson(): String = JSONObject().apply {
        put("enabled", enabled)
        put("grid", grid)
        put("sound", sound)
        put("screenOffRecording", screenOffRecording)
        put("videoQuality", videoQuality.name)
        put("presetId", presetId)
        put("fontId", fontId)
        put("color", color)
        put("gradientId", gradientId)
        put("opacity", opacity.toDouble())
        put("position", position.name)
        put("sizePercent", sizePercent.toDouble())
        put("showDate", showDate)
        put("showTime", showTime)
        put("dateFormat", dateFormat.name)
        put("timeFormat", timeFormat.name)
        put("twoLines", twoLines)
        put("uppercase", uppercase)
        put("customText", customText)
        put("background", background.name)
        put("shadow", shadow)
        put("outline", outline)
        put("glow", glow)
        put("logoId", logoId)
        put("logoPosition", logoPosition.name)
        put("logoSize", logoSize.toDouble())
        put("logoOpacity", logoOpacity.toDouble())
        put("logoShadow", logoShadow)
    }.toString()

    companion object {
        fun fromJson(text: String?): StampSettings {
            val d = StampSettings()
            if (text.isNullOrBlank()) return d
            return try {
                val o = JSONObject(text)
                StampSettings(
                    enabled = o.optBoolean("enabled", d.enabled),
                    grid = o.optBoolean("grid", d.grid),
                    sound = o.optBoolean("sound", d.sound),
                    screenOffRecording = o.optBoolean("screenOffRecording", d.screenOffRecording),
                    videoQuality = enumOr(o.optString("videoQuality"), d.videoQuality),
                    presetId = o.optString("presetId", d.presetId),
                    fontId = o.optString("fontId", d.fontId),
                    color = o.optInt("color", d.color),
                    gradientId = o.optString("gradientId", d.gradientId),
                    opacity = o.optDouble("opacity", d.opacity.toDouble()).toFloat(),
                    position = enumOr(o.optString("position"), d.position),
                    sizePercent = o.optDouble("sizePercent", d.sizePercent.toDouble()).toFloat(),
                    showDate = o.optBoolean("showDate", d.showDate),
                    showTime = o.optBoolean("showTime", d.showTime),
                    dateFormat = enumOr(o.optString("dateFormat"), d.dateFormat),
                    timeFormat = enumOr(o.optString("timeFormat"), d.timeFormat),
                    twoLines = o.optBoolean("twoLines", d.twoLines),
                    uppercase = o.optBoolean("uppercase", d.uppercase),
                    customText = o.optString("customText", d.customText),
                    background = enumOr(o.optString("background"), d.background),
                    shadow = o.optBoolean("shadow", d.shadow),
                    outline = o.optBoolean("outline", d.outline),
                    glow = o.optBoolean("glow", d.glow),
                    logoId = o.optString("logoId", d.logoId),
                    logoPosition = enumOr(o.optString("logoPosition"), d.logoPosition),
                    logoSize = o.optDouble("logoSize", d.logoSize.toDouble()).toFloat(),
                    logoOpacity = o.optDouble("logoOpacity", d.logoOpacity.toDouble()).toFloat(),
                    logoShadow = o.optBoolean("logoShadow", d.logoShadow)
                )
            } catch (e: Exception) {
                d
            }
        }

        private inline fun <reified T : Enum<T>> enumOr(name: String, default: T): T =
            try {
                enumValueOf<T>(name)
            } catch (e: Exception) {
                default
            }
    }
}

object StampFonts {
    private val builtIn: List<StampFont> = listOf(
        StampFont("sans_medium", "Moderna", family = "sans-serif-medium"),
        StampFont("sans", "Clásica", family = "sans-serif"),
        StampFont("sans_bold", "Negrita", family = "sans-serif", style = Typeface.BOLD),
        StampFont("sans_black", "Black", family = "sans-serif-black"),
        StampFont("black_italic", "Impacto", family = "sans-serif-black", style = Typeface.ITALIC),
        StampFont("sans_light", "Ligera", family = "sans-serif-light"),
        StampFont("sans_italic", "Cursiva", family = "sans-serif", style = Typeface.ITALIC),
        StampFont("cond", "Condensada", family = "sans-serif-condensed"),
        StampFont("cond_bold", "Compacta", family = "sans-serif-condensed", style = Typeface.BOLD),
        StampFont("cond_bi", "Turbo", family = "sans-serif-condensed", style = Typeface.BOLD_ITALIC),
        StampFont("smallcaps", "Versalitas", family = "sans-serif-smallcaps"),
        StampFont("serif", "Serif", family = "serif"),
        StampFont("serif_bold", "Serif Bold", family = "serif", style = Typeface.BOLD),
        StampFont("serif_italic", "Elegante", family = "serif", style = Typeface.ITALIC),
        StampFont("serif_bi", "Gala", family = "serif", style = Typeface.BOLD_ITALIC),
        StampFont("mono", "Mono", family = "monospace"),
        StampFont("mono_bold", "Terminal", family = "monospace", style = Typeface.BOLD),
        StampFont("casual", "Casual", family = "casual"),
        StampFont("cursive", "Manuscrita", family = "cursive"),
        StampFont("cursive_bold", "Trazo", family = "cursive", style = Typeface.BOLD),
        StampFont("seg7", "Digital", kind = FontKind.SEGMENT, slant = 0.14f),
        StampFont("lcd", "LCD", kind = FontKind.SEGMENT, ghost = true)
    )

    /** Fuentes retiradas a pedido: se ignoran aunque el archivo siga en assets. */
    private val removed = setOf("bebas neue", "cutive mono", "major mono display", "monoton", "playfair display")

    /** Fuentes del sistema + las que haya en assets/fonts (.ttf/.otf). */
    @Volatile
    var all: List<StampFont> = builtIn
        private set

    private val cache = ConcurrentHashMap<String, Typeface>()

    /**
     * Escanea assets/fonts y agrega cada archivo como una tipografía más.
     * "Nombre@700.ttf" indica el grosor a usar en una fuente variable.
     */
    fun init(context: Context) {
        val extra: List<StampFont> = try {
            (context.assets.list("fonts") ?: emptyArray<String>())
                .filter { it.endsWith(".ttf", true) || it.endsWith(".otf", true) }
                .sorted()
                .map { file ->
                    val stem = file.substringBeforeLast('.')
                    val clean = stem.substringBefore('@')
                    StampFont(
                        id = "asset:$clean.${file.substringAfterLast('.')}",
                        label = prettify(clean),
                        kind = FontKind.ASSET,
                        assetPath = "fonts/$file",
                        weight = stem.substringAfter('@', "").toIntOrNull() ?: 0
                    )
                }
                .filter { it.label.lowercase() !in removed }
                .distinctBy { it.id }
        } catch (e: Exception) {
            emptyList()
        }
        all = builtIn + extra
    }

    private fun prettify(raw: String): String {
        var s = raw.replace(Regex("\\[.*?\\]"), "")
        s = s.replace('_', ' ').replace('-', ' ')
        s = s.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")
        s = s.replace(Regex("\\s*(Regular|Variable)\\s*$", RegexOption.IGNORE_CASE), "")
        return s.trim().ifEmpty { raw }
    }

    fun byId(id: String): StampFont = all.firstOrNull { it.id == id } ?: all[0]

    fun typeface(context: Context, font: StampFont): Typeface =
        cache.getOrPut(font.id) {
            if (font.kind == FontKind.ASSET) {
                try {
                    loadAsset(context, font)
                } catch (e: Exception) {
                    Typeface.DEFAULT
                }
            } else {
                Typeface.create(font.family, font.style)
            }
        }

    private fun loadAsset(context: Context, font: StampFont): Typeface {
        if (font.weight > 0) {
            val built: Typeface? = Typeface.Builder(context.assets, font.assetPath)
                .setFontVariationSettings("'wght' ${font.weight}")
                .build()
            if (built != null) return built
        }
        return Typeface.createFromAsset(context.assets, font.assetPath)
    }
}

object StampColors {
    private fun c(hex: Long): Int = (0xFF000000L or hex).toInt()

    val solids: List<Int> = listOf(
        c(0xFFFFFF), c(0xFFF3E0), c(0xFFF1B5), c(0xFFEB3B), c(0xFFC107), c(0xFF9800),
        c(0xFF8A1F), c(0xFF5722), c(0xF44336), c(0xD50000), c(0xFF4081), c(0xE91E63),
        c(0xFF00E5), c(0x9C27B0), c(0x673AB7), c(0x3F51B5), c(0x2196F3), c(0x03A9F4),
        c(0x00BCD4), c(0x00F0FF), c(0x009688), c(0x4CAF50), c(0x39FF14), c(0xB6FF6B),
        c(0xCDDC39), c(0xFFD6E0), c(0xC8E6FF), c(0xD5F5E3), c(0xE0E0E0), c(0x9E9E9E),
        c(0x424242), c(0x000000)
    )

    val gradients: List<StampGradient> = listOf(
        StampGradient("sunset", "Atardecer", intArrayOf(c(0xFFB347), c(0xFF5E62), c(0xC471ED))),
        StampGradient("neon", "Neón", intArrayOf(c(0x00F0FF), c(0xFF00E5))),
        StampGradient("ocean", "Océano", intArrayOf(c(0x00C6FF), c(0x0072FF))),
        StampGradient("fire", "Fuego", intArrayOf(c(0xFFE000), c(0xFF3D00))),
        StampGradient("forest", "Bosque", intArrayOf(c(0x11998E), c(0x38EF7D))),
        StampGradient("candy", "Dulce", intArrayOf(c(0xF093FB), c(0xF5576C))),
        StampGradient("gold", "Oro", intArrayOf(c(0xFFE259), c(0xFFA751))),
        StampGradient("ice", "Hielo", intArrayOf(c(0xE0F7FF), c(0x7FDBFF))),
        StampGradient("navidad", "Navidad", intArrayOf(c(0xFF1744), c(0xFFFFFF), c(0x00E676))),
        StampGradient("galaxia", "Galaxia", intArrayOf(c(0xD65BFF), c(0x21D4FD))),
        StampGradient("amor", "Amor", intArrayOf(c(0xFF5F6D), c(0xFFC371))),
        StampGradient("lima", "Lima", intArrayOf(c(0xD4FF59), c(0x00E5FF))),
        StampGradient(
            "rainbow", "Arcoíris",
            intArrayOf(c(0xFF0000), c(0xFFFF00), c(0x00FF00), c(0x00FFFF), c(0x0000FF), c(0xFF00FF))
        )
    )

    fun gradientById(id: String): StampGradient? =
        if (id.isEmpty()) null else gradients.firstOrNull { it.id == id }
}

data class StampPreset(val id: String, val label: String, val change: (StampSettings) -> StampSettings)

object StampPresets {
    private fun preset(
        id: String, label: String, font: String, color: Long, gradient: String = "", size: Float = 4f,
        date: DateFormatOption = DateFormatOption.DMY, time: TimeFormatOption = TimeFormatOption.H24,
        twoLines: Boolean = false, upper: Boolean = false, bg: StampBackground = StampBackground.NONE,
        shadow: Boolean = false, outline: Boolean = false, glow: Boolean = false, opacity: Float = 1f
    ) = StampPreset(id, label) {
        it.copy(
            presetId = id, fontId = font, color = (0xFF000000L or color).toInt(), gradientId = gradient,
            opacity = opacity, sizePercent = size, dateFormat = date, timeFormat = time, twoLines = twoLines,
            uppercase = upper, background = bg, shadow = shadow, outline = outline, glow = glow
        )
    }

    private fun asset(name: String) = "asset:$name.ttf"

    val all: List<StampPreset> = listOf(
        preset("classic", "Clásico", "sans_medium", 0xFFFFFF, size = 3.6f, time = TimeFormatOption.H24_SEC, shadow = true),
        preset("film90", "Cámara 90", "seg7", 0xFF8A1F, size = 4.2f, date = DateFormatOption.FILM, glow = true),
        preset("lcd", "LCD verde", "lcd", 0xB6FF6B, time = TimeFormatOption.H24_SEC, twoLines = true, bg = StampBackground.SOFT_DARK, glow = true),
        preset("neon", "Neón", "mono_bold", 0x00F0FF, "neon", 3.8f, DateFormatOption.YMD, TimeFormatOption.H24_SEC, twoLines = true, glow = true),
        preset("moderno", "Moderno", asset("Poppins ExtraBold"), 0xFFFFFF, date = DateFormatOption.SHORT, twoLines = true, shadow = true),
        preset("impacto", "Impacto", asset("Archivo Black"), 0xFFFFFF, size = 4.2f, upper = true, shadow = true),
        preset("fiesta", "Fiesta", asset("Lilita One"), 0xF093FB, "candy", 4.6f, DateFormatOption.SHORT, twoLines = true, upper = true, shadow = true, outline = true),
        preset("oro", "Oro", asset("Shrikhand"), 0xFFE259, "gold", 4.4f, DateFormatOption.LONG, TimeFormatOption.H12, twoLines = true, shadow = true),
        preset("cartel", "Cartel", asset("Titan One"), 0xFFEB3B, size = 4.6f, twoLines = true, shadow = true, outline = true),
        preset("tropical", "Tropical", asset("Luckiest Guy"), 0xFFB347, "sunset", 4.8f, DateFormatOption.SHORT, twoLines = true, outline = true),
        preset("oceano", "Océano", asset("Baloo"), 0x00C6FF, "ocean", 4.6f, DateFormatOption.SHORT, twoLines = true, shadow = true, outline = true),
        preset("burbuja", "Burbuja", asset("Fredoka"), 0xFFFFFF, date = DateFormatOption.WEEKDAY, twoLines = true, bg = StampBackground.SOFT_DARK),
        preset("hielo", "Hielo", asset("Titan One"), 0xE0F7FF, "ice", 4.2f, outline = true),
        preset("deportivo", "Deportivo", asset("Russo One"), 0xFFE000, "fire", 4.4f, time = TimeFormatOption.H24_SEC, upper = true, outline = true),
        preset("galaxia", "Galaxia", asset("Orbitron"), 0xD65BFF, "galaxia", 3.8f, DateFormatOption.YMD, TimeFormatOption.H24_SEC, twoLines = true, glow = true),
        preset("retro80", "Retro 80", asset("Bungee"), 0x00F0FF, "neon", 4f, twoLines = true, glow = true),
        preset("vhs", "Retro VHS", "mono_bold", 0xFFFFFF, size = 3.8f, date = DateFormatOption.SHORT, time = TimeFormatOption.H12, twoLines = true, upper = true, outline = true),
        preset("vineta", "Viñeta", asset("Bangers"), 0xFFFFFF, size = 5f, date = DateFormatOption.SHORT, twoLines = true, upper = true, outline = true),
        preset("comic", "Cómic", "casual", 0xFFE600, size = 4.4f, date = DateFormatOption.SHORT, twoLines = true, upper = true, outline = true),
        preset("gordito", "Gordito", asset("Chango"), 0xD4FF59, "lima", 4f, shadow = true, outline = true),
        preset("selfie", "Selfie", asset("Pacifico"), 0xFF4081, size = 4.2f, date = DateFormatOption.SHORT, time = TimeFormatOption.H12, shadow = true),
        preset("amor", "Amor", asset("Dancing Script"), 0xFF5F6D, "amor", 5f, DateFormatOption.LONG, twoLines = true, shadow = true, outline = true),
        preset("elegant", "Elegante", "serif_italic", 0xFFD27A, "gold", date = DateFormatOption.LONG, twoLines = true, shadow = true),
        preset("navidad", "Navidad", asset("Lobster"), 0xFF1744, "navidad", 4.8f, DateFormatOption.LONG, twoLines = true, shadow = true, outline = true),
        preset("grafiti", "Grafiti", asset("Permanent Marker"), 0x39FF14, size = 4.4f, twoLines = true, outline = true),
        preset("terror", "Terror", asset("Creepster"), 0xFF9800, size = 5f, twoLines = true, glow = true),
        preset("pixel", "Pixel", asset("Press Start 2P"), 0x39FF14, size = 2.6f, twoLines = true, bg = StampBackground.SOFT_DARK),
        preset("cine", "Cine", asset("Anton"), 0xFFFFFF, size = 4.2f, date = DateFormatOption.DOTS, upper = true, bg = StampBackground.SOFT_DARK),
        preset("noticiero", "Noticiero", asset("Kanit Bold"), 0xD50000, size = 3.6f, time = TimeFormatOption.H24_SEC, upper = true, bg = StampBackground.SOLID),
        preset("naranja", "Naranja", asset("Paytone One"), 0xFF8A1F, size = 3.8f, bg = StampBackground.SOLID),
        preset("periodico", "Periódico", asset("Alfa Slab One"), 0x1A1A1A, size = 3.4f, date = DateFormatOption.LONG, twoLines = true, bg = StampBackground.SOFT_LIGHT),
        preset("sunset", "Atardecer", "sans_black", 0xFF8A1F, "sunset", date = DateFormatOption.SHORT, twoLines = true, upper = true, shadow = true),
        preset("label", "Etiqueta", "cond_bold", 0xFF8A1F, size = 3.8f, upper = true, bg = StampBackground.SOLID),
        preset("military", "Militar", "mono_bold", 0x7CFF4D, size = 3.4f, date = DateFormatOption.DOTS, time = TimeFormatOption.H24_SEC, bg = StampBackground.SOFT_DARK),
        preset("minimal", "Mínimo", "sans_light", 0xFFFFFF, size = 3f, date = DateFormatOption.YMD, shadow = true, opacity = 0.92f)
    )

    fun byId(id: String): StampPreset? = all.firstOrNull { it.id == id }
}
