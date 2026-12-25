package com.stampcam.app.camera

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.MediaStore
import android.util.Size
import kotlin.math.max

data class LastMedia(val uri: Uri, val isVideo: Boolean, val thumb: Bitmap?)

data class MediaEntry(val uri: Uri, val isVideo: Boolean, val addedAt: Long)

/** Fotos y videos guardados por StampCam (sin pedir permisos de almacenamiento). */
object MediaLoader {

    const val PHOTO_DIR = "Pictures/StampCam"
    const val VIDEO_DIR = "Movies/StampCam"

    /** Todas las capturas, de la más reciente a la más antigua. */
    fun all(context: Context): List<MediaEntry> =
        (query(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, PHOTO_DIR, false) +
            query(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, VIDEO_DIR, true))
            .sortedByDescending { it.addedAt }

    fun latest(context: Context): LastMedia? =
        all(context).firstOrNull()?.let { fromUri(context, it.uri, it.isVideo) }

    fun fromUri(context: Context, uri: Uri, isVideo: Boolean): LastMedia =
        LastMedia(uri, isVideo, thumbnail(context, uri, 320))

    fun thumbnail(context: Context, uri: Uri, side: Int): Bitmap? =
        try {
            context.contentResolver.loadThumbnail(uri, Size(side, side), null)
        } catch (e: Exception) {
            null
        }

    /** Foto reducida a lo sumo a [maxSide] píxeles, respetando su orientación. */
    fun loadImage(context: Context, uri: Uri, maxSide: Int): Bitmap? =
        try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                var sample = 1
                while (max(info.size.width, info.size.height) / sample > maxSide) sample *= 2
                decoder.setTargetSampleSize(sample)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } catch (e: Exception) {
            null
        }

    fun delete(context: Context, uri: Uri): Boolean =
        try {
            context.contentResolver.delete(uri, null, null) > 0
        } catch (e: SecurityException) {
            false
        }

    private fun query(context: Context, base: Uri, dir: String, isVideo: Boolean): List<MediaEntry> {
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED)
        val found = ArrayList<MediaEntry>()
        try {
            context.contentResolver.query(
                base, projection, "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?", arrayOf("$dir%"), null
            )?.use { c ->
                while (c.moveToNext()) {
                    found.add(MediaEntry(ContentUris.withAppendedId(base, c.getLong(0)), isVideo, c.getLong(1)))
                }
            }
        } catch (e: Exception) {
            return emptyList()
        }
        return found
    }
}
