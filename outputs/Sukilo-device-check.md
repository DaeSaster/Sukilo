# Sukilo · Cash register QA

**0.3.0-debug · Android 8.0 or newer · English · Cash only**

Use sample orders. Completed payments stay in local history and cannot be voided in this build. An uninstall can erase the test register. Keep real business records separate.

## Open the app

- **Windows** · Double-click [Open-Sukilo.cmd](Open-Sukilo.cmd) in the project’s outputs folder. Wait for the virtual phone. The launcher targets only the existing Sukilo_API_37 emulator and preserves its data. It installs the local QA copy named `Sukilo-0.3.0-debug.apk` when present. Otherwise it uses the [Android Studio debug build](../README.md#run-the-android-app).
- **Samsung Galaxy A72** · Copy the current APK from `outputs` to the phone and open it from My Files. Choose **Update** if a previous QA build is installed. If Android blocks installation, keep the existing app and report the warning. Older local builds are in `outputs/archive`.
- **Launcher** · Open the apps list and look for **Sukilo** with an S and two sparkles. Themed icons may use the phone's colors. To keep it on the home screen, long-press the icon and choose **Add to Home** or drag it into place.
- **Launch** · A cold start opens Overview. Check the daily total or tap **Back to order** to resume a draft. A new register has four sample products in Products. Returning from another app keeps the current screen.

The first emulator boot can take a few minutes. If Android reports that System UI is taking too long during startup, choose **Wait**. Report repeated warnings or any warning naming Sukilo.

The Windows launcher uses the computer's graphics hardware. If the emulator window stays blank or your graphics driver is incompatible, close the virtual phone and run `.\outputs\Open-Sukilo.ps1 -Graphics software` in PowerShell from the project root. A running emulator keeps its current renderer.

## Two-minute checkout

| Try this | Expected result |
| --- | --- |
| Tap Start selling, Pork, By budget and ₱100. | About 357 g. No charge until OK. |
| Tap OK twice quickly. | One ₱100 line. |
| Tap Liver, By weight, ½ kg, then OK. | Two lines totaling ₱160. |
| Remove just the liver with × and add it again. | ₱100 after removal, then ₱160. |
| Checkout, choose Custom, enter 150 and tap Use ₱150. Repeat with 200. | Short shows −₱10 and blocks payment. ₱200 gives ₱40 change. |
| Complete sale. Open Sales and tap the newest receipt. | PAID. Count increases by one and daily sales increase by ₱160. |
| Change Pork to ₱300/kg in Products. Reopen the paid receipt. | Original rate remains ₱280/kg. A new ½ kg costs ₱150. Restore the starting price afterward. |

## Check the payment shortcuts

1. On a fresh order, select a product priced at ₱280/kg. Tap **Custom kg**, enter **0.625**, tap **Use weight**, then **OK**. Add ¼ kg of a ₱100/kg product. Expect ₱200.
2. Open Checkout. **Exact** returns ₱0, **₱500** returns ₱300 and **₱1,000** returns ₱800. Canceling a custom entry keeps the previous amount.
3. Enter **₱350** through Custom. The change should be ₱150. Use **Edit order** to return to Sell if a line needs removal. Complete the sale once.
4. Check that the new receipt shows cash and change, and that Overview increases by ₱200. Open a saved receipt from Sales and confirm it is read-only.

## Try a busy shift

1. With no items pending, try two ¼ kg taps, Undo and OK. Confirm the same item again and remove each line individually. Try a custom 0.675 kg of pork at ₱280/kg and expect ₱189.
2. Turn on airplane mode, turn off Wi-Fi, leave an unfinished order, close and reopen the app. Check the draft and the earlier receipt. Restore connectivity afterward.
3. Rotate the phone, enlarge text and return to the default size. Watch for missed taps, movement that feels slow, clipped prices or a keyboard covering change.
4. In Sales, open the three dots and choose **Back up data**. Keep the unencrypted file private. On a separate disposable register, choose **Restore backup**, check the preview and cancel first. Confirm only when replacing all of that test register is safe. Compare the draft, rates, receipt numbers and totals.

## Report a finding

Include the phone model, Android version, screen, taps, expected result and actual result. Mention if it happens twice. Omit device IDs, real receipts and personal notifications.
