![The Hinge Times](docs/social-preview.png)

# The Hinge Times

An Android feed reader that prints your blogs and websites as a black-and-white newspaper, made for foldable phones.

Unfold the phone and the edition opens as a two-page spread, with the hinge as the spine. Turn the page with a tap, or drag a corner and the paper follows your finger. Fold it shut and the same edition carries on, one page at a time, on the cover screen.

## Features

- **Any blog or website.** Paste an address and the app finds its RSS or Atom feed.
- **Set like a newspaper.** White paper, a Times New Roman–style serif ([Tinos](https://fonts.google.com/specimen/Tinos)), justified and hyphenated columns, one story per page.
- **Quiet pictures.** Images are shown in soft grayscale by default. You can switch to black and white, colour or no pictures, for all sources or for each source.
- **One source at a time.** Tap **Read** next to a source to read only that site.
- **Formatting kept.** Bold, italic, inline code, headings, lists, quotes and code blocks print as on the site, and bold-only paragraphs that blogs use as section titles become headings. Excerpt-only feeds can be read in full from the website, if you turn that on for the source.
- **Your way to read.** Paper, Sepia or Night; text size from 85% to 135%; Times, PT Serif, Crimson or PT Sans.
- **A real front page.** Masthead, date, a lead story, columns and In brief, scrolling like a broadsheet; tap a story to open the paper there.
- **Pictures whole.** Never cropped; tap one to view it full screen with zoom.
- **Built for the fold.** Two pages when unfolded, one page when folded, and your place is kept as you switch.
- **A real page turn.** Tap to turn, or drag a corner to curl the sheet over.
- **Open the original.** Long-press any page to open the story in your browser.

## Install

1. On your phone, open the [latest release](../../releases/latest).
2. Under **Assets**, tap `TheHingeTimes-<version>.apk` to download it.
3. Open it and allow installing from that source when Android asks.

Every push to `main` also builds the APKs; you can find them under the [Actions tab](../../actions) as **TheHingeTimes-apk**.

> Every APK is signed with the same key (`signing/sideload.keystore`), so new versions install over old ones. That key is in the repo, so it is only for direct installs; sign with a private key before publishing to a store.

### Google Play

The Play Store version is prepared but not published yet. See [docs/play-store/PUBLISHING.md](docs/play-store/PUBLISHING.md) for the full process, [the store listing](docs/play-store/listing.md) and the [privacy policy](docs/privacy-policy.md).

### Releasing a new version

Bump `versionName` (and `versionCode`) in `app/build.gradle.kts`, add a `## <version> — <date>` section at the top of `CHANGELOG.md`, and push to `main`. The workflow tags `v<version>` and publishes a release with the APKs and that CHANGELOG section as its notes.

## Build it yourself

Requirements: Android Studio (Meerkat Feature Drop or newer) or JDK 17 with the Android SDK (API 36).

```bash
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`.

## How it's built

| Part | What it uses |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3 |
| Fold detection | Jetpack WindowManager (`FoldingFeature`) |
| Feeds | OkHttp, Android's XML pull parser, jsoup for article HTML |
| Pictures | Coil, with a grayscale colour matrix |
| Page turn | Each page is recorded into a Compose `GraphicsLayer`, then clipped and reflected across the fold line |
| Pagination | Compose `TextMeasurer`; long paragraphs are split between pages as slices of one measured layout, so justification and hyphenation stay identical |

## Project layout

```
app/src/main/java/com/imtrinity94/hingetimes/
├── MainActivity.kt          fold detection, screens
├── AppViewModel.kt          feeds, edition, settings
├── data/                    feed discovery, RSS/Atom parsing, HTML to print blocks, storage
└── ui/
    ├── reader/              pagination, the newspaper page, the page-turn book view
    ├── sources/             subscriptions and add-a-source
    └── theme/               paper, ink and type
```

## Licences

Fonts: Tinos, PT Serif, PT Sans, Crimson Text and UnifrakturMaguntia are under the SIL Open Font License 1.1 (see `licenses/`).

See [CHANGELOG.md](CHANGELOG.md) for what changed in each version.
