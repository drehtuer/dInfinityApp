#!/usr/bin/env python3
"""Check that every link between the site's pages lands on an id that exists.

Antora resolves an `xref:` to a page and fails the build when the page is
missing, but it does not look at the `#fragment`: a renamed heading leaves
every link to it opening at the top of the page, and nothing says so. This
reads the rendered pages instead, where the ids finally exist.

Usage: check_anchors.py <directory of rendered pages>
"""

from __future__ import annotations

import html
import re
import sys
from pathlib import Path
from urllib.parse import unquote

ID = re.compile(r'\sid="([^"]+)"')
HREF = re.compile(r'\shref="([^"]+)"')


def ids_in(text: str) -> set[str]:
    """Every id an element in the page carries."""
    return set(ID.findall(text))


def internal_links(text: str) -> list[tuple[str, str]]:
    """(page, fragment) for each link to a page of this directory with a fragment.

    An empty page means the page itself. Anything that leaves the directory —
    another scheme, another folder, the UI's own `_/` assets — is not ours.
    """
    links = []
    for href in HREF.findall(text):
        href = html.unescape(href)
        if re.match(r"^[a-z][a-z0-9+.-]*:", href) or href.startswith(("/", "../", "_")):
            continue
        page, _, fragment = href.partition("#")
        if fragment and "/" not in page:
            links.append((page, unquote(fragment)))
    return links


def broken_anchors(site: Path) -> list[str]:
    """Each link whose fragment names no id on its target page."""
    pages = {path.name: path.read_text(encoding="utf-8") for path in sorted(site.glob("*.html"))}
    ids = {name: ids_in(text) for name, text in pages.items()}
    problems = []
    for name, text in pages.items():
        for page, fragment in internal_links(text):
            target = page or name
            if target not in ids:
                problems.append(f"{name}: {page}#{fragment} — no such page")
            elif fragment not in ids[target]:
                problems.append(f"{name}: {target}#{fragment} — no such anchor")
    return sorted(set(problems))


def main(argv: list[str]) -> int:
    if len(argv) != 2:
        print(__doc__.strip().splitlines()[-1], file=sys.stderr)
        return 2
    site = Path(argv[1])
    problems = broken_anchors(site)
    if problems:
        print("Links to anchors that do not exist:", *problems, sep="\n  ", file=sys.stderr)
        return 1
    print(f"Anchors: every link between the {len(list(site.glob('*.html')))} pages lands on an id.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
