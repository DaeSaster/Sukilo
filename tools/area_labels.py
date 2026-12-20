"""Preview or sync area labels for a Sukilo issue or pull request."""
import argparse
import json
import os
import re
import subprocess
from urllib.parse import quote


AREAS = ("Frontend", "Logic", "Database", "Backend", "Build", "CI", "Tests", "Docs")
LABELS = {area: "area: " + area.lower() for area in AREAS}
EXAMPLE = "[Frontend] [Logic] Rapid OK taps add only one item"


def title_labels(title):
    labels = set()
    remaining = title.strip()
    while remaining.startswith("["):
        tag, end, rest = remaining[1:].partition("]")
        if not end or tag not in LABELS:
            raise ValueError("Use an area from " + ", ".join(AREAS) + ".")
        if LABELS[tag] in labels:
            raise ValueError("Use each area only once.")
        labels.add(LABELS[tag])
        if rest and not rest.startswith((" ", "[")):
            raise ValueError("Put a space before the summary.")
        remaining = rest.lstrip()
    if not labels or not remaining:
        raise ValueError("Start with a bracketed area and describe the outcome.")
    if re.match(r"(?i)(feat|fix|test|docs|refactor|build|ci|chore|perf|style|revert)(\([^)]*\))?!?:", remaining):
        raise ValueError("Save the commit prefix for Git history.")
    return labels


def api(path, *args):
    return subprocess.check_output(["gh", "api", path, *args], encoding="utf-8")


def sync_labels(repo, number, *, issue=False):
    # An earlier event may still be queued after a rename. Read the live title.
    root = f"repos/{repo}"
    resource = "issues" if issue else "pulls"
    record = json.loads(api(f"{root}/{resource}/{number}"))
    wanted = title_labels(record["title"])
    current = {item["name"].lower() for item in record["labels"]}
    endpoint = f"{root}/issues/{number}/labels"
    missing = wanted - current
    if missing:
        fields = [arg for label in sorted(missing) for arg in ("-f", "labels[]=" + label)]
        api(endpoint, "--method", "POST", *fields)
    for stale in sorted((current & set(LABELS.values())) - wanted):
        api(endpoint + "/" + quote(stale, safe=""), "--method", "DELETE")
    return wanted


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--title", help="Preview the labels without contacting GitHub")
    mode.add_argument("--pr", type=int, help="Sync a PR in GITHUB_REPOSITORY")
    mode.add_argument("--issue", type=int, help="Sync an issue in GITHUB_REPOSITORY")
    args = parser.parse_args()
    try:
        if args.title is not None:
            labels = title_labels(args.title)
        else:
            labels = sync_labels(os.environ["GITHUB_REPOSITORY"], args.issue or args.pr,
                                 issue=args.issue is not None)
    except ValueError as error:
        parser.error(f"{error} Example: {EXAMPLE}")
    print(", ".join(sorted(labels)))


if __name__ == "__main__":
    main()
