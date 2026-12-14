package com.example.launcherapp_a4.journal

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberJournalStorage(): JournalStorage {
  val context = LocalContext.current.applicationContext
  return remember(context) {
    val prefs = context.getSharedPreferences("transit_journal", Context.MODE_PRIVATE)
    object : JournalStorage {
      override fun read(key: String): String? = prefs.getString(key, null)

      override fun write(key: String, value: String?) {
        prefs.edit().apply {
          if (value == null) remove(key) else putString(key, value)
        }.apply()
      }
    }
  }
}
