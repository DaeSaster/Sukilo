# Sukilo · Cash register QA

**0.4.0-debug · Android 8.0 or newer · English · Cash only**

Use sample orders. Back up the register before updating. An uninstall can erase the test register. Keep real business records separate.

## Open the app

- **Windows** · Double-click [Open-Sukilo.cmd](Open-Sukilo.cmd) in the project’s outputs folder. Wait for the virtual phone. The launcher targets only the existing Sukilo_API_37 emulator and preserves its data. It installs the local QA copy named `Sukilo-0.4.0-debug.apk` when present. Otherwise it uses the [Android Studio debug build](../README.md#run-the-android-app).
- **Samsung Galaxy A72** · Copy the current APK from `outputs` to the phone and open it from My Files. Choose **Update** if a previous QA build is installed. If Android blocks installation, keep the existing app and report the warning. Older local builds are in `outputs/archive`.
- **Launcher** · Open the apps list and look for **Sukilo** with an S and two sparkles. Themed icons may use the phone's colors. To keep it on the home screen, long-press the icon and choose **Add to Home** or drag it into place.
- **Launch** · A cold start opens Overview. Check the daily total or tap **Back to order** to resume a draft. A new register has four sample products in Products. Returning from another app keeps the current screen.

The first emulator boot can take a few minutes. If Android reports that System UI is taking too long during startup, choose **Wait**. Report repeated warnings or any warning naming Sukilo.

The Windows launcher uses the computer's graphics hardware. If the emulator window stays blank or your graphics driver is incompatible, close the virtual phone and run `.\outputs\Open-Sukilo.ps1 -Graphics software` in PowerShell from the project root. A running emulator keeps its current renderer.

## Two-minute checkout

| Try this | Expected result |
| --- | --- |
| Tap Start selling and select an item at ₱280/kg. Choose By budget and ₱100. | About 357 g. No charge until OK. |
| Tap OK twice quickly. | One ₱100 line. The selection clears. |
| Select an item at ₱120/kg. Choose By weight if needed, then ½ kg and OK. | Two lines totaling ₱160. |
| Remove the second line with × and add it again. | ₱100 after removal, then ₱160. |
| Tap the arrow beside the total. Tap the empty cash field, enter 150 and tap Done. Change the amount to 200. | Short shows −₱10 and blocks payment. ₱200 gives ₱40 change. |
| Complete sale. Open Sales and tap the newest receipt. | PAID. Count increases by one and daily sales increase by ₱160. |
| In Products, tap the first item's pencil. Change its rate from ₱280/kg to ₱300/kg. Reopen the paid receipt. | Original rate remains ₱280/kg. A new ½ kg costs ₱150. Restore the starting price afterward. |

## Check the payment shortcuts

1. On a fresh order, select a product priced at ₱280/kg. Tap **Custom kg**, enter **0.625**, tap **Use weight**, then **OK**. Add ¼ kg of a ₱100/kg product. Expect ₱200.
2. Open Checkout. **Exact** returns ₱0, **₱500** returns ₱300 and **₱1,000** returns ₱800. Type a different amount and press Android Back to cancel the edit. Check that the previous amount remains.
3. Tap the cash field and enter **₱350**. Check for ₱150 change while typing. Tap **Done** and then the pencil to return to Sell. Reopen checkout. Both items should remain and the cash field should be blank.
4. Enter ₱350 again and complete the sale once. Check that the receipt shows cash and change, and that Overview increases by ₱200.

## Check entry and correction controls

1. In Products, tap a name or price. Neither should open the editor. Use **+** for a new sample product and the pencil for edits. Check that names use the Android keyboard and prices use the numeric keypad. Try ₱100.02 and reject a third decimal place.
2. In Sell, choose a product. Expect a pink product and mint selections with no checkmarks. Check the smaller gray prices on both white and colored backgrounds. Tap an active product, mode or preset again to clear that selection. Try ¼ kg followed by ½ kg. Expect only ½ kg. Try ₱100 followed by ₱150. Expect only ₱150.
3. Enter a custom budget and check the estimated weight. Test clear, decimal, backspace and cancel. Check that only **OK** adds a line. Leave Sell before confirming a second line, then return. Only the confirmed item should remain.
4. Tap the bin in Sell. Verify the item count and total, then choose **Keep order**. Repeat and choose **Discard all**. Expect an empty order, disabled checkout and unchanged sales.
5. Record another sample sale. Open Sales and check that **Paid** is selected by default. Choose the original sale date and open the earlier ₱200 receipt. Tap **Void sale**, check the receipt number and total, then cancel. Verify that sales remain unchanged. Repeat and confirm.
6. Check **Voided** on the original date. Expect a **VOIDED** receipt under the same number. Reopen it to verify that it cannot be voided twice. Return to **Paid** and check that the later sale remains, the paid count drops by one and revenue falls by ₱200. For a sale made today, check the average and product totals in Overview too.

## Try a busy shift

1. Confirm the same ¼ kg item twice as separate lines. Remove each line individually. Try a custom 0.675 kg at ₱280/kg and expect ₱189.
2. Turn on airplane mode, turn off Wi-Fi, leave an unpaid order at checkout with cash entered, close and reopen the app. Confirm that the items remain, cash is blank, and the voided receipt stays excluded. Restore connectivity afterward.
3. Rotate the phone, enlarge text and return to the default size. Watch for missed taps, movement that feels slow, clipped prices or a keyboard covering change.
4. In Sales, open the three dots and choose **Back up data**. Keep the unencrypted file private. On a separate disposable register, choose **Restore backup**, check the preview and cancel first. Confirm only when replacing all of that test register is safe. Compare confirmed items, rates, receipt numbers, void status and totals. Check import of a version 1 backup too. Older builds cannot read version 2 backups.

## Report a finding

Include the phone model, Android version, screen, taps, expected result and actual result. Mention if it happens twice. Omit device IDs, real receipts and personal notifications.
