"""Check Sukilo's Git index locally and after a clean GitHub checkout."""
from pathlib import Path
import posixpath
import re
import subprocess
import sys
from urllib.parse import unquote, urlsplit

ROOT = Path(__file__).resolve().parents[1]


def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT).decode("utf-8")


def paths(*args):
    return set(git("ls-files", "-z", *args).split(chr(0))) - {""}


def main():
    tracked = paths()
    errors = []
    for path in sorted(paths("--cached", "--ignored", "--exclude-from=.gitignore")):
        errors.append(f"Tracked file matches .gitignore: {path}")

    required = {".gitignore", "README.md", "outputs/Sukilo-GitHub-workflow.md"}
    for path in sorted(required - tracked):
        errors.append(f"Missing project reference: {path}")

    for path in sorted(tracked):
        if not path.endswith(".md"):
            continue
        source = git("show", ":" + path)
        for match in re.finditer(r"\]\(([^)]+)\)", source):
            target = urlsplit(match.group(1))
            if target.scheme or target.netloc or not target.path:
                continue
            link = posixpath.normpath(
                posixpath.join(posixpath.dirname(path), unquote(target.path))
            )
            if link not in tracked and not any(f.startswith(link + "/") for f in tracked):
                errors.append(f"{path}: target missing from Git: {link}")

    if "android/gradlew" in tracked:
        for name in ("gradlew.bat", "gradle/wrapper/gradle-wrapper.jar",
                     "gradle/wrapper/gradle-wrapper.properties"):
            if "android/" + name not in tracked:
                errors.append("Missing Android wrapper file: " + name)
        if not git("ls-files", "--stage", "android/gradlew").startswith("100755 "):
            errors.append("Set the executable bit on android/gradlew for Linux builds.")

    if errors:
        print(*errors, sep=chr(10), file=sys.stderr)
        return 1
    print(f"Repository checks passed for {len(tracked)} tracked paths.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
