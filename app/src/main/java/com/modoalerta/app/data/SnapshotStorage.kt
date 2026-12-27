package com.modoalerta.app.data

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

interface SnapshotStorage {
    fun readCache(): String?
    fun writeCache(raw: String)
    fun readBundled(): String?
}

class AndroidSnapshotStorage(private val context: Context) : SnapshotStorage {
    private val cacheFile = File(context.filesDir, CACHE_FILE_NAME)

    override fun readCache(): String? = runCatching {
        if (cacheFile.exists()) cacheFile.readText(Charsets.UTF_8) else null
    }.getOrNull()

    override fun writeCache(raw: String) {
        val tempFile = File(context.filesDir, "$CACHE_FILE_NAME.tmp")
        try {
            FileOutputStream(tempFile).use { output ->
                output.write(raw.toByteArray(Charsets.UTF_8))
                output.fd.sync()
            }
            try {
                Files.move(
                    tempFile.toPath(),
                    cacheFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: Exception) {
                Files.move(
                    tempFile.toPath(),
                    cacheFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
            }
        } catch (e: IOException) {
            tempFile.delete()
            throw e
        }
    }

    override fun readBundled(): String? = runCatching {
        context.assets.open(FALLBACK_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()

    private companion object {
        const val CACHE_FILE_NAME = "snapshot_cache.json"
        const val FALLBACK_ASSET = "fallback_snapshot.json"
    }
}
