# InstaProducts

InstaProducts turns shared Instagram Reels and TikTok videos into product links.

Share a video to the app, it downloads the video on-device, reads the caption and on-screen text,
asks Gemini to identify the product or products being featured, and then opens the selected result
on the retailer's website.

## What it supports

- **Sources**: Instagram and TikTok share links
- **Retailers**: Sainsbury's (preferred), with Argos as a fallback for products Sainsbury's doesn't sell
- **Results**: single or multiple ranked products
- **Opening behavior**: retailer `https` links that can fall through to the retailer app when the
  device supports it
- **History**: the last 50 processed shares, including any products found

## How it works

1. Share an Instagram Reel or TikTok link to InstaProducts.
2. The app downloads the video on-device.
3. Frames are extracted and OCR is run locally with ML Kit.
4. Caption text and OCR text are sent to Gemini Flash.
5. Gemini returns the most likely supported products.
6. InstaProducts shows the results and opens the chosen retailer page.

There is **no backend server**.

## Setup

### 1. Install and open the app

On first launch, InstaProducts shows a readiness screen instead of the main share screen until the
required setup is complete.

### 2. Add a Gemini API key

The app needs a Gemini API key to identify products.

You can create one in Google AI Studio:

- <https://aistudio.google.com/apikey>

Paste the key into **Settings** and tap **Save**. The app saves the key immediately, then validates
it against Gemini's lightweight `models.list` endpoint for feedback.

### 3. Grant required permissions

The app currently requests:

- **Notifications** on Android 13+ so background processing can finish with a result notification

### 4. Optional: log in to Instagram

Instagram login is optional, but it improves reliability for Instagram shares that would otherwise
hit anonymous rate limits or authentication walls.

InstaProducts uses a `WebView` pointed at Instagram's real login page. The app never sees the
password; it only stores the resulting `sessionid` cookie, encrypted at rest with Android Keystore.

## Using the app

### Share flow

1. Open Instagram or TikTok.
2. Share a video link to **InstaProducts**.
3. Wait while the app downloads the video and identifies products.
4. Pick one of the returned products to open it on the retailer site.

The work runs through `WorkManager`, so you can leave the app and come back later; the result
notification still arrives when processing completes.

### Test a link

Once a Gemini API key is saved, **Settings** shows a **Test a link** field that runs a pasted
Instagram or TikTok URL through the same pipeline as a real share.

### History

The **History** screen stores the last 50 processed shares, including:

- the original shared URL
- whether products were found
- the ranked products returned for that share

## Updating the app

The **Update to latest** button in **Settings** checks GitHub Releases for a newer APK, downloads
it, and hands it to the system package installer.

If Android has not yet allowed installs from outside the Play Store for this app, InstaProducts
shows a prompt that deep-links into the required system setting first.

## Architecture

The app uses Clean Architecture with one Gradle module per feature/core area.

Key modules:

- `feature:share` - main share flow, worker orchestration, result UI
- `feature:videoprocessing` - yt-dlp download, frame extraction, OCR
- `feature:productidentification` - handles Gemini-based product identification
- `feature:maps` - legacy module name; now builds and launches retailer product links
- `feature:history` - processed-share history UI
- `feature:settings` - Gemini API key, permissions, updates, language, test-link flow
- `core:history` - history persistence
- `core:instagramauth` - encrypted Instagram session persistence
- `core:update` - GitHub Release update flow

## Tech stack

- Kotlin / JVM 17
- Jetpack Compose
- Koin
- Kotlin Coroutines
- WorkManager
- ML Kit Text Recognition + Entity Extraction
- Gemini Flash REST API
- Jetpack DataStore Preferences
- yt-dlp via `youtubedl-android`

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

## Testing expectations

- Domain and data layers should stay unit-testable with plain JUnit.
- Prefer fakes over mocks when repository boundaries are simple.
- Keep Android/framework glue thin.
- Aim for 80%+ line coverage on `domain` and `data` packages.

## Localization

The app currently ships in:

- English
- Portuguese
