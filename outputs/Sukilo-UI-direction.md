# Sukilo | Market daybook

This page describes the original prototype. For the current Android workflow, see the [implementation plan](Sukilo-plan.md) and [phone checklist](Sukilo-device-check.md).

**Sukilo** combines suki and kilo. The owner chose this spelling for the app and project. The lowercase logo is a styling choice.

[Try the four screens](./Sukilo-preview.html) · [View the full image](./Sukilo-four-screens.png) · [Implementation plan](./Sukilo-plan.md)

![Sukilo from Products through Sales](./Sukilo-four-screens.png)

## Interaction for review

1. On **Products**, edit names and kilo prices or tap Start selling. The product tiles use text, so a rename needs no new artwork.
2. On **Sell**, choose the ₱280/kg item, By budget and ₱100. The pending item shows about 357 g. Tap **OK** to put it on the order.
3. Choose the ₱120/kg item, By weight and ½ kg. Check the ₱60 preview beside the pink OK button. The confirmed order is still ₱100. OK brings it to ₱160.
4. Use **×** to remove a confirmed line before checkout. Removing the second item leaves ₱100. Add it back to continue the example. Every OK creates a separate line, even if it repeats a product.
5. **Checkout** opens **Receipt**. Enter ₱200 and read ₱40 change. The cashier can still edit or remove items. **Complete sale** saves one simulated payment and marks the slip paid.
6. **Sales** lists the day's receipts and total. Tap a row to reopen the original slip. Three sample receipts illustrate the table. Refreshing the mock-up resets its data.

The back arrow beside the pending selection undoes one weight tap. Weight taps add together before OK, so 1 kg and ½ kg make one 1½ kg item. Selecting another budget replaces the current budget. Switching products or modes clears the pending selection. Checkout is unavailable while an item is pending or the order is empty.

## Visual choices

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
