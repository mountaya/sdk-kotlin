#!/usr/bin/env bash
# USAGE-START
# Lists, and with --yes deletes, the toolchains this machine's Mountaya checkouts no longer pin,
# so the disk every build here shares does not fill. Everything it touches lives outside this
# repository and may be read by any checkout or any other project on the machine, so it is yours
# to run: never an agent's, and never the gate's, whose `mise run clean` deletes inside the
# repository alone.
#
#   bash scripts/clean-toolchains.sh [--yes]
#
# Without --yes it lists what it would delete and the room that would free, and deletes nothing.
# It keeps what any Mountaya checkout beside this one names, this one's included: each
# `../*/mise.toml`, each Gradle wrapper below them and each version catalog's Kotlin, and the
# version `mise where` reports in use. Beyond those it deletes:
#   - a Gradle version's distribution, caches and daemon logs in GRADLE_USER_HOME (~/.gradle), once
#     no Mountaya checkout has a wrapper naming it and no daemon of it has run for seven days:
#     Gradle keeps them a month on its own;
#   - a Kotlin/Native toolchain in KONAN_DATA_DIR (~/.konan) for a Kotlin no Mountaya checkout pins,
#     and the dependencies no kept toolchain names;
#   - in the Android SDK (ANDROID_HOME, which mise sets, and which every Mountaya checkout on this
#     machine shares): a platform, a build-tools release, an NDK and a system image that no
#     `../*/mise.toml` names, keeping the newest NDK and the newest build-tools, which the Android
#     Gradle plugin picks for itself;
#   - mise's installs of Gradle and of the Android SDK at a version no checkout pins and none uses:
#     an Android SDK holds its system image, emulator and NDK inside its version's directory, so a
#     pin that moves leaves gigabytes behind;
#   - an emulator device named `mountaya-*` that no `../*/mise.toml` creates.
# A path a running process holds open is never deleted: where lsof is installed, it is asked
# first, and the path is kept and named. A Gradle version that only a project outside Mountaya
# uses is downloaded again by that project's next build. The Android SDK, mise's installs and the
# emulator devices are pruned as sdk-dart prunes them, by lib/upkeep.sh.
# USAGE-END
set -euo pipefail

# shellcheck source=lib/common.sh
. "$(dirname "$0")/lib/common.sh"
# shellcheck source=lib/upkeep.sh
. "$(dirname "$0")/lib/upkeep.sh"
answer_help "$@"
upkeep_options --yes -- "$@"

cd "$upkeep_root"

gradle_pin="$(version_of_wrapper gradle/wrapper/gradle-wrapper.properties)"
kotlin_pin="$(sed -n 's/^kotlin = "\([^"]*\)".*/\1/p' gradle/libs.versions.toml | sed -n 1p)"
[ -n "$gradle_pin" ] || die "No Gradle version in gradle/wrapper/gradle-wrapper.properties" "mise run wrapper"
[ -n "$kotlin_pin" ] || die "No kotlin version in gradle/libs.versions.toml"

# Gradle: the versions every Mountaya checkout's wrapper names, this one's included.
live_gradle=" ${gradle_pin} "
while read -r properties; do
  live_gradle="${live_gradle}$(version_of_wrapper "$properties") "
done < <(find .. -maxdepth 6 \( -name build -o -name .build -o -name node_modules -o -name .git -o -name .gradle \) -prune \
  -o -path '*/gradle/wrapper/gradle-wrapper.properties' -print 2>/dev/null)

gradle_home="${GRADLE_USER_HOME:-$HOME/.gradle}"
installed_gradle="$(
  {
    for entry in "$gradle_home"/wrapper/dists/gradle-*; do
      if [ -d "$entry" ]; then basename "$entry" | sed -n 's/^gradle-\([0-9][0-9.]*\)-[a-z]*$/\1/p'; fi
    done
    for entry in "$gradle_home"/caches/* "$gradle_home"/daemon/*; do
      if [ -d "$entry" ]; then basename "$entry" | grep -E '^[0-9]+\.[0-9]+(\.[0-9]+)?$' || true; fi
    done
  } | sort -u
)"
for version in $installed_gradle; do
  case "$live_gradle" in
    *" ${version} "*) continue ;;
  esac
  if [ -d "$gradle_home/daemon/$version" ] && [ -n "$(find "$gradle_home/daemon/$version" -name '*.log' -mtime -7 2>/dev/null | head -n 1)" ]; then
    continue
  fi
  why="no Mountaya wrapper names Gradle ${version} and no daemon of it ran this week"
  for entry in "$gradle_home"/wrapper/dists/gradle-"$version"-*; do
    prune "$entry" "$why"
  done
  prune "$gradle_home/caches/$version" "$why"
  prune "$gradle_home/daemon/$version" "$why"
done

# Kotlin/Native: the toolchain of every Kotlin a Mountaya checkout's version catalog pins, and the
# dependencies those toolchains' properties name.
live_kotlin=" ${kotlin_pin} "
for catalog in ../*/gradle/libs.versions.toml; do
  [ -f "$catalog" ] || continue
  live_kotlin="${live_kotlin}$(sed -n 's/^kotlin = "\([^"]*\)".*/\1/p' "$catalog" | sed -n 1p) "
done
konan_home="${KONAN_DATA_DIR:-$HOME/.konan}"
kept_properties=()
for toolchain in "$konan_home"/kotlin-native-prebuilt-*; do
  [ -d "$toolchain" ] || continue
  version="${toolchain##*-}"
  case "$live_kotlin" in
    *" ${version} "*)
      if [ -f "$toolchain/konan/konan.properties" ]; then kept_properties+=("$toolchain/konan/konan.properties"); fi
      ;;
    *) prune "$toolchain" "no Mountaya checkout pins Kotlin ${version}; this one pins ${kotlin_pin}" ;;
  esac
done
# With no kept toolchain to ask, no dependency is judged.
if [ "${#kept_properties[@]}" -gt 0 ]; then
  for dependency in "$konan_home"/dependencies/*; do
    [ -d "$dependency" ] || continue
    name="$(basename "$dependency")"
    [ "$name" = cache ] && continue
    grep -qF "$name" "${kept_properties[@]}" || prune "$dependency" "no kept Kotlin/Native toolchain names it"
  done
fi

# The Android SDK, which every Mountaya checkout on this machine installs into (sdk-dart's plugins
# compile against another platform and NDK than this build), mise's installs of the two tools this
# repository pins beyond the JDK, and the emulator's devices: what no checkout's mise.toml names goes.
prune_android_sdk
prune_mise_installs gradle android-sdk
prune_avds mountaya-

upkeep_tally "every toolchain here is one a Mountaya checkout pins or uses" "nothing was deleted, and \`mise run clean:toolchains -- --yes\` deletes it"
