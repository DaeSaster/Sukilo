# Working on Sukilo with Git and GitHub

**Use short branches and pull requests into `main`.** A pull request gives this one-person project a place to review the diff, record checks and explain decisions. Keep a single stable branch. A second permanent development branch would add a merge step without helping this release.

[Implementation plan](Sukilo-plan.md) · [Screen design](Sukilo-UI-direction.md) · [Repository on GitHub](https://github.com/DaeSaster/Sukilo)

## PR titles and labels

Write **`[Area] What changed`** in the PR title field. Lead with the part of Sukilo that changed, then describe the result in plain language. A reader should understand the outcome from the PR list alone.

| Where it appears | Example for the same change |
| --- | --- |
| Branch | `fix/sell-double-confirm` |
| Git commit | `fix(sell): prevent duplicate items on rapid confirmation` |
| Pull request | **[Frontend] [Logic] Rapid OK taps add only one item** |
| GitHub labels | `area: frontend` and `area: logic` |

Use one area for a focused change. When a change crosses areas, put the primary area first and give each additional area its own brackets. Use the spelling below. Include routine test and guide updates in the description. Use `[Tests]` and `[Docs]` when those updates are a main purpose of the PR.

| Example PR title | When to use it | Automatic label |
| --- | --- | --- |
| `[Frontend] Cashiers can remove items before checkout` | Compose screens, navigation, touch targets and design | `area: frontend` |
| `[Logic] A ₱100 budget stays at ₱100 after rounding the weight` | Offline calculations, order state and payment rules | `area: logic` |
| `[Database] Old receipts keep the original price after a product edit` | Room, local storage, migrations and recovery | `area: database` |
| `[Backend] The API rejects duplicate uploads` | Reserved for a future server or API. Sukilo currently works offline. | `area: backend` |
| `[Build] The Android debug app launches on the emulator` | Android setup, Gradle, dependencies and packaging | `area: build` |
| `[CI] Pull requests get labels from their titles` | GitHub Actions and repository automation | `area: ci` |
| `[Tests] Checkout tests cover insufficient cash` | Test coverage, fixtures and test infrastructure | `area: tests` |
| `[Docs] The setup guide explains how to run the emulator` | Guides, planning and project documentation | `area: docs` |

### How labeling works

The eight [repository labels](https://github.com/DaeSaster/Sukilo/labels) are ready. Publish the [PR areas workflow](../.github/workflows/pr-areas.yml) and [title checker](../tools/pr_areas.py) together on `main` with the first authorized push. The [PR template](../.github/pull_request_template.md) supplies the description. Enter the title separately, replacing any suggested commit subject.

- For same-repository PRs into `main`, GitHub Actions checks the title on open, edit, reopen, branch update and when marked ready. It reads the current title and runs the checker from the base branch. Fork and Dependabot PRs are skipped.
- A valid rename adds the matching labels and removes obsolete labels from the eight above. Manual labels such as `bug`, `accessibility` and `enhancement` stay in place. Keep release tags such as `v0.1.0` for approved builds.
- Missing, unknown or repeated areas, an empty summary or a conventional commit prefix fail the title check. Correct the PR title to retry. The prior labels remain until the title is valid. A failing check only blocks a merge if it is required by repository settings.
- The label job uses the built-in GitHub token with read access to contents and write access to pull requests. It has no merge step. The separate repository checks run read-only. No Codex Connector setup is needed for either workflow.

Preview a title and run the rule tests locally without contacting GitHub.

```powershell
python tools/pr_areas.py --title "[Frontend] [Logic] Rapid OK taps add only one item"
python -B -m unittest discover -s tools -p "test_*.py"
```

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
python -B -m unittest discover -s tools -p "test_*.py"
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

When authorized, push the current topic branch with `git push -u origin HEAD`. Later commits to the same branch need only `git push`. Open a PR into `main` using the [title rules](#pr-titles-and-labels) and repository template. Use a draft for unfinished changes and mark it ready after tests pass.

For the double-tap example, the PR description could read as follows. Fill in verification only after running the checks.

> **What changed**
> A second tap on OK during confirmation leaves one line in the order. Selecting the same item again still adds a separate line.
>
> **Why**
> An accidental double tap could charge the customer twice.
>
> **Verification**
> Pending. Select Liver → ½ kg and tap OK twice quickly. Expect one ₱60 line. Select Liver → ½ kg again and confirm. Expect two lines totaling ₱120. Record the actual result, device, API and test command here.
>
> **Risks and recovery**
> Check that a deliberate second selection still works. Revert the confirmation change if it drops valid items.

Link a real issue with `Closes #12` only when merging should close that issue. Add before and after screenshots for UI work. Explain skipped checks and complete the checklist honestly.

### 6. Comment and revise

For solo development, inspect the diff and run local checks. Use a separate local reviewer agent during a development session for substantive changes. Record the findings and fixes. The GitHub checks verify the repository and title rules automatically after publication. Automated AI review through the Codex Connector is deferred.

Use a line comment for one change and a PR summary for overall review. State the observed behavior, its consequence and the proposed test. A useful comment reads “With ₱150 cash on a ₱160 order I can still complete the sale. Please disable payment and assert ₱10 still due.” Label optional improvements as suggestions.

Reply on the same thread with the correction, commit and test result. If disagreeing, explain the tradeoff with evidence. Push follow-up commits to the same branch. Resolve the thread after confirming that the concern was addressed. Avoid rewriting published commits during review.

### 7. Merge and recover

As a solo developer, review the Files changed tab yourself. Do not require a second person's approval while there is no second reviewer. After the owner authorizes merging, use [squash merge](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/configuring-pull-request-merges/configuring-commit-squashing-for-pull-requests) for one descriptive main-branch commit per PR. Edit the squash commit subject to follow Conventional Commits, for example `fix(sell): prevent duplicate items on rapid confirmation`. Keep the bracketed title on the PR. Verify the merged result before retiring the branch. Sync local main with a fast-forward pull.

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
