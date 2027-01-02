#!/usr/bin/env python3
"""Prepares the Google Play release notes for one version, taken from CHANGELOG.md.

Usage: play-release-notes.py VERSION BUNDLE_FILE

Writes:
  whatsnew/whatsnew-en-CA   the notes for the automatic upload
  play-notes.md             the text of the private draft release that holds the bundle
"""
import pathlib
import sys

LIMIT = 500  # Google Play's limit for each language

version, bundle = sys.argv[1], sys.argv[2]
major, minor, patch = (int(n) for n in version.split("."))
code = major * 10000 + minor * 100 + patch

section, inside = [], False
for line in pathlib.Path("CHANGELOG.md").read_text(encoding="utf-8").splitlines():
    if line.startswith("## "):
        inside = line.strip() == f"## {version}"
    elif inside and line.strip():
        section.append(line.strip())

lines = ["• " + s[2:] if s.startswith("- ") else s for s in section] or [f"Version {version}"]
kept = []
for line in lines:
    if len("\n".join(kept + [line])) > LIMIT:
        print("::warning title=Google Play notes::The notes are over 500 characters, so the last lines were left out.")
        break
    kept.append(line)
notes = "\n".join(kept) or lines[0][:LIMIT]

folder = pathlib.Path("whatsnew")
folder.mkdir(exist_ok=True)
(folder / "whatsnew-en-CA").write_text(notes, encoding="utf-8")

pathlib.Path("play-notes.md").write_text(f"""Private file for Google Play. Keep this as a draft: never click Publish on it. Delete it once the bundle is uploaded.

**For the Play Console**

- **Bundle:** `{bundle}`
- **Release name:** {version}
- **Version code:** {code}

**Release notes** (copy the whole box)

```
<en-CA>
{notes}
</en-CA>
```
""", encoding="utf-8")
