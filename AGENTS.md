# AGENTS.md

`sdk-kotlin` is Mountaya's Kotlin SDK: five modules, `mountaya-client`, `mountaya-admin`,
`mountaya-geo` and `mountaya-elements`, Kotlin Multiplatform for the jvm, Android and iOS, and
`mountaya-navigation`, Android's alone, written against the contract in `mountaya/schemas` and
released together to Maven Central, with Trail, the sample app, under `examples/trail`. `README.md`
says what each module does.

## Read first

- **`SPEC.md` is what to build**, and it runs to hundreds of kilobytes: list its sections with
  `grep -n '^## \|^### ' SPEC.md`, then read the one you touch. Do the same with the contract's
  `../schemas/sdk/SPEC.md`.
- **`mountaya-sdk-parity`** (`.agents/skills/`) is the parity workflow: the contract, the runner or
  scope sentence each capability owes, the published names, the report, and `CONTRACT-GAPS.md`,
  which lives in `sdk-swift` for the three native SDKs. **`mountaya-kotlin-conventions`** is the
  Kotlin style.
- **`REVIEW.md`** is what a failure looks like here.

## Commands

`mise tasks` describes every task, and the README's Commands table says more. The ones that gate a
change:

```bash
mise run ci:quick        # pre-commit: ktlintCheck
mise run test            # the host JVM's tests: every jvmTest, and the Android host tests
mise run ci:coverage     # the coverage gate alone
mise run conformance     # the contract's fixtures on the jvm, then the coverage gate
mise run generate:check  # the printed surface against the contract; `mise run generate` prints it
mise run test:device     # on a running Android emulator: the device tests and Trail's journey
mise run ci              # the gate, which CI runs: Gradle's verify on every target, every gate in it
./gradlew :<module>:jvmTest --tests '<class or pattern>'   # one test class, on the jvm
```

`-Pmountaya.targets` takes `jvm`, `ios` and `android`, comma-separated, to work on one target at a
time; `mountaya-navigation` and Trail are built only where `android` is.

No failure is expected: every case passes on the jvm, the iOS simulator and an Android emulator.
CI runs `mise run ci` on Linux. What it cannot run (the device tests, Trail's journey, the iOS
simulator suites) is `mise run ci:local`, on macOS with an emulator running.

After a deliberate change, a write switch prints the record again, and the diff is the review:
`mise run api:update` (the ABI dumps under each module's `api/`); `mise run readme` (the README's
snippets); `MOUNTAYA_UPDATE_GOLDEN=1 ./gradlew -p build-logic test` (the printers' golden files);
`MOUNTAYA_SIZE_BASELINE=write mise run size:check` (the size baseline). A plain run never writes
into `../schemas`: only `mise run conformance:report` does.

## Invariants

- **What only a device runs, the gate only compiles.** Each module's `androidDeviceTest` (the
  renderer, the voice, the location source, the composition budgets) and Trail's journey run only in
  `mise run test:device`, and the iOS simulator suites in `mise run ci:local`, on macOS (SPEC.md §9).
- **A build never installs an Android SDK package.** Each Android build's `gradle.properties` sets
  `android.builder.sdkDownload=false`, so a package the SDK lacks fails the build (SPEC.md §2).
- **A capability is a rule, its test and its runner.** The rule under
  `<module>/src/<set>/kotlin/com/mountaya/<module>/<topic>/<kind>/`, in the module's one package
  whatever its directory (`lintFileStructure`), its test at the mirrored path, and a runner named
  after it (`TransportRetryBackoffRunner`) in the module `SPEC.md` §9 names for its layer and `api`
  flag (SPEC.md §6, §9).
- **A published name is the registry's `kotlin` column, in `schemas`.** A declaration renamed moves
  it there, and `mise run api:update` here. Never silence the coverage gate, and never add a runner
  that proves nothing (SPEC.md §5, §9).
- **An `operationId` is the method name, verbatim**: there is no rename table (SPEC.md §5).
- **The coverage gate reads `SPEC.md` §11**, so the section keeps its number and each scope bullet its
  bold opening (`checkConformanceCoverage`). Every `studio.*` entry and
  `transport.browser.secret-key` are scoped, and nothing else.
- **The admin unit is a server's.** The core names nothing of `mountaya-admin`, which reaches the
  core's transport through what `InternalMountayaApi` marks; `constructWebhookEvent` is declared in
  its `jvmMain` alone (SPEC.md §2, §4).
- **Every declaration a consumer reaches carries KDoc** (`lintDocumentation`); an exemption is keyed
  by the path the gate prints, with its sentence, in `documentationExemptions` (SPEC.md §7).
- **A hot-path budget that fails is work that grew**: fix the work, or argue the new number in
  review (SPEC.md §7). So is a size share, traced through R8's mapping before it is recorded.
- **Trail follows the API it calls** in the same change: `checkConsumer` builds it (SPEC.md §7).
- **The skill `mountaya-sdk-kotlin` lives in `../ai`**: a snippet of it that fails is fixed there.
- **A floor's number** is written in `gradle/libs.versions.toml` and the README's floors table
  alone (SPEC.md §2, §10).

## Key rules

- **Git is strictly read-only.** `git diff`, `git log`, `git blame`, `git show` and `git status`
  only; every mutating command is the person's, and so are `mise run release`,
  `mise run clean:toolchains`, `mise run android:packages` and `mise run android:emulator`.
