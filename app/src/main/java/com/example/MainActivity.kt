package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.canvas.ExamCanvasScreen
import com.example.canvas.ExamCanvasViewModel
import com.example.data.repository.DeveloperSettingsManager
import com.example.ui.components.DeveloperPinDialog
import com.example.ui.components.DeveloperSettingsDialog
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.components.WelcomeCoverScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.AppIconManager
import com.example.util.GitHubUpdateChecker
import com.example.util.UpdateCheckResult
import com.example.util.configureAppCheck
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ExamWriterRootApp()
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Apply any remote admin launcher icon update safely when leaving foreground
        AppIconManager.applyPendingIconIfNeeded(this)
    }
}

@Composable
fun ExamWriterRootApp(
    viewModel: ExamCanvasViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val devManager = remember(context) { DeveloperSettingsManager(context) }
    val devState by devManager.state.collectAsStateWithLifecycle()

    var showWelcomeCover by remember { mutableStateOf(true) }
    var showDevPinDialog by remember { mutableStateOf(false) }
    var showDevPanelDialog by remember { mutableStateOf(false) }

    var latestAvailableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var dismissedInSession by remember { mutableStateOf<String?>(null) }
    var lastCheckTimeMs by remember { mutableLongStateOf(0L) }

    val welcomeWordPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importWordUri(uri) { imported ->
                if (imported) {
                    showWelcomeCover = false
                }
            }
        }
    }

    suspend fun checkUpdateIfNeeded(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastCheckTimeMs < 15_000L) return
        lastCheckTimeMs = now
        val targetRepo = devState.githubRepo
        val res = GitHubUpdateChecker.checkForUpdate(targetRepo)
        if (res is UpdateCheckResult.UpdateAvailable) {
            latestAvailableUpdate = res
            if (dismissedInSession != res.latestVersion) {
                showUpdateDialog = true
            }
        }
    }

    LaunchedEffect(devState.githubRepo) {
        checkUpdateIfNeeded(force = true)
        if (latestAvailableUpdate == null) {
            delay(4_000L)
            checkUpdateIfNeeded(force = true)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { checkUpdateIfNeeded(force = false) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = !showWelcomeCover) {
        showWelcomeCover = true
    }

    if (showUpdateDialog) {
        latestAvailableUpdate?.let { update ->
            InAppUpdateDialog(
                update = update,
                onDismiss = {
                    dismissedInSession = update.latestVersion
                    showUpdateDialog = false
                }
            )
        }
    }

    if (showDevPinDialog) {
        DeveloperPinDialog(
            onCheckConfigured = { devManager.isRemotePasswordConfigured() },
            onVerifyRemote = { pin -> devManager.verifyRemotePin(pin) },
            onInitializeRemote = { newPin -> devManager.initializeRemotePin(newPin) },
            onUnlocked = {
                showDevPinDialog = false
                showDevPanelDialog = true
            },
            onDismiss = { showDevPinDialog = false }
        )
    }

    if (showDevPanelDialog) {
        DeveloperSettingsDialog(
            state = devState,
            onUpdateLink = { id, title, url, isVisible ->
                devManager.updateSocialLink(id, title, url, isVisible)
            },
            onAddCustomLink = { platform, title, url ->
                devManager.addCustomLink(platform, title, url, isVisible = true)
            },
            onRemoveLink = { id ->
                devManager.removeCustomLink(id)
            },
            onSaveGithubRepo = { repo ->
                devManager.updateGithubRepo(repo)
            },
            onSelectAppIcon = { iconId ->
                devManager.publishAppIconUpdate(iconId)
            },
            onChangePin = { newPin ->
                devManager.updateRemotePin(newPin)
            },
            onDismiss = { showDevPanelDialog = false }
        )
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        if (showWelcomeCover) {
            WelcomeCoverScreen(
                devState = devState,
                availableUpdate = latestAvailableUpdate,
                onOpenUpdateDialog = { showUpdateDialog = true },
                onEnterEditor = { showWelcomeCover = false },
                onImportWordClick = {
                    welcomeWordPickerLauncher.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "application/msword",
                            "text/plain"
                        )
                    )
                },
                onOpenDeveloperPanel = { showDevPinDialog = true }
            )
        } else {
            ExamCanvasScreen(
                viewModel = viewModel,
                availableUpdate = latestAvailableUpdate,
                onOpenUpdateDialog = { showUpdateDialog = true },
                onOpenWelcomeCover = { showWelcomeCover = true }
            )
        }
    }
}
