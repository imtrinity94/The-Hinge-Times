![The Hinge Times](docs/social-preview.png)

# The Hinge Times

An Android feed reader that prints your blogs and websites as a black-and-white newspaper, made for foldable phones.

Unfold the phone and the edition opens as a two-page spread, with the hinge as the spine. Turn the page with a tap, or drag a corner and the paper follows your finger. Fold it shut and the same edition carries on, one page at a time, on the cover screen.


**Website and live demo:** [the-hinge-times.vercel.app](https://the-hinge-times.vercel.app). Fold and unfold the phone and turn the pages in your browser.

## Features

- **Any blog or website.** Paste an address and the app finds its RSS or Atom feed.
- **Set like a newspaper.** White paper, a Times New Roman–style serif ([Tinos](https://fonts.google.com/specimen/Tinos)), justified and hyphenated columns, one story per page.
- **Quiet pictures.** Images are shown in soft grayscale by default. You can switch to black and white, colour or no pictures, for all sources or for each source.
- **One source at a time.** Tap **Read** next to a source to read only that site.
- **Profiles.** Group sources, such as Tech, Work or My blog, and switch between them at the top of the front page; All shows everything.
- **Pictures ready before you turn.** The next pages' pictures load while you read.
- **Updates never interrupt.** New stories wait behind a small notice until you tap **Show**; the story you're reading stays open.
- **Formatting kept.** Bold, italic, inline code, headings, lists, quotes and code blocks print as on the site, and bold-only paragraphs that blogs use as section titles become headings. Excerpt-only feeds can be read in full from the website, if you turn that on for the source.
- **Your way to read.** Auto (follows the phone's light or dark mode), Light, Dark or Sepia; text size from 85% to 135%; Times, PT Serif, Crimson or PT Sans.
- **A real front page.** Masthead, date, a lead story, columns and In brief, scrolling like a broadsheet; tap a story to open the paper there.
- **A back page.** Your stars, a daily sudoku, a mini crossword and On this day, at the end of every edition.
- **Weather, sun and moon** by the masthead, for a city you choose, and **Inside today** with page numbers.
- **A Sunday edition** of the week's starred and missed stories.
- **Cuttings.** Tap the scissors on a page to share a few lines as a picture torn from the paper.
- **Set with care.** Drop caps, and if you like, pull quotes and a section for each profile. Every part has its own switch.
- **Pictures whole.** Never cropped; long-press one to view it full screen with zoom.
- **Built for the fold.** Two pages when unfolded, one page when folded, and your place is kept as you switch.
- **A real page turn.** Tap to turn, or drag a corner to curl the sheet over.
- **Open the original.** Long-press the text of any page to open the story in your browser.
- **Star stories.** Tap ☆ on a page to keep the story; they stay after they leave the feed.
- **Add sources in bulk.** Paste a list of addresses or import an OPML file.
- **Screen stays on while reading**, so a tap never wakes the screen and turns a page by mistake.

## Get the app

[<img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Get it on Obtainium" height="54">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/imtrinity94/The-Hinge-Times)
[<img src="https://img.shields.io/github/v/release/imtrinity94/The-Hinge-Times?label=Download%20APK&style=for-the-badge&color=111111" alt="Download the APK" height="54">](../../releases/latest)

**With Obtainium (recommended).** [Obtainium](https://github.com/ImranR98/Obtainium) installs apps straight from their GitHub releases and keeps them up to date. With Obtainium installed, tap the badge above on your phone; or in Obtainium tap **Add App**, paste `https://github.com/imtrinity94/The-Hinge-Times` and tap **Add**. New versions then show up in Obtainium as updates.

**Directly.**

1. On your phone, open the [latest release](../../releases/latest).
2. Under **Assets**, tap `TheHingeTimes-<version>.apk` to download it.
3. Open it and allow installing from that source when Android asks.

Every push to `main` also builds the APKs (including a debug build); you can find them under the [Actions tab](../../actions) as **TheHingeTimes-apk**.

> Every APK is signed with the same key (`signing/sideload.keystore`), so new versions install over old ones. That key is in the repo, so it is only for direct installs; sign with a private key before publishing to a store.

## How to read the paper

The paper keeps the everyday things to a plain tap, and puts the extras behind a long press, so reading never gets in the way.

**Turning pages**

| Do this | What happens |
|---|---|
| Tap the right half (or the right-hand page when unfolded), even on a picture or link | Next page |
| Tap the left half (or the left-hand page) | Previous page |
| Drag from a page edge | The corner curls over with your finger; let go past halfway to turn, or before to drop it back |
| Tap near the top or the bottom | The page turns from that corner |

**Going further**

| Do this | What happens |
|---|---|
| **Long-press** a page | Opens that story on its website, in your browser |
| **Long-press** a link in the text (underlined) | Opens the link in your browser |
| **Long-press** a picture | Opens it full screen on black: swipe or use ‹ › for the story's other pictures, pinch or double-tap to zoom, + and − buttons, Back or ✕ to close |
| Tap the ☆ at the top right of a page | Stars the story (★); tap again to unstar |

**Finding your way**

| Where | What it does |
|---|---|
| Front page | Today's edition as a broadsheet. Tap a story to open the paper at that story. Scroll to the bottom for **Read today's paper from page one** |
| **The Hinge Times** (above a story) | Opens the front page |
| **Sources** | Your sources and profiles |
| **All** and your profiles (under the masthead) | Switches the paper to one group of sources, or back to everything. Make profiles under **Sources → Profiles** |
| **Update** | Fetches new stories from all your sources |
| The Pitch home screen | Shows the latest headlines, and can fetch new stories without opening the app (from 0.18.0, with a version of Pitch that has the update option) |
| **New stories · Show** (small notice at the bottom) | Brings in stories that arrived while you were reading |
| Chrome (or any app) → **Share** → **The Hinge Times** | Finds that site's feed and asks whether to subscribe |
| **Sources** | Add, edit or remove sources; **Read** next to a source shows only that site; **Add several at once** takes a pasted list of addresses or an OPML file |
| **Aa** | Auto (follows the phone's light or dark mode), Light, Dark or Sepia; text size; typeface; keep the screen on while reading; the front page on the outer screen; a switch for every part of the paper, with your city, your sign and the sudoku level; **★ Starred stories** at the bottom |
| **Back page** links (under the masthead) | Open the sudoku, the crossword, your stars or On this day |
| **Inside today** (front page) | Opens the paper at that page |
| **The Sunday Edition** (front page, on Sundays) | The week's starred and missed stories. **Aa → See this week's now** opens it on any day |
| **★ Starred** (small, above the masthead) | Your starred stories, as their own little paper |
| Back | From the pages to the front page; from one source's or the starred stories back to where you opened them |

**The back page and cuttings**

| Do this | What happens |
|---|---|
| Tap the sudoku or the crossword | Opens it to play; what you fill in is kept |
| Tap another sign | Shows its stars |
| Long-press an event under *On this day* | Opens its Wikipedia article |
| Tap the scissors at the top of a page | Choose up to three paragraphs, highlight a sentence, and share the cutting as a picture |

**On a foldable**

Unfold and the paper opens as a two-page spread with the hinge as the spine; fold it and the same edition carries on one page at a time on the cover screen, at the same place. On a folded foldable the front page offers a small reminder to unfold, which you can dismiss for the day or for good.

With **Aa → Front page on the outer screen** switched on, the outer screen shows today's front page while you read on the open phone: the lead story with its picture, and In brief. After 30 seconds only the name and date stay, dim on black; a tap brings the page back. This only works on phones that let apps use both screens at once; the note under the switch says whether yours does.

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

## Thanks to

- [Open-Meteo](https://open-meteo.com/) for the weather (CC BY 4.0) and its city search, with places from [GeoNames](https://www.geonames.org/).
- [Wikipedia](https://en.wikipedia.org/) for On this day (text under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)).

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
