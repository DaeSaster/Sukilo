# Working on Sukilo with Git and GitHub

**Use short branches and pull requests into `main`.** A pull request gives this one-person project a place to review the diff, record checks and explain decisions. Keep a single stable branch. A second permanent development branch would add a merge step without helping this release.

[Implementation plan](Sukilo-plan.md) · [Screen design](Sukilo-UI-direction.md) · [Repository on GitHub](https://github.com/DaeSaster/Sukilo)

## What lives where

| Location | Purpose |
| --- | --- |
| Repository root | Git history, README, contribution rules, formatting and CI configuration |
| `android/` | Future Android Studio project, its Gradle wrapper, source, resources and tests |
| `design/` and `outputs/` | Design source, font licenses, shareable mock-ups and current decisions |
| `work/` | Local captures, tool downloads and scratch experiments. Excluded from Git |
| `.github/` | [Bug](../.github/ISSUE_TEMPLATE/bug.md) and [feature](../.github/ISSUE_TEMPLATE/feature.md) templates, [PR checklist](../.github/pull_request_template.md) and [repository checks](../.github/workflows/repository.yml) |

## First publication

The project directory is already a local Git repository. Its remote is `origin` at `https://github.com/DaeSaster/Sukilo.git`. The owner-provided remote was private and empty when inspected. Recheck before publishing. Never print authentication tokens or place them in the remote URL.

1. Review the staged paths and first commit. Run the repository checks below. Confirm the current Git author and email are appropriate for sharing.
2. Before publishing, inspect `git ls-remote --symref origin HEAD 'refs/heads/*'`. If any history appeared, fetch and compare it first. Preserve the remote commits. For a new GitHub README or license, start from that remote history and apply local changes on a branch. Avoid replacing an existing main branch.
3. Only when publication is authorized and the remote still has no branches, use `git push -u origin main` once to establish the reviewed baseline. The first push creates the target for later pull requests.
4. After that, work on topic branches. If authorization covers a branch push only, stop there. Opening a PR, posting comments, merging, changing settings or publishing a release each requires authorization covering that action.

## One change from idea to merge

Consider an example where tapping OK twice creates two receipt lines. This is a practice scenario. The steps also apply to a new feature or a documentation change.

### 1. Define the result

Describe the user's action, expected result and exact test. In the example, select Liver → ½ kg and tap OK twice quickly. Expect one ₱60 line. Intentionally selecting another ½ kg and confirming again should add a second line. Include the affected device and API for a defect. An issue is useful for substantial changes. A typo can be handled in a PR description.

### 2. Start clean

Run commands in the repository root. These commands assume that `main` has already been published. If there is uncommitted work, inspect it before changing branches. Preserve any edits made by the owner.

```powershell
git status --short --branch
git fetch origin --prune
git switch main
git pull --ff-only origin main
git switch -c fix/sell-double-confirm
```

Use short names like `feat/sell-budget`, `fix/receipt-rounding`, `test/history-midnight` or `docs/setup`. Keep unrelated changes in separate branches. Follow [GitHub Flow](https://docs.github.com/en/get-started/using-github/github-flow).

### 3. Edit, test and comment

- Make the smallest complete change that solves the example. Write a failing test first for a reproducible bug. Verify the fix and the closest opposite case.
- Comment on **why** a rule exists. For example, explain why a budget sale stores ₱100 even though the rounded 357 g would reprice to ₱99.96. Avoid narrating obvious button clicks. Document public business rules and unusual rounding behavior in KDoc.
- Keep calculations outside screen code. When data changes, include a schema migration, exported schema and an upgrade test. Never log receipt contents or customers' details.
- Update the relevant acceptance example and mock-up when interaction changes. Use sample data and crop personal details from screenshots.

### 4. Review and commit locally

Stage only files that belong together. Use `git add -p` to separate edits in an existing file and `git add -- path/to/file` for a new one. Check both the unstaged and staged diff. The local repository check reads the Git index, so stage the intended documentation before running it.

```powershell
git diff
git add -p
git diff --cached --stat
git diff --cached
git diff --cached --check
python tools/check_repository.py
git commit -m "fix(sell): prevent duplicate items on rapid confirmation"
git status --short --branch
```

Use the [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/) pattern `type(scope): short action`. Scope is optional. Each commit should have one purpose and a clear reason. Use a body when the tradeoff is not obvious.

| Type | Example |
| --- | --- |
| feat | `feat(sell): preview the amount before adding a cut` |
| fix | `fix(receipt): clear cash after an item is removed` |
| test | `test(pricing): cover half-centavo rounding` |
| refactor | `refactor(order): separate draft lines from payment` |
| docs | `docs(setup): explain emulator startup` |
| build, ci, chore | `ci(android): run debug lint on pull requests` |

### 5. Push and open a pull request

When authorized, push the current topic branch with `git push -u origin HEAD`. Later commits to the same branch need only `git push`. Open a PR into `main` using the repository template. Use a draft for unfinished changes and mark it ready after tests pass. Keep the title suitable for a squash commit.

- **Why** — describe the user problem. Link the real issue, for example `Closes #12` only if merging should close that issue.
- **What changed** — describe the behavior, decisions and scope.
- **Evidence** — include commands, outcomes, Android API, before and after screenshots for UI work, and skipped checks with reasons.
- **Risk** — mention order totals, saved receipts or migration consequences and a recovery plan.

### 6. Comment and revise

Use a line comment for one change and a PR summary for overall review. State the observed behavior, its consequence and the proposed test. A useful comment reads “With ₱150 cash on a ₱160 order I can still complete the sale. Please disable payment and assert ₱10 still due.” Label optional improvements as suggestions.

Reply on the same thread with the correction, commit and test result. If disagreeing, explain the tradeoff with evidence. Push follow-up commits to the same branch. Resolve the thread after confirming that the concern was addressed. Avoid rewriting published commits during review.

### 7. Merge and recover

As a solo developer, review the Files changed tab yourself. Do not require a second person's approval while there is no second reviewer. After the owner authorizes merging, use [squash merge](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/configuring-pull-request-merges/configuring-commit-squashing-for-pull-requests) for one descriptive main-branch commit per PR. Verify the merged result before retiring the branch. Sync local main with a fast-forward pull.

If main moves during review, fetch it, merge `origin/main` into the topic branch, resolve conflicts deliberately and rerun checks. Stop if a conflict changes a business rule or could lose work. For a regression already on main, use a new branch and `git revert <merged-commit>`, test it and review the revert in another PR. A migration rollback needs a data-safe plan. Reverting code alone cannot restore lost records.

## Checks by phase

| Stage | Local checks | GitHub checks |
| --- | --- | --- |
| Phase 0 | `git diff --cached --check` and `python tools/check_repository.py`. Verify references and exclusions. | The repository workflow runs on PRs targeting main and pushes to main once published. It checks tracked exclusions, local Markdown links and wrapper completeness if present. |
| Phase 1 | Sync, check dependency metadata, run unit tests, lint, debug build and emulator launch. | Add a separate Android job when the wrapper exists. Use read-only permissions, a compatible JDK and the same Gradle commands. |
| Phases 2–5 | Run pricing, draft, payment, Room migration and UI tests for changed behavior. Verify offline restarts. | Run fast checks on every PR. Run device tests on an emulator when available and document the exact result. |
| Phase 6 | Verify signed upgrade on disposable data, restore a backup, check receipt counts, totals and APK signature. | Tag only a verified, approved commit. No automatic release or signing from PRs. |

Once the Android project exists, run these from the repository root on Windows. The device suite needs a running test target.

```powershell
. .\tools\Enter-Sukilo.ps1
Push-Location android
try {
    .\gradlew.bat :app:checkDebugAarMetadata :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
    if ($LASTEXITCODE -ne 0) { throw "Build or check failed" }
    .\gradlew.bat :app:connectedDebugAndroidTest
    if ($LASTEXITCODE -ne 0) { throw "Device checks failed" }
} finally {
    Pop-Location
}
```

## Files, privacy and releases

- Track both Gradle launchers, wrapper JAR and properties, dependency catalog, source, resources, exported Room schemas, tests, instructions, font licenses and intentionally selected previews. On Windows, record the Unix launcher's executable bit once with `git update-index --chmod=+x android/gradlew`.
- [Git ignore rules](../.gitignore) exclude build products, local settings, the private reference image, scratch files, databases, signing keys and export folders. Use `git check-ignore -v -- path` to explain a rule. An ignored file can still be tracked if it was added earlier. [GitHub's guide](https://docs.github.com/en/get-started/git-basics/ignoring-files) explains the distinction.
- Review every staged change. The repository checker is not a secret scanner. If a credential is exposed, stop publishing, rotate it and coordinate cleanup. Never put a signing secret, access token or private sales record in screenshots, reviews, issues or logs.
- Keep the release key and its backup outside the repository. Increment the Android version code for each update and use a readable version name such as `0.1.0`. For an approved release, record the tag, build ID, APK checksum, test evidence and upgrade notes. Do not install debug builds over the live register.

## GitHub settings to review after the first push

Keep the repository private. Where the account plan supports [branch protection](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/about-protected-branches), require a PR for main, block force pushes and branch deletion, and require the named checks only after they have run successfully. Add one independent approval when a collaborator joins. Use [pinned action revisions](https://docs.github.com/en/actions/reference/security/secure-use) and review each dependency change. These are recommendations. No remote settings are changed by this file.

## Agent responsibilities

The lead chooses the branch, assigns non-overlapping files, integrates changes and reports the final diff and tests. Implementation workers return changed files, reasoning and checks. A separate reviewer tests edge cases without accepting the author's assumptions. Workers do not change branches or publish independently. The lead reports local commits and remote actions separately and distinguishes a skipped check from a passing check.
