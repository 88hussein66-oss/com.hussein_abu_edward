package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.example.BuildConfig
import com.example.R
import com.example.data.repository.APPROVED_ADMIN_EMAIL
import com.example.data.repository.DeveloperSettingsManager
import com.example.data.repository.DeveloperSettingsState
import com.example.data.repository.SocialLinkItem
import com.example.data.repository.SocialPlatform
import com.example.util.AppIconPreset
import com.example.util.GitHubUpdateChecker
import com.example.util.UpdateCheckResult
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onDone: () -> Unit
) {
    val auth = try {
        Firebase.auth
    } catch (_: Exception) {
        onDone()
        return
    }
    if (auth.currentUser != null) {
        onDone()
        return
    }
    val activity = context.findActivity() ?: run {
        onDone()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        ""
    }
    if (clientId.isBlank()) {
        onDone()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            // No saved authorized Google credential yet; wait for explicit Sign-In button
        } catch (_: Exception) {
            // Silent check fallback to interactive Sign-In button
        } finally {
            onDone()
        }
    }
}

private fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit
) {
    val activity = context.findActivity() ?: run {
        onAuthError("تعذر تشغيل تسجيل الدخول من هذه النافذة")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        ""
    }
    if (clientId.isBlank()) {
        onAuthError("إعدادات Firebase (google-services.json) غير مضافة في نسخة البناء هذه.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("نوع بيانات الاعتماد غير متوافق")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials available on device: ${e.message}", e)
            onAuthError("لا يوجد حساب Google مضاف أو متاح على هذا الجهاز. أضف حساب Google في إعدادات الجهاز ثم أعد المحاولة.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "فشل تسجيل الدخول بحساب Google")
        }
    }
}

private fun signOutAdmin(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (_: Exception) {}
                onComplete()
            }
        }
    }
}

