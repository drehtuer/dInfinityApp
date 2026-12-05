# dInfinity development image.
#
# Built on the shared `android-emulator` image from drehtuer/BuildContainers:
# JDK 21, the Android SDK, the emulator with an API 37 automated-test system
# image, Node, git and gh, and the user `builder`. CI builds in that image's
# base, `android`, at the same digest family (docs/build-setup.adoc), so a red
# build reproduces here. This file adds only what no other repository needs:
#
#   - the NDK and CMake, because simulation/jolt compiles Jolt from source;
#   - markdownlint-cli2, so `./gradlew check` lints the three files that stay
#     Markdown here too. The AsciiDoc toolchain (Antora, asciidoctor-kroki,
#     Asciidoctor.js) is not in the image: post-create.sh installs it from
#     package-lock.json with `npm ci`, the same pin CI installs from;
#   - the dinfinity-* commands for the emulator and the phone.
#
# The build context is the repository root, so gradle.properties can be read;
# Dockerfile.dockerignore next to this file lets only what is used through.

FROM ghcr.io/drehtuer/android-emulator:latest@sha256:9e4f412aa633464b6cb3165778ccfc694fb5bc95ea8b63da641120c4ab90dd0d AS pins

# The NDK and CMake are pinned in one place, gradle.properties, which is what
# AGP and CI read. Only their two lines are carried into the image stage below,
# so editing any other property does not throw away the cached NDK layer.
COPY gradle.properties /tmp/gradle.properties
RUN grep -E '^dinfinity\.(ndk|cmake)=' /tmp/gradle.properties > /tmp/native-pins \
 && test "$(wc -l < /tmp/native-pins)" -eq 2

FROM ghcr.io/drehtuer/android-emulator:latest@sha256:9e4f412aa633464b6cb3165778ccfc694fb5bc95ea8b63da641120c4ab90dd0d

USER root

# Pinned to the version `DavidAnson/markdownlint-cli2-action` ships, so the
# two machines cannot disagree about what the rules mean. Bump them together:
# the action is named in `.github/workflows/ci.yml` and prints its version in
# the run log.
ARG MARKDOWNLINT_CLI2_VERSION=0.23.2

SHELL ["/bin/bash", "-o", "pipefail", "-c"]

COPY --from=pins /tmp/native-pins /tmp/native-pins

# The compiler that builds the physics engine is pinned, not resolved: a solver
# built by a different compiler is a different solver, and determinism is goal
# 4 (docs/architecture.adoc). Installed as root into the shared SDK, then handed
# to the group `toolchain` in the same layer — a chgrp in a later layer would
# store the 2.5 GB NDK a second time.
#
# The CMake and build-tools links live outside ANDROID_HOME because sdkmanager
# and AGP walk that tree and report a symlinked copy of a package as one
# installed "in an inconsistent location" (CXX5304), on every invocation.
#
# .system-image tells dinfinity-emulator which system image the base image
# installed, so the AVD it creates always matches it.
RUN ndk="$(sed -n 's/^dinfinity\.ndk=//p' /tmp/native-pins)" \
 && cmake="$(sed -n 's/^dinfinity\.cmake=//p' /tmp/native-pins)" \
 && echo "Installing ndk;${ndk} and cmake;${cmake}" \
 && sdkmanager --install "ndk;${ndk}" "cmake;${cmake}" > /dev/null \
 && ln -s "${ANDROID_HOME}/cmake/${cmake}" /opt/android-cmake \
 && build_tools="$(ls "${ANDROID_HOME}/build-tools" | sort -V | tail -1)" \
 && ln -s "${ANDROID_HOME}/build-tools/${build_tools}" /opt/android-build-tools \
 # --list_installed prints the path (system-images/android-37.0/…), and
 # avdmanager wants the package name (system-images;android-37.0;…).
 && sdkmanager --list_installed 2>/dev/null \
      | awk '!found && $1 ~ /^system-images\// { found = 1; gsub("/", ";", $1); print $1 }' \
      > "${ANDROID_HOME}/.system-image" \
 && test -s "${ANDROID_HOME}/.system-image" \
 && rm -rf /root/.android /tmp/native-pins \
 && chgrp -R toolchain "${ANDROID_HOME}/ndk" "${ANDROID_HOME}/cmake" "${ANDROID_HOME}/.system-image" \
 && chmod -R g+rwX "${ANDROID_HOME}/ndk" "${ANDROID_HOME}/cmake" \
# `--ignore-scripts` because a package's lifecycle scripts are arbitrary code
# from a stranger, run as root while the image is built. A linter has no need
# of them.
 && npm install -g --no-fund --no-audit --ignore-scripts \
      "markdownlint-cli2@${MARKDOWNLINT_CLI2_VERSION}" \
 && npm cache clean --force

# The newest build-tools puts apksigner, zipalign and aapt2 on PATH by hand.
ENV PATH="/opt/android-build-tools:/opt/android-cmake/bin:${PATH}"

COPY --chmod=0755 .devcontainer/emulator.sh /usr/local/bin/dinfinity-emulator
COPY --chmod=0755 .devcontainer/await-device.sh /usr/local/bin/dinfinity-await-device
COPY --chmod=0755 .devcontainer/phone.sh /usr/local/bin/dinfinity-phone
COPY --chmod=0755 .devcontainer/post-create.sh /usr/local/bin/dinfinity-post-create

USER builder
WORKDIR /workspace
