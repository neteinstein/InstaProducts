# Android Development Context

## Project Overview

InstaProducts receives a shared Instagram Reel or TikTok link from the OS share sheet, downloads
the video on-device, extracts on-screen text with OCR, combines it with the caption, and asks
Gemini Flash to identify the product or products being featured. Sainsbury's is the only preferred
retailer: the app maps every identified product to its closest Sainsbury's equivalent, and only
falls back to Argos when the product isn't something Sainsbury's would plausibly stock. It then
opens the selected product on the retailer's website using universal `https` links that can
deep-link into the retailer app when the device supports it. The whole pipeline (download -> frame
extraction -> OCR -> product identification) runs on-device; there is no backend server.

## Architecture

Clean Architecture, one Gradle module per feature, MVVM in the presentation layer. Each feature
module is internally layered as:

- **`domain/`**: use cases, repository interfaces, plain Kotlin domain models. No Android
  framework or third-party SDK types leak into this layer.
- **`data/`**: repository implementations that call into platform APIs or third-party libraries
  (`MediaMetadataRetriever`, ML Kit, Gemini API, yt-dlp).
- **`di/`**: a Koin `module { }` wiring the module's use cases and repositories together.
- Compose UI + ViewModel, for modules that own a screen.

Modules only depend downward: `feature:*` modules depend on `core:common`, and UI-owning modules
also depend on `core:designsystem`. Feature modules never depend on each other directly; shared
logic belongs in `core:common` instead.

### Module map

| Module | Layers present | Responsibility | Status |
|---|---|---|---|
| `core:common` | domain, di | Shared primitives such as `AppError`, `DispatcherProvider`, and `safeCall` | Active |
| `core:designsystem` | Compose UI, theme | Shared Compose theme plus reusable components such as `PrimaryButton`, `LoadingIndicator`, `ErrorMessage`, and `WarningBanner` | Active |
| `core:settings` | domain, data, di | Persists the Gemini API key in Jetpack DataStore Preferences and validates it via Gemini's lightweight `models.list` endpoint | Active |
| `core:permissions` | Compose utilities | Single source of truth for required runtime permissions and their live granted/denied state | Active |
| `core:instagramauth` | domain, data, di | Persists the Instagram session cookie captured from the login WebView, encrypted with an AndroidKeystore-backed AES-256-GCM key | Active |
| `core:history` | domain, data, di | Persists the last 50 shared links plus the products identified for each share | Active |
| `core:update` | domain, data, di | Checks GitHub Releases for a newer APK, downloads it to cache, and cleans it up after install | Active |
| `feature:maps` | domain, di | Legacy module name; now builds retailer product search URLs and launches them via browser/app deep links | Active |
| `feature:productidentification` | domain, data, di | Resolves ranked `List<ResolvedProduct>` values via Gemini Flash from caption + OCR text | Active |
| `feature:videoprocessing` | domain, data, di | Downloads the shared video, extracts frames, OCRs them, and turns raw text into product candidates | Active |
| `feature:permissions` | presentation, di | Onboarding/readiness gate shown whenever the Gemini API key or required runtime permissions are missing | Active |
| `feature:share` | domain, presentation, work, di | Main share flow: parses the shared URL, runs the product-identification pipeline in `WorkManager`, shows ranked product results, and records share history | Active |
| `feature:settings` | presentation, di | Settings screen for Gemini API key entry, runtime-permission status, language deep link, test-link flow, and app updates | Active |
| `feature:instagramauth` | presentation, di | Instagram login screen backed by a `WebView` that captures the resulting `sessionid` cookie | Active |
| `feature:history` | presentation, di | History screen listing the last 50 processed shares, each with the detected products and product-opening CTA | Active |
| `app` | presentation | Composition root and single UI entry point (`MainActivity`) that handles launcher taps, shares, product deep links, and screen switching | Active |

`settings.gradle.kts` is the source of truth for which modules are part of the build. A module
commented out there is not compiled, tested, or linted.

## Tech Stack

- **Language**: Kotlin, JVM target 17
- **Min SDK**: 27
- **Compile SDK / Target SDK**: 36
- **UI**: Jetpack Compose (Material 3 via the Compose BOM)
- **Architecture**: MVVM with `ViewModel`, Compose state, and `StateFlow`
- **Concurrency**: Kotlin Coroutines with dispatchers hidden behind `DispatcherProvider`
- **DI**: Koin (`koin-android`, `koin-androidx-compose`)
- **Video download**: yt-dlp via `youtubedl-android`, using `-f "bv*+ba/b" -S "res:480"` to keep
  downloads small and decode fast
- **Instagram authentication**: WebView login plus encrypted-at-rest session-cookie storage
- **Frame extraction**: `MediaMetadataRetriever` with `OPTION_CLOSEST_SYNC` and
  `getScaledFrameAtTime`
