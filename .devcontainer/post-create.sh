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
  echo "Everything else works; see docs/build-setup.md, 'The emulator'."
fi
