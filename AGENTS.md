# Sukilo

Read the [GitHub workflow](outputs/Sukilo-GitHub-workflow.md) and [current phase](outputs/Sukilo-plan.md) when starting or resuming development. The owner's current instructions govern the task.

- Follow the four-screen flow. Select a product and weight or budget, then tap **OK**. Each confirmation adds one independently removable line. Only Complete sale records a payment.
- Keep work focused on the current phase. The lead integrates shared files and owns Git operations. Assign separate paths to workers. Report actual tests and gaps.
- Keep temporary checks under `work/` and real data outside Git. Review staged files by name before committing. Do not alter unrelated changes.
- Follow the owner's publishing instructions. A repository link alone does not authorize a push, issue, public comment, PR, merge or release.
- Keep draft UI images and direct preview links off the repository README until the owner approves showing them.
- Check existing issues before starting a feature. Use the milestone, type label, bracketed area and acceptance criteria. Include `Refs #N` for partial work or `Closes #N` for a complete fix in the PR body. Keep issues open until the criteria are met and the change reaches main.
- Use Conventional Commits for Git history. Write a separate PR title with bracketed areas and a plain-language outcome, such as `[Frontend] [Logic] Rapid OK taps add only one item`. Use the [PR template](.github/pull_request_template.md) and the area list in the workflow guide. Keep the squash commit subject in Conventional Commit format.

## Code Review Rules

Review the changed code and its callers. For each concrete regression, identify the affected lines, describe the cashier action that triggers it and explain the impact. Check for a regression test. Use synthetic examples and avoid including real receipts, credentials or identifiers in findings.

- **Money.** Use integer centavos and grams. Round a confirmed weight line once, half up. A second tap on the same preset clears it. A different preset replaces it. At ₱100.02/kg, ½ kg costs ₱50.01. Preserve support for reading legacy drafts with multiple weight taps. A ₱100 budget stays ₱100 even if the displayed weight is rounded.
- **Order state.** Pending selections must not change the total. Rapid duplicate confirmation adds one line. A fresh selection followed by OK adds another line. Removing a line clears stale cash and never changes a paid receipt.
- **Payment.** A short payment cannot complete. A retry, rapid tap or interrupted write must never duplicate a receipt, lose the draft before commit or count change as revenue.
- **Stored records.** Preserve original names, prices, dates and quantities after product changes, restarts, migrations and recovery. Flag destructive fallbacks or imports that can overwrite valid data without validation.
- **Privacy and build.** Check changes for sensitive logs, real sales data, signing material, unnecessary permissions and broken clean builds. Verify changes remain usable offline and at narrow widths with large text.

Report actionable findings locally. Post to GitHub only when authorized. Leave merge and release decisions to the owner.
