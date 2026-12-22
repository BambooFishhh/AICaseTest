#!/usr/bin/env python3
"""Check tracked files for secret regressions. Never log lines or values."""

import os
from pathlib import Path
import re
import subprocess
import sys


ROOT = Path(__file__).resolve().parents[1]
TOKEN = re.compile(
    r"(?<![a-zA-Z0-9])(?:"
    r"(?:sk-|gsk_|xai-|hf_|gh[pousr]_|github_pat_|glpat-|xox[baprs]-)[\w.-]{16,}"
    r"|AIza[\w-]{35}|(?:AKIA|ASIA)[A-Z0-9]{16}|LTAI[a-zA-Z0-9]{16,}"
    r"|-----BEGIN (?:[A-Z0-9]+ )*PRIVATE KEY-----"
    r")",
    re.ASCII,
)
# Match Compose list entries, YAML mappings, .env, Docker and PowerShell variables.
ASSIGNMENT = re.compile(
    r"""(?<![\w{.^-])[\w-]*(?:api[-_]?key|(?:access|secret)[-_]?key|password|secret|token)"""
    r"""['"]?\s*[:=]\s*['"]?""",
    re.IGNORECASE,
)
# Only empty defaults, nested variable references and required-variable checks
# are safe. A default containing a literal credential must still fail.
REFERENCE = re.compile(r"\$\{\w+(?::?-?|:?\?[^{}]*)\}")
CONFIG = {".ps1", ".psm1", ".sh", ".bash", ".env", ".yml", ".yaml", ".properties"}


def has_literal(line, path):
    line = re.sub(r"\$\{\{\s*(?:secrets|env)\.\w+\s*\}\}", "", line)
    while True:
        line, count = REFERENCE.subn("", line)
        if not count:
            break
    for match in ASSIGNMENT.finditer(line):
        value = re.split(r"""[\s"',;#]""", line[match.end():], maxsplit=1)[0]
        if not value or (value.startswith("$") and not value.startswith("${")):
            continue
        if path == ".github/workflows/ci.yml" and re.fullmatch("ci-placeholder[-a-z]*", value):
            continue
        return True
    return False


def findings(path, data):
    name = Path(path).name
    config = (Path(path).suffix.lower() in CONFIG or name.startswith((".env", "Dockerfile")))
    if data.startswith((b"\xff\xfe", b"\xfe\xff")):
        text = data.decode("utf-16", errors="replace")
    elif b"\0" in data:
        return
    else:
        text = data.decode("utf-8-sig", errors="replace")
    for number, line in enumerate(text.splitlines(), 1):
        if TOKEN.search(line):
            yield number, "possible API token or private key"
        elif config and not line.lstrip().startswith("#") and has_literal(line, path):
            yield number, "literal secret in configuration"


def main():
    files = subprocess.check_output(["git", "ls-files", "-z"], cwd=ROOT)
    failed = False
    for filename in files.split(b"\0"):
        if not filename:
            continue
        path = os.fsdecode(filename)
        source = ROOT / path
        if source.is_symlink() or not source.is_file():
            continue
        if source.name.startswith(".env") and source.name != ".env.example":
            print(f"{path!r}:1: tracked environment file")
            failed = True
            continue
        for number, category in findings(path, source.read_bytes()):
            print(f"{path!r}:{number}: {category}")
            failed = True
    return int(failed)


if __name__ == "__main__":
    sys.exit(main())
