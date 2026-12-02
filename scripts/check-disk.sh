#!/usr/bin/env bash
# Stops the gate before it starts where the disk it builds on lacks room for it. A build that runs
# the disk out of space fails part-way, can leave a file it was writing cut short, and stops every
# other program on the machine that writes.
#
#   bash scripts/check-disk.sh
#
# A first gate fills Gradle's caches, Kotlin/Native's toolchain and every module's build directory,
# about 10 GB, so it asks for 25 GB free where the root's `build/` does not exist yet. A later gate
# rewrites what it built in place and asks for 15 GB. The disk is the one the repository's root is
# on; MOUNTAYA_MIN_FREE_GB, when set, asks for that many instead, and under CI the runner is sized
# for the gate, so the check passes saying so (check_disk, in lib/upkeep.sh). Short of room, it
# names what frees some, and the caches outside the repository a release fills again by itself,
# each with what deleting it costs: Gradle's, which ci:local and the release's own build download
# again, and Kotlin/Native's toolchain, which the next iOS build downloads again.
set -euo pipefail

# shellcheck source=lib/common.sh
. "$(dirname "$0")/lib/common.sh"
# shellcheck source=lib/upkeep.sh
. "$(dirname "$0")/lib/upkeep.sh"
answer_help "$@"

check_disk 25 15 build \
  "mise run clean -- --dry-run          # what this repository's builds left behind and no longer use" \
  "mise run clean -- --all              # this repository's build directories too, rebuilt by the next gate" \
  "mise run clean:toolchains            # yours to run, never an agent's: the shared toolchains no checkout pins, listed; -- --yes deletes them" \
  "Safe to delete too, since the release fills each again by itself:" \
  "  ~/.gradle/caches ~/.gradle/wrapper # Gradle's caches and distributions: the next build downloads every plugin, library and Gradle itself again, and redoes its transforms (keep ~/.gradle/gradle.properties, yours)" \
  "  ~/.konan                           # Kotlin/Native's toolchain: the next iOS build downloads it again"
