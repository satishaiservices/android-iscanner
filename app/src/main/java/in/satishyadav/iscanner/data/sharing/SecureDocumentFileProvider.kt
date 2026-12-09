package `in`.satishyadav.iscanner.data.sharing

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Wraps the private FileProvider (in.satishyadav.iscanner.fileprovider) with restricted
 * cache/exports and files/documents subdirectories for secure offline PDF/JPG sharing.
 */
class SecureDocumentFileProvider(
    private val appContext: Context
) {
    val authority: String = "${appContext.packageName}.fileprovider"

    fun exportsCacheDir(): File =
        File(appContext.cacheDir, EXPORTS_SUBDIR).apply { mkdirs() }

    fun documentsFilesDir(): File =
        File(appContext.filesDir, DOCUMENTS_SUBDIR).apply { mkdirs() }

    fun uriForFile(file: File): Uri =
        FileProvider.getUriForFile(appContext, authority, file)

    fun createShareIntent(file: File, mimeType: String, chooserTitle: String): Intent {
        val contentUri = uriForFile(file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createViewIntent(file: File, mimeType: String): Intent {
        val contentUri = uriForFile(file)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun prepareAssetInExportsCache(assetName: String): File {
        val outFile = File(exportsCacheDir(), assetName)
        appContext.assets.open(assetName).use { input ->
            outFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        return outFile
    }

    private companion object {
        const val EXPORTS_SUBDIR = "exports"
        const val DOCUMENTS_SUBDIR = "documents"
    }
}
