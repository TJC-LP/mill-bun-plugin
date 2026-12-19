# Changelog

All notable changes to `mill-bun-plugin` will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.4.0] - Bun 1.5, TypeScript 7, Scala.js 1.23, Mill 1.4.1 test suite (2026-12-19)

### Changed

- Scala.js **1.22.0 → 1.23.0** in the README, `docs/MIGRATING-0.3.md`, the examples and every
  Scala.js integration fixture. The plugin pins no Scala.js version of its own (each
  `BunScalaJSModule` sets `scalaJSVersion`), so this only changes what is documented and tested;
  1.22.0 keeps working. Note for library authors: 1.23 is not forward binary compatible, so a
  library compiled with 1.23 can only be consumed by projects on 1.23 or newer.
- Managed Bun default **1.4.1 → 1.5.0** (released 2026-12-18), with checksums for all twelve
  release assets of both 1.4.5 and 1.5.0; both still write `lockfileVersion` 2. 1.4.5 and earlier
  stay in the table for explicit `bunVersion` pins (`def bunVersion = Task { "1.4.5" }` to stay on
  1.4). A pin to 1.4.1, the previous default, keeps `@types/bun@1.4.0`, which it shipped with, so
  its committed lock stays valid. `@types/bun@1.5.0` is published, so `DefaultBunTypesVersion` matches the managed Bun
  again. Bun 1.5 has breaking changes of its own that reach code the plugin runs
  ([oven-sh/bun#49571](https://github.com/oven-sh/bun/issues/49571)): in `bun test`, unawaited
  `.resolves`/`.rejects` no longer block, top-level `jest.mock()`/`vi.mock()` are hoisted, mocks
  no longer leak between files and `"vitest"` is no longer an alias of `bun:test`; `bun build`
  CSS output and default browser targets change; on POSIX `\` in a path is a literal character.
  **Action:** TypeScript modules that use the default Bun now resolve `@types/bun@1.5.0`, so a
  committed `bun.lock` pinning an older `@types/bun` fails the frozen install ("lockfile had
  changes, but lockfile is frozen"); run `./mill <module>.bunLock` once after
  upgrading and commit the result. Fixture and example locks are regenerated here.
- Default `nodeTypesVersion` (the `@types/node` used for `bunTarget = "node"` builds)
  **22.10.9 → 26.6.12**, the current Node LTS line; it supports TypeScript ≥ 5.6. Modules that
  need older Node typings can still override it.
- Default `typeScriptVersion` **5.7.3 → 7.1.2**, the native TypeScript compiler
  (`BunTypeScriptModule.DefaultTypeScriptVersion`). Mill's upstream `TypeScriptModule` still
  generates `"baseUrl": "."` with bare `paths` targets, which TypeScript 7 rejects (TS5102,
  TS5090); the plugin now rewrites the generated tsconfig to drop `baseUrl: "."`, prefix
  `paths`/`typeRoots` entries with `./`, and add a catch-all `"*": ["./*"]` `paths` entry so bare
  root-relative imports such as `"src/lib"` still resolve in `tsc`, `bun run` and `bun build`. That form resolves identically on TypeScript 5.x, so
  `override def typeScriptVersion = Task { "5.7.3" }` keeps working (an integration fixture pins
  it). A custom `baseUrl` is left untouched. TypeScript 7 also stopped auto-including every
  `@types` package, so unless `types` is set in `compilerOptions` the plugin fills it with the
  `@types/*` packages the module declares (for example `bun` for the default target). That is
  narrower than 5.x, which loaded every package under `node_modules/@types`, including undeclared
  transitive ones: declare an ambient-only `@types` package, or set `types` yourself, if code
  relied on one arriving transitively. **Action:**
  - Pin TypeScript through `typeScriptVersion`, not `npmDevDeps`: a `typescript@5.x` entry in
    `npmDevDeps` now conflicts with the default `typescript@7.1.2` and fails dependency
    resolution.
  - TypeScript 7 enables `strict` by default, so code that compiled under 5.x can surface new
    type errors; set `"strict" -> ujson.Bool(false)` in `compilerOptions` to keep the old
    behaviour while migrating.
  - Run `./mill <module>.bunLock` and commit the result (the typescript package now brings
    per-platform native binaries, all recorded in the lock).
- The test suite and examples now run on **Mill 1.4.1** (launchers from the official 1.4.1
  distribution, `.mill-version`, every fixture/example `//| mill-version` header, and
  `millTestkitVersion`). The compile target stays at Mill 1.1.5 and the plugin's own Scala at
  3.8.2, so the supported floor is unchanged. The integration suite runs fixtures in-process, and
  now pins `mill-libs` to the testkit version as well: previously the in-process libraries stayed
  at the 1.1.5 compile floor beside a newer core, a hybrid no consumer runs. The 1.1.5-compiled jar
  running against the full 1.4.1 libraries is the forward-compatibility check. Mill 1.4 compiles build files with
  Scala 3.9.0, so `millbun.integration` (mill-testkit 1.4.1) builds on 3.9.0 and is now a
  standalone module: `ScalaTests` inherits the outer module's forced Scala artifact versions.
  Mill 1.4 also writes `PathRef` task results relative to named roots (`$MILL_OUT/...`), so the
  suite decodes them inside `MappedRoots.withMillDefaults`; scripts that parse `./mill show`
  output for a path need the same treatment.

## [0.3.1] - Scala 3.9.0 LTS validation, Mill 1.1.8 (2026-09-04)

### Changed

- Every Scala.js integration fixture, `example-scalajs`, `examples`, and the README snippets now
  build with **Scala 3.9.0 LTS** on Scala.js 1.22.0. Scala 3.9.0 emits Scala.js 1.22 IR, which the
  linker bundled by Mill 1.1.x's `ScalaJSConfigModule` (IR ≤ 1.20) rejects; the explicit
  `scalaJSVersion` route introduced in 0.3.0 is the supported way to build Scala 3.9 code, and the
  suite now proves that exact combination.
- The plugin builds and runs its unit, integration, and example suites on **Mill 1.1.8**:
  `.mill-version`, the launcher defaults, every fixture/example `//| mill-version` header, and —
  the part that actually decides which Mill the fixtures run in-process — `mill-testkit` is now
  pinned separately (`millTestkitVersion = "1.1.8"`). The compile target stays at Mill 1.1.5, so
  the supported floor is unchanged and the jar under test is the real consumer shape.
- The plugin's own `scalaVersion` stays at 3.8.2 on purpose and now says why in `build.mill`: it
  must match the Scala that Mill 1.1.x compiles build files with, or consumers hit a TASTy version
  error at build-script compile time.
- Managed Bun default **1.4.0 → 1.4.1** (released 2026-09-04), with checksums for all twelve
  release assets; 1.4.1 writes `lockfileVersion` 2, so committed locks stay valid. 1.4.0 stays in
  the table for explicit `bunVersion` pins. `@types/bun` has not reached 1.4.1 on npm yet, so the
  shipped default pairs with `DefaultBunTypesVersion = "1.4.0"` rather than tracking Bun blindly
  (a 404 on every TypeScript frozen install); modules that override `bunVersion` keep lockstep.

## [0.3.0] - Managed toolchain, strict lockfiles, canonical vocabulary (2026-08-27)

### Added

- Tag-driven release workflow for Maven Central publishing and GitHub releases.
- Release runbook covering secrets, version sweep, annotated tags, and verification.
- Checksum-verified managed Bun 1.4.0 for macOS, Linux, and Windows on x64 and arm64, including
  musl (auto-detected) and `-baseline` (via `bunUseBaseline`) builds.
- `bunArchiveSha256` may be set on its own to run a Bun version with no bundled checksum; the
  download URL is derived from `bunVersion` and the detected platform.
- Strict text-lockfile workflow with `bunLock`, frozen installs, and actionable missing-lock failures.
- Canonical `bundle`, `bundleFast`, `compileExecutable`, and `compileExecutables` task names.
- Paired `BunScalaJSWebModule` and `BunTypeScriptWebModule` HTML workflows.
- `npmOptionalDeps`, `npmPeerDeps`, `npmOverrides`, and deterministic dependency conflict detection.
- `BunWorkspaceModule` for one install and lockfile across mixed Scala.js/TypeScript packages.
- Published dependency manifest schema v2 with runtime, optional, and peer requirements.
- `bunDoctor` diagnostics and managed-toolchain CI smoke coverage.
- A committed lockfile written by a newer Bun fails frozen installs with regeneration guidance,
  instead of surfacing bun's raw `UnknownLockfileVersion`.

### Changed

- Scala.js linking delegates to Mill's standard linker hooks; applications now choose `scalaJSVersion` explicitly.
- Development dependencies are local tooling inputs and are no longer published transitively.
- `bunPackageJsonExtras` rejects dependency fields now represented by typed settings.
- Missing dependency versions are represented as `latest` instead of an empty package.json value,
  and an explicit specifier wins over `latest` when the same package is declared both ways —
  two different explicit specifiers still fail deterministically.
- TypeScript `bunBundleFormat` is `Option[String]`, matching Scala.js; `None` lets `bun build` infer.
- `unmanagedDeps` entries are staged into `vendor/` and declared as `file:./vendor/<name>`
  dependencies, so local packages install under frozen lockfiles and locks stay portable.
- The TypeScript install task is canonically `bunInstall`; Mill's inherited `npmInstall` delegates to it.
- `bunToolEnv` is defined once on `BunToolchainModule` for all toolchain subprocesses, and the
  TypeScript `bunRuntimeEnv` is public.

### Deprecated

- Scala.js `bunBundle*` and `bunCompile*` task names in favor of their canonical aliases.
- `bunOptionalDeps` in favor of `npmOptionalDeps`.
- `managedBunExecutable` in favor of `bunExecutableOverride`.
- The TypeScript `bunCompileExecutable: Boolean` switch in favor of the `compileExecutable` task.
- The TypeScript test command `test` and the Scala.js test command `bunTest`, both in favor of `testForked`.

## [0.2.1] - Overridable test-time JS env (2026-04-17)

### Added

- `BunScalaJSTests.bunTestJsEnv` — a test-scoped override for the Scala.js
  test process environment. Defaults to the outer module's `bunJsEnv`
  unchanged (no behavior change for existing users).
- `BunScalaJSTests` now owns its own `jsEnvConfig` that sources its env
  from `bunTestJsEnv`, so overriding that map is enough to diverge test
  env from production `bunRun`.

### Why

Tests that spin up an in-process `Bun.serve({...})` typically want
`NODE_ENV=production`, which flips Bun's `development` default to
`false`. Otherwise a fetch-handler Promise rejection is rewritten into
a ~100 KB HTML `BunError` React-overlay `Response` — the test then
asserts against the overlay HTML instead of the real error, which
hides bugs.

Downstream libraries can now opt in with one override:

```scala
object test extends BunScalaJSTests:
  override def bunTestJsEnv = Task {
    super.bunTestJsEnv() + ("NODE_ENV" -> "production")
  }
```
