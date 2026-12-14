package com.example.launcherapp_a4

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

@Composable
actual fun rememberExternalAppLauncher(
  onResult: ((String) -> Unit)?
): (uri: String) -> Unit {
  val launcher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { activityResult ->
    if (activityResult.resultCode == Activity.RESULT_OK) {
       val data = activityResult.data?.getStringExtra("resultData") ?: "Empty result"
       onResult?.invoke(data)
    } else {
       onResult?.invoke("Action canceled or no result returned")
    }
  }

  return { uriString ->
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString))
      .setPackage("com.example.rnd_transit_mtl")
    try {
      launcher.launch(intent)
    } catch (e: ActivityNotFoundException) {
      // No installed app accepts this link (RND Transit missing or built without its deep links).
      onResult?.invoke("RND Transit is not installed or does not accept $uriString")
    }
  }
}
