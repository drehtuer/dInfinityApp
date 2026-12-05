#!/usr/bin/env bash
#
# Run once, when the container is created.
set -uo pipefail

# The two volumes are created by Docker owned by root; without this the first
# Gradle run cannot write its cache.
sudo chown -R dev /home/dev/.gradle /home/dev/.android || true

# The kernel checks the *numeric* group of /dev/kvm, and that number is the
# host's, not something this image can know in advance. The group already
# exists with the developer on it (see the Dockerfile); this moves it to the
# number that actually opens the device. `-o` because the id is very likely
# already taken by something else in here.
if [ -e /dev/kvm ]; then
  sudo groupmod -o -g "$(stat -c %g /dev/kvm)" kvm || true
  echo "KVM is available: the emulator will run at a useful speed."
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
