package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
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

    var showPinDialog by remember { mutableStateOf(false) }
    var showDevSettingsDialog by remember { mutableStateOf(false) }
    var startupUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }

    // Check for GitHub release updates automatically on app launch for all users
    LaunchedEffect(developerState.githubRepo) {
        if (developerState.githubRepo.isNotBlank() && startupUpdate == null) {
            val res = GitHubUpdateChecker.checkForUpdate(developerState.githubRepo)
            if (res is UpdateCheckResult.UpdateAvailable) {
                startupUpdate = res
            }
        }
    }

    startupUpdate?.let { update ->
        InAppUpdateDialog(
            update = update,
            onDismiss = { startupUpdate = null }
        )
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
                onEnterApp = { viewModel.navigateToHome() },
                onSecretDeveloperTrigger = { showPinDialog = true }
            )
            ScreenState.HOME -> HomeScreen(
                viewModel = viewModel,
                onSecretDeveloperTrigger = { showPinDialog = true }
            )
            ScreenState.EDITOR -> EditorScreen(viewModel = viewModel)
        }
    }
}
