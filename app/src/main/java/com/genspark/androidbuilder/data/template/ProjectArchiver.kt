package com.genspark.androidbuilder.data.template

import android.content.Context
import com.genspark.androidbuilder.domain.model.ProgressEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes generated project files into a single ZIP archive that can be shared
 * via the system share sheet or imported into Android Studio.
 */
object ProjectArchiver {

    /**
     * Writes the given [files] to a fresh ZIP under [Context.getCacheDir]/exports.
     * Returns the absolute path of the produced archive and emits [ProgressEvent]
     * values as the archive is written.
     */
    fun archive(
        context: Context,
        archiveName: String,
        files: List<AndroidProjectBuilder.GeneratedFile>,
    ): Flow<Pair<ProgressEvent, File?>> = flow {
        val outFile = File(context.cacheDir, "exports/$archiveName.zip").apply {
            parentFile?.mkdirs()
        }
        val totalRaw = files.sumOf { it.bytes.size + it.path.length }.coerceAtLeast(1L)
        var written: Long = 0
        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            for (file in files) {
                val entry = ZipEntry(file.path.replace('\\', '/'))
                zip.putNextEntry(entry)
                val chunkSize = 64 * 1024
                val src = file.bytes
                var offset = 0
                while (offset < src.size) {
                    val toWrite = minOf(chunkSize, src.size - offset)
                    zip.write(src, offset, toWrite)
                    offset += toWrite
                    written += toWrite
                    emit(ProgressEvent(written, totalRaw).let { it to null })
                }
                zip.closeEntry()
            }
        }
        emit(ProgressEvent(1, 1) to outFile)
    }.flowOn(Dispatchers.IO)
}
