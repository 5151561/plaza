# Repository Guidelines

## Project Structure & Module Organization

One application module and two library modules.

`:bbs1` is the application: a multi-instance client for the bbs1org forum software, where the user adds sites by domain and the data comes from the site's JSON API plugin ([plaza-bbs1org](https://github.com/5151561/plaza-bbs1org)) rather than scraped HTML. Production Kotlin lives under `bbs1/src/main/java/io/github/bbs1/`. Today it holds instance management (adding a site probes its `meta` endpoint first), browsing — forum filter, topic feed, thread detail with replies — and writing: password login per site, opening a thread, and replying. `net/` speaks the plugin's `?a=api&r=<resource>` envelope; post bodies are Markdown rendered client-side through `:core`'s parser and `:designsys`'s `RichContent`. The credential is a bearer token that reaches every screen as part of the `ForumInstance` it belongs to, and is sent on reads as well as writes because the server answers `can_post`/`can_reply` per identity; a 401 drops it through `InstanceRepository.authed`, and every screen watching the instance re-reads as an anonymous one. It is stored in its own DataStore file rather than in the site list, and that split is a backup boundary — `bbs1_data_extraction_rules.xml` excludes `sessions.preferences_pb` by name so a restored backup carries the user's sites but not their logins. Search, notifications, and editing or deleting one's own posts are the next slices — the plugin already serves all three. The project is called Plaza, but the module is still `:bbs1` and its identifiers (`io.github.bbs1`, launcher name, icon) are still placeholders. That gap is open on purpose: `io.github.plaza.*` is already the namespace of the two library modules, so moving the app onto it is a decision about how to partition that namespace rather than a rename. Settle it before the first release tag — afterwards neither the applicationId nor the signing key can change without orphaning every install.

Two library modules under `io.github.plaza.*`, and **neither can see the application module** — the dependency runs one way only, so anything site-specific belongs in the app that knows it:

- `:designsys` (`designsys/src/main/java/io/github/plaza/designsys/`) — the Compose theme, the shared components, the Markdown editor, the emoji panel and `richtext/` — the post renderer. Components take their copy and their colours as parameters: `StatusView` is told what the state says, `TonalTag` and `BadgeChip` are told which tone to wear, `EmojiPanel` is handed its groups and a slot that fetches a sticker, and `RichContent` is handed slots for the two nodes it cannot draw alone — a live poll, and whatever a particular forum does with a code block.
- `:core` (`core/src/main/java/io/github/plaza/core/`) — clocks and dispatchers, HTTP, the cookie store a WebView and OkHttp can share, ANSI decoding, the image data-usage policy, the GitHub update check, and `richtext/` — the `RichNode`/`InlineNode` tree a post body is rendered from, plus the small Markdown parser that produces one. Everything a particular site knows about itself reaches it as a `SiteConfig` value, never as an import.

### These two modules are a copy, not a shared dependency

