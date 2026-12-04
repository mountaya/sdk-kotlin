# REVIEW.md

What a failure looks like in this repository. A reviewer, an agent's or a person's, reads it before
a diff. Style is not a finding here: ktlint (`mise run lint`) and the source gates in `verify`, the
naming law and `lintFileStructure` among them, own it.

## What breaks parity

- **A capability with neither a runner nor a scope sentence.** `checkConformanceCoverage`
  (`mise run ci:coverage`) fails on it; a scope is a bullet of `SPEC.md` §11 the gate names by its
  title.
- **A runner that answers less than its case asks.** An input the case states and the runner never
  hands the engine can still match the expected value: `map.camera.fit-options` framed a collection
  for its box cases until c35ecf2. Every key of a case's input reaches the rule.
- **A fixture edited to pass, or a printed file edited by hand.** The `generated/` packages and
  `THIRD-PARTY-NOTICES.txt` are what `mise run generate:check` prints; the defect is in `../schemas`
  or in `build-logic/.../generator/`.
- **A published name changed without its dump.** A renamed declaration with no `mise run api:update`,
  or with no move of the registry's `kotlin` column: the ABI check in `verify`, and
  `checkConformanceCoverage`, which reads the dumps. A line removed or changed under a module's
  `api/` is a break, which the version and `CHANGELOG.md` carry (`SPEC.md` §10).
- **A jvm-only run taken for a check.** With `-Pmountaya.targets=jvm` the ABI dumps are not read;
  a change to the public API is checked by a run that builds a second target (`SPEC.md` §7).

## What only a device catches

- **A device test compiled and never run.** `verify` compiles `androidDeviceTest` and runs none of it,
  and CI has no emulator: c65ae0e found a box of no width that has no bounds, a test manifest with no
  `supportsRtl` that lays every view left to right, a width read past a whole pixel, and an assertion
  the specification had moved past. A renderer or voice change runs `mise run test:device`.
- **An Android build that names no build tools.** The consumer build took the Android Gradle plugin's
  default, which `android.builder.sdkDownload=false` refuses to install (3e4b6d1): every Android build
  names the version catalog's `compileSdk`, `buildTools` and `minSdk`.

## What holds on one machine only

- **A pin one host installs.** A JDK build mise could not install on Linux, where CI runs, was
  pinned (141e66b): a pin in `mise.toml` is one macOS and Linux both install.
- **The environment read outside `seams/`.** `Clock.System.now()`, `Random`, `Uuid.random()`,
  `Locale.getDefault()` or the system time zone in a shipped module: the determinism scan
  (`SPEC.md` §7), and the Kotlin conventions skill for a conformance runner.
- **A suppression without its sentence.** `@Suppress`, `@SuppressLint` or `@SuppressWarnings`
  that `checkSuppressions` does not count.

## What an app pays for

- **A hot path without its budget test, or a budget raised to pass.** `checkHotPathBudgets` holds
  every path `sdk/hot-paths.yaml` lists for Kotlin (`SPEC.md` §7).
- **A size share grown past tolerance, or a baseline recorded without finding the growth.**
  `checkAppSize` (`mise run size:check`) against `examples/trail/size/android.json`; R8 moves code
  across packages, so the growth is traced through its mapping.
- **The admin unit reached from an app's modules,** or `constructWebhookEvent` outside its
  `jvmMain`: the boundary scan and the ABI dumps (`SPEC.md` §4, §7).
- **A navigation library or core library desugaring** brought into any module: the boundary scan
  and the classpath walk (`SPEC.md` §7).

## What a reader copies

- **A README or skill snippet that no longer compiles,** or the printed snippets edited instead of
  the README: `checkReadmeSnippets`, `checkSkillSnippets`. The skill is fixed in `../ai`.
- **A floor's number outside the version catalog and the README's floors table**:
  `checkReadmeSnippets`.
- **A declaration a consumer reaches with no KDoc**: `lintDocumentation`.
- **Trail behind the API it calls**, a step with no `trail: <id>` marker, or a key-shaped value
  under `examples/`: `checkConsumer`, `checkTrail`, `mise run test:device`.
- **A name in `CHANGELOG.md` no module publishes**: `checkChangelog`.

## What a release trusts

- **A git step a fake accepts and the remote refuses.** Entire takes no atomic push (e94ccfa), and
  `scripts/release.test.sh` runs against fakes: a new step of `scripts/release.sh` is proven against
  the remote, never by a dry run alone.
