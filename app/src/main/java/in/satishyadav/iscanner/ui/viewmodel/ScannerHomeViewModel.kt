package `in`.satishyadav.iscanner.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import `in`.satishyadav.iscanner.data.sharing.SecureDocumentFileProvider
import `in`.satishyadav.iscanner.domain.model.DocumentMetadata
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ScannerHomeUiState(
    val hasCameraPermission: Boolean = false,
    val lastImportedUri: Uri? = null,
    val lastExportedUri: Uri? = null,
    val statusMessage: String = "Air-gapped offline engine ready",
    val fileProviderAuthority: String = "",
    val recentDocuments: List<DocumentMetadata> = emptyList()
)

class ScannerHomeViewModel(
    secureDocumentFileProvider: SecureDocumentFileProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ScannerHomeUiState(
            fileProviderAuthority = secureDocumentFileProvider.authority
        )
    )
    val uiState: StateFlow<ScannerHomeUiState> = _uiState.asStateFlow()

    fun onCameraPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasCameraPermission = granted,
                statusMessage = if (granted) {
                    "Camera permission granted — ready for offline capture"
                } else {
                    "Camera permission required for live document scanning"
                }
            )
        }
    }

    fun onDocumentImported(uri: Uri?) {
        if (uri == null) return
        _uiState.update {
            it.copy(
                lastImportedUri = uri,
                statusMessage = "Imported securely via Storage Access Framework"
            )
        }
    }

    fun onDocumentExported(uri: Uri?) {
        if (uri == null) return
        _uiState.update {
            it.copy(
                lastExportedUri = uri,
                statusMessage = "Export destination selected via SAF"
            )
        }
    }

    class Factory(
        private val secureDocumentFileProvider: SecureDocumentFileProvider
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ScannerHomeViewModel::class.java))
            return ScannerHomeViewModel(secureDocumentFileProvider) as T
        }
    }
}
