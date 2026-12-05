#!/usr/bin/env python3
"""Assemble the Antora component the documentation site is built from.

The documents live where the repository needs them -- `README.adoc` at the
root, the project documents in `docs/`, the specification in
`openspec/specs/<capability>/` (its requirements in `spec.md`, the reasoning
behind them in `design.adoc`), a README beside the folder it describes -- and
are referenced by those paths from hundreds of comments in the code.
Antora insists on `modules/<name>/pages/`, so rather than move the sources to
suit the tool, this copies them into a generated component under
`build/antora` and rewrites what Antora resolves differently from GitHub:

- a link to another document becomes an `xref:` to its page;
- a link to anything else in the repository -- a source file, a folder, a
  Markdown file Antora cannot render -- becomes a link to it on GitHub, at the
  ref being published;
- a link to the clickable prototype stays relative, because the build copies
  `design/` next to the component (`tools/build-docs.sh`);
- `[source,mermaid]`, the spelling GitHub draws, becomes `[mermaid]`, the one
  asciidoctor-kroki draws;
- a capability's `spec.md`, which OpenSpec keeps in Markdown, is converted to
  AsciiDoc (`spec_markdown.py`).

Nothing in the repository changes; the component is gitignored build output,
always written to build/antora in this repository and nowhere else: the
directory is emptied first, so it is not a path anyone gets to pass in.
Usage: assemble.py [git ref]
"""

from __future__ import annotations

import posixpath
import re
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import spec_markdown  # noqa: E402

REPOSITORY_URL = "https://github.com/drehtuer/dInfinityApp"
REPOSITORY_ROOT = Path(__file__).resolve().parents[2]
COMPONENT_DIR = Path("build") / "antora"
XREF = "xref:"
LINK = "link:"
# A branch, a tag or a commit: what can follow /blob/ in a GitHub URL.
GIT_REF = re.compile(r"^[A-Za-z0-9][A-Za-z0-9._/-]*$")
COMPONENT = "dinfinity"

# Repository path -> page, for the project's own documents. Every one the
# README's table lists that is AsciiDoc; the order is the order of the
# navigation. The specification's pages are not listed: every capability under
# openspec/specs/ has them by its folder's name (`spec_page`).
PAGES: dict[str, str] = {
    "README.adoc": "index.adoc",
    "docs/STATUS.adoc": "STATUS.adoc",
    "docs/open-questions.adoc": "open-questions.adoc",
    "docs/architecture.adoc": "architecture.adoc",
    "docs/build-setup.adoc": "build-setup.adoc",
    "docs/assets/README.adoc": "assets.adoc",
    "docs/design-handover.adoc": "design-handover.adoc",
    "design/README.adoc": "design.adoc",
    "sample-sets/README.adoc": "sample-sets.adoc",
    "keystore/README.adoc": "keystore.adoc",
}

SPECS_DIR = "openspec/specs"
SPEC_PATH = re.compile(r"^openspec/specs/([a-z0-9-]+)/(spec\.md|design\.adoc)$")
# The order the capabilities appear in down the side of the site: the way a
# roll goes, then what surrounds it. One not named here is listed after these,
# so a new capability is never missing from the site, only unsorted.
SPEC_ORDER = [
    "dice-notation", "roll-screen", "shake-input", "roll-physics", "die-rethrow",
    "dice-fairness", "tray-rendering", "impact-feedback", "power-saving", "tables",
    "outcome-graph", "saved-rolls", "statistics", "dice-set-format", "dice-set-install",
    "dice-set-validation", "face-designer", "app-settings", "accessibility", "debug-tooling",
]

# Pictures a page shows. They are published as Antora images, under the same
# names below `assets/`.
IMAGES_DIR = "docs/assets"

# `xref:`, `link:` and `image:`/`image::` with a target, up to the `[` of the
# attribute list. External URLs and in-page anchors are left alone.
MACRO = re.compile(r"\b(xref:|link:|image::|image:)([^\s\[\]:][^\s\[\]]*)\[")
LINK_ATTRIBUTE = re.compile(r"(\bimage::?[^\s\[\]]+\[[^\]]*?\blink=)([^,\]\s]+)")
EXTERNAL = re.compile(r"^(?:[a-z][a-z0-9+.-]*:|#|\{)")


