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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.canvas.ExamCanvasScreen
import com.example.canvas.ExamCanvasViewModel
import com.example.data.repository.DEFAULT_GITHUB_REPO
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.theme.MyApplicationTheme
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
}

@Composable
fun ExamWriterRootApp(
    viewModel: ExamCanvasViewModel = viewModel()
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var latestAvailableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var dismissedInSession by remember { mutableStateOf<String?>(null) }
    var lastCheckTimeMs by remember { mutableLongStateOf(0L) }

    suspend fun checkUpdateIfNeeded(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastCheckTimeMs < 15_000L) return
        lastCheckTimeMs = now
        val res = GitHubUpdateChecker.checkForUpdate(DEFAULT_GITHUB_REPO)
        if (res is UpdateCheckResult.UpdateAvailable) {
            latestAvailableUpdate = res
            if (dismissedInSession != res.latestVersion) {
                showUpdateDialog = true
            }
        }
    }

    LaunchedEffect(Unit) {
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

    Surface(modifier = Modifier.fillMaxSize()) {
        ExamCanvasScreen(
            viewModel = viewModel,
            availableUpdate = latestAvailableUpdate,
            onOpenUpdateDialog = { showUpdateDialog = true }
        )
    }
}
