package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.DeveloperPinDialog
import com.example.ui.components.DeveloperSettingsDialog
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.DocumentViewModel
import com.example.ui.viewmodel.ScreenState
import com.example.util.GitHubUpdateChecker
import com.example.util.UpdateCheckResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                // Ensure RTL layout for first-class Arabic experience
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    DocCraftApp()
                }
            }
        }
    }
}

@Composable
fun DocCraftApp(
    viewModel: DocumentViewModel = viewModel()
) {
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val developerState by viewModel.developerState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var showPinDialog by remember { mutableStateOf(false) }
    var showDevSettingsDialog by remember { mutableStateOf(false) }
    var latestAvailableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var dismissedInSession by remember { mutableStateOf<String?>(null) }
    var lastCheckTimeMs by remember { mutableLongStateOf(0L) }

    suspend fun checkUpdateIfNeeded(force: Boolean = false) {
        val repo = developerState.githubRepo
        if (repo.isBlank()) return
        val now = System.currentTimeMillis()
        if (!force && now - lastCheckTimeMs < 15_000L) return
        lastCheckTimeMs = now
        val res = GitHubUpdateChecker.checkForUpdate(repo)
        if (res is UpdateCheckResult.UpdateAvailable) {
            latestAvailableUpdate = res
            if (dismissedInSession != res.latestVersion) {
                showUpdateDialog = true
            }
        }
    }

    // Automatically check on every app launch; retry once shortly if network was settling
    LaunchedEffect(developerState.githubRepo) {
        checkUpdateIfNeeded(force = true)
        if (latestAvailableUpdate == null) {
            delay(4_000L)
            checkUpdateIfNeeded(force = true)
        }
    }

    // Also re-check when returning to the app
    DisposableEffect(lifecycleOwner, developerState.githubRepo) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { checkUpdateIfNeeded(force = false) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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

    if (showPinDialog) {
        DeveloperPinDialog(
            onVerify = { pin -> viewModel.verifyDeveloperPin(pin) },
            onUnlocked = {
                showPinDialog = false
                showDevSettingsDialog = true
            },
            onDismiss = { showPinDialog = false }
        )
    }

    if (showDevSettingsDialog) {
        DeveloperSettingsDialog(
            state = developerState,
            onUpdateLink = { id, title, url, visible ->
                viewModel.updateSocialLink(id, title, url, visible)
            },
            onAddCustomLink = { platform, title, url ->
                viewModel.addCustomSocialLink(platform, title, url)
            },
            onRemoveLink = { id ->
                viewModel.removeSocialLink(id)
            },
            onSaveGithubRepo = { repo ->
                viewModel.updateGithubRepo(repo)
            },
            onChangePin = { pin ->
                viewModel.updateDeveloperPin(pin)
            },
            onDismiss = { showDevSettingsDialog = false }
        )
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        when (screenState) {
            ScreenState.WELCOME -> WelcomeScreen(
                availableUpdate = latestAvailableUpdate,
                onOpenUpdateDialog = { showUpdateDialog = true },
                onEnterApp = { viewModel.navigateToHome() },
                onSecretDeveloperTrigger = { showPinDialog = true }
            )
            ScreenState.HOME -> HomeScreen(
                viewModel = viewModel,
                availableUpdateBanner = latestAvailableUpdate,
                onOpenUpdateDialog = { showUpdateDialog = true },
                onSecretDeveloperTrigger = { showPinDialog = true }
            )
            ScreenState.EDITOR -> EditorScreen(viewModel = viewModel)
        }
    }
}
