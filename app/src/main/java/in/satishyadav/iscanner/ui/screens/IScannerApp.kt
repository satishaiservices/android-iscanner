package `in`.satishyadav.iscanner.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import `in`.satishyadav.iscanner.data.sharing.SecureDocumentFileProvider
import `in`.satishyadav.iscanner.domain.model.ResolvedTheme
import `in`.satishyadav.iscanner.domain.model.ThemeFamily
import `in`.satishyadav.iscanner.domain.model.ThemeScheduleMode
import `in`.satishyadav.iscanner.ui.components.AboutDialog
import `in`.satishyadav.iscanner.ui.components.UserManualViewerDialog
import `in`.satishyadav.iscanner.ui.viewmodel.ScannerHomeUiState
import kotlinx.coroutines.launch

private enum class AppDestination(
    val label: String,
    val icon: ImageVector
) {
    SCAN("Scan", Icons.Outlined.DocumentScanner),
    VAULT("Vault", Icons.Outlined.FolderOpen),
    APPEARANCE("Settings", Icons.Outlined.Palette)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IScannerApp(
    windowSizeClass: WindowSizeClass,
    resolvedTheme: ResolvedTheme,
    scannerUiState: ScannerHomeUiState,
    secureDocumentFileProvider: SecureDocumentFileProvider,
    onSelectThemeFamily: (ThemeFamily) -> Unit,
    onSelectScheduleMode: (ThemeScheduleMode) -> Unit,
    onCameraPermissionResult: (Boolean) -> Unit,
    onDocumentImported: (Uri?) -> Unit,
    onDocumentExported: (Uri?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onCreateDocument: () -> Unit,
    onDeleteDocument: (String) -> Unit
) {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.SCAN) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    var showUserManual by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val useNavigationRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
    val isExpandedWidth = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "iScanner",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    // Top-bar "i" button on S1 (Scan home) and across screens
                    IconButton(onClick = { showAboutDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "About iScanner"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (!useNavigationRail) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    AppDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentDestination == destination,
                            onClick = { currentDestination = destination },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                    // Bottom-bar "i" button (S6 / quick About access)
                    NavigationBarItem(
                        selected = showAboutDialog,
                        onClick = { showAboutDialog = true },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "About"
                            )
                        },
                        label = { Text("About") }
                    )
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    AppDestination.entries.forEach { destination ->
                        NavigationRailItem(
                            selected = currentDestination == destination,
                            onClick = { currentDestination = destination },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                    NavigationRailItem(
                        selected = showAboutDialog,
                        onClick = { showAboutDialog = true },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "About"
                            )
                        },
                        label = { Text("About") }
                    )
                }
            }

            when (currentDestination) {
                AppDestination.SCAN -> ScannerHomeScreen(
                    uiState = scannerUiState,
                    resolvedTheme = resolvedTheme,
                    isExpandedWidth = isExpandedWidth || useNavigationRail,
                    onCameraPermissionResult = onCameraPermissionResult,
                    onDocumentImported = onDocumentImported,
                    onDocumentExported = onDocumentExported,
                    modifier = Modifier.weight(1f)
                )

                AppDestination.VAULT -> LibraryScreen(
                    uiState = scannerUiState,
                    onSearchQueryChanged = onSearchQueryChanged,
                    onCreateDocument = onCreateDocument,
                    onDeleteDocument = onDeleteDocument,
                    modifier = Modifier.weight(1f)
                )

                AppDestination.APPEARANCE -> AppearanceSettingsScreen(
                    resolvedTheme = resolvedTheme,
                    onSelectFamily = onSelectThemeFamily,
                    onSelectScheduleMode = onSelectScheduleMode,
                    onOpenAbout = { showAboutDialog = true },
                    onOpenUserManual = { showUserManual = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showAboutDialog) {
        AboutDialog(
            onDismiss = { showAboutDialog = false },
            onOpenUserManual = {
                showAboutDialog = false
                showUserManual = true
            }
        )
    }

    if (showUserManual) {
        UserManualViewerDialog(
            secureDocumentFileProvider = secureDocumentFileProvider,
            onDismiss = { showUserManual = false },
            onLaunchError = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }
}