@Composable
fun DeveloperPinDialog(
    onCheckConfigured: suspend () -> Result<Boolean>,
    onVerifyRemote: suspend (String) -> Result<Boolean>,
    onInitializeRemote: suspend (String) -> Result<Unit>,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val firebaseAuth = remember {
        try {
            Firebase.auth
        } catch (_: Exception) {
            null
        }
    }
    var currentUser by remember { mutableStateOf(firebaseAuth?.currentUser) }
    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    var isSigningIn by remember { mutableStateOf(false) }
    var isCheckingConfig by remember { mutableStateOf(false) }
    var isPasswordConfigured by remember { mutableStateOf<Boolean?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    // Silent sign-in probe when dialog opens
    LaunchedEffect(firebaseAuth) {
        if (currentUser == null && firebaseAuth != null) {
            attemptAutoSignIn(context, credentialManager, scope) {
                currentUser = firebaseAuth.currentUser
            }
        }
    }

    val isApprovedOwner = remember(currentUser?.email, currentUser?.isEmailVerified) {
        DeveloperSettingsManager.isApprovedAdminEmail(
            currentUser?.email,
            currentUser?.isEmailVerified == true
        )
    }

    // Automatically unlock when verified approved admin email (88hussein66@gmail.com) is signed in
    LaunchedEffect(currentUser?.uid, isApprovedOwner) {
        if (currentUser != null && isApprovedOwner) {
            onUnlocked()
            return@LaunchedEffect
        }
        if (currentUser != null) {
            isCheckingConfig = true
            errorText = null
            onCheckConfigured()
                .onSuccess { configured ->
                    isPasswordConfigured = configured
                }
                .onFailure { err ->
                    isPasswordConfigured = true // safe default to verification prompt
                    errorText = "تعذر التحقق من إعدادات الخادم: ${err.localizedMessage ?: "تأكد من الإنترنت"}"
                }
            isCheckingConfig = false
        } else {
            isPasswordConfigured = null
        }
    }

    val submitAction = {
        if (currentUser != null && isApprovedOwner) {
            onUnlocked()
        } else if (currentUser != null && !isSubmitting && !isCheckingConfig) {
            val modeSetup = isPasswordConfigured == false
            if (modeSetup) {
                when {
                    pinInput.trim().length < 4 -> {
                        errorText = "كلمة السر يجب أن تكون 4 أحرف أو أرقام على الأقل"
                    }
                    pinInput != confirmPinInput -> {
                        errorText = "كلمتا السر غير متطابقتين"
                    }
                    else -> {
                        isSubmitting = true
                        errorText = null
                        scope.launch {
                            onInitializeRemote(pinInput)
                                .onSuccess {
                                    isSubmitting = false
                                    onUnlocked()
                                }
                                .onFailure { err ->
                                    isSubmitting = false
                                    val msg = err.localizedMessage ?: ""
                                    errorText = if (msg.contains("PERMISSION_DENIED", ignoreCase = true)) {
                                        "الإعداد الأولي مسموح فقط لحساب المطور المعتمد ($APPROVED_ADMIN_EMAIL)."
                                    } else {
                                        "تعذر حفظ كلمة السر سحابياً: $msg"
                                    }
                                }
                        }
                    }
                }
            } else {
                if (pinInput.trim().isEmpty()) {
                    errorText = "يرجى إدخال كلمة السر"
                } else {
                    isSubmitting = true
                    errorText = null
                    scope.launch {
                        onVerifyRemote(pinInput)
                            .onSuccess { valid ->
                                isSubmitting = false
                                if (valid) {
                                    onUnlocked()
                                } else {
                                    errorText = "كلمة السر غير صحيحة"
                                }
                            }
                            .onFailure { err ->
                                isSubmitting = false
                                errorText = "تعذر التحقق عبر الخادم: ${err.localizedMessage ?: "تأكد من الاتصال بالإنترنت"}"
                            }
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "دخول إدارة التطبيق",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "سجّل الدخول بحساب Google المعتمد للإدارة ($APPROVED_ADMIN_EMAIL) للدخول المباشر وإدارة الروابط والأيقونة والتحديثات عن بُعد.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (currentUser == null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "سجّل الدخول بحساب الإدارة المعتمد ($APPROVED_ADMIN_EMAIL):",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Button(
                                onClick = {
                                    isSigningIn = true
                                    errorText = null
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            currentUser = Firebase.auth.currentUser
                                        },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            errorText = msg
                                        },
                                        onAuthCancelled = {
                                            isSigningIn = false
                                        }
                                    )
                                },
                                enabled = !isSigningIn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("google_sign_in_button")
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text("تسجيل الدخول بحساب Google")
                            }
                        }
                    }
                } else {
                    // Signed-in badge + sign out option
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الحساب المتصل:",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = currentUser?.email ?: "حساب Google",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    signOutAdmin(credentialManager, scope) {
                                        currentUser = null
                                        pinInput = ""
                                        confirmPinInput = ""
                                        errorText = null
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "تبديل الحساب",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (isCheckingConfig) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("جارٍ الاتصال بقاعدة البيانات السحابية...", fontSize = 12.sp)
                        }
                    } else if (isPasswordConfigured == false) {
                        Text(
                            text = "لم يتم تعيين كلمة سر للإدارة في السحابة بعد. أنشئ كلمة سر الآن وسيتم حفظها مشفّرة (SHA-256) على الخادم فقط:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = {
                                    pinInput = it
                                    errorText = null
                                },
                                label = { Text("كلمة السر السحابية الجديدة") },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showPassword) "إخفاء الرمز" else "إظهار الرمز"
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Next,
                                    autoCorrectEnabled = false
                                ),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dev_pin_input")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = confirmPinInput,
                                onValueChange = {
                                    confirmPinInput = it
                                    errorText = null
                                },
                                label = { Text("تأكيد كلمة السر") },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                    autoCorrectEnabled = false
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitAction() }),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = {
                                    pinInput = it
                                    errorText = null
                                },
                                label = { Text("كلمة سر الإدارة (سحابي)") },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showPassword) "إخفاء الرمز" else "إظهار الرمز"
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                    autoCorrectEnabled = false
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitAction() }),
                                singleLine = true,
                                isError = errorText != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dev_pin_input")
                            )
                        }
                    }
                }

                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            if (currentUser != null) {
                Button(
                    onClick = submitAction,
                    enabled = !isSubmitting && !isCheckingConfig,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dev_pin_confirm_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(if (isPasswordConfigured == false) "حفظ ودخول" else "دخول")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun DeveloperSettingsDialog(
    state: DeveloperSettingsState,
    onUpdateLink: (id: String, title: String, url: String, isVisible: Boolean) -> Unit,
    onAddCustomLink: (platform: SocialPlatform, title: String, url: String) -> Unit,
    onRemoveLink: (id: String) -> Unit,
    onSaveGithubRepo: (String) -> Unit,
    onSelectAppIcon: suspend (String) -> Result<Unit>,
    onChangePin: suspend (String) -> Result<Unit>,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var githubRepoInput by remember(state.githubRepo) { mutableStateOf(state.githubRepo) }
    var updateStatus by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    var selectedIconId by remember(state.appIconId) { mutableStateOf(state.appIconId) }
    var isPublishingIcon by remember { mutableStateOf(false) }
    var iconStatusMessage by remember { mutableStateOf<String?>(null) }
    var iconStatusIsError by remember { mutableStateOf(false) }

    var showAddCustomForm by remember { mutableStateOf(false) }
    var customPlatform by remember { mutableStateOf(SocialPlatform.OTHER) }
    var customTitle by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("") }

    var newPinInput by remember { mutableStateOf("") }
    var isUpdatingPin by remember { mutableStateOf(false) }
    var pinSavedMessage by remember { mutableStateOf<String?>(null) }
    var pinErrorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "لوحة تحكم الإدارة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (state.isCloudSynced) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDone,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "متصل بقاعدة البيانات السحابية",
                                        fontSize = 10.sp,
                                        color = Color(0xFF059669)
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Section 1: Package & GitHub Updates
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "إعدادات الحزمة والتحديث عبر GitHub",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = "Package ID: ${BuildConfig.APPLICATION_ID}\nالإصدار الحالي: ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            OutlinedTextField(
                                value = githubRepoInput,
                                onValueChange = { githubRepoInput = it },
                                label = { Text("مستودع GitHub (مثال: username/repo)", fontSize = 12.sp) },
                                placeholder = { Text("hussein-abu-edward/exams-app") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSaveGithubRepo(githubRepoInput) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("حفظ المستودع", fontSize = 12.sp)
                                }

                                Button(
                                    onClick = {
                                        onSaveGithubRepo(githubRepoInput)
                                        isCheckingUpdate = true
                                        updateStatus = null
                                        scope.launch {
                                            updateStatus = GitHubUpdateChecker.checkForUpdate(githubRepoInput)
                                            isCheckingUpdate = false
                                        }
                                    },
                                    enabled = !isCheckingUpdate && githubRepoInput.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    if (isCheckingUpdate) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("فحص التحديث", fontSize = 12.sp)
                                    }
                                }
                            }

                            updateStatus?.let { status ->
                                when (status) {
                                    is UpdateCheckResult.UpToDate -> {
                                        Text(
                                            text = "التطبيق محدث لآخر إصدار (${status.currentVersion})",
                                            color = Color(0xFF059669),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    is UpdateCheckResult.UpdateAvailable -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color.White, RoundedCornerShape(8.dp))
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = "يتوفر إصدار جديد: ${status.latestVersion}",
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = status.releaseNotes.take(160),
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            var showInternalUpdater by remember { mutableStateOf(false) }
                                            if (showInternalUpdater) {
                                                InAppUpdateDialog(
                                                    update = status,
                                                    onDismiss = { showInternalUpdater = false }
                                                )
                                            }
                                            Button(
                                                onClick = { showInternalUpdater = true },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text("تنزيل وتثبيت التحديث داخلياً", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                    is UpdateCheckResult.Error -> {
                                        Text(
                                            text = status.message,
                                            color = MaterialTheme.colorScheme.error,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Section 1B: Remote Automatic App Icon Updater
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "تغيير أيقونة البرنامج وإرسالها كتحديث تلقائي",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "اختر الأيقونة الجديدة واضغط إرسال؛ ستتغير تلقائياً على جميع الأجهزة عند الخروج من التطبيق دون حاجة لإعادة التثبيت.",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 17.sp
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AppIconPreset.entries.forEach { preset ->
                                    val isSelected = selectedIconId == preset.id
                                    val isPublished = state.appIconId == preset.id
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 2.2.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .width(96.dp)
                                            .clickable {
                                                selectedIconId = preset.id
                                                iconStatusMessage = null
                                            }
                                            .testTag("admin_icon_preset_${preset.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.TopEnd) {
                                                Image(
                                                    painter = painterResource(preset.previewResId),
                                                    contentDescription = preset.titleAr,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(56.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                )
                                                if (isPublished) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = "الأيقونة المفعلة",
                                                        tint = Color(0xFF059669),
                                                        modifier = Modifier
                                                            .size(18.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.White)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = preset.titleAr,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    if (!isPublishingIcon) {
                                        isPublishingIcon = true
                                        iconStatusMessage = null
                                        iconStatusIsError = false
                                        scope.launch {
                                            onSelectAppIcon(selectedIconId)
                                                .onSuccess {
                                                    isPublishingIcon = false
                                                    iconStatusIsError = false
                                                    val label = AppIconPreset.fromId(selectedIconId).titleAr
                                                    iconStatusMessage = "تم إرسال تحديث الأيقونة ($label) سحابياً — ستتغير تلقائياً على الشاشة الرئيسية."
                                                }
                                                .onFailure { err ->
                                                    isPublishingIcon = false
                                                    iconStatusIsError = true
                                                    iconStatusMessage = "تعذر إرسال التحديث السحابي: ${err.localizedMessage ?: "تأكد من الاتصال"}"
                                                }
                                        }
                                    }
                                },
                                enabled = !isPublishingIcon,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_publish_icon_button")
                            ) {
                                if (isPublishingIcon) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text("تطبيق وإرسال تحديث الأيقونة للجميع", fontSize = 12.5.sp)
                            }

                            iconStatusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    fontSize = 11.5.sp,
                                    color = if (iconStatusIsError) MaterialTheme.colorScheme.error else Color(0xFF059669),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Section 2: Social & Website Buttons (Hidden by default unless switched on by admin)
                    Text(
                        text = "أزرار التواصل والمواقع (يظهر في الشاشة الرئيسية فقط ما تفعّله وتضع له رابطاً):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )

                    state.socialLinks.forEach { item ->
                        DeveloperSocialLinkEditorRow(
                            item = item,
                            onSave = { title, url, visible ->
                                onUpdateLink(item.id, title, url, visible)
                            },
                            onDelete = { onRemoveLink(item.id) }
                        )
                    }

                    // Add New Site / Link
                    if (showAddCustomForm) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("إضافة موقع أو منصة تواصل جديدة:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SocialPlatform.entries.forEach { plt ->
                                        FilterChip(
                                            selected = customPlatform == plt,
                                            onClick = {
                                                customPlatform = plt
                                                if (customTitle.isBlank()) customTitle = plt.defaultNameAr
                                            },
                                            label = { Text(plt.defaultNameAr, fontSize = 11.sp) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = customTitle,
                                    onValueChange = { customTitle = it },
                                    label = { Text("اسم الزر / الموقع") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = customUrl,
                                    onValueChange = { customUrl = it },
                                    label = { Text("الرابط (URL)") },
                                    placeholder = { Text(customPlatform.hintUrl) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showAddCustomForm = false },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("إلغاء")
                                    }
                                    Button(
                                        onClick = {
                                            if (customUrl.isNotBlank()) {
                                                onAddCustomLink(customPlatform, customTitle, customUrl)
                                                customTitle = ""
                                                customUrl = ""
                                                showAddCustomForm = false
                                            }
                                        },
                                        enabled = customUrl.isNotBlank(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("إضافة وتفعيل")
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showAddCustomForm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة موقع أو رابط تواصل آخر")
                        }
                    }

                    // Section 3: Remote Cloud Password Change
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("تغيير كلمة السر السحابية للإدارة", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newPinInput,
                                    onValueChange = {
                                        newPinInput = it
                                        pinSavedMessage = null
                                        pinErrorMessage = null
                                    },
                                    label = { Text("كلمة سر جديدة (4 أحرف+)", fontSize = 11.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (newPinInput.trim().length >= 4 && !isUpdatingPin) {
                                            isUpdatingPin = true
                                            pinSavedMessage = null
                                            pinErrorMessage = null
                                            scope.launch {
                                                onChangePin(newPinInput)
                                                    .onSuccess {
                                                        isUpdatingPin = false
                                                        newPinInput = ""
                                                        pinSavedMessage = "تم تحديث كلمة السر سحابياً بنجاح"
                                                    }
                                                    .onFailure { err ->
                                                        isUpdatingPin = false
                                                        pinErrorMessage = "تعذر التحديث: ${err.localizedMessage ?: "خطأ"}"
                                                    }
                                            }
                                        }
                                    },
                                    enabled = newPinInput.trim().length >= 4 && !isUpdatingPin,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    if (isUpdatingPin) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text("تغيير", fontSize = 12.sp)
                                    }
                                }
                            }
                            pinSavedMessage?.let {
                                Text(it, fontSize = 11.sp, color = Color(0xFF059669))
                            }
                            pinErrorMessage?.let {
                                Text(it, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperSocialLinkEditorRow(
    item: SocialLinkItem,
    onSave: (title: String, url: String, isVisible: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember(item.id, item.title) { mutableStateOf(item.title) }
    var url by remember(item.id, item.url) { mutableStateOf(item.url) }
    var isVisible by remember(item.id, item.isVisible) { mutableStateOf(item.isVisible) }

    val platformColor = try {
        Color(android.graphics.Color.parseColor(item.platform.colorHex))
    } catch (_: Exception) {
        MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(platformColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getSocialIcon(item.platform),
                            contentDescription = null,
                            tint = if (item.platform == SocialPlatform.SNAPCHAT) Color.Black else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(item.platform.defaultNameAr, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isVisible) "ظاهر" else "مخفي",
                        fontSize = 11.sp,
                        color = if (isVisible) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Switch(
                        checked = isVisible,
                        onCheckedChange = { checked ->
                            isVisible = checked
                            onSave(title, url, checked)
                        }
                    )
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "حذف أو تصفير",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان الزر", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("الرابط الكامل", fontSize = 11.sp) },
                    placeholder = { Text(item.platform.hintUrl, fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val effectiveVisible = if (url.isNotBlank()) true else isVisible
                        isVisible = effectiveVisible
                        onSave(title, url, effectiveVisible)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("حفظ", fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * Renders ONLY links that the admin has configured and explicitly set to visible (isVisible && url.isNotBlank).
 * When none are enabled, nothing is shown.
 */
@Composable
fun HiddenSocialLinksRow(
    socialLinks: List<SocialLinkItem>,
    modifier: Modifier = Modifier
) {
    val activeLinks = socialLinks.filter { it.isVisible && it.url.isNotBlank() }
    if (activeLinks.isEmpty()) return

    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            text = "روابط التواصل والمواقع الرسمية",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            activeLinks.forEach { link ->
                val bgColor = try {
                    Color(android.graphics.Color.parseColor(link.platform.colorHex))
                } catch (_: Exception) {
                    MaterialTheme.colorScheme.primary
                }
                val fgColor = if (link.platform == SocialPlatform.SNAPCHAT) Color.Black else Color.White

                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val normalizedUrl = if (link.url.startsWith("http://") || link.url.startsWith("https://")) {
                                link.url
                            } else {
                                "https://${link.url}"
                            }
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalizedUrl)))
                            } catch (_: Exception) {}
                        },
                    color = bgColor,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = getSocialIcon(link.platform),
                            contentDescription = link.title,
                            tint = fgColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = link.title,
                            color = fgColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

private fun getSocialIcon(platform: SocialPlatform): ImageVector {
    return when (platform) {
        SocialPlatform.FACEBOOK -> Icons.Default.ThumbUp
        SocialPlatform.TELEGRAM -> Icons.Default.Send
        SocialPlatform.WHATSAPP -> Icons.Default.Chat
        SocialPlatform.SNAPCHAT -> Icons.Default.CameraAlt
        SocialPlatform.YOUTUBE -> Icons.Default.PlayArrow
        SocialPlatform.INSTAGRAM -> Icons.Default.Share
        SocialPlatform.WEBSITE -> Icons.Default.Language
        SocialPlatform.OTHER -> Icons.Default.Link
    }
}
