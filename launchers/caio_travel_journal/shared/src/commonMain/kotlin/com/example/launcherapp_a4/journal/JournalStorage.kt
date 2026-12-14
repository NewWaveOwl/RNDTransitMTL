package com.example.launcherapp_a4.journal

import androidx.compose.runtime.Composable

/** Small key-value store that keeps the journal between launches. */
interface JournalStorage {
  fun read(key: String): String?

  /** Saves [value] under [key], or removes the key when [value] is null. */
  fun write(key: String, value: String?)
}

/** SharedPreferences on Android, localStorage on Web. */
@Composable
expect fun rememberJournalStorage(): JournalStorage