- **Never hand-edit a generated file**: the `generated/` packages, `THIRD-PARTY-NOTICES.txt`, the
  printed README snippets, the ABI dumps. The defect is in the contract or the printer.
- **Never edit a fixture to make a test pass.**
- **Ask before deciding.** Where `SPEC.md` is silent, ask, then write the answer into it: this SDK
  ships to consumers who cannot be refactored.
- **No suppression without its sentence.** `@Suppress`, `@SuppressLint` and `@SuppressWarnings` are
  counted by `checkSuppressions`, each valued by the sentence that justifies it.
- **Never accept a licence on the person's behalf**, an Android package's included.

<!-- mountaya-ai:tooling:begin -->
<!-- Generated by mountaya/ai (scripts/apply.mjs). Edit .agents/manifest.json instead. -->

## Agent tooling

`entire` and `mise` are required; `CONTRIBUTING.md` says how to install them and what else helps. `sh .agents/setup --check` reports what is missing (running it without `--check` is the person's).

- **Skills** are in `.agents/skills/`, where Codex and Cursor read them and Claude Code reads them through `.claude/skills/`. `mountaya-kotlin-conventions`, `mountaya-sdk-parity` are rendered from mountaya/ai's `conventions/`: change them there, never here.
- **Code structure:** `entire graph query --profile full "<the task in one sentence>"` finds the code for a task, and `entire graph impact --symbol <name>` shows what a change to a symbol reaches, before you search by hand.

<!-- entire-agent:begin -->
### Memory of past work

- Start a substantial task with `entire brain brief "<task>" --json`, and look for earlier work with `entire search "<topic>" --compact` (across every Mountaya repository: `entire brain workspace query mountaya "<query>"`).
- Before editing a file, `entire brain recall --locus <file>` lists what Brain knows about it (Claude Code is shown it on its own). Before changing a line you do not understand, ask `entire why <file>:<line>`.
- Record a durable decision, gotcha or invariant the code cannot show with `entire brain remember "<fact>" --kind decision|gotcha|invariant`, naming the file or symbol it is about so it surfaces there. `--path` takes a taxonomy path (`architecture.billing.decision`), never a file. Facts about a repository go to Brain, which every agent shares; an agent's own memory holds only the person's preferences.
- Brain and Entire record in the repository a command or session runs in: change a sibling from inside it (`cd ../<repo>`), after reading its AGENTS.md, and record a fact about it from there.
- Brain and checkpoints say what was decided and what failed before. Current source and a passing test outrank both.
<!-- entire-agent:end -->

### Review and CI

- Before you report a change done, run `sh .agents/siblings gate`. It runs the quick gate (`mise run ci:quick`) of every repository checked out beside this one that the change reaches, one at a time, with the render check of each one ai renders where ai changed and `mise run generate:check` where a sibling it reads changed; `sh .agents/siblings impact` lists them first, and why. A change to ai or schemas is done once every repository it reaches passes.
- CI runs on Depot for every push to Entire (`.depot/workflows/ci.yml`): the gate, `mise run ci` (tests and the build), each job a check on the commit. Pre-commit runs formatting and linting (`mise run ci:quick`). Run the gate yourself before you report a change done. `depot ci run list` and `depot ci logs <run>` read CI's runs, and `depot ci run --workflow .depot/workflows/ci.yml` runs CI's own gate on your uncommitted changes, with the Depot CLI `mise.toml` pins (an older one finds no repository behind an `entire://` remote).
- CI builds against the sibling commits `siblings.lock` pins. Pre-commit pins each sibling whose HEAD moved forward, and stops while a sibling has uncommitted work or a HEAD no remote branch holds, so a sibling's change is pushed before the commit that needs it; `CONTRIBUTING.md` says the rest, and `sh .agents/siblings status` shows the pins.
- A release of this repository runs with the rest of the workspace's, from ../platform (`mise run release`), and is a person's. `mise run version <X.Y.Z>` writes it into the files, and an agent may run it; `mise run ci:local` is the part of the gate CI cannot run, which the release runs on the commit it tags; `mise run release <X.Y.Z>` tags the pushed commit CI passed, publishes what a registry lacks and waits for the mirror, and run again it resumes where it stopped.
- Every push of `main` and of a release tag (`v*`) also reaches the read-only public mirror, https://github.com/mountaya/sdk-kotlin, which Depot CI pushes (`.depot/workflows/mirror.yml`); where it cannot, a person runs `bash .agents/mirror` from a clone, and nothing else writes it. Published metadata and links for readers name the mirror; contributors clone, push and review here.
- Review happens on Entire trails. Read one with `entire trail show <number>` and answer its findings with `entire trail finding` (the `address-findings` skill). Creating, approving and merging a trail is the person's.
- Entire's repository, trail, login and setup commands are the person's too: suggest them, never run them.

Claude Code runs `claude-opus-5-5` at effort `xhigh` with the plugins `mountaya-core@mountaya`, `entire@entire-skills`, all set in `.claude/settings.json`. Entire's own skills (search, recall, explain, review, address-findings) come with `entire@entire-skills` there, and `.agents/setup` installs them for Codex and Cursor.

<!-- mountaya-ai:tooling:end -->
