package com.jbrglobal.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StorageRepository(
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
) {
    /** Validates type + size, uploads to Firebase Storage and returns the download URL. */
    suspend fun uploadImage(context: Context, uri: Uri, folder: String): String {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: ""
        require(mime.startsWith("image/")) { "Please choose an image file" }

        var size = 0L
        var name = "image"
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (sizeIndex >= 0) size = cursor.getLong(sizeIndex)
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
            }
        }
        require(size <= MAX_IMAGE_BYTES) { "Image is too large (max 8 MB)" }

        val extension = name.substringAfterLast('.', "jpg").lowercase().take(4)
        val ref = storage.reference.child("$folder/${UUID.randomUUID()}.$extension")
        ref.putFile(uri).await()
        return ref.downloadUrl.await().toString()
    }

    suspend fun deleteImage(url: String) {
        runCatching { storage.getReferenceFromUrl(url).delete().await() }
    }

    companion object {
        const val MAX_IMAGE_BYTES = 8L * 1024 * 1024
    }
}
