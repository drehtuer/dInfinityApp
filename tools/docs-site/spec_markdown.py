"""Turn an OpenSpec `spec.md` into an AsciiDoc page for the documentation site.

OpenSpec reads and writes its requirements as Markdown, and the site is Antora,
which reads AsciiDoc only. A general converter would be a Ruby toolchain for a
handful of files whose shape OpenSpec itself fixes: headings, paragraphs, bullet
lists with bold WHEN/THEN, the odd numbered list, table or code fence, and
inline code, emphasis and links. That much is converted here; anything outside
it would show on the page as written, and the site build fails on the warnings
Asciidoctor gives for it, so it cannot go unnoticed.
"""

from __future__ import annotations

import re

HEADER = [":idprefix:", ":idseparator: -"]

CODE_SPAN = re.compile(r"(`+)(.+?)\1")
LINK = re.compile(r"\[([^\]]+)\]\(([^)\s]+)\)")
BOLD = re.compile(r"\*\*(.+?)\*\*")
ITALIC = re.compile(r"(?<![\w*])[*_](?![\s*_])(.+?)(?<![\s*_])[*_](?![\w*])")
ATTRIBUTE_LIKE = re.compile(r"\{(\w[\w-]*)\}")
FENCE = re.compile(r"^(\s*)```\s*([\w+-]*)\s*$")
TABLE_RULE = re.compile(r"^\s*\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)*\|?\s*$")
BULLET = re.compile(r"^(\s*)[-*+] (.*)$")
NUMBERED = re.compile(r"^(\s*)\d+[.)] (.*)$")
HEADING = re.compile(r"^(#{1,6}) (.*)$")
BRACKETED_NAME = re.compile(r"\[\[[\w.-]+\]\]")


def inline(text: str, spans: list[str] | None = None) -> str:
    """Convert one line's inline Markdown to AsciiDoc.

    Finished pieces are parked in `spans` behind a placeholder so a later rule
    cannot reach into them; nested calls (bold around code, a link's text) share
    the same table, and only the outermost call puts the pieces back.
    """
    outermost = spans is None
    table: list[str] = [] if spans is None else spans

    def keep(content: str) -> str:
        table.append(content)
        return f"\x00{len(table) - 1}\x00"

    # Code first, so nothing inside it is read as emphasis or a link.
    text = CODE_SPAN.sub(lambda m: keep(code(m.group(2).strip())), text)
    text = LINK.sub(lambda m: keep(f"link:{m.group(2)}[{inline(m.group(1), table).replace(']', chr(92) + ']')}]"), text)
    text = ATTRIBUTE_LIKE.sub(r"\\{\1}", text)
    text = BOLD.sub(lambda m: keep(f"*{inline(m.group(1), table)}*"), text)
    text = ITALIC.sub(lambda m: keep(f"_{inline(m.group(1), table)}_"), text)
    if not outermost:
        return text
    placeholder = re.compile(r"\x00(\d+)\x00")
    while placeholder.search(text):
        text = placeholder.sub(lambda m: table[int(m.group(1))], text)
    return text


def code(content: str) -> str:
    """Inline code, shown literally.

    A passthrough keeps everything inside from being read as markup, with one
    exception: Asciidoctor looks for `[[id]]` anchors in the raw line before
    any passthrough is lifted out, so a TOML table name like `[[die]]` written
    twice on a page is a duplicate anchor. The escaped form `\\[[die]]` is the
    one it skips, and a plain name in brackets needs no passthrough.
    """
    if "[[" in content and BRACKETED_NAME.fullmatch(content):
        return "`" + content.replace("[[", "\\[[") + "`"
    return f"`+{content}+`"


def table(rows: list[str]) -> list[str]:
    """A Markdown table (header, rule, body) as an AsciiDoc table."""
    cells = [[c.strip() for c in row.strip().strip("|").split("|")] for row in rows]
    header, body = cells[0], cells[2:]
    out = [f'[cols="{len(header)}*",options="header"]', "|==="]
    out.append(" ".join(f"| {inline(c)}" for c in header))
    for row in body:
        out.append("")
        out.extend(f"| {inline(c)}" for c in row)
    out.append("|===")
    return out


def convert(markdown: str, title: str) -> str:
    """The AsciiDoc page for one `spec.md`, titled `title`."""
    lines = markdown.split("\n")
    out: list[str] = [f"= {title}"] + HEADER + [""]
    i = 0
    first_heading = True
    while i < len(lines):
        line = lines[i]
        fence = FENCE.match(line)
        if fence:
            language = fence.group(2)
            body = []
            i += 1
            while i < len(lines) and not FENCE.match(lines[i]):
                body.append(lines[i])
                i += 1
            out += ([f"[source,{language}]"] if language else []) + ["----"] + body + ["----"]
            i += 1
            continue
        if line.strip().startswith("|") and i + 1 < len(lines) and TABLE_RULE.match(lines[i + 1]):
            rows = []
            while i < len(lines) and lines[i].strip().startswith("|"):
                rows.append(lines[i])
                i += 1
            out += table(rows)
            continue
        heading = HEADING.match(line)
        if heading:
            if first_heading and len(heading.group(1)) == 1:
                # The file's own title; the page has one already.
                first_heading = False
                i += 1
                continue
            first_heading = False
            out.append("=" * len(heading.group(1)) + " " + inline(heading.group(2)))
            i += 1
            continue
        bullet = BULLET.match(line)
        numbered = NUMBERED.match(line)
        if bullet or numbered:
            match = bullet or numbered
            depth = len(match.group(1).replace("\t", "  ")) // 2 + 1
            marker = ("*" if bullet else ".") * depth
            out.append(f"{marker} {inline(match.group(2))}")
            i += 1
            continue
        out.append(inline(line) if line.strip() else "")
        i += 1
    text = "\n".join(out)
    return re.sub(r"\n{3,}", "\n\n", text).rstrip("\n") + "\n"
