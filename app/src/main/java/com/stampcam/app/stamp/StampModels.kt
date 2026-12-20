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
    val assetPath: String = ""
)

data class StampGradient(val id: String, val label: String, val colors: IntArray)

data class StampSettings(
    val enabled: Boolean = true,
    val grid: Boolean = false,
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
    val glow: Boolean = false
) {
    fun toJson(): String = JSONObject().apply {
        put("enabled", enabled)
        put("grid", grid)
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
                    glow = o.optBoolean("glow", d.glow)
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
        StampFont("sans_light", "Ligera", family = "sans-serif-light"),
        StampFont("sans_thin", "Fina", family = "sans-serif-thin"),
        StampFont("sans_italic", "Cursiva", family = "sans-serif", style = Typeface.ITALIC),
        StampFont("cond", "Condensada", family = "sans-serif-condensed"),
        StampFont("cond_bold", "Compacta", family = "sans-serif-condensed", style = Typeface.BOLD),
        StampFont("smallcaps", "Versalitas", family = "sans-serif-smallcaps"),
        StampFont("serif", "Serif", family = "serif"),
        StampFont("serif_bold", "Serif Bold", family = "serif", style = Typeface.BOLD),
        StampFont("serif_italic", "Elegante", family = "serif", style = Typeface.ITALIC),
        StampFont("serif_bi", "Gala", family = "serif", style = Typeface.BOLD_ITALIC),
        StampFont("mono", "Mono", family = "monospace"),
        StampFont("mono_bold", "Terminal", family = "monospace", style = Typeface.BOLD),
        StampFont("typewriter", "Máquina", family = "serif-monospace"),
        StampFont("casual", "Casual", family = "casual"),
        StampFont("cursive", "Manuscrita", family = "cursive"),
        StampFont("cursive_bold", "Trazo", family = "cursive", style = Typeface.BOLD),
        StampFont("seg7", "Digital", kind = FontKind.SEGMENT, slant = 0.14f),
        StampFont("lcd", "LCD", kind = FontKind.SEGMENT, ghost = true)
    )

    /** Fuentes del sistema + las que haya en assets/fonts (.ttf/.otf). */
    @Volatile
    var all: List<StampFont> = builtIn
        private set

    private val cache = ConcurrentHashMap<String, Typeface>()

    /** Escanea assets/fonts y agrega cada archivo como una tipografía más. */
    fun init(context: Context) {
        val extra: List<StampFont> = try {
            (context.assets.list("fonts") ?: emptyArray<String>())
                .filter { it.endsWith(".ttf", true) || it.endsWith(".otf", true) }
                .sorted()
                .map { file ->
                    StampFont(
                        id = "asset:$file",
                        label = prettify(file.substringBeforeLast('.')),
                        kind = FontKind.ASSET,
                        assetPath = "fonts/$file"
                    )
                }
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
                    Typeface.createFromAsset(context.assets, font.assetPath)
                } catch (e: Exception) {
                    Typeface.DEFAULT
                }
            } else {
                Typeface.create(font.family, font.style)
            }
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
    private fun c(hex: Long): Int = (0xFF000000L or hex).toInt()

    val all: List<StampPreset> = listOf(
        StampPreset("classic", "Clásico") {
            it.copy(
                presetId = "classic", fontId = "sans_medium", color = -1, gradientId = "", opacity = 1f,
                sizePercent = 3.6f, dateFormat = DateFormatOption.DMY, timeFormat = TimeFormatOption.H24_SEC,
                twoLines = false, uppercase = false, background = StampBackground.NONE,
                shadow = true, outline = false, glow = false
            )
        },
        StampPreset("film90", "Cámara 90") {
            it.copy(
                presetId = "film90", fontId = "seg7", color = c(0xFF8A1F), gradientId = "", opacity = 1f,
                sizePercent = 4.2f, dateFormat = DateFormatOption.FILM, timeFormat = TimeFormatOption.H24,
                twoLines = false, uppercase = false, background = StampBackground.NONE,
                shadow = false, outline = false, glow = true
            )
        },
        StampPreset("lcd", "LCD verde") {
            it.copy(
                presetId = "lcd", fontId = "lcd", color = c(0xB6FF6B), gradientId = "", opacity = 1f,
                sizePercent = 4f, dateFormat = DateFormatOption.DMY, timeFormat = TimeFormatOption.H24_SEC,
                twoLines = true, uppercase = false, background = StampBackground.SOFT_DARK,
                shadow = false, outline = false, glow = true
            )
        },
        StampPreset("neon", "Neón") {
            it.copy(
                presetId = "neon", fontId = "mono_bold", color = c(0x00F0FF), gradientId = "neon", opacity = 1f,
                sizePercent = 3.8f, dateFormat = DateFormatOption.YMD, timeFormat = TimeFormatOption.H24_SEC,
                twoLines = true, uppercase = false, background = StampBackground.NONE,
                shadow = false, outline = false, glow = true
            )
        },
        StampPreset("vhs", "Retro VHS") {
            it.copy(
                presetId = "vhs", fontId = "mono_bold", color = -1, gradientId = "", opacity = 1f,
                sizePercent = 3.8f, dateFormat = DateFormatOption.SHORT, timeFormat = TimeFormatOption.H12,
                twoLines = true, uppercase = true, background = StampBackground.NONE,
                shadow = false, outline = true, glow = false
            )
        },
        StampPreset("typewriter", "Máquina") {
            it.copy(
                presetId = "typewriter", fontId = "typewriter", color = c(0x1A1A1A), gradientId = "", opacity = 1f,
                sizePercent = 3.4f, dateFormat = DateFormatOption.LONG, timeFormat = TimeFormatOption.H24,
                twoLines = true, uppercase = false, background = StampBackground.SOFT_LIGHT,
                shadow = false, outline = false, glow = false
            )
        },
        StampPreset("elegant", "Elegante") {
            it.copy(
                presetId = "elegant", fontId = "serif_italic", color = c(0xFFD27A), gradientId = "gold", opacity = 1f,
                sizePercent = 4f, dateFormat = DateFormatOption.LONG, timeFormat = TimeFormatOption.H24,
                twoLines = true, uppercase = false, background = StampBackground.NONE,
                shadow = true, outline = false, glow = false
            )
        },
        StampPreset("minimal", "Mínimo") {
            it.copy(
                presetId = "minimal", fontId = "sans_light", color = -1, gradientId = "", opacity = 0.92f,
                sizePercent = 3f, dateFormat = DateFormatOption.YMD, timeFormat = TimeFormatOption.H24,
                twoLines = false, uppercase = false, background = StampBackground.NONE,
                shadow = true, outline = false, glow = false
            )
        },
        StampPreset("comic", "Cómic") {
            it.copy(
                presetId = "comic", fontId = "casual", color = c(0xFFE600), gradientId = "", opacity = 1f,
                sizePercent = 4.4f, dateFormat = DateFormatOption.SHORT, timeFormat = TimeFormatOption.H24,
                twoLines = true, uppercase = true, background = StampBackground.NONE,
                shadow = false, outline = true, glow = false
            )
        },
        StampPreset("military", "Militar") {
            it.copy(
                presetId = "military", fontId = "mono_bold", color = c(0x7CFF4D), gradientId = "", opacity = 1f,
                sizePercent = 3.4f, dateFormat = DateFormatOption.DOTS, timeFormat = TimeFormatOption.H24_SEC,
                twoLines = false, uppercase = false, background = StampBackground.SOFT_DARK,
                shadow = false, outline = false, glow = false
            )
        },
        StampPreset("sunset", "Atardecer") {
            it.copy(
                presetId = "sunset", fontId = "sans_black", color = c(0xFF8A1F), gradientId = "sunset", opacity = 1f,
                sizePercent = 4f, dateFormat = DateFormatOption.SHORT, timeFormat = TimeFormatOption.H24,
                twoLines = true, uppercase = true, background = StampBackground.NONE,
                shadow = true, outline = false, glow = false
            )
        },
        StampPreset("label", "Etiqueta") {
            it.copy(
                presetId = "label", fontId = "cond_bold", color = c(0xFF8A1F), gradientId = "", opacity = 1f,
                sizePercent = 3.8f, dateFormat = DateFormatOption.DMY, timeFormat = TimeFormatOption.H24,
                twoLines = false, uppercase = true, background = StampBackground.SOLID,
                shadow = false, outline = false, glow = false
            )
        }
    )

    fun byId(id: String): StampPreset? = all.firstOrNull { it.id == id }
}
