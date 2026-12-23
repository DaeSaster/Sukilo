# Sukilo register storage

[Issue #3](https://github.com/DaeSaster/Sukilo/issues/3) · [Implementation plan](Sukilo-plan.md) · [RegisterStore](../android/app/src/main/java/com/sukilo/pos/RegisterStore.kt) · [Storage format](../android/app/src/main/java/com/sukilo/pos/StorageFormat.kt)

A draft can change until payment succeeds. A paid receipt keeps the product names, rates and charges that the cashier saw at checkout. Editing a product never updates an existing receipt.

## Room schema v2

The upgrade from schema 1 adds one nullable integer column, `receipts.voidedAt`. Existing receipts start with a null value and keep their original numbers, payment fields and lines.

| Table | Identity | Contents |
| --- | --- | --- |
| `register` | One row at slot 1 | Business time zone, next receipt number and the editable state. Row existence records that initial setup ran. |
| `receipts` | Sequential number with a separate unique source draft ID | Payment time in epoch milliseconds, business date, cash, total, change, ordered receipt lines and optional void time in epoch milliseconds. An index covers date and time. |

The editable state contains a list of active products and one draft. The draft stores its unique ID, revision, ordered confirmed lines, selected product ID, weight or budget mode, pending taps and the cash field text. Each confirmed line stores its own ID, a product snapshot (ID, name and rate), mode, whole grams and charged centavos. In budget mode the amount is the entered budget and the grams are an estimate.

Each order owns a bounded JSON array of lines. Array order preserves the cashier's entry order. The app opens the complete receipt together and never joins it to today's catalog. Archiving removes a product from active choices. Its snapshots remain available in confirmed lines and paid receipts. An empty catalog stays empty when the app reopens.

The first database open captures the phone's time zone. Each payment stores its business date in that zone. For each date, count only receipts whose `voidedAt` is null and sum their line charges. Apply the same filter to averages, product totals and the latest paid receipt. Neither cash tendered nor change belongs in the revenue total. The MVP loads history newest first into memory. Move to date-filtered queries and paging if history grows large.

## Editable and paid states

1. `load()` initializes the catalog once. The app resumes the exact confirmed lines and original business zone. It clears pending selections and cash on a fresh launch. The storage reader still accepts older drafts with multiple taps.
2. A preset replaces the previous choice. Tapping the active preset clears it. **OK** confirms a separate line with a distinct ID, then resets the selection. Removing a line targets its ID. Discarding a draft requires confirmation and affects only the unpaid order. Order edits clear stale cash. The caller serializes mutations and calls `save()` after each change.
3. `save()` writes only active state. It rejects an older revision or a draft from a previous sale. Saving cannot rewrite a receipt or move the business into a different time zone.
4. `pay()` checks the source ID inside a Room transaction. A retry returns the earlier receipt. A new payment requires the exact persisted draft and revision, at least one line, no pending taps and sufficient cash.
5. The same transaction inserts the receipt, advances the sequence and replaces the draft with a new empty one. A failure before commit rolls everything back. After commit, a restart reads the paid receipt and the new draft.
6. To reopen a receipt, select its number from the loaded history. This keeps confirmed items in unfinished orders intact.
7. After confirmation, `voidSale()` updates the receipt by number only if `voidedAt` is null. A retry keeps the first void time. The original sale stays in history under its original number, with its date, source, cash and lines intact. A void never reuses a number or removes a draft line.

### Verification examples

| Case | Before | Action | Expected persistent state |
| --- | --- | --- | --- |
| A07 | A paid line records Item A at ₱280/kg. | Rename the product and change its price to ₱300/kg. | The original paid line still reads Item A at ₱280/kg. A new half kilo costs ₱150. |
| A11 | An unpaid order has a ₱100 item and a ₱60 item. Cash is ₱200. | Interrupt checkout after the insert and before the new draft is saved. Retry, then replay the payment after reopening. | The failed attempt leaves the entire draft intact. The successful retry produces one ₱160 receipt with ₱40 change. The replay returns that same number. |
| A15 | Two confirmed ¼ kg lines at ₱280/kg have separate IDs. | Remove one line and then the other. | The charge falls from ₱140 to ₱70 and then to ₱0. No receipt is created. |
| A18 | A ₱160 sale and a separate draft exist. | Void the receipt, retry and restart. | Sales drop by ₱160 exactly once. The original receipt, first void time and confirmed draft lines remain. |

## Backup and restoration

Use a private location for backups. The exported UTF-8 JSON contains business data in plaintext. The SHA-256 checksum detects corruption. Anyone able to edit and recalculate the file can alter it, so restore only trusted copies.

The version 2 export includes the catalog, draft, business zone, next receipt number, immutable lines, payment fields, source IDs and void timestamps. Version 1 backups remain readable. Their receipts have no void timestamps. Older builds cannot read version 2 files. The format requires the original encoding. Avoid hand editing, pretty printing or converting it through a spreadsheet.

- Preview reads and validates the backup without touching the database. Check the catalog, draft and receipt counts before confirming replacement.
- Restoring revalidates the file before opening a write transaction. A malformed or truncated file, invalid zone, duplicate identity, inconsistent price, incorrect sequence, broken checksum or mismatched payment fields aborts the import.
- Restoration replaces the complete register. A later sale on the current install will disappear if the restored backup predates it. Export a separate current copy before restoring. Use a disposable test install for recovery practice.
- The maximum backup size is 32 MiB with up to 200,000 receipts. Each saved order allows 500 lines, the catalog allows 500 products, and the reader accepts up to 1,000 taps in a legacy pending selection. Product names allow up to 80 characters. Rates are ₱1–₱9,999.99 per kg and an individual weight is 1–99,999 grams. Cash accepts up to 15 whole digits and two fractional digits. Only Complete sale records a payment.
- Preserve both exported Room schemas. Verify upgrades with an existing version 1 database and a version 1 backup on disposable installations. Check the next receipt number and the void status of every restored receipt. Never delete the database to resolve a version mismatch.

Run the [storage tests](../android/app/src/androidTest/java/com/sukilo/pos/RegisterStoreTest.kt) from `android/` with a running Android emulator.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.sukilo.pos.RegisterStoreTest"
```

The tests create disposable databases with unique names. Their cleanup touches only those databases.