def spec_page(repo_path: str) -> str | None:
    """A capability's page: `<capability>.adoc` for its design, `-requirements` for its spec."""
    match = SPEC_PATH.match(repo_path)
    if not match:
        return None
    capability, kind = match.groups()
    return f"{capability}.adoc" if kind == "design.adoc" else f"{capability}-requirements.adoc"


def page_for(repo_path: str) -> str | None:
    """The page a repository path is published as, or None if it is not one."""
    return PAGES.get(repo_path) or spec_page(repo_path)


def capabilities(root: Path) -> list[str]:
    """Every capability under openspec/specs, in navigation order."""
    found = {p.parent.name for p in root.joinpath(SPECS_DIR).glob("*/spec.md")}
    found |= {p.parent.name for p in root.joinpath(SPECS_DIR).glob("*/design.adoc")}
    return [c for c in SPEC_ORDER if c in found] + sorted(found - set(SPEC_ORDER))


def capability_title(root: Path, capability: str) -> str:
    """The name a capability goes by: its design's title, or its folder name in words."""
    design = root / SPECS_DIR / capability / "design.adoc"
    if design.is_file():
        return title_of(design.read_text(encoding="utf-8"))
    return capability.replace("-", " ").capitalize()


def resolve(source: str, target: str) -> tuple[str, str]:
    """Split a link target into the repository path it means and its fragment."""
    path, _, fragment = target.partition("#")
    base = posixpath.dirname(source)
    resolved = posixpath.normpath(posixpath.join(base, path)) if path else source
    if resolved == ".":
        resolved = ""
    return resolved, fragment


def github_url(repo_path: str, ref: str, root: Path) -> str:
    """Where a repository path can be read on GitHub."""
    kind = "tree" if (root / repo_path).is_dir() or not repo_path else "blob"
    return f"{REPOSITORY_URL}/{kind}/{ref}/{repo_path}".rstrip("/")


class BrokenLink(Exception):
    """A link to something the repository does not have."""


def rewrite_target(source: str, macro: str, target: str, ref: str, root: Path) -> tuple[str, str]:
    """The macro and target a link in `source` becomes on the site."""
    if EXTERNAL.match(target):
        return macro, target
    repo_path, fragment = resolve(source, target)
    if not (root / repo_path).exists():
        raise BrokenLink(f"{source}: {macro}{target} points at {repo_path}, which does not exist")
    if repo_path.endswith(".adoc") and page_for(repo_path) is None:
        raise BrokenLink(f"{source}: {macro}{target} is a document with no page on the site (add it to PAGES)")
    suffix = f"#{fragment}" if fragment else ""
    if macro.startswith("image"):
        if repo_path.startswith(IMAGES_DIR + "/"):
            return macro, "assets/" + repo_path[len(IMAGES_DIR) + 1:]
        return macro, github_url(repo_path, ref, root) + "?raw=true"
    page = page_for(repo_path)
    if page is not None:
        return XREF, page + suffix
    if repo_path.startswith("design/") and not (root / repo_path).is_dir():
        # Published beside the component: pages live one level down, at
        # /<component>/<page>.html, and the prototype at /design/.
        return LINK, "../" + repo_path + suffix
    return LINK, github_url(repo_path, ref, root) + suffix


def rewrite_page(source: str, text: str, ref: str, root: Path) -> str:
    """Adapt one document's text to the component."""

    def replace(match: re.Match[str]) -> str:
        macro, target = rewrite_target(source, match.group(1), match.group(2), ref, root)
        return f"{macro}{target}["

    text = MACRO.sub(replace, text)

    # An image's own `link=` attribute, as the README's badges use, is a
    # target too; it can only be a link, never a page to xref.
    def replace_link_attribute(match: re.Match[str]) -> str:
        macro, target = rewrite_target(source, LINK, match.group(2), ref, root)
        if macro == XREF:
            target = target.replace(".adoc", ".html", 1)
        return f"{match.group(1)}{target}"

    text = LINK_ATTRIBUTE.sub(replace_link_attribute, text)
    text = text.replace("[source,mermaid]", "[mermaid]")
    # The README's logo is raw HTML, which no macro rewrite reaches.
    text = re.sub(r'(src(?:set)?=")docs/assets/', r"\1_images/assets/", text)
    return text


