# Travel Journal

Caio’s Android and web companion for RND Tranzit MTL. The Android home screen
label is **Transit Journal**. Your notes and the last imported trip history
stay on the device. Fetch again to update the calendar.

## Android Studio

1. Open the repository root and run the `androidApp` debug configuration.
2. In a new window, open `launchers/caio_travel_journal` as a separate Gradle
   project. Run its `androidApp` on the same emulator or phone.
3. Tap **Open RND Transit** to open the planner without requesting data.
4. Tap **Fetch my history** to request an import. In RND Tranzit, sign in or
   continue as a guest if prompted. **Send history** returns the trips.
   **Cancel** leaves the previous import intact.
5. Select a date to review trips or write a note. Reopen the journal to check
   that the note persists.

Both APKs must use the same signing certificate. Building both debug variants
with the same Android debug keystore meets this requirement. RND Tranzit checks
the caller package `com.example.launcherapp_a4` and its signer before sharing.
Use the journal button for testing. Starting the link from a shell does not
supply the trusted caller.

## Build and test from the repository root

```powershell
.\gradlew.bat :androidApp:assembleDebug :shared:jvmTest --tests '*HistoryShareTest'
Set-Location launchers/caio_travel_journal
.\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest
```

## Local web development

Run `./gradlew :webApp:jsBrowserDevelopmentRun` in the repository root and
again in this directory in a second terminal. Open the journal at
[localhost port 8081](http://localhost:8081). Its local links target the
planner on port 8080. Keep port 8081 reserved for this journal during testing.
The supplied web launcher targets local development.
