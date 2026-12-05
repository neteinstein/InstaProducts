# InstaProducts: technical details

Everything about how InstaProducts is built: the pipeline, building from source, architecture,
storage and security, and the release process. For what the app does and how to use it, see the
[README](README.md).

## Contents

- [Pipeline](#pipeline)
- [Retailers and links](#retailers-and-links)
- [Building from source](#building-from-source)
- [Architecture](#architecture)
- [Storage, keys and security](#storage-keys-and-security)
- [In-app updates](#in-app-updates)
- [Releases](#releases)
- [Development](#development)
- [License notes](#license-notes)

## Pipeline

1. **Share target**: an `ACTION_SEND` intent filter (`text/plain`) puts InstaProducts in the OS
   share sheet for Instagram, TikTok and any other app.
2. **Download**: the shared link is resolved and the video is downloaded on-device with yt-dlp (via
   `youtubedl-android`). For Instagram links, the saved login session (see
   [Instagram session](#instagram-session)) is attached to improve reliability against anonymous
   rate limits and authentication walls.
3. **Frame extraction**: `MediaMetadataRetriever` pulls frames from the video.
4. **OCR**: each frame goes through on-device Google ML Kit (Text Recognition + Entity Extraction).
5. **Product identification**: the caption and OCR text are sent to the Gemini Flash REST API,
   which returns the most likely supported products, ranked.
6. **Results**: the app lists every product found. Picking one opens the retailer link (see
   [Retailers and links](#retailers-and-links)).

The pipeline runs in an expedited `WorkManager` job, so the user can leave the app and come back
later; the result notification still arrives when processing completes. There is **no backend
server**.

## Retailers and links

- **Sainsbury's** is the preferred retailer. Gemini is asked to use the Sainsbury's product, or a
  Sainsbury's own-brand equivalent, whenever Sainsbury's sells it.
- **Argos** is the fallback, used only for products Sainsbury's doesn't sell.
- `BuildProductUrlUseCase` (`feature:maps`, a legacy module name) builds a retailer **search**
  link from the product name, e.g. `https://www.argos.co.uk/search/<query>/` or
  `https://www.sainsburys.co.uk/gol-ui/SearchResults/<query>`. These are plain `https` URLs, so
  Android can hand them to the retailer's app when it claims the domain, or open them in the
  browser otherwise.

## Building from source

Requirements:

- JDK 17
- Android SDK (min SDK 27)
- An Android 8.1+ (API 27) device or emulator

```bash
git clone https://github.com/neteinstein/InstaProducts.git
cd InstaProducts
./gradlew assembleDebug
./gradlew installDebug   # with a device/emulator connected
```

No build-time secrets are needed. The Gemini API key is entered in the app at runtime.

## Architecture

Clean Architecture with one Gradle module per feature/core area, MVVM in the presentation layer.

| Module | Responsibility |
|---|---|
| `feature:share` | Main share flow, worker orchestration, result UI |
| `feature:videoprocessing` | yt-dlp download, frame extraction, OCR |
| `feature:productidentification` | Gemini-based product identification |
| `feature:maps` | Legacy module name; builds and launches retailer product links |
| `feature:history` | Processed-share history UI |
| `feature:settings` | Gemini API key, permissions, updates, language, test-link flow |
| `feature:permissions` | Readiness/onboarding gate shown until setup is complete |
| `feature:instagramauth` | Instagram `WebView` login |
| `core:history` | History persistence (last 50 shares) |
| `core:instagramauth` | Encrypted Instagram session persistence |
| `core:settings` | Gemini key persistence and validation |
| `core:update` | GitHub Release update flow |
| `core:common`, `core:designsystem`, `core:permissions` | Shared primitives, theme and components, runtime permissions |

See [`agents.md`](agents.md) for the full development context and standards.

### Tech stack

| | |
|---|---|
| Language | Kotlin, JVM target 17 |
| UI | Jetpack Compose, Material 3 |
| DI | Koin |
| Concurrency | Kotlin Coroutines |
| Background work | WorkManager (expedited) |
| Video download | yt-dlp via `youtubedl-android` |
| OCR | ML Kit Text Recognition + Entity Extraction (on-device) |
| Product identification | Gemini Flash REST API |
| Persistence | Jetpack DataStore Preferences |
| Lint / coverage | ktlint, Kover |

## Storage, keys and security

### Gemini API key

Paste the key into **Settings** and tap **Save**. The app saves the key immediately, then
validates it against Gemini's lightweight `models.list` endpoint for feedback, so the check costs
no generation quota. A failed check is a warning only; the key stays saved.

### Instagram session

InstaProducts uses a `WebView` pointed at Instagram's real login page. The app never sees the
password; it only stores the resulting `sessionid` cookie, encrypted at rest with Android Keystore.

### Permissions and readiness

On first launch the app shows a readiness screen instead of the main share screen until setup is
complete: a Gemini API key, plus **Notifications** on Android 13+ so background processing can
finish with a result notification.

### History

The **History** screen stores the last 50 processed shares: the original shared URL, whether
products were found, and the ranked products returned for that share.

## In-app updates

**Settings → Update to latest** checks
`https://api.github.com/repos/neteinstein/InstaProducts/releases/latest` for a newer APK, downloads
it, and hands it to the system package installer. If Android hasn't yet allowed installs from
outside the Play Store for this app, InstaProducts first shows a prompt that deep-links into the
required system setting.

## Releases

Every push to `main` triggers [`.github/workflows/release.yml`](.github/workflows/release.yml). It
runs ktlint and the unit tests, builds a signed release APK, renames it to
`InstaProducts_version<version>.apk` (e.g. `InstaProducts_version1_0_8.apk`), and publishes it as
a GitHub Release tagged `v1.0.<run number>` with its SHA-1 in the notes.

Signing uses these repository secrets (**Settings → Secrets and variables → Actions**):

| Secret              | Value                                                |
|---------------------|------------------------------------------------------|
| `KEYSTORE_BASE64`   | Your signing keystore, base64-encoded                |
| `KEYSTORE_PASSWORD` | Keystore password                                    |
| `KEY_ALIAS`         | Alias of the signing key inside the keystore         |
| `KEY_PASSWORD`      | Password for that key alias                          |

Pull requests run [`.github/workflows/pr_checks.yml`](.github/workflows/pr_checks.yml).

## Development

```bash
# Build
./gradlew assembleDebug

# Test
./gradlew test

# Lint
./gradlew ktlintCheck
./gradlew ktlintFormat

# Coverage
./gradlew koverXmlReport
./gradlew koverHtmlReport
```

### Testing expectations

- Domain and data layers should stay unit-testable with plain JUnit.
- Prefer fakes over mocks when repository boundaries are simple.
- Keep Android/framework glue thin.
- Aim for 80%+ line coverage on `domain` and `data` packages.

### Localization

The app ships in English and Portuguese.

### README media

The README screenshots (`docs/screenshots/`) were captured on a Pixel emulator from the real
Compose screens with placeholder data. The demo video and its autoplay GIF (`docs/media/`) were
made with [/brag](https://github.com/latent-spaces/brag).

## License notes

InstaProducts is licensed under the [GNU GPL v3](LICENSE). It bundles `youtubedl-android`
(yt-dlp), which is GPL-3.0 licensed; that copyleft obligation extends to this project.