def nav(pages: list[str], titles: dict[str, str], specs: list[tuple[str, str, bool]] = ()) -> str:
    """The navigation down the side of every page, in the README's order.

    `specs` is (capability, title, has a design) for each capability: its design
    page, with its requirements under it, or the requirements alone.
    """
    lines = []
    for page in pages:
        if page == "index.adoc" or page in [p for c, _, _ in specs for p in (f"{c}.adoc", f"{c}-requirements.adoc")]:
            continue
        lines.append(f"* xref:{page}[{titles[page]}]")
    lines.append("* link:../design/dInfinity.dc.html[The clickable prototype]")
    lines.append(f"* {REPOSITORY_URL}/blob/main/SECURITY.md[Security policy]")
    if specs:
        lines.append("")
        lines.append(".Specification")
        for capability, title, has_design in specs:
            if has_design:
                lines.append(f"* xref:{capability}.adoc[{title}]")
                lines.append(f"** xref:{capability}-requirements.adoc[Requirements]")
            else:
                lines.append(f"* xref:{capability}-requirements.adoc[{title}]")
    return "\n".join(lines) + "\n"


def title_of(text: str) -> str:
    """A document's title, from its first line."""
    first = text.split("\n", 1)[0]
    return first[2:].strip() if first.startswith("= ") else first.strip()


def assemble(root: Path, out: Path, ref: str) -> list[str]:
    """Write the component to `out` and return the pages it holds."""
    shutil.rmtree(out, ignore_errors=True)
    module = out / "modules" / "ROOT"
    pages_dir = module / "pages"
    pages_dir.mkdir(parents=True)
    shutil.copytree(root / IMAGES_DIR, module / "images" / "assets",
                    ignore=shutil.ignore_patterns("*.adoc", "*.md"))
    (out / "antora.yml").write_text(
        f"name: {COMPONENT}\n"
        "title: dInfinity\n"
        # One app and one set of documents: a version picker offering `main`
        # against nothing else is furniture. A release build says its version
        # in the site title instead (tools/build-docs.sh).
        "version: ~\n"
        "start_page: index.adoc\n"
        "nav:\n"
        "  - modules/ROOT/nav.adoc\n"
    )
    written, titles = [], {}
    for source, page in PAGES.items():
        text = (root / source).read_text(encoding="utf-8")
        titles[page] = title_of(text)
        (pages_dir / page).write_text(rewrite_page(source, text, ref, root), encoding="utf-8")
        written.append(page)
    specs = []
    for capability in capabilities(root):
        title = capability_title(root, capability)
        folder = f"{SPECS_DIR}/{capability}"
        design = root / folder / "design.adoc"
        if design.is_file():
            text = design.read_text(encoding="utf-8")
            page = f"{capability}.adoc"
            (pages_dir / page).write_text(rewrite_page(f"{folder}/design.adoc", text, ref, root), encoding="utf-8")
            written.append(page)
        requirements = root / folder / "spec.md"
        if requirements.is_file():
            text = spec_markdown.convert(requirements.read_text(encoding="utf-8"), f"{title}: requirements")
            page = f"{capability}-requirements.adoc"
            (pages_dir / page).write_text(rewrite_page(f"{folder}/spec.md", text, ref, root), encoding="utf-8")
            written.append(page)
        specs.append((capability, title, design.is_file()))
    (module / "nav.adoc").write_text(nav(written, titles, specs), encoding="utf-8")
    return written


def main(argv: list[str], root: Path = REPOSITORY_ROOT) -> int:
    if len(argv) > 2:
        print(__doc__.strip().splitlines()[-1], file=sys.stderr)
        return 2
    ref = argv[1] if len(argv) == 2 else "main"
    if not GIT_REF.match(ref) or ".." in ref:
        print(f"Not a git ref: {ref!r}", file=sys.stderr)
        return 2
    documents = [*root.joinpath("docs").rglob("*.adoc"), *root.joinpath(SPECS_DIR).rglob("*.adoc")]
    unlisted = sorted(
        str(path.relative_to(root)) for path in documents
        if page_for(path.relative_to(root).as_posix()) is None
    )
    if unlisted:
        print(
            "Documents with no page on the site (add them to PAGES; a capability's narrative is its design.adoc):",
            *unlisted, sep="\n  ", file=sys.stderr,
        )
        return 1
    out = root / COMPONENT_DIR
    try:
        pages = assemble(root, out, ref)
    except BrokenLink as broken:
        print(broken, file=sys.stderr)
        return 1
    print(f"Assembled {len(pages)} pages into {COMPONENT_DIR}, linking sources at {ref}.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
