# Sukilo | Android UI direction

## Android 0.4.1

The approved **Strawberry (option B)** wordmark uses pink `#FA6598` with a teal offset `#397D73`. The launcher icon pairs the same S with two sparkles on cream `#FFF9F2`.

Open on **Overview**. Keep **Products**, **Sell** and **Sales** alongside it. Checkout and saved receipts open as details. On Sell, pink highlights the product and mint highlights the mode and amount. Tapping a selected option clears it. Choosing another amount replaces the selection.

### Number entry

All four keypads slide up over the current screen. Use large right-aligned digits and quieter gray units. Put **₱** at the far left for money. Keep the decimal point, backspace and a full-width **OK**. Omit the clear key, hints and preview strips. **×** and Android Back cancel the edit.

| Sheet | Display | What OK does |
| --- | --- | --- |
| Custom weight | 0.625 kg | Preview the charge on Sell. |
| Custom budget | ₱ at left, 100 at right | Preview the estimated grams on Sell. |
| Price per kg | ₱ at left, 280 /kg at right | Return the price to the editor for **Save product**. |
| Cash received | ₱ at left, 500 at right | Return to Checkout and show the difference. |

On Sell, a separate **OK** adds the previewed line. On Checkout, the cash field starts blank without a caret. Keep **Exact**, **₱500** and **₱1,000** as shortcuts. Only **Complete sale** records the payment.

### Confirmations

Use a rose question header with **×** at the top right. Show one identifying detail on the left and the amount on the right. For **Discard order?** show the item count and total. For **Void sale?** show the receipt number and total. For **Remove product?** show the name and price per kg. Place **No** on white and **Yes** on rose in equal-width buttons. Only **Yes** proceeds. **No**, **×** and Android Back cancel.

See the [implementation plan](Sukilo-plan.md) and [phone checklist](Sukilo-device-check.md) for acceptance checks.

## Original prototype · superseded

The following preview, interactions and palette document the original concept. Use the Android guidance above for current builds.

**Sukilo** combines suki and kilo. The owner chose this spelling for the app and project. The lowercase logo is a styling choice.

[Try the four screens](./Sukilo-preview.html) · [View the full image](./Sukilo-four-screens.png) · [Implementation plan](./Sukilo-plan.md)

![Sukilo from Products through Sales](./Sukilo-four-screens.png)

### Prototype interactions

1. On **Products**, edit names and kilo prices or tap Start selling. The product tiles use text, so a rename needs no new artwork.
2. On **Sell**, choose the ₱280/kg item, By budget and ₱100. The pending item shows about 357 g. Tap **OK** to put it on the order.
3. Choose the ₱120/kg item, By weight and ½ kg. Check the ₱60 preview beside the pink OK button. The confirmed order is still ₱100. OK brings it to ₱160.
4. Use **×** to remove a confirmed line before checkout. Removing the second item leaves ₱100. Add it back to continue the example. Every OK creates a separate line, even if it repeats a product.
5. **Checkout** opens **Receipt**. Enter ₱200 and read ₱40 change. The cashier can still edit or remove items. **Complete sale** saves one simulated payment and marks the slip paid.
6. **Sales** lists the day's receipts and total. Tap a row to reopen the original slip. Three sample receipts illustrate the table. Refreshing the mock-up resets its data.

The back arrow beside the pending selection undoes one weight tap. Weight taps add together before OK, so 1 kg and ½ kg make one 1½ kg item. Selecting another budget replaces the current budget. Switching products or modes clears the pending selection. Checkout is unavailable while an item is pending or the order is empty.

### Prototype visual choices

- Products and Sales use a guava-pink wordmark, green offset lettering, a circular shop stamp and a hand-drawn landscape with coconut palms. The paper tabs move between the price list and the sales log.
- Sell and Receipt use a compact header. Pink highlights the selected product, weight and confirmation button. Dark green identifies the checkout or payment action.
- The receipt uses a perforated edge, aligned amounts and a paid stamp after completion. Names and prices stay text-only.

| Color | Value | Role |
| --- | --- | --- |
| Paper | `#FFFAEE` | Order slips and lists |
| Ink | `#20221F` | Prices and names |
| Market green | `#094B37` | Main actions |
| Guava pink | `#FC5990` | Logo and OK |
| Blush | `#FFDADC` | Highlights and change |

The mock-up uses [Shrikhand](https://fonts.google.com/specimen/Shrikhand), [Archivo Black](https://fonts.google.com/specimen/Archivo+Black), [DM Sans](https://fonts.google.com/specimen/DM+Sans), [DM Mono](https://fonts.google.com/specimen/DM+Mono) and [Caveat](https://fonts.google.com/specimen/Caveat). Local font files and licenses are in `design/fonts`. The mock-up runs offline with embedded assets.
