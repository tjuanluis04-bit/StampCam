package com.stampcam.app.stamp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max

/** Logos PNG del usuario (guardados dentro de la app) con caché en memoria. */
object LogoStore {
    private const val DIR = "logos"
    private const val MAX_SIDE = 1600
    private val cache = ConcurrentHashMap<String, Bitmap>()
    private val masks = ConcurrentHashMap<String, Bitmap>()

    private fun dir(context: Context): File = File(context.filesDir, DIR).apply { mkdirs() }

    /** Nombres de los logos guardados, del más nuevo al más antiguo. */
    fun list(context: Context): List<String> =
        dir(context).listFiles()
            ?.filter { it.isFile && it.name.endsWith(".png", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { it.name }
            ?: emptyList()

    fun bitmap(context: Context, id: String): Bitmap? {
        if (id.isEmpty()) return null
        cache[id]?.let { return it }
        val file = File(dir(context), id)
        if (!file.isFile) return null
        val decoded = (try { decode(file.readBytes()) } catch (e: IOException) { null }) ?: return null
        cache[id] = decoded
        return decoded
    }

    /** Silueta del logo (solo su transparencia) para dibujar la sombra. */
    fun shadowMask(context: Context, id: String): Bitmap? {
        masks[id]?.let { return it }
        val mask = bitmap(context, id)?.extractAlpha() ?: return null
        masks[id] = mask
        return mask
    }

    /** Guarda un PNG elegido por el usuario, recortando sus bordes transparentes. Devuelve su id. */
    fun add(context: Context, uri: Uri): String {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("No se pudo leer el archivo")
        require(isPng(bytes)) { "Solo se admiten imágenes PNG" }
        val decoded = decode(bytes) ?: throw IOException("El PNG está dañado")
        val trimmed = trimTransparent(decoded)
        val name = uniqueName(context, displayName(context, uri))
        File(dir(context), name).outputStream().use { trimmed.compress(Bitmap.CompressFormat.PNG, 100, it) }
        cache[name] = trimmed
        return name
    }

    fun delete(context: Context, id: String) {
        File(dir(context), id).delete()
        cache.remove(id)
        masks.remove(id)
    }

    /** La primera vez copia los logos que vienen incluidos en la app (assets/logos). */
    fun seedBundled(context: Context) {
        val prefs = context.getSharedPreferences("stampcam", Context.MODE_PRIVATE)
        if (prefs.getBoolean("logos_seeded", false)) return
        try {
            context.assets.list(DIR)?.filter { it.endsWith(".png", ignoreCase = true) }?.forEach { name ->
                context.assets.open("$DIR/$name").use { input ->
                    File(dir(context), name).outputStream().use { input.copyTo(it) }
                }
            }
        } catch (e: IOException) {
            return
        }
        prefs.edit().putBoolean("logos_seeded", true).apply()
    }

    private fun isPng(bytes: ByteArray): Boolean {
        val signature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        return bytes.size > signature.size && signature.indices.all { bytes[it] == signature[it] }
    }

    private fun decode(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inScaled = false
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun trimTransparent(source: Bitmap): Bitmap {
        if (!source.hasAlpha()) return source
        val w = source.width
        val h = source.height
        val row = IntArray(w)
        var left = w
        var right = -1
        var top = -1
        var bottom = -1
        for (y in 0 until h) {
            source.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w) {
                if ((row[x] ushr 24) > 8) {
                    if (top < 0) top = y
                    bottom = y
                    if (x < left) left = x
                    if (x > right) right = x
                }
            }
        }
        if (top < 0) return source
        return Bitmap.createBitmap(source, left, top, right - left + 1, bottom - top + 1)
    }

    private fun displayName(context: Context, uri: Uri): String {
        val name = context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        return name ?: "logo.png"
    }

    private fun uniqueName(context: Context, original: String): String {
        val stem = original.substringBeforeLast('.')
            .replace(Regex("[^\\p{L}\\p{N} _-]"), "")
            .trim()
            .take(30)
            .ifEmpty { "logo" }
        var name = "$stem.png"
        var n = 2
        while (File(dir(context), name).exists()) name = "$stem ${n++}.png"
        return name
    }
}
