#!/usr/bin/env bash
# USAGE-START
# Deletes what this repository's builds left behind and no longer use, so the disk it builds on
# does not fill. `mise run ci` runs it before the gate; `mise run clean` runs it alone. It deletes
# paths inside this repository and nothing else: a toolchain every checkout on this machine shares
# is never its to touch, and `mise run clean:toolchains` (scripts/clean-toolchains.sh), yours to
# run and never an agent's, lists those.
#
#   bash scripts/clean.sh [--all] [--dry-run]
#
# By default it deletes only what no build of this repository uses any more:
#   - the per-version state Gradle keeps under each `.gradle/` of this repository, the root's,
#     build-logic's, the consumer's and Trail's, for a Gradle other than the one the wrapper names;
#   - the `build/`, `.gradle/` and `.kotlin/` of a directory that holds no Gradle build any more,
#     a module or a build removed and its output left behind.
# `--all` also deletes this repository's own build directories (`build/`, `.gradle/`, `.kotlin/`
# beside each Gradle build script), which the next gate builds again. `--dry-run` lists what it
# would delete and deletes nothing.
# USAGE-END
set -euo pipefail

# shellcheck source=lib/common.sh
. "$(dirname "$0")/lib/common.sh"
# shellcheck source=lib/upkeep.sh
. "$(dirname "$0")/lib/upkeep.sh"
answer_help "$@"
upkeep_options --all --dry-run -- "$@"

# Every path below is read from the repository's root, and remove (lib/upkeep.sh) deletes none
# outside it.
cd "$upkeep_root"

# is_build <directory>: whether a Gradle build script stands in it.
is_build() {
  [ -f "$1/build.gradle.kts" ] || [ -f "$1/settings.gradle.kts" ] || [ -f "$1/build.gradle" ] || [ -f "$1/settings.gradle" ]
}

gradle_pin="$(version_of_wrapper gradle/wrapper/gradle-wrapper.properties)"
[ -n "$gradle_pin" ] || die "No Gradle version in gradle/wrapper/gradle-wrapper.properties" "mise run wrapper"

# Every `build/`, `.gradle/` and `.kotlin/` of this repository, looked for where a build writes
# them: a source tree is never entered, so a package directory named `build` is never taken for one.
outputs="$(find . \( -name src -o -name node_modules -o -name .git \) -prune -o \
  \( -name build -o -name .gradle -o -name .kotlin \) -type d -prune -print 2>/dev/null | sort)"

while IFS= read -r output; do
  [ -n "$output" ] || continue
  owner="$(dirname "$output")"
  if ! is_build "$owner"; then
    remove "$output" "${owner} holds no Gradle build any more"
    continue
  fi
  # Gradle's state for one version of itself, beside the build that ran it; --all deletes the
  # whole directory below.
  if [ "$upkeep_all" = 0 ] && [ "$(basename "$output")" = .gradle ]; then
    for state in "$output"/*; do
      [ -d "$state" ] || continue
      version="$(basename "$state")"
      echo "$version" | grep -Eq '^[0-9]+\.[0-9]+(\.[0-9]+)?$' || continue
      [ "$version" = "$gradle_pin" ] || remove "$state" "the wrapper names Gradle ${gradle_pin}, not ${version}"
    done
  fi
done <<<"$outputs"

# --all: this repository's own build directories, beside every Gradle build script.
if [ "$upkeep_all" = 1 ]; then
  while IFS= read -r output; do
    [ -n "$output" ] || continue
    is_build "$(dirname "$output")" || continue
    remove "$output" "every build directory, rebuilt by the next gate"
  done <<<"$outputs"
fi

upkeep_tally "every build directory here is one a build of this repository uses"
info "What every checkout on this machine shares is listed by mise run clean:toolchains, yours to run."
