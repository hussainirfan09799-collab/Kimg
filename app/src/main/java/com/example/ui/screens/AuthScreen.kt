package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.GmbUiState
import com.example.ui.components.GmbBackHeader
import com.example.ui.components.GmbPanel
import com.example.ui.components.GmbPrimaryButton
import com.example.ui.components.GmbSecondaryButton
import com.example.ui.components.GmbTextField
import com.example.ui.theme.LocalUltronPalette

@Composable
fun AuthScreen(
    state: GmbUiState,
    onBackHome: () -> Unit,
    onSetAuthMode: (Boolean) -> Unit,
    onSubmit: (String, String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }
    val palette = LocalUltronPalette.current
    var email by rememberSaveable { mutableStateOf(state.session?.email ?: "") }
    var password by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 520.dp)) {
            GmbBackHeader(title = "GMB ACCOUNT", onBack = onBackHome)

            GmbPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.authModeLogin) {
                        GmbPrimaryButton(
                            text = "Login",
                            onClick = { onSetAuthMode(true) },
                            testTag = "auth_mode_login",
                            modifier = Modifier.weight(1f)
                        )
                        GmbSecondaryButton(
                            text = "Create account",
                            onClick = { onSetAuthMode(false) },
                            testTag = "auth_mode_signup",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        GmbSecondaryButton(
                            text = "Login",
                            onClick = { onSetAuthMode(true) },
                            testTag = "auth_mode_login",
                            modifier = Modifier.weight(1f)
                        )
                        GmbPrimaryButton(
                            text = "Create account",
                            onClick = { onSetAuthMode(false) },
                            testTag = "auth_mode_signup",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                GmbTextField(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = "Email address",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    testTag = "auth_email_input"
                )

                Spacer(modifier = Modifier.height(10.dp))

                GmbTextField(
                    value = password,
                    onValueChange = { password = it },
                    placeholder = "Password (min 6 characters)",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    testTag = "auth_password_input"
                )

                Spacer(modifier = Modifier.height(14.dp))

                GmbPrimaryButton(
                    text = if (state.authBusy) "Please wait…"
                    else if (state.authModeLogin) "Login" else "Create account",
                    enabled = !state.authBusy,
                    onClick = { onSubmit(email, password) },
                    testTag = "auth_submit_button",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                val msgColor = when {
                    state.authMessageIsError -> palette.error
                    state.authMessageIsSuccess -> palette.green
                    else -> palette.muted
                }
                Text(
                    text = state.authMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = msgColor
                )

                if (state.session != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Signed in as: ${state.session.email}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.cyan
                    )
                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("auth_signout_button")
                    ) {
                        Text("Sign out", color = palette.cyan)
                    }
                }
            }
        }
    }
}
