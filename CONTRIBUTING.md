# Contributing to Sukilo

Follow the [GitHub workflow](outputs/Sukilo-GitHub-workflow.md) for branches, commits, reviews and releases. Check the [implementation plan](outputs/Sukilo-plan.md) for the current phase and cashier acceptance examples.

Check [open issues](https://github.com/DaeSaster/Sukilo/issues) before starting work. Use an [issue template](.github/ISSUE_TEMPLATE/) for a new task, bug or feature. Follow the [issue lifecycle](outputs/Sukilo-GitHub-workflow.md#from-issue-to-pull-request) to link the PR and close completed work.

Write PR titles like `[Database] Old receipts keep their original prices`. The [workflow guide](outputs/Sukilo-GitHub-workflow.md#pr-titles-and-labels) lists the supported areas. Use the [PR template](.github/pull_request_template.md) for the description. Individual commits use Conventional Commits.

Use synthetic orders for tests. Never include live receipts, exported business data, signing keys, or credentials in Git or screenshots.
