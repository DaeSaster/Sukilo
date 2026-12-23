<p align="center">
  <img src="design/branding/sukilo.svg" alt="Sukilo" width="360">
</p>

<p align="center">An offline Android point of sale for products priced by the kilogram.</p>

## Development

Sukilo uses Kotlin, Jetpack Compose and Room. The current build is for testing with sample data. See the [device checklist](outputs/Sukilo-device-check.md) for an example order.

Back up the register before upgrading, replacing data or uninstalling. Version 0.4.1 reads backup formats 1 and 2 and writes format 2. Versions before 0.4.0 cannot read format 2. Keep exported files private because they are unencrypted.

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

The APK is at `android/app/build/outputs/apk/debug/app-debug.apk` and uses the separate application ID `com.sukilo.pos.debug`. Use sample orders for testing. On Windows, `outputs\Open-Sukilo.cmd` opens the dedicated `Sukilo_API_37` emulator.

[Cash register milestone](https://github.com/DaeSaster/Sukilo/milestone/2) · [Implementation plan](outputs/Sukilo-plan.md) · [Storage and recovery](outputs/Sukilo-storage.md) · [GitHub workflow](outputs/Sukilo-GitHub-workflow.md)

## Project reference

- The repository root holds the project notes and design. Open `android/` in Android Studio.
- The project remote is [DaeSaster/Sukilo](https://github.com/DaeSaster/Sukilo). See [Contributing](CONTRIBUTING.md) for the review process.
- Run `. .\tools\Enter-Sukilo.ps1` in Windows PowerShell to select the standard Studio SDK and JDK for that shell. Run `python tools/check_repository.py` to check staged files.
