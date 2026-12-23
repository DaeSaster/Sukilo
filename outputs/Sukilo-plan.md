# Sukilo | Android implementation plan

**Project reference · Android 0.4.1-debug · Cash register QA**

Sukilo is an offline point of sale for one cashier on one Android phone. The cashier selects a product, taps a fraction or a peso amount, sees the total, takes cash and can reopen the saved receipt. Choose a product and an amount, then press **OK**. Only confirmed items count toward checkout.

**Recommended build:** Kotlin, Jetpack Compose, Room and SQLite in Android Studio. Keep Flutter with Dart available if the course requires it. The product rules and test cases below work with either stack. Only one app will be built.

**Current checkpoint** · A fresh launch opens Overview. Products, Sell and Sales complete the tab bar. Checkout and paid receipts open as detail screens. The [QA checklist](Sukilo-device-check.md) covers the native app. Physical phone testing is pending.

The public Git repository uses `main` and points to [DaeSaster/Sukilo](https://github.com/DaeSaster/Sukilo). Follow the [GitHub workflow](Sukilo-GitHub-workflow.md) for commits, reviews, CI and publication. Use the approved [Strawberry branding (option B)](Sukilo-UI-direction.md) for the wordmark and launcher icon. Limit README visuals to branding. Keep feature screenshots and preview links off the README.

See the [Android foundation](https://github.com/DaeSaster/Sukilo/milestone/1) and [cash register](https://github.com/DaeSaster/Sukilo/milestone/2) milestones. Follow the [issue workflow](Sukilo-GitHub-workflow.md#from-issue-to-pull-request) for QA findings.

[Original four-screen concept (superseded)](./Sukilo-four-screens.png)

## 1. What the cashier gets

| Screen | What the cashier does | What the app remembers |
| --- | --- | --- |
| Overview | Check sales so far, receipt count, average and sales by product. | Resume an unfinished order or open the latest receipt. |
| Products | Add with **+** or tap a pencil to edit a product. Use the Android keyboard for the name and numeric keypad for the price. | Seed the four products once. Removed products stay out of the active list. |
| Sell | Tap a product tile and a weight or budget. Confirm with **OK**. Remove a line with **×** or tap the bin and confirm to discard the order. | Resume confirmed lines on return or restart. Clear unfinished selections on exit. |
| Receipt | Check line items, tap the pencil to return to Sell for corrections, enter cash and see change. Tap Complete sale. | Save the receipt once. Clear uncommitted cash when leaving checkout. |
| Sales | Choose a date and browse **Paid** by default. Open an earlier payment to void it after confirmation. Switch to **Voided** to inspect corrections. | Keep receipts on their original dates. Exclude voided sales from paid counts and revenue. |

Only Sell can remove items. Checkout opens from a confirmed order. Leaving an unpaid sale keeps the draft. A receipt opened from Sales returns to the same date.

| Sample item | Per kg | ¼ kg | ½ kg | ¾ kg |
| --- | ---: | ---: | ---: | ---: |
| A | ₱280 | ₱70 | ₱140 | ₱210 |
| B | ₱120 | ₱30 | ₱60 | ₱90 |
| C | ₱100 | ₱25 | ₱50 | ₱75 |
| D | ₱160 | ₱40 | ₱80 | ₱120 |

- **By weight** offers ¼, ½, ¾, 1 and 2 kg plus custom kilograms with up to three decimal places. Show the peso price beneath each preset. Use smaller gray text for prices, pink for the selected product and mint for the mode and amount. A different preset replaces the first. Tapping a selected product, mode or preset again clears the corresponding choice.
- **By budget** uses the same positions for ₱50, ₱100, ₱150, ₱200, ₱500 and a custom peso amount. Display the estimated grams in text. Charge the stated amount. A new budget replaces the pending amount.
- **Number entry** uses one bottom sheet for custom weight, custom budget, price per kg and cash received. Keep digits prominent, gray ₱ at the far left for money and gray kg or /kg after the value where applicable. Offer a decimal point, backspace and **OK**. Omit the clear key and hints. **×** and Android Back cancel without applying edits. **OK** applies a valid value to the underlying screen.
- **Sell** shows the pending quantity and subtotal beside **OK**. After a custom entry, tap **OK** on Sell to add the line. Changing product or mode clears a pending selection. Until confirmation, the total stays unchanged. Pressing **OK** twice must never add the same pending item twice. Keep checkout disabled for an empty order or while an item is pending.
- **Checkout** opens from the arrow beside the total. Offer Exact, ₱500, ₱1,000 and a blank cash field without a caret. After keypad **OK**, show the shortage, exact payment or change on Checkout. Disable payment when cash is short. Clear stale cash after any order edit. Only **Complete sale** records payment.
- **Confirmations** pair the item count with the order total for discard, the receipt number with the total for void and the product name with its saved rate for removal. **No**, **×** and Android Back cancel. Only **Yes** proceeds. Keep recovery and backup warnings separate.
- **First release** covers cash sales and a daily tally. Keep photos, scale integration, printing, sign-in, cloud sync and inventory out of the first release. Add utang later with separate records for balances and repayments so sales and money received remain distinguishable.

## 2. Tool choice and course options

The Android team recommends [Kotlin](https://developer.android.com/kotlin/first) and [Jetpack Compose](https://developer.android.com/compose) for modern native development. This project exercises local data, device lifecycle, testing and packaging on the platform the owner uses. Android Studio already provides the relevant device and SDK tools on this computer.

| Layer | Native Android path | If the class chooses Flutter |
| --- | --- | --- |
| Editor and language | Android Studio, Kotlin | Android Studio or VS Code, Dart |
| Screens | Compose and Material 3 | Flutter Material widgets |
| Screen state | ViewModel, StateFlow and coroutines | A small controller with ChangeNotifier or the course pattern |
| Local data | Room over SQLite | SQLite through [sqflite](https://docs.flutter.dev/cookbook/persistence/sqlite) |
| Build and test | Gradle Wrapper, JUnit, Compose UI tests, Android instrumentation | Flutter SDK, pub, widget and integration tests, Android SDK for APKs |

**Java and VS Code.** Java is useful for reading existing Android apps. The JDK runs the build even when the app is entirely Kotlin. If class requires Java and XML layouts, retain the product rules, SQLite design and acceptance tests and revise the UI and language assignments before scaffolding. VS Code can edit the native source, but Android Studio provides integrated Gradle sync, device management and Compose previews.

**Decision point before phase 1.** Use native Android unless the syllabus or owner selects another path. If Flutter is selected, locate or install one stable [Flutter SDK](https://docs.flutter.dev/install/manual), use its bundled Dart, add its bin directory to the development shell, and run `flutter doctor -v` and `flutter devices`. Resolve Android warnings using the [Flutter Android checklist](https://docs.flutter.dev/platform-integration/android/setup), including the platform version that Flutter requests. Review any new license prompts with the owner. Use `flutter analyze`, `flutter test`, device integration tests and a signed APK build as the equivalent checks. Do not maintain parallel implementations.

## 3. Computer assessment and setup

At the initial inspection on 20 December 2026, the workspace contained the plan, design and preview. Phase 1 added the Android project and Gradle wrapper under `android/`.

| Component | Observed on this PC | Decision |
| --- | --- | --- |
| Windows | Windows 11 x64, about 15.3 GiB usable RAM and 173 GiB free on C at inspection | Run one emulator at a time. Prefer the actual phone for final acceptance. |
| Editors and Git | Android Studio 2026.1.3 configuration, build AI-261.26222.65.2613.15948027, VS Code 1.150.0 and Git 2.51.0 | Reuse the existing installations. |
| Java | Studio's bundled JBR and javac both reported 25.0.2 | Use this JDK for Gradle and the terminal. Set source and bytecode targets separately. |
| SDK | Android 17 platform 37.0 revision 2, Build Tools 36.0.0, Platform Tools 37.0.1 | Studio already points at the SDK. Checked android.jar, AAPT2, D8, APK signer and ADB. |
| Command-line tools | Installed and verified Android SDK Command-line Tools 24.0 during this assessment. Android CLI 1.1.17205650 located the SDK. | Use the SDK's android.exe for package checks. The installed sdkmanager forwards to it. |
| Devices | Emulator upgraded from 37.1.11 to 37.3.10 for the Android 17 AOSP x86_64 image, API 37.0 revision 6. WHPX usable. | `Sukilo_API_37` completed a cold boot and was shut down. No physical phone was connected. |
| Flutter | Android Studio contains Dart and Flutter plugin files. No working flutter or dart command found in the checked shell. | Plugins alone do not confirm an SDK. Defer the separate SDK unless selected. |
| Project dependencies | Gradle resolved the Android plugin and Compose dependencies. | The [version catalog](../android/gradle/libs.versions.toml) records the build inputs. Add Room when persistence begins. |

### Reproducible setup for the implementing agent

1. Use `C:\Program Files\Android\Android Studio` and `%LOCALAPPDATA%\Android\Sdk`. Check Studio's SDK Manager and project Gradle JDK. The terminal checks used process-local settings. No persistent change to Windows PATH or JAVA_HOME was made.
2. From the repository root, run `. .\tools\Enter-Sukilo.ps1` or use the equivalent settings below in a fresh PowerShell session. These affect only that session. Use the bundled JDK consistently in Studio and the terminal. See [Android environment variables](https://developer.android.com/tools/variables) and [Java in Android builds](https://developer.android.com/build/jdks).

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:Path = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\cmdline-tools\latest\bin;$env:ANDROID_HOME\emulator;$env:Path"
java.exe -version
android.exe --no-metrics info
android.exe --no-metrics sdk list
adb.exe devices
emulator.exe -accel-check
emulator.exe -list-avds
```

3. Start the existing `Sukilo_API_37` medium phone from [Device Manager](https://developer.android.com/studio/run/managing-avds) or use `emulator.exe -avd Sukilo_API_37`. In a second configured terminal check `adb.exe devices` and `adb.exe -e shell getprop sys.boot_completed`. Expect `1` with one emulator running. If rebuilding the environment, install the Android 17 AOSP x86_64 image for API 37.0, then create the medium phone. Surface new license prompts for the owner.
4. When the [physical phone](https://developer.android.com/studio/run/device) is available, the owner unlocks it, enables developer options and USB debugging, connects a data cable and approves the computer on the phone. The lead checks `adb.exe devices` and `adb.exe shell getprop ro.build.version.sdk` with one target selected. Use a device-specific selector when multiple devices are present. Do not store device identifiers in project notes. Disable debugging after testing if desired.
5. The proposed Android Studio project directory is `android/` under this Git root. Inspect it before creating anything. Proposed application ID is `com.sukilo.pos` with a separate `.debug` suffix for test builds. Confirm the release ID before the first live install. Keep this plan and the approved screen design together in `outputs`. The reference image and mock-up sources live in `design`.

### Native dependency baseline

| Part | Proposed selection | Verification |
| --- | --- | --- |
| Android platform | Compile and target API 37. Provisional minimum API 26 for built-in date and time support. | Confirm phone API first. If it is older, check library minimums and date desugaring before adjusting. See [Android 17 setup](https://developer.android.com/about/versions/17/setup-sdk). |
| Build | Android Gradle Plugin 9.3.3, Gradle Wrapper 9.5.0, default Build Tools 36.0.0. JBR 25 for Gradle, Java and Kotlin bytecode target 17. | Check [Studio compatibility](https://developer.android.com/build/releases/about-agp), [AGP 9.3](https://developer.android.com/build/releases/agp-9-3-0-release-notes) and [Gradle JVM support](https://docs.gradle.org/current/userguide/compatibility.html). Verify wrapper checksum and actual JDK. |
| Kotlin and UI | AGP built-in Kotlin, matching Compose compiler plugin, [Compose BOM 2026.09.00](https://dl.google.com/dl/android/maven2/androidx/compose/compose-bom/2026.09.00/compose-bom-2026.09.00.pom) candidate, Material 3, Activity Compose, lifecycle runtime and ViewModel Compose, navigation and coroutines. | Follow [built-in Kotlin](https://developer.android.com/build/migrate-to-built-in-kotlin) and [Compose setup](https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler). Avoid applying a second Kotlin Android plugin. Pin non-BOM dependencies separately. |
| Storage | Room 2.8.5 candidate, runtime, compiler through compatible KSP2, Room schema exports and migration tests. | Confirm [Room releases](https://developer.android.com/jetpack/androidx/releases/room). Run code generation and an actual database test. |
| Tests | JUnit, coroutines test, AndroidX Test runner, Room testing, Compose UI test JUnit and debug test manifest. | Resolve from Google Maven and Maven Central. Keep test dependencies out of release builds. |

**Compatibility decision.** The December BOM selects UI 1.13.1, whose AAR metadata requires compile SDK 37.1. The installed toolchain targets 37.0. Start with the September BOM selecting UI 1.12.1 and Material 3 1.4.0. The first sync should test AGP's built-in Kotlin 2.2.10, the matching Compose compiler, KSP 2.3.16, Activity Compose 1.13.0, Lifecycle 2.10.0 and Navigation Compose 2.9.7. These are candidates pending dependency resolution. Run `.\gradlew.bat :app:checkDebugAarMetadata` early to catch transitive requirements.

The lead owns `gradle/libs.versions.toml`, build scripts, wrapper and manifest. Freeze the resolved versions after a green sync, compile, lint and launch. If a dependency requires a different SDK or Kotlin version, check its published requirements, change one compatible set and record why. No separate system Gradle, native C++ toolkit, server or Firebase is planned.

## 4. Architecture and business rules

Start with one app module and a single activity. Keep pricing independent of Android so it can be tested quickly. Follow [Android's architecture recommendations](https://developer.android.com/topic/architecture/recommendations). A tap goes to a ViewModel, which calls an order or product operation. The repository updates Room. The screen observes the resulting state and redraws. Screens do not calculate totals or write SQL. Use constructor injection and a small app-level container.

| Area | Responsibility |
| --- | --- |
| `app`, `navigation`, `ui/theme` | App wiring, four destinations, common components and theme. Only pass IDs between screens. |
| `domain` | Money, weights, pricing, grouping, payment and validation rules. No database or Android imports. |
| `data/local`, `data/repository` | Room schema, transactions, draft recovery, product and sales queries. |
| `feature/products`, `feature/sell`, `feature/receipt`, `feature/sales` | Each feature owns its screen, state, actions and ViewModel. |
| `backup`, `test`, `androidTest` | Explicit backup and recovery, local calculation tests and device tests. |

### Data to preserve

| Record | Fields and invariants |
| --- | --- |
| Product | Stable ID, display name, price per kg in centavos, active flag. Reject blank names, duplicate active names after trimming and case normalization, and nonpositive prices. Archive when removed. |
| App settings | Setup and seed flags and business time zone. Use the phone's zone at first setup, then preserve it. |
| Draft and pending item | Store a unique order ID and revision. Persist a separate line ID, position, product ID, name, rate snapshot, mode and exact input for each line confirmed on Sell. Keep unconfirmed selections separate from payable lines. |
| Receipt | Unique sequential receipt number, unique source draft ID, paid timestamp, business date, time zone, total, cash received and change in centavos, optional void timestamp. |
| Receipt line | Receipt ID, line position, product ID, original name and rate, mode, measured grams or budget centavos, optional estimated grams, final charge. Never join to today's prices to rebuild history. |

Use 64-bit integer centavos and grams. Parse currency exactly with up to two decimal places. Reject empty, negative, malformed or overflowing amounts before changing the order. Initial limits proposed for practice are ₱1–₱9,999.99 per kg and 1–99,999 g per input. Require a positive charge. Validate custom budgets against the weight limits.

- **Weight** uses one selection per item. Each confirmation on Sell creates an independent removable line, even for repeated products. Multiply grams by centavos per kg, divide by 1,000 and round half up once per line. Removing a confirmed item deletes that single draft line and clears stale cash input.
- **Budget** preserves each entered amount separately. Estimate grams by multiplying budget centavos by 1,000 and dividing by the rate, rounding to the nearest gram. ₱100 of Item A displays about 357 g. Repricing 357 g would incorrectly charge ₱99.96.
- **Payment** sums line charges. For a short payment show the difference still due. Otherwise show cash minus total. Disable repeated submission immediately. Within one Room transaction, re-read the draft and revision, validate payment, insert the receipt and snapshots, then clear that draft. A retry with the same ID returns the original receipt. On failure keep the draft and show a retry action.
- **History** uses the stored business date at payment. Index by date and time and show newest first. Count paid receipts once and sum charged totals. Neither change nor unfinished orders count as sales. A day with no sales shows ₱0 and zero receipts.
- **Corrections** to individual lines happen in Sell before payment. A confirmed void excludes an entire receipt from paid sales, including the average, product totals and latest receipt. The original receipt stays available under Voided with its original number. Room schema 2 adds a nullable void time. Backups use format 2 and the reader also accepts format 1.

## 5. Agent orchestration

**Codex leads and implements the work.** The owner can learn by following each demonstration. The owner is only needed for personal device controls, licensing decisions, signing-key custody and business decisions. The plan uses one lead and up to three workers at a time. When fewer workers are available, run the same tasks sequentially.

The lead owns shared interfaces, navigation, theme, Gradle, manifest, integrations, release steps and these notes. A and B work in separate areas after the lead agrees their inputs and outputs. C checks the work independently and owns cross-feature tests. A and B write their own focused tests. No two agents change the same file in a phase.

| Phase | Agent A | Agent B | Agent C | Lead's completion check |
| --- | --- | --- | --- | --- |
| 0 · Environment | Check SDK, JDK and CLI | Check dependency compatibility | Verify emulator and phone readiness | Passed on Sukilo_API_37. Verify the owner's phone before live use. |
| 1 · Foundation | Define domain values and validation | Sketch Room records and repository operations | Write independent examples from section 6 | Lead creates one Compose project on a topic branch, agrees on interfaces and wires a blank screen. Sync, build and launch on one target. |
| 2 · Pricing and storage | Implement pricing, OK, deselection, removal and change | Migrate Room, seed once, archive and persist drafts | Run numeric, invalid input and database reopening tests | Integrate with real storage. Verify no sample sales and no accidental reseeding. |
| 3 · Products and Sell | Build product list and edit form | Build text tiles, weight, budget, custom input, pending preview, explicit OK and removable order lines | Exercise touch targets, keyboard, large text and rapid taps | Complete a mixed draft through the UI. Navigation and restart preserve it. |
| 4 · Receipt and Sales | Implement checkout transaction, history queries and duplicate protection | Build payment, paid receipt and sales table against agreed interfaces | Test short cash, double taps, failed writes and midnight | A paid order appears exactly once. Repricing and archiving leave its receipt unchanged. |
| 5 · Recovery | Validate migrations, draft ordering and process recovery | Implement user-controlled backup, validation and import | Test airplane mode, interrupted writes, corrupt import and signed update on test data | Verify a restore to a separate test install with matching receipts, totals and next number. |
| 6 · Delivery | Fix verified calculation or storage defects | Fix verified accessibility or UI defects | Independently rerun the acceptance suite on the phone | Lead builds and verifies a signed APK, tests an in-place update and records install and recovery instructions. |

### How each handoff works

1. **Before dispatch**, the lead gives each worker the phase, expected input and output, exact files it may edit, tests and explicit exclusions. Freeze the data contracts before parallel implementation.
2. **During work**, UI agents can use in-memory test data until storage is ready. Keep demo records out of release data. A worker requesting a shared interface change sends it to the lead. Run dependent tasks in order and serialize emulator operations.
3. **Return report** includes changed paths, tests run and outcomes, failures, assumptions and follow-up requests. An unrun test is marked pending.
4. **Integrate** the domain and storage work before UI wiring. The lead reviews the combined diff, runs the relevant tests and shows one end-to-end demonstration. Failed checks return to their owner.
5. **Checkpoint** the passing version locally with the phase, build versions, proof of checks and next task. Update the plan in the project docs. No remote push or public distribution is part of this plan.

### Course practice at each milestone

| Phase | Short demonstration |
| --- | --- |
| 0 | Identify what the IDE, JDK, Android SDK, Gradle and emulator each do. |
| 1 | Trace a screen from the activity to a Compose function. Find one dependency in the version catalog. |
| 2 | Compare one half-kilo line with two separately confirmed quarter-kilo lines at ₱100.02/kg. |
| 3 | Follow a tap through the ViewModel and repository and explain why the UI updates. |
| 4 | Trace what happens if the cashier hits Complete sale twice. Compare a receipt snapshot with the current product. |
| 5 | Force-stop a test build, reopen it and explain the difference between UI state and saved data. |
| 6 | Compare debug and release IDs, explain signing and install a verified update. |

## 6. Acceptance checks

Run these checks with disposable data and the sample rates in section 1. Record results separately for each build.

| ID | Action | Expected result |
| --- | --- | --- |
| A01 | Clean install, remove a product, close and reopen | Four starting products and zero receipts on first run. Removed product stays hidden. |
| A02 | Item A → 1 kg → ½ kg → OK | Preview ₱280, then ₱140. Only OK adds a ½ kg line for ₱140. |
| A03 | Item C ¾ kg → OK, Item D ¼ kg → OK | ₱75 plus ₱40 gives ₱115. |
| A04 | Item A → By budget → ₱100 → OK, Item B → ½ kg → OK | About 357 g of A charged at exactly ₱100, plus ₱60 for B. Total ₱160. |
| A05 | Enter ₱150, then ₱200 for A04. Tap keypad OK for each amount. | Short shows −₱10 and completion is blocked, then change shows ₱40. Exact cash gives zero change. |
| A06 | Complete A04 twice rapidly, restart and open Sales | Only one receipt. Daily total increases by ₱160 and count by one. |
| A07 | Rename Item A and change the price to ₱300/kg, then reopen A04 | Prior receipt still shows the old name and ₱280/kg. A new half kilo costs ₱150. |
| A08 | At ₱100.02/kg, tap ¼ kg twice before OK, then choose ½ kg | First tap previews ₱25.01. The second clears the preview. Half a kilo costs ₱50.01. |
| A09 | Enter 0.675 kg at ₱280/kg, then try zero, negative or incomplete input | ₱189 for the valid item. Bad entries leave the draft unchanged. |
| A10 | Start a draft, scroll history, rotate, force-stop, reopen offline | Draft and history survive. No network is needed. |
| A11 | Simulate a write failure before commit and an interruption just after commit | First case retains a retryable draft. Second case recovers one receipt without double counting. |
| A12 | Finish one sale before midnight and another just after, then change device zone | Each appears on its original business date. Empty days show zero. |
| A13 | Back up, restore to a separate test installation, attempt a corrupt import, then test an upgrade | All totals and receipt IDs match. Bad data leaves existing records intact. The next receipt ID is unique. |
| A14 | Confirm ₱100 of A. Select ½ kg of B, then OK. Remove only B with ×. | ₱100 before OK, ₱160 after OK and ₱100 after removal. Checkout shows only A. |
| A15 | Confirm the same product twice as separate items. Remove one and then the other. | Two independently removable lines. The final removal returns the total to zero and disables checkout. |
| A16 | Change product or mode before confirmation. Enter a custom weight, tap keypad OK and double-tap OK on Sell. | The keypad updates the preview. Sell adds just one line for the new weight. |
| A17 | Tap the order bin. Check the count and total. Choose No, then repeat and choose Yes. | No keeps the order intact. Yes clears only the unpaid order. |
| A18 | Select an earlier date in Sales, open a paid receipt, cancel a void and then confirm it. Restart offline. | Cancel changes nothing. The original number appears in Voided on the original date. Paid totals fall once and later sales remain intact. |
| A19 | Upgrade from 0.3.0 with a confirmed draft and saved receipts. Import a version 1 backup on a disposable installation, then void a sale and round-trip a version 2 backup. | The upgrade preserves confirmed lines, dates and receipt numbers. The version 2 backup retains the void. |
| A20 | Leave Sell with a pending amount or leave checkout with cash entered, then return. | Confirmed lines remain. Pending selections and stale cash clear. |
| A21 | Open all four keypads. Edit with backspace. Cancel with × and with Android Back. | The previous value or selection survives cancellation. No extra line, saved price or payment appears. |
| A22 | Use ₱500 on a ₱200 order. Open the cash field, enter 350 and cancel. Repeat with OK. | Change remains ₱300 after cancellation and becomes ₱150 after OK. The sale is still unpaid. |
| A23 | Try No, × and Android Back on discard, void and product removal. Then confirm removal of a sample product with Yes. | Cancellation leaves records and totals unchanged. Removing the product hides it from new orders and preserves prior receipts. |

### Verification and release

From `android/`, the lead runs the [Gradle Wrapper](https://developer.android.com/build/building-cmdline) with the configured JDK. Run the device suite on a disposable emulator. For phone testing use the [QA checklist](Sukilo-device-check.md).

```powershell
.\gradlew.bat --version
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

- **Offline data.** Keep business data in app-private storage. Inspect the merged manifest for unnecessary permissions. Configure [Android backup rules](https://developer.android.com/identity/data/autobackup) to exclude automatic cloud backup of the register. Verify the intended behavior on the actual device.
- **Recovery.** Provide a dated, versioned local export through the [system file picker](https://developer.android.com/training/data-storage/shared/documents-files). Include products, settings, draft, receipts, lines and sequence state. Treat exported files as private. Validate schema, totals, line references and IDs before import. Show a preview and require explicit confirmation before replacement. Test on disposable records first. Use [Room migrations](https://developer.android.com/training/data-storage/room/migrating-db-versions) and never erase live data to resolve a schema change.
- **Release.** Keep signing material outside the repository and chat. The owner keeps a protected backup of the release key. Configure [release signing](https://developer.android.com/studio/publish/app-signing), run `.\gradlew.bat :app:assembleRelease`, verify the APK signature with apksigner and record the checksum, application ID and version. Use the same signing identity and a higher version code for upgrades. Test over a prior signed test build without uninstalling it.
- **Before live use.** Test the four screens on the owner's phone with airplane mode enabled. Verify a backup independently, compare one trial day's totals against the existing tally and agree how to correct paid mistakes. Keep the existing tally during the trial.

## 7. Phase 0 verification record

| Check | Result on 20 December 2026 |
| --- | --- |
| SDK and runtime | SDK platform 37.0, Build Tools 36.0.0, Platform Tools 37.0.1 and command-line tools 24.0 verified. Android Studio JBR 25.0.2 runs Gradle 9.5.0. The distribution matched the [published SHA-256](https://services.gradle.org/distributions/gradle-9.5.0-bin.zip.sha256) of `553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746`. Use it for the wrapper distribution in Phase 1. |
| Virtual device | The image matched Google's catalog before installation. ADB reported a ready Android 17 x86_64 device on API 37, the boot flag was 1 and the Settings package was available. |
| Display controls | Tested changing the emulator from 1080 × 2400 at 420 dpi to 720 × 1520 with 130% font scale. Restored the original size and 100% font scale, verified both, then shut down the emulator. This tests the environment only. Repeat with the actual app. |
| Prototype | The offline browser preview passed at 320 and 388 px. A clean local checkout showed the OK button and ₱130 change for ¼ kg at ₱280/kg paid with ₱200. |
| Repository | The initial baseline passed the repository checker in a clean local clone. The checker also rejected a missing design link and an ignored database in an isolated index. The first public [GitHub check](https://github.com/DaeSaster/Sukilo/actions/runs/50621080004) passed. |
| Outstanding work at Phase 0 | No physical device attached. Android app work starts in Phase 1. Room code generation and persistence tests follow in Phase 2. |

## 8. Current checkpoint

- [x] Four-screen design, starting prices, cash workflow and original arithmetic examples recorded.
- [x] Local workspace and Android tooling assessed. SDK command-line package installed and verified.
- [x] Agent responsibilities, handoff order, dependency candidates and acceptance examples documented.
- [x] Verify a usable emulator and Gradle runtime. Use Kotlin and Compose by default unless course requirements change.
- [x] Phase 1, issue #1 · Create the project under `android/`, verify the wrapper, resolve dependencies, run metadata checks, build the first debug APK and launch it on `Sukilo_API_37`.
- [x] Validate inputs (#2), define [storage contracts](Sukilo-storage.md) (#3) and run Android CI (#4).
- [x] Implement payment and draft recovery (#6), four screens and motion (#7), and verified backup and restore (#8).
- [x] Earlier verification covered eight JVM tests and five API 37 emulator tests, including 320 dp width and 130% text with a fractional order and cash change. Keep captures local.
- [ ] Verify 0.4.1 on the phone using the [device checklist](Sukilo-device-check.md). Check Strawberry branding, four numeric sheets, payment shortcuts and all three confirmation dialogs.
- [ ] Check the owner's physical phone API before finalizing minimum support.
- [ ] Check the file picker and backup transfer between devices with sample data, test physical-device performance and verify release signing before live use. Defer debt and credit tracking.

### Issue #1 verification

The `build/1-android-foundation` branch added the first preview. This historical record covers 0.1.0 only. See the [build instructions](../README.md#run-the-android-app) and [phone checklist](Sukilo-device-check.md) for the current version.

| Check | Result |
| --- | --- |
| Build tools | Gradle 9.5.0 distribution and wrapper JAR checksums verified. AGP 9.3.3, Kotlin and Compose compiler 2.2.10, Compose BOM 2026.09.00, Activity 1.13.0 and SDK 37.0. |
| Reproducibility | A clean checkout built offline from cached dependencies and produced a debug APK identical to the main working copy. The APK signature verified. |
| Checks | Dependency metadata passed. Online lint found zero errors and five dependency update notices. The JVM test task had no source yet. Input validation tests belong to issue #2. |
| Instrumentation | One test passed on API 37. It checks the launch screen and preview notice across activity recreation. Pinning Espresso 3.7.0 fixed the earlier Android 17 input failure with transitive Espresso 3.5.0. |
| Emulator checks | Cold launches passed at 1080 × 2400, again in airplane mode with Wi-Fi off, and at 720 × 1520 with 130% text. The original display, text and connectivity settings were restored. Screenshots remain local. |

**Resume instruction for Codex** · Read this plan and the current device checklist. Earlier mock-ups are historical. Use this repository as the working copy. Read the [workflow guide](Sukilo-GitHub-workflow.md), check the current phase and preserve the approved four-screen flow. Use OK for both preset and custom entries. Report actual test outcomes and distinguish them from future checks.
