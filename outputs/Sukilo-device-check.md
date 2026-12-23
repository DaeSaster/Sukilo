# Sukilo · Cash register QA

**0.4.1-debug · Android 8.0 or newer · English · Cash only**

Use sample orders. Back up the register before updating. An uninstall can erase the test register. Keep real business records separate.

## Open the app

- **Windows** · Double-click [Open-Sukilo.cmd](Open-Sukilo.cmd) in the project’s outputs folder. Wait for the virtual phone. The launcher targets only the existing Sukilo_API_37 emulator and preserves its data. It installs the local QA copy named `Sukilo-0.4.1-debug.apk` when present. Otherwise it uses the [Android Studio debug build](../README.md#run-the-android-app).
- **Samsung Galaxy A72** · Copy the current APK from `outputs` to the phone and open it from My Files. Choose **Update** if a previous QA build is installed. If Android blocks installation, keep the existing app and report the warning. Older local builds are in `outputs/archive`.
- **Launcher** · Look for **Sukilo** with a strawberry-pink S, teal shadow and two sparkles on cream. Themed icons may use the phone's colors. Check that the in-app wordmark uses the same pink and teal.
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
| Tap the arrow beside the total. Tap the empty cash field, enter 150 and tap OK. Reopen it, enter 200 and tap OK. | Short shows −₱10 and blocks payment. ₱200 gives ₱40 change. |
| Complete sale. Open Sales and tap the newest receipt. | PAID. Count increases by one and daily sales increase by ₱160. |
| In Products, tap the first item's pencil. Change its rate from ₱280/kg to ₱300/kg. Reopen the paid receipt. | Original rate remains ₱280/kg. A new ½ kg costs ₱150. Restore the starting price afterward. |

## Check the payment shortcuts

1. On a fresh order, select a product priced at ₱280/kg. Tap **Custom kg**, enter **0.625** and tap **OK** on the keypad. Expect a ₱175 preview and no order line yet. Tap **OK** on Sell to add it. Add ¼ kg of a ₱100/kg product. Expect ₱200.
2. Open Checkout. The cash field starts blank with no caret. **Exact** returns ₱0, **₱500** returns ₱300 and **₱1,000** returns ₱800. Tap the field, type a different amount and press Android Back. Verify the previous amount remains.
3. Tap the cash field, enter **350** and tap **OK**. Check for ₱150 change on Checkout. Tap the pencil to return to Sell. Reopen Checkout. Both items should remain and the cash field should be blank.
4. Enter 350 again, tap **OK** and complete the sale once. Check that the receipt shows cash and change, and that Overview increases by ₱200.

## Check the four keypads

Open **Custom weight**, **Custom budget**, **Price per kg** and **Cash received**. For each one, check these details.

- A sheet opens over the current screen. Check for a decimal point, backspace, **OK** and a top-right **×**. There should be no clear key, orange hint or preview inside the sheet.
- Digits align right. Look for a gray **₱** at the far left for money, **kg** after a weight and **/kg** after a product price.
- Enter a digit, correct it with backspace and cancel with **×**. Repeat with Android Back. The original value or selection should survive both cancellations.
- Try a fourth decimal place for kilograms and a third for money. Neither extra digit should appear.

## Check entry and correction controls

1. In Products, tap a name or price. Neither should open the editor. Use **+** to create a sample product. Type its name with the Android keyboard. Enter **100.02** for its price, tap **OK** and then **Save product**. Use the pencil to reopen it.
2. In Sell, choose a product. Expect a pink product and mint selections with no checkmarks. Check the smaller gray prices on both white and colored backgrounds. Tap an active product, mode or preset again to clear that selection. Try ¼ kg followed by ½ kg. Expect only ½ kg. Try ₱100 followed by ₱150. Expect only ₱150.
3. Enter a custom budget and tap **OK** on the keypad. Check the estimated weight on Sell. Tap **OK** on Sell to add one line. Leave Sell before confirming a second line, then return. Only the confirmed item should remain.
4. Tap the bin in Sell. Verify the item count and total. Try **No**, **×** and Android Back separately. Each should keep the order. Repeat and choose **Yes**. Expect an empty order, disabled checkout and unchanged sales.
5. Record another sample sale. Open Sales and check that **Paid** is selected by default. Choose the original sale date and open the earlier ₱200 receipt. Tap **Void sale** and check the receipt number and total. Try **No**, **×** and Android Back separately. Verify sales remain unchanged. Repeat and choose **Yes**.
6. Check **Voided** on the original date. Expect a **VOIDED** receipt under the same number. Reopen it to verify that it cannot be voided twice. Return to **Paid** and check that the later sale remains, the paid count drops by one and revenue falls by ₱200. For a sale made today, check the average and product totals in Overview too.
7. In Products, edit the sample product from step 1. Tap **Remove product** and check the name and ₱100.02/kg rate. Try **No**, **×** and Android Back separately. Each should return to the editor. Repeat and choose **Yes**. The product should disappear from Products and Sell. Existing receipts should stay unchanged.

## Try a busy shift

1. Confirm the same ¼ kg item twice as separate lines. Remove each line individually. Try a custom 0.675 kg at ₱280/kg and expect ₱189.
2. Turn on airplane mode, turn off Wi-Fi, leave an unpaid order at checkout with cash entered, close and reopen the app. Confirm that the items remain, cash is blank, and the voided receipt stays excluded. Restore connectivity afterward.
3. Rotate the phone, enlarge text and return to the default size. Watch for missed taps, slow transitions, clipped prices or a keypad that makes **OK** unreachable.
4. In Sales, open the three dots and choose **Back up data**. Keep the unencrypted file private. On a separate disposable register, choose **Restore backup**, check the preview and cancel first. Confirm only when replacing all of that test register is safe. Compare confirmed items, rates, receipt numbers, void status and totals. Check import of a version 1 backup too. Older builds cannot read version 2 backups.

## Report a finding

Include the phone model, Android version, screen, taps, expected result and actual result. Mention if it happens twice. Omit device IDs, real receipts and personal notifications.
