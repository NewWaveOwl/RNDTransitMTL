/*
 * Main author(s): Artiom (100%)
 * AI-generated: [to confirm]
 */

package com.example.achievementtracker

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private const val TRANSIT_PACKAGE = "com.example.rnd_transit_mtl"

@Composable
internal actual fun rememberExternalAppLauncher(onResult: (String) -> Unit): (TransitAction) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        onResult(if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringExtra("resultData") ?: "No achievements received."
        } else "Returned without updating achievements.")
    }
    return { action ->
        try {
            when (action) {
                TransitAction.OpenApp -> context.startActivity(
                    Intent.makeMainActivity(ComponentName(TRANSIT_PACKAGE, "$TRANSIT_PACKAGE.MainActivity"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                )
                TransitAction.ShareStatistics -> launcher.launch(
                    Intent(Intent.ACTION_VIEW, Uri.parse("rndtransit://achievements/history?sendResult=true"))
                        .setPackage(TRANSIT_PACKAGE)
                )
            }
        } catch (_: ActivityNotFoundException) {
            onResult("Install the updated RND Tranzit MTL app on this device first.")
        }
    }
}
