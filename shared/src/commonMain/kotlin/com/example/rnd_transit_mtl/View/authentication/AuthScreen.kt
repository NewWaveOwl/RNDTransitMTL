package com.example.rnd_transit_mtl.View.authentication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.rnd_transit_mtl.View.landing.WebRouteArtwork
import com.example.rnd_transit_mtl.layout.LocalBrowserLayout
import com.example.rnd_transit_mtl.ui.theme.TransitWhite
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import org.jetbrains.compose.resources.painterResource
import rnd_transit_mtl.shared.generated.resources.Res
import rnd_transit_mtl.shared.generated.resources.rnd_logo_on_blue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.rnd_transit_mtl.ui.theme.TransitMain
import com.example.rnd_transit_mtl.ui.theme.TransitComplementary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rnd_transit_mtl.ViewModels.authentication.AuthViewModel
import com.example.rnd_transit_mtl.ui.global_ui_ellements.debug.rememberDebugLogoClick
import com.example.rnd_transit_mtl.ui.language.translatedMessage

@Composable
internal fun AuthScreen(
    viewModel: AuthViewModel,
    initiallyRegistering: Boolean = false,
    onContinueAsGuest: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var registering by remember(initiallyRegistering) { mutableStateOf(initiallyRegistering) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember(registering) { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf("") }
    var validation by remember { mutableStateOf<String?>(null) }
    val web = LocalBrowserLayout.current
    val focus = LocalFocusManager.current
    fun submit() {
        if (state.submitting) return
        validation = when {
            !email.contains("@") -> "Enter a valid email address."
            password.length < 6 -> "Password must be at least 6 characters."
            registering && password != confirmation -> "Passwords do not match."
            else -> null
        }
        if (validation == null) {
            focus.clearFocus()
            if (registering) viewModel.signUp(email.trim(), password) else viewModel.signIn(email.trim(), password)
        }
    }

    AuthFormLayout(web) {
        if (state.confirmationEmail != null) {
            Text("Check your email", color = TransitComplementary,
                fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("We sent a confirmation link to ${state.confirmationEmail}. Confirm your address, then sign in.",
                color = TransitComplementary)
            OutlinedButton(onClick = {
                viewModel.dismissCheckEmail()
                registering = false
                password = ""
                confirmation = ""
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Back to sign in")
            }
            return@AuthFormLayout
        }
        Text(if (registering) "Create your account" else "Welcome back",
            modifier = Modifier.semantics { heading() }, color = TransitComplementary,
            fontSize = if (web) 36.sp else 22.sp, lineHeight = if (web) 42.sp else 28.sp,
            fontWeight = FontWeight.Bold)
        Text(if (registering) "Enter your details to start planning trips."
            else "Sign in to continue planning your trips.",
            color = TransitComplementary, style = MaterialTheme.typography.bodyMedium)
        if (!web && !registering) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(TransitMain)
                .clickable(onClick = rememberDebugLogoClick()),
                contentAlignment = Alignment.Center) {
                Image(painterResource(Res.drawable.rnd_logo_on_blue),
                    contentDescription = "RND Transit logo", modifier = Modifier.size(56.dp))
            }
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; validation = null },
            label = { Text("Email") },
            placeholder = { Text("you@example.com") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            singleLine = true,
            enabled = !state.submitting,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp), colors = authFieldColors(),
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; validation = null },
            label = { Text("Password") },
            placeholder = { Text("Enter your password") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password,
                imeAction = if (registering) ImeAction.Next else ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = if (web) {
                { TextButton(onClick = { passwordVisible = !passwordVisible }) {
                    Text(if (passwordVisible) "Hide" else "Show")
                } }
            } else null,
            singleLine = true,
            enabled = !state.submitting,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp), colors = authFieldColors(),
        )
        if (registering) OutlinedTextField(
            value = confirmation, onValueChange = { confirmation = it; validation = null },
            label = { Text("Confirm password") },
            placeholder = { Text("Enter your password again") },
            visualTransformation = PasswordVisualTransformation(), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            enabled = !state.submitting, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp), colors = authFieldColors(),
        )
        (validation ?: state.error)?.let { Text(translatedMessage(it), color = MaterialTheme.colorScheme.error) }
        Button(
            enabled = !state.submitting,
            onClick = ::submit,
            modifier = if (web) Modifier.fillMaxWidth().height(48.dp) else Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TransitMain),
        ) {
            Text(if (state.submitting) "Please wait…" else if (registering) "Create account" else "Sign in")
        }
        OutlinedButton(onClick = { registering = !registering; validation = null }, enabled = !state.submitting,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)) {
            Text(if (registering) "Already registered? Sign in" else "Create an account", color = TransitMain)
        }
        if (!registering && onContinueAsGuest != null) {
            OutlinedButton(
                onClick = onContinueAsGuest,
                enabled = !state.submitting,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TransitMain),
            ) {
                Text("Continue as guest")
            }
        }
        if (!web || registering) Text(if (registering) "You may need to confirm your email before signing in."
            else "Guests can generate basic trips. Groups and account changes require sign-in.",
            style = MaterialTheme.typography.bodySmall, color = TransitComplementary)
    }
}

@Composable
private fun AuthFormLayout(web: Boolean, content: @Composable ColumnScope.() -> Unit) {
    if (!web) {
        Column(Modifier.fillMaxSize().background(TransitWhite).verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(TransitWhite)) {
        val wide = maxWidth >= 860.dp
        val form: @Composable (Modifier) -> Unit = { modifier ->
            Box(modifier.verticalScroll(rememberScrollState()).padding(
                horizontal = if (wide) 40.dp else 24.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center) {
                Column(Modifier.widthIn(max = 400.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                form(Modifier.weight(1f).fillMaxHeight())
                WebRouteArtwork(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            form(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = TransitMain, unfocusedBorderColor = TransitMain,
    focusedTextColor = TransitComplementary, unfocusedTextColor = TransitComplementary,
    focusedLabelColor = TransitComplementary, unfocusedLabelColor = TransitComplementary,
    focusedPlaceholderColor = TransitComplementary.copy(alpha = 0.65f),
    unfocusedPlaceholderColor = TransitComplementary.copy(alpha = 0.65f),
    cursorColor = TransitMain,
    focusedContainerColor = Color(0xFFF8F8F8),
    unfocusedContainerColor = Color(0xFFF8F8F8),
)