- **OCR / entity extraction**: Google ML Kit, on-device
- **Product identification**: Gemini Flash REST API, returning ranked products mapped to
  Sainsbury's, falling back to Argos only when Sainsbury's doesn't sell an equivalent
- **Retailer opening**: universal retailer `https` search URLs built from the identified product
  and retailer
- **Background processing**: `WorkManager` `CoroutineWorker`
- **Persistence**: Jetpack DataStore Preferences for settings, Instagram auth, and history
- **Localization**: English (`values/`) and Portuguese (`values-pt/`)
- **Testing**: JUnit 4, Mockito-Kotlin, `kotlinx-coroutines-test`
- **Linting**: ktlint via `org.jlleitschuh.gradle.ktlint`
- **Coverage**: Kover (`org.jetbrains.kotlinx.kover`)

## Product Flow Notes

- Gemini returns ranked `ResolvedProduct` entries, not places.
- Each result includes a product name plus a supported retailer.
- Multiple products are allowed and shown in the UI as a pick-list.
- The main action opens the retailer's web search page for that product.
- History stores products with the same multi-result shape used by the share flow.
- `feature:maps` keeps a legacy module name, but its responsibility is now product-oriented.

## Development Setup

No build-time secrets file is required; a clean checkout compiles and runs as-is.

On first launch, or any time readiness regresses, `MainActivity` shows
`feature:permissions`'s onboarding gate instead of `feature:share`. The gate explains that
InstaProducts identifies products from shared Instagram/TikTok videos and lists every requirement
still missing:

- Gemini API key
- Required runtime permissions (currently `POST_NOTIFICATIONS` on API 33+)

The moment every requirement is resolved, readiness flips to the main share screen automatically.

Logging into Instagram is optional but recommended. If no session is saved, the main screen shows
an informational "Connect Instagram" banner. Public or anonymously accessible content still works
without login; if yt-dlp reports that a specific Instagram share requires authentication, the app
prompts the user to log in and automatically retries the same video once a fresh session is saved.

`feature:settings` also includes:

- **Language**: deep-links into per-app language settings on API 33+
- **Test a link**: runs a pasted Instagram/TikTok link through the same product-identification
  pipeline as a real share
- **Update to latest**: downloads and installs a newer GitHub Release APK

```bash
# Build every active module
./gradlew assembleDebug

# Run unit tests (all modules)
./gradlew test

# Run a single module's tests
./gradlew :feature:videoprocessing:test

# Lint
./gradlew ktlintCheck
./gradlew ktlintFormat

# Coverage
./gradlew koverXmlReport
./gradlew koverHtmlReport
```

## Testing Standards

- Unit tests live under each module's `src/test/`.
- Keep domain and data layers unit-testable with plain JUnit; avoid logic-heavy Android glue.
- Prefer hand-rolled fakes over Mockito when repository interfaces are simple.
- Use `UnconfinedTestDispatcher` or `StandardTestDispatcher` for coroutine-heavy code.
- Target **80%+ line coverage** on `domain` and `data` packages.
- `di`, `presentation`, and `work` packages, plus `core:designsystem` and
  `core:permissions`, are excluded from the Kover denominator.
- HTTP integrations should keep network plumbing thin and extract response-classification logic
  into pure functions that can be tested directly.
- Any test that round-trips real `org.json` serialization needs `testImplementation(libs.json)` on
  the test classpath.

## Code Quality

- ktlint is enforced in CI; prefer `./gradlew ktlintFormat` over hand-fixing formatting.
- Verify third-party API surfaces against the real dependency version in use before coding against
  them.
- Prefer constructor injection and domain-owned interfaces at module boundaries.

## Documentation

Update `TECH.md` and this file whenever a change affects:

- the module list or dependency graph
- the tech stack
- the development workflow
- the core product-identification flow or supported retailers

Update `README.md` (and its screenshots in `docs/screenshots/`) when a change affects what users
see or do: features, setup steps, supported retailers, or screens. Keep implementation details in
`TECH.md`.

Stale docs are worse than no docs.

## CI/CD

`.github/workflows/pr_checks.yml` runs four jobs in parallel on every PR targeting `main`:

| Job | What it runs | Blocking? |
|---|---|---|
| `lint` | `./gradlew ktlintCheck` | Yes |
| `compile` | `./gradlew compileDebugKotlin compileDebugUnitTestKotlin` | Yes |
| `test` | `./gradlew test` | Yes |
| `coverage` | `./gradlew koverXmlReport koverHtmlReport` | No |

`.github/workflows/release.yml` runs on every push to `main` and on manual
`workflow_dispatch`. It re-runs `ktlintCheck` and `test`, builds a signed release APK, renames it
to `InstaProducts_version<version>.apk`, and publishes it as a GitHub Release tagged
`v1.0.<run number>`.
