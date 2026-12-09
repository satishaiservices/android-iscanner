package `in`.satishyadav.iscanner.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import `in`.satishyadav.iscanner.data.sharing.SecureDocumentFileProvider
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.ScannedDocument
import `in`.satishyadav.iscanner.domain.repository.DocumentRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScannerHomeUiState(
    val hasCameraPermission: Boolean = false,
    val lastImportedUri: Uri? = null,
    val lastExportedUri: Uri? = null,
    val statusMessage: String = "Air-gapped offline engine ready",
    val fileProviderAuthority: String = "",
    val searchQuery: String = "",
    val documents: List<ScannedDocument> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerHomeViewModel(
    secureDocumentFileProvider: SecureDocumentFileProvider,
    private val documentRepository: DocumentRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val localState = MutableStateFlow(
        ScannerHomeUiState(
            fileProviderAuthority = secureDocumentFileProvider.authority
        )
    )

    private val documentsFlow = searchQuery.flatMapLatest { query ->
        documentRepository.searchDocuments(query)
    }

    val uiState: StateFlow<ScannerHomeUiState> = combine(
        localState,
        searchQuery,
        documentsFlow
    ) { state, query, docs ->
        state.copy(
            searchQuery = query,
            documents = docs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000L),
        initialValue = localState.value
    )

    fun onCameraPermissionResult(granted: Boolean) {
        localState.update {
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
        localState.update {
            it.copy(
                lastImportedUri = uri,
                statusMessage = "Imported securely via Storage Access Framework"
            )
        }
    }

    fun onDocumentExported(uri: Uri?) {
        if (uri == null) return
        localState.update {
            it.copy(
                lastExportedUri = uri,
                statusMessage = "Export destination selected via SAF"
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun createNewDocument(captureMode: CaptureMode = CaptureMode.SINGLE) {
        viewModelScope.launch {
            val created = documentRepository.createEmptyDocument(captureMode)
            localState.update {
                it.copy(statusMessage = "Created ${created.title} in offline database")
            }
        }
    }

    fun renameDocument(documentId: String, newTitle: String) {
        viewModelScope.launch {
            documentRepository.renameDocument(documentId, newTitle)
        }
    }

    fun deleteDocument(documentId: String) {
        viewModelScope.launch {
            documentRepository.deleteDocument(documentId)
        }
    }

    class Factory(
        private val secureDocumentFileProvider: SecureDocumentFileProvider,
        private val documentRepository: DocumentRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ScannerHomeViewModel::class.java))
            return ScannerHomeViewModel(
                secureDocumentFileProvider = secureDocumentFileProvider,
                documentRepository = documentRepository
            ) as T
        }
    }
}
