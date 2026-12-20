package com.stampcam.app.camera

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.util.Size

data class LastMedia(val uri: Uri, val isVideo: Boolean, val thumb: Bitmap?)

/** Busca el último archivo guardado por StampCam (sin pedir permisos de almacenamiento). */
object MediaLoader {

    const val PHOTO_DIR = "Pictures/StampCam"
    const val VIDEO_DIR = "Movies/StampCam"

    fun latest(context: Context): LastMedia? {
        val img = newest(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, PHOTO_DIR)
        val vid = newest(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, VIDEO_DIR)
        if (img == null && vid == null) return null
        val useVideo = vid != null && (img == null || vid.second > img.second)
        return if (useVideo) fromUri(context, vid!!.first, true) else fromUri(context, img!!.first, false)
    }

    fun fromUri(context: Context, uri: Uri, isVideo: Boolean): LastMedia =
        LastMedia(uri, isVideo, thumbnail(context, uri))

    private fun newest(context: Context, base: Uri, dir: String): Pair<Uri, Long>? {
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        return try {
            context.contentResolver.query(
                base, projection, selection, arrayOf("$dir%"),
                "${MediaStore.MediaColumns.DATE_ADDED} DESC"
            )?.use { c ->
                if (c.moveToFirst()) ContentUris.withAppendedId(base, c.getLong(0)) to c.getLong(1) else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun thumbnail(context: Context, uri: Uri): Bitmap? =
        try {
            context.contentResolver.loadThumbnail(uri, Size(320, 320), null)
        } catch (e: Exception) {
            null
        }
}
