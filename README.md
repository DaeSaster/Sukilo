# Sukilo

An offline point of sale for a meat stall. One cashier, one Android phone. The four-screen flow is approved. Phase 0 passed on the `Sukilo_API_37` Android 17 emulator. The next milestone is the first Kotlin and Compose debug build.

[Open the interactive mock-up](outputs/Sukilo-preview.html) · [See all four screens](outputs/Sukilo-four-screens.png) · [Design notes](outputs/Sukilo-UI-direction.md) · [Implementation plan](outputs/Sukilo-plan.md) · [GitHub workflow](outputs/Sukilo-GitHub-workflow.md)

![Four Sukilo screens](outputs/Sukilo-four-screens.png)

Open the downloaded HTML in a browser. Pick a product, choose a weight or budget, and tap **OK**. Use **×** beside a confirmed line to remove it. **Checkout** opens the receipt and cash entry. **Complete sale** adds the receipt to the preview’s Sales table. Reloading resets the sample data.

## Project reference

- The repository root holds the project notes and design. Open `android/` in Android Studio once the app is created.
- The project remote is [DaeSaster/Sukilo](https://github.com/DaeSaster/Sukilo). See [Contributing](CONTRIBUTING.md) for the review process.
- `design` contains the visual reference, design sources, local fonts and their licenses. `outputs` contains the current mock-up and plan. `work` holds preview tooling and older captures.
- Run `. .\tools\Enter-Sukilo.ps1` in Windows PowerShell to select the standard Studio SDK and JDK for that shell. Run `python tools/check_repository.py` to check staged files.
