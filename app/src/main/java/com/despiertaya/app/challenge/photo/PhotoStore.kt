package com.despiertaya.app.challenge.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/**
 * Reference photos live only in app-private storage (never the gallery, never backed up).
 * File names are generated here; names read from the database are validated before use.
 */
class PhotoStore(context: Context) {
    private val dir = File(context.filesDir, "reference").apply { mkdirs() }

    fun save(bitmap: Bitmap): String {
        val name = "ref_${System.currentTimeMillis()}.jpg"
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return name
    }

    fun load(name: String?): Bitmap? = resolve(name)?.takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    fun exists(name: String?): Boolean = resolve(name)?.exists() == true

    fun delete(name: String?) {
        resolve(name)?.delete()
    }

    /** Deletes reference photos that no alarm uses any more. */
    fun deleteAllExcept(keep: Collection<String>) {
        dir.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
    }

    fun deleteAll() {
        dir.listFiles()?.forEach { it.delete() }
    }

    private fun resolve(name: String?): File? {
        if (name.isNullOrBlank() || !NAME.matches(name)) return null
        val file = File(dir, name).canonicalFile
        return file.takeIf { it.parentFile == dir.canonicalFile }
    }

    private companion object {
        val NAME = Regex("ref_\\d+\\.jpg")
    }
}
