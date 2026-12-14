package com.example.launcherapp_a4.journal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.localStorage

@Composable
actual fun rememberJournalStorage(): JournalStorage = remember {
  object : JournalStorage {
    override fun read(key: String): String? = localStorage.getItem("transit_journal.$key")

    override fun write(key: String, value: String?) {
      if (value == null) localStorage.removeItem("transit_journal.$key")
      else localStorage.setItem("transit_journal.$key", value)
    }
  }
}
