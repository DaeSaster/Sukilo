# Sukilo

Sukilo is an offline Android point of sale for products priced by the kilogram. A cashier can enter a weight or a customer's budget in Philippine pesos, take cash and look up a receipt on one phone.

## From order to receipt

- **Overview** opens on launch. Check daily sales, receipt count, average sale and totals by product, or resume an unfinished order.
- **Products** lets you change the starting catalog and price per kilogram. Earlier receipts keep their original names and rates.
- **Sell** accepts fraction buttons, decimal kilograms and peso budgets. Tap **OK** to add each item. Remove or correct items here before payment.
- **Checkout** shows each line and the order total. Choose **Exact**, **₱500**, **₱1,000** or **Custom**. A short payment shows the missing amount and blocks completion.
- **Sales** lets you browse a date, reopen a read-only receipt, or back up and restore the register.

For example, 0.625 kg at ₱280/kg costs ₱175. Add a ₱25 budget item and the order totals ₱200. Receiving ₱500 gives ₱300 change. Only ₱200 counts toward sales.

## Data and scope

The app uses Kotlin, Jetpack Compose and a local Room database. No account or network connection is needed to sell. A budget order records the requested price and an estimated weight. Sukilo does not connect to a scale or process electronic payments.

This is a **cash-only test build**. Use sample data. Completed sales cannot be voided. Make a backup before replacing a register or uninstalling the app, and keep exported files private because they are unencrypted.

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
