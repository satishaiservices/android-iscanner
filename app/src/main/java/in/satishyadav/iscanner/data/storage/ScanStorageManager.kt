package `in`.satishyadav.iscanner.data.storage

import android.content.Context
import java.io.File

/**
 * Manages app-private scan directories under filesDir/scans/<documentId>/
 * and provides atomic cleanup helpers when pages or documents are deleted.
 */
class ScanStorageManager(
    private val appContext: Context
) {
    private val scansRootDir: File
        get() = File(appContext.filesDir, SCANS_ROOT_DIR).apply { mkdirs() }

    fun documentDir(documentId: String): File {
        require(documentId.isNotBlank() && !documentId.contains("..") && !documentId.contains('/')) {
            "Invalid documentId for scan directory: $documentId"
        }
        return File(scansRootDir, documentId).apply { mkdirs() }
    }

    fun deleteDocumentDirectory(documentId: String): Boolean {
        val dir = File(scansRootDir, documentId)
        return if (dir.exists()) dir.deleteRecursively() else true
    }

    fun deletePageFiles(rawImagePath: String, processedImagePath: String) {
        deleteIfInsideScans(rawImagePath)
        if (processedImagePath != rawImagePath) {
            deleteIfInsideScans(processedImagePath)
        }
    }

    private fun deleteIfInsideScans(path: String) {
        if (path.isBlank()) return
        val rootCanonical = scansRootDir.canonicalFile
        val target = File(path).canonicalFile
        if (target.path.startsWith(rootCanonical.path) && target.exists()) {
            target.delete()
        }
    }

    private companion object {
        const val SCANS_ROOT_DIR = "scans"
    }
}
