#!/usr/bin/env bash
#
# Builds the documentation site into build/site/: the documents rendered by
# Antora, their mermaid diagrams drawn by Kroki, and the clickable prototype
# copied in beside them. The site CI publishes (.github/workflows/docs.yml) and
# the archive a release carries (.github/workflows/release.yml) are both this
# script, so neither can drift from what a developer builds.
#
#   tools/build-docs.sh [--version X.Y.Z] [--ref <git ref>]
#
# --version puts the release in the site's title; --ref is the commit or tag
# the site's links into the source tree point at (default: main).
#
# Needs `npm ci` (Antora and asciidoctor-kroki, pinned in package-lock.json)
# and a Kroki server at $KROKI_SERVER_URL (default http://localhost:8000) —
# tools/kroki.sh starts one. See docs/build-setup.adoc, "The documentation
# site".
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

version=""
ref="main"
while [ $# -gt 0 ]; do
  case "$1" in
    --version) version="$2"; shift 2 ;;
    --ref) ref="$2"; shift 2 ;;
    *) echo "usage: $0 [--version X.Y.Z] [--ref <git ref>]" >&2; exit 2 ;;
  esac
done

kroki="${KROKI_SERVER_URL:-http://localhost:8000}"
antora="node_modules/.bin/antora"

if [ ! -x "$antora" ]; then
  echo "No Antora in node_modules — run 'npm ci' first." >&2
  exit 1
fi

# A diagram Kroki cannot draw fails the build below, but an unreachable Kroki
# fails it once per diagram with a wall of connection errors. One small render
# up front says what is actually wrong. Content-Type matters: without it curl
# posts form-encoded data, which reads as a broken diagram, not a broken request.
if ! curl -fsS -o /dev/null -X POST -H 'Content-Type: text/plain' \
    --data-binary $'graph TD\nA-->B' "${kroki}/mermaid/svg"; then
  echo "Kroki at ${kroki} does not draw mermaid. Start one with tools/kroki.sh," >&2
  echo "or point KROKI_SERVER_URL at one that does." >&2
  exit 1
fi

python3 tools/docs-site/assemble.py . build/antora "$ref"

title="dInfinity"
[ -n "$version" ] && title="dInfinity ${version}"

# --log-failure-level=warn is what makes the build a check: Antora reports an
# xref to a page that does not exist, a missing attribute or a diagram Kroki
# refused as a warning or an error and would otherwise exit 0 and publish the
# hole.
# --clean empties build/site first. Antora otherwise only adds to it, and a
# diagram's file name depends on the Kroki that drew it, so a rebuild against
# another server would publish every old diagram beside the new one.
"$antora" --clean --log-failure-level=warn --title "$title" \
  --attribute "kroki-server-url=${kroki}" \
  antora-playbook.yml

# The prototype is half the specification, and GitHub will not serve HTML out
# of a repository; this is the only place it opens from a link. Its README is
# a page of the site already.
rm -rf build/site/design
cp -R design build/site/design
rm build/site/design/README.adoc

# What has to be there for the site to be worth publishing. The design
# system's styles are the case that bites: without them the prototype opens
# unstyled and nobody notices for weeks.
for required in \
  build/site/index.html \
  build/site/dinfinity/index.html \
  build/site/dinfinity/architecture.html \
  build/site/design/dInfinity.dc.html \
  build/site/design/dInfinityPhone.dc.html \
  build/site/design/support.js
do
  [ -f "$required" ] || { echo "$required is missing from the site." >&2; exit 1; }
done
if [ -z "$(find build/site/design/_ds -name 'styles.css' -print -quit)" ]; then
  echo "The design system's styles are missing from the site." >&2
  exit 1
fi
# Antora checks that an xref's page exists, not that its #anchor does.
python3 tools/docs-site/check_anchors.py build/site/dinfinity

diagrams="$(find build/site/dinfinity/_images -name 'diag-*.svg' | wc -l)"
if [ "$diagrams" -eq 0 ]; then
  echo "No diagrams were drawn — check the Kroki extension in antora-playbook.yml." >&2
  exit 1
fi
echo "Site built in build/site: $(find build/site/dinfinity -name '*.html' | wc -l) pages, ${diagrams} diagrams, and the prototype."
