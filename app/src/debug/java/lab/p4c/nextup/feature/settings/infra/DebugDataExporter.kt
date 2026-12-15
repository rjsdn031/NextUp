package lab.p4c.nextup.feature.settings.infra

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DebugDataExport(
    val uri: Uri,
    val fileName: String,
    val sizeBytes: Long,
)

@Singleton
class DebugDataExporter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun createExport(): DebugDataExport = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, EXPORT_DIR).apply { mkdirs() }
        cleanupOldExports(exportDir)

        val timestamp = LocalDateTime.now().format(FILE_TIMESTAMP)
        val outFile = File(exportDir, "nextup_debug_export_$timestamp.zip")

        ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zip ->
            addText(
                zip = zip,
                entryName = "manifest.txt",
                text = buildManifest(timestamp),
            )
            addDatabases(zip)
            addDirectory(zip, File(context.filesDir, "telemetry"), "files/telemetry")
            addDirectory(zip, File(context.cacheDir, "uploads"), "cache/uploads")
            addCacheFiles(zip)
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile,
        )

        DebugDataExport(
            uri = uri,
            fileName = outFile.name,
            sizeBytes = outFile.length(),
        )
    }

    private fun addDatabases(zip: ZipOutputStream) {
        val files = context.databaseList()
            .flatMap { dbName ->
                val db = context.getDatabasePath(dbName)
                listOf(
                    db,
                    File(db.parentFile, "$dbName-wal"),
                    File(db.parentFile, "$dbName-shm"),
                    File(db.parentFile, "$dbName-journal"),
                )
            }
            .distinctBy { it.absolutePath }

        files.forEach { file ->
            addFile(zip, file, "databases/${file.name}")
        }
    }

    private fun addCacheFiles(zip: ZipOutputStream) {
        context.cacheDir.listFiles()
            ?.filter { file ->
                val dataFileName = file.name.removeSuffix(".gz")
                file.isFile &&
                    (dataFileName.endsWith(".jsonl") || dataFileName.endsWith(".ndjson"))
            }
            ?.forEach { file ->
                addFile(zip, file, "cache/${file.name}")
            }
    }

    private fun addDirectory(zip: ZipOutputStream, dir: File, entryPrefix: String) {
        if (!dir.isDirectory) return

        dir.walkTopDown()
            .filter { it.isFile }
            .forEach { file ->
                val relativePath = file.relativeTo(dir).invariantSeparatorsPath
                addFile(zip, file, "$entryPrefix/$relativePath")
            }
    }

    private fun addFile(zip: ZipOutputStream, file: File, entryName: String) {
        if (!file.isFile || !file.canRead()) return

        zip.putNextEntry(ZipEntry(entryName))
        BufferedInputStream(FileInputStream(file)).use { input ->
            input.copyTo(zip)
        }
        zip.closeEntry()
    }

    private fun addText(zip: ZipOutputStream, entryName: String, text: String) {
        zip.putNextEntry(ZipEntry(entryName))
        zip.write(text.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildManifest(timestamp: String): String {
        val databaseNames = context.databaseList().sorted().joinToString()
        val telemetryFiles = File(context.filesDir, "telemetry")
            .listFiles()
            ?.count { it.isFile }
            ?: 0
        val uploadCacheFiles = File(context.cacheDir, "uploads")
            .walkTopDown()
            .count { it.isFile }

        return buildString {
            appendLine("NextUp debug data export")
            appendLine("generatedAtLocal=$timestamp")
            appendLine("packageName=${context.packageName}")
            appendLine("databases=$databaseNames")
            appendLine("telemetryFileCount=$telemetryFiles")
            appendLine("uploadCacheFileCount=$uploadCacheFiles")
            appendLine()
            appendLine("Contents:")
            appendLine("- databases/: Room database files plus WAL/SHM/journal companions")
            appendLine("- files/telemetry/: locally retained telemetry JSONL files")
            appendLine("- cache/uploads/: pending upload package files, if present")
            appendLine("- cache/: JSONL/NDJSON upload artifacts (plain or compressed), if present")
        }
    }

    private fun cleanupOldExports(exportDir: File) {
        exportDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".zip") }
            ?.forEach { runCatching { it.delete() } }
    }

    private companion object {
        private const val EXPORT_DIR = "debug_exports"
        private val FILE_TIMESTAMP: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    }
}
