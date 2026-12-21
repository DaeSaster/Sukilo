# Sukilo

An offline point of sale for a meat stall. One cashier, one Android phone. The Kotlin and Compose app handles weight and budget orders, cash payments, on-screen receipts and daily totals. Room keeps the register on the device.

## Run the Android app

Open `android/` in Android Studio with SDK 37.0 and Build Tools 36.0.0 installed. Use the bundled JDK, sync the project, then run the debug variant on an Android 8.0 or newer test device. The first build needs internet access to download dependencies.

From the repository root in Windows PowerShell with the default Studio installation, run the following commands.

```powershell
. .\tools\Enter-Sukilo.ps1
Set-Location android
.\gradlew.bat :app:checkDebugAarMetadata :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
# Only on a disposable emulator. This test records a sale and Gradle can uninstall the debug app.
.\gradlew.bat :app:connectedDebugAndroidTest
```

The APK is at `android/app/build/outputs/apk/debug/app-debug.apk` and uses the separate application ID `com.sukilo.pos.debug`. Use sample orders for testing. On Windows, `outputs\Open-Sukilo.cmd` opens the dedicated `Sukilo_API_37` emulator. The [QA checklist](outputs/Sukilo-device-check.md) covers a mixed sale and offline restart.

[Cash register milestone](https://github.com/DaeSaster/Sukilo/milestone/2) · [Implementation plan](outputs/Sukilo-plan.md) · [Storage and recovery](outputs/Sukilo-storage.md) · [GitHub workflow](outputs/Sukilo-GitHub-workflow.md)

## Project reference

- The repository root holds the project notes and design. Open `android/` in Android Studio.
- The project remote is [DaeSaster/Sukilo](https://github.com/DaeSaster/Sukilo). See [Contributing](CONTRIBUTING.md) for the review process.
- Run `. .\tools\Enter-Sukilo.ps1` in Windows PowerShell to select the standard Studio SDK and JDK for that shell. Run `python tools/check_repository.py` to check staged files.
