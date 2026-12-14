package com.example.launcherapp_a4

import androidx.compose.runtime.Composable
@Composable
expect fun rememberExternalAppLauncher(
  onResult: ((String) -> Unit)? = null
): (uri: String) -> Unit
