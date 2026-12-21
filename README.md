# Sukilo

An offline point of sale for a meat stall. One cashier, one Android phone. The first Kotlin and Compose debug build lets you verify installation and offline startup. Order entry and checkout are still in development.

## Run the Android preview

Open `android/` in Android Studio with SDK 37.0 and Build Tools 36.0.0 installed. Use the bundled JDK, sync the project, then run the debug variant on an Android 8.0 or newer test device. The first build needs internet access to download dependencies.

From the repository root in Windows PowerShell with the default Studio installation, run the following commands.

```powershell
. .\tools\Enter-Sukilo.ps1
Set-Location android
.\gradlew.bat :app:checkDebugAarMetadata :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
# With one running emulator or connected test device
.\gradlew.bat :app:connectedDebugAndroidTest
```

The APK is at `android/app/build/outputs/apk/debug/app-debug.apk` and uses the separate application ID `com.sukilo.pos.debug`. Launch it again in airplane mode. Expect an **Android preview** message.

[Android foundation milestone](https://github.com/DaeSaster/Sukilo/milestone/1) · [Implementation plan](outputs/Sukilo-plan.md) · [GitHub workflow](outputs/Sukilo-GitHub-workflow.md)

## Project reference

- The repository root holds the project notes and design. Open `android/` in Android Studio.
- The project remote is [DaeSaster/Sukilo](https://github.com/DaeSaster/Sukilo). See [Contributing](CONTRIBUTING.md) for the review process.
- Run `. .\tools\Enter-Sukilo.ps1` in Windows PowerShell to select the standard Studio SDK and JDK for that shell. Run `python tools/check_repository.py` to check staged files.
