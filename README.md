# Sukilo

Sukilo is an offline Android point of sale for products priced by the kilogram. A cashier can enter a weight or a customer's budget in Philippine pesos, take cash and look up a receipt on one phone.

## From order to receipt

- **Overview** opens on launch. Check daily sales, receipt count, average sale and totals by product, or resume an unfinished order.
- **Products** lets you add products with **+** or edit them with the pencil. Earlier receipts keep their original names and rates.
- **Sell** accepts fractions, decimal kilograms and peso budgets. Tap a preset again to clear it, or choose another to replace it. **OK** adds one item. Use **×** to remove a line or the bin to discard the entire unpaid order after confirmation.
- **Checkout** opens from the arrow beside the total. Choose **Exact**, **₱500** or **₱1,000**, or tap the empty cash field and enter another amount. Change updates as you type. **Done** closes the keypad. Only **Complete sale** records payment, and short payments are blocked.
- **Sales** opens on **Paid**. To correct an accidental payment, choose the original sale date, open the receipt, tap **Void sale** and confirm. This works even after later sales. The original receipt moves to **Voided** on that date and stops counting toward sales. You can also back up and restore the register from Sales.

For example, 0.625 kg at ₱280/kg costs ₱175. Add a ₱25 budget item and the order totals ₱200. Receiving ₱500 gives ₱300 change. Only ₱200 counts toward sales.

## Data and scope

The app uses Kotlin, Jetpack Compose and a local Room database. No account or network connection is needed to sell. A budget order records the requested price and an estimated weight. Sukilo does not connect to a scale or process electronic payments.

This is a **cash-only test build**. Use sample data. Confirmed order lines survive navigation and restarts. Pending selections and cash reset when you leave their screens or restart the app.

Back up the register before upgrading, replacing data or uninstalling. Version 0.4.0 reads earlier backups and writes version 2 backups, which older builds cannot read. Keep exported files private because they are unencrypted.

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
