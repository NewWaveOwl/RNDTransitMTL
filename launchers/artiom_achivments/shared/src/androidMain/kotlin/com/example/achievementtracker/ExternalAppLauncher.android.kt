package com.example.achievementtracker

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

@Composable
actual fun rememberExternalAppLauncher(onResult: (String) -> Unit): (String) -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        onResult(if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringExtra("resultData") ?: "No achievements received."
        } else "Returned without updating achievements.")
    }
    return { uri ->
        try {
            launcher.launch(Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                .setPackage("com.example.rnd_transit_mtl"))
        } catch (_: ActivityNotFoundException) {
            onResult("Install the updated RND Transit app on this device first.")
        }
    }
}
