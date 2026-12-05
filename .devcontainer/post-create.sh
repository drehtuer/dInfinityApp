#!/usr/bin/env bash
#
# Run once, when the container is created.
#
# The cache volumes need no chown: the image creates their mount points owned
# by builder, and Docker gives a new volume that ownership. The KVM group is
# not fixed here either: `sudo host-access` (postStartCommand) moves the group
# `kvm` to the number the host's /dev/kvm uses and puts builder in it, on every
# start, so it is still right after the host changes.
set -uo pipefail

if [ -e /dev/kvm ]; then
  echo "KVM is available: the emulator will run at a useful speed."
  echo "Open a new terminal once the container has started: group membership"
  echo "is fixed when a session starts, and host-access runs after creation."
else
  echo "No /dev/kvm in this container, so there is no emulator acceleration."
  echo "Everything else works; see docs/build-setup.adoc, 'The emulator'."
fi

# The documentation toolchain, from package-lock.json: Antora and
# asciidoctor-kroki for the site (tools/build-docs.sh) and the Asciidoctor.js
# that `./gradlew asciidocLint` runs. `--ignore-scripts`: nothing in it needs
# an install script, and one that grows one should not get to run it unasked.
if npm ci --ignore-scripts --no-fund --no-audit --prefix /workspace > /dev/null; then
  echo "Documentation toolchain installed: ./gradlew asciidocLint lints, tools/build-docs.sh builds the site."
else
  echo "npm ci failed, so asciidocLint is skipped and the site will not build; run it again by hand."
fi
