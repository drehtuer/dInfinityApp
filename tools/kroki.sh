#!/usr/bin/env bash
#
# Starts or stops the Kroki server the documentation site draws its diagrams
# with (tools/build-docs.sh).
#
#   tools/kroki.sh up      # listens on localhost:${KROKI_PORT:-8000}
#   tools/kroki.sh down
#   tools/kroki.sh wait    # until the Kroki at $KROKI_SERVER_URL draws mermaid
#
# Two containers, because Kroki's core renders most diagram types in-process
# but mermaid needs a headless browser, which lives in a companion image the
# core calls by name (KROKI_MERMAID_HOST). Omit the companion and every diagram
# in the site fails.
#
# Self-hosted on purpose: the public kroki.io would draw the same pictures, but
# every site build would post every diagram in the repository to a third
# party. These images and pins are the ones CI runs as services
# (.github/workflows/docs.yml, release.yml); bump them together.
#
# `up` and `down` need Docker and bash and nothing else, so they run where
# Docker does — on the host, next to the devcontainer, which reaches the server
# as host.docker.internal:8000 (docs/build-setup.adoc, "The documentation
# site"). KROKI_PORT moves it off 8000; the devcontainer's KROKI_SERVER_URL
# then has to move with it.
set -euo pipefail

readonly network=dinfinity-kroki
readonly core=dinfinity-kroki
readonly mermaid=dinfinity-kroki-mermaid
readonly core_image="yuzutech/kroki:0.37.1@sha256:e8860a4abf233b706e8979e54266599713f254a7e695ff927c85f0c7043e34ab"
readonly mermaid_image="yuzutech/kroki-mermaid:0.37.1@sha256:9298dda96596faee954ae734361061c04ef675247ae3eb9cf37b6c48ab3271d4"
readonly port="${KROKI_PORT:-8000}"

# The core answers its health check long before the browser behind it can draw
# anything, so readiness is an actual mermaid render. Content-Type matters:
# without it curl posts form-encoded data, which Kroki reads as a broken
# diagram rather than a broken request.
#
# `up` asks from inside the core container, which has curl, so the host needs
# Docker and nothing else; `wait` asks from wherever it runs (CI, the
# devcontainer), which have curl of their own.
wait_for() {
  local url="$1"
  shift
  for _ in $(seq 1 60); do
    if "$@" curl -fsS -o /dev/null -X POST -H 'Content-Type: text/plain' \
        --data-binary $'graph TD\nA-->B' "${url}/mermaid/svg" 2> /dev/null; then
      echo "Kroki draws mermaid."
      return 0
    fi
    sleep 2
  done
  echo "Kroki at ${url} never drew a mermaid diagram." >&2
  return 1
}

case "${1:-}" in
  up)
    docker network inspect "$network" > /dev/null 2>&1 || docker network create "$network" > /dev/null
    docker rm -f "$core" "$mermaid" > /dev/null 2>&1 || true
    docker run -d --rm --name "$mermaid" --network "$network" "$mermaid_image" > /dev/null
    docker run -d --rm --name "$core" --network "$network" \
      -e KROKI_MERMAID_HOST="$mermaid" -e KROKI_SAFE_MODE=secure \
      -p "${port}:8000" "$core_image" > /dev/null
    wait_for "http://localhost:8000" docker exec "$core" || {
      echo "See 'docker logs $core' and 'docker logs $mermaid'." >&2
      exit 1
    }
    ;;
  down)
    docker rm -f "$core" "$mermaid" > /dev/null 2>&1 || true
    docker network rm "$network" > /dev/null 2>&1 || true
    echo "Kroki stopped."
    ;;
  wait)
    wait_for "${KROKI_SERVER_URL:-http://localhost:8000}"
    ;;
  *)
    echo "usage: $0 up|down|wait" >&2
    exit 2
    ;;
esac