`:core` and `:designsys` were written in the [Nodyssey](https://github.com/5151561/nodyssey) repository and copied here when the two apps split into separate repositories. **There is no automatic sync.** A fix that matters to both has to be applied on both sides by hand.

That was a deliberate choice over publishing them as artifacts or wiring them in as a submodule: the sharing is one-directional and the surface is stable — this app consumes the theme and the components and contributes nothing back — so a permanent publish-and-bump cycle would have cost more than the occasional manual port. Revisit it if the two copies start genuinely co-evolving; that is evidence, and until then it is a guess.

Parts of both modules are carried for the other app's sake and are dead weight here (the WebView cookie bridge, the GitHub update check, most of `component/`). Deleting them is fine and welcome. Keeping the *boundary* is what matters: site-specific types stay out of these two modules, enforced by the compiler rather than by review.

Shared Android configuration lives in `build-logic/` as three convention plugins (`plaza.android.application`, `plaza.android.library`, `plaza.android.compose`); a module's own build file should carry only what genuinely differs. Android resources are in each module's `src/main/res`. JVM and Robolectric tests mirror production packages under `src/test/java`. There is no `src/androidTest` yet, and CI has no emulator job for that reason — add the job back together with the first instrumented journey.

## Build, Test, and Development Commands

The project requires JDK 21 and Android SDK 37. Use the checked-in Gradle wrapper:

- `./gradlew :bbs1:assembleDebug` builds the debug APK.
- `./gradlew testDebugUnitTest` runs the JVM and Robolectric tests. Unqualified on purpose — `:bbs1:testDebugUnitTest` compiles the library modules but runs none of their tests.
- `./gradlew :bbs1:lintDebug` runs Android lint with warnings treated as errors. `checkDependencies` is on, so this one invocation also covers the libraries the app depends on.
- `./gradlew spotlessCheck` verifies formatting; `./gradlew spotlessApply` fixes it.
- `./gradlew resolveAndLockAll --write-locks` refreshes every module's `gradle.lockfile` after dependency changes. Commit all of them.

Before submitting, run the same gates as `.github/workflows/ci.yml`. After builds, run `./gradlew --stop` so Gradle daemons do not remain in memory.

There is no release workflow yet: nothing has shipped and there is no signing key. When one is added, `bbs1.versionName` in `gradle.properties` is the value a `v*` tag has to agree with.

## Dependencies & Official APIs

`gradle/libs.versions.toml` is the single source of truth for every version, and it is kept current on purpose: AGP 9.2.1 / Kotlin 2.4.10 / Compose BOM 2026.06.00 / Material 3 1.5.0-alpha24 / Navigation 3 / OkHttp 5 / Coil 3 / coroutines 1.11, on JDK 21, compileSdk 37, minSdk 26, targetSdk 36. Never inline a version in a build file, and run `./gradlew resolveAndLockAll --write-locks` after any dependency change. The SDK levels and the JDK live in the `build-logic` convention plugins rather than in a module's build file.

Before writing code against any of these libraries, find out what the **pinned** version actually offers — read its release notes or the resolved sources, do not code from memory of an older release. Recalled API shapes go stale faster than this catalog does. Prefer the newest supported API the pinned version provides over the older one that still compiles, and delete the workarounds a version bump makes obsolete instead of leaving them beside the new API.

Implement each feature with the method the official component already provides; do not route around it with a hand-rolled equivalent. In practice:

- Theming and motion come from `MaterialExpressiveTheme` with `MotionScheme.expressive()`. Take animation specs from `MaterialTheme.motionScheme`; do not hand-write `tween`/`spring` at call sites.
- Use Material 3 components and their slot/parameter APIs rather than re-implementing a component out of `Box`/`Row`. Same rule for Navigation 3 back stacks, DataStore, and Coil loaders.
- Only hand-roll when the official API genuinely cannot express the requirement. When that happens, say so in a comment at the site: which API was tried, what it could not do, and the condition under which the workaround should be removed.

Material 3 stays on a 1.5 alpha because that is where these APIs are public. Treat every bump as behavioural: run the full UI and lint gates before trusting it.

## Coding Style & Naming Conventions

Use four-space indentation, LF endings, UTF-8, and trailing commas in multiline Kotlin. Spotless with ktlint is authoritative; rule overrides are in the root `build.gradle.kts`. Name classes and Composables in `PascalCase`, functions and properties in `camelCase`, and tests as readable backtick sentences. Preserve the UDF flow: Repository → ViewModel → immutable `UiState` → Compose. Inject dispatchers and clocks, and never swallow coroutine cancellation.

## Testing Guidelines

Name test files `*Test.kt` and place them beside the corresponding package. Never point a test at a live forum — the API responses under test belong in committed fixtures or in `FakeBbs1Api`. Add regression tests for bug fixes. No numeric coverage target exists; changed behavior should have focused tests.

## Commit & Pull Request Guidelines

Follow the history's short, imperative summaries, in Chinese or English, such as `修复正文图片排版` or `Add offline cache`. Keep commits focused. Pull requests should explain the problem and solution, link relevant issues, list verification commands, and include before/after screenshots for UI changes. Call out dependency-lock or session-handling changes explicitly.

## Security & Configuration

Never commit credentials, bearer tokens, local SDK paths, or captured authenticated data. A site's token lives in its own DataStore file and is excluded from backup by name; keep it that way. Adding a site is user-driven, so every instance URL is untrusted input — normalize it through `InstanceUrl` rather than concatenating strings.
