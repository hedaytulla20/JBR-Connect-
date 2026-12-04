package com.jbrglobal.app.ui.auth

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.jbrglobal.app.BuildConfig
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.ui.components.FilterChipJbr
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.JbrTextField
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

class AuthViewModel : ViewModel() {
    private val auth = ServiceLocator.auth
    private val _state = MutableStateFlow(AuthUiState())
    val state = _state.asStateFlow()

    fun signIn(email: String, password: String) = run {
        if (email.isBlank() || password.isBlank()) {
            _state.update { it.copy(error = "Enter your email and password") }
            return@run
        }
        _state.update { it.copy(loading = true, error = null, message = null) }
        viewModelScope.launch {
            runCatching { auth.signIn(email, password) }
                .onSuccess { _state.update { it.copy(loading = false) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.friendly()) } }
        }
    }

    fun register(name: String, email: String, password: String) = run {
        if (name.isBlank() || email.isBlank() || password.length < 6) {
            _state.update { it.copy(error = "Enter your name, a valid email and a password of at least 6 characters") }
            return@run
        }
        _state.update { it.copy(loading = true, error = null, message = null) }
        viewModelScope.launch {
            runCatching { auth.register(name, email, password) }
                .onSuccess { _state.update { it.copy(loading = false) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.friendly()) } }
        }
    }

    fun signInWithGoogle(idToken: String) {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            runCatching { auth.signInWithGoogle(idToken) }
                .onSuccess { _state.update { it.copy(loading = false) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.friendly()) } }
        }
    }

    fun resetPassword(email: String) {
        if (email.isBlank()) {
            _state.update { it.copy(error = "Enter your email first") }
            return
        }
        viewModelScope.launch {
            runCatching { auth.sendPasswordReset(email) }
                .onSuccess { _state.update { it.copy(message = "Password reset link sent to $email") } }
                .onFailure { e -> _state.update { it.copy(error = e.friendly()) } }
        }
    }

    fun showError(message: String) = _state.update { it.copy(error = message) }
}

private fun Throwable.friendly(): String {
    val raw = message ?: return "Something went wrong. Please try again."
    return when {
        raw.contains("password is invalid", true) || raw.contains("INVALID_LOGIN_CREDENTIALS", true) ->
            "Wrong email or password"
        raw.contains("no user record", true) -> "No account found for this email"
        raw.contains("already in use", true) -> "This email is already registered. Sign in instead."
        raw.contains("network", true) -> "Network error. Check your connection."
        raw.contains("API key", true) || raw.contains("project", true) ->
            "Firebase is not configured for this build. See SETUP_FIREBASE.md."
        else -> raw
    }
}

@Composable
fun AuthScreen(
    onSignedIn: () -> Unit,
    onBrowseAsGuest: (() -> Unit)? = null,
) {
    val vm: AuthViewModel = viewModel(factory = vmFactory { AuthViewModel() })
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val signedIn = state.loading.not() && state.error == null && ServiceLocator.auth.currentUser != null
    if (signedIn) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onSignedIn() }
    }

    val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
    val googleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            vm.showError("Google sign-in was cancelled")
            return@rememberLauncherForActivityResult
        }
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                .getResult(ApiException::class.java)
            val token = account.idToken
            if (token.isNullOrBlank()) {
                vm.showError("Google did not return an ID token. Add the app SHA-1 in Firebase Console > Authentication > Google.")
            } else {
                vm.signInWithGoogle(token)
            }
        } catch (e: ApiException) {
            vm.showError("Google sign-in failed (${e.statusCode}). Check SHA-1 and Google provider in Firebase.")
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(JbrColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(JbrColors.Orange),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp)) }
            Spacer(Modifier.width(10.dp))
            Text("JBR GLOBAL", fontSize = 22.sp, fontWeight = FontWeight.Black, color = JbrColors.Navy)
        }
        Spacer(Modifier.height(8.dp))
        Text("Everything you need. One platform.", fontSize = 13.sp, color = JbrColors.Muted)
        Spacer(Modifier.height(22.dp))

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(18.dp)
        ) {
            Text(
                if (isRegister) "Create your account" else "Welcome back",
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                color = JbrColors.Navy,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (isRegister) "Register to shop, track orders and save addresses." else "Sign in to continue shopping.",
                fontSize = 13.sp,
                color = JbrColors.Muted,
            )
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChipJbr("Sign in", !isRegister) { isRegister = false }
                FilterChipJbr("Register", isRegister) { isRegister = true }
            }
            Spacer(Modifier.height(14.dp))

            if (isRegister) {
                JbrTextField("Full name", name, { name = it }, placeholder = "Your name")
                Spacer(Modifier.height(10.dp))
            }
            JbrTextField(
                "Email",
                email,
                { email = it },
                placeholder = "you@example.com",
                keyboardType = KeyboardType.Email,
            )
            Spacer(Modifier.height(10.dp))
            JbrTextField(
                "Password",
                password,
                { password = it },
                placeholder = if (isRegister) "At least 6 characters" else "Your password",
                keyboardType = KeyboardType.Password,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Show password",
                            tint = JbrColors.Muted,
                        )
                    }
                },
            )

            if (state.error != null) {
                Spacer(Modifier.height(10.dp))
                Text(state.error!!, fontSize = 12.sp, color = JbrColors.Danger)
            }
            if (state.message != null) {
                Spacer(Modifier.height(10.dp))
                Text(state.message!!, fontSize = 12.sp, color = JbrColors.Green)
            }

            Spacer(Modifier.height(16.dp))
            JbrButton(
                if (isRegister) "Create account" else "Sign in",
                onClick = {
                    if (isRegister) vm.register(name, email, password) else vm.signIn(email, password)
                },
                modifier = Modifier.fillMaxWidth(),
                loading = state.loading,
            )

            if (!isRegister) {
                TextButton(onClick = { vm.resetPassword(email) }) {
                    Text("Forgot password?", fontSize = 12.sp, color = JbrColors.Orange)
                }
            }

            if (webClientId.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                JbrButton(
                    "Continue with Google",
                    onClick = {
                        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                            .requestIdToken(webClientId)
                            .requestEmail()
                            .build()
                        val client = GoogleSignIn.getClient(context, options)
                        googleLauncher.launch(client.signInIntent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = JbrButtonStyle.Secondary,
                )
            } else {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Google sign-in appears here once GOOGLE_WEB_CLIENT_ID is set (see SETUP_FIREBASE.md).",
                    fontSize = 11.sp,
                    color = JbrColors.Muted,
                )
            }
        }

        if (onBrowseAsGuest != null) {
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onBrowseAsGuest, modifier = Modifier.fillMaxWidth()) {
                Text("Continue browsing without an account", fontSize = 13.sp, color = JbrColors.Navy)
            }
        }
    }
}
