# Ideas and next steps

Saved ideas for The Hinge Times — not scheduled, not released. Newest at the top of each list.

## Distribution

- **Obtainium** — works now from GitHub releases (one APK per release since 0.8.1; README has the "Get it on Obtainium" button). Optional: submit the app to the crowdsourced Obtainium apps list.
- **IzzyOnDroid** (F-Droid-style repo that picks up APKs from GitHub releases) — best next store. Needs: an open-source licence in the repo, a Fastlane metadata folder (descriptions + screenshots, can reuse the Play listing), APK under ~30 MB, and an inclusion request on IzzyOnDroid's Codeberg tracker by Mayank as the developer.
- **F-Droid (main repo)** — builds from source; stricter and slower. After IzzyOnDroid.
- **Google Play** — prepared in `docs/play-store/` (listing, data-safety answers, publishing steps, AAB build with upload key). Needs a developer account and a closed test before production.
- **Samsung Galaxy Store** — good fit for Galaxy Z Fold users. No sign-up fee, takes APKs (AAB means Samsung manages the signing key). Needs a Samsung account with country set to India before registering, Seller Portal registration and *commercial seller status* (even for free apps), an email on an own domain (e.g. cloudblogger.co.in, not Gmail), a public privacy-policy URL, support email and address shown on the listing. Risk: individuals report being asked for a business / DUNS number. Can import the listing from Play once the app is there.
- **iPhone / iPhone Duo (parked, 2026-12-21)** — Apple's foldable iPhone Duo (7.6" open, 5.4" closed) suits the two-page spread. Needs an iOS version: recommended route is Compose Multiplatform (keep one codebase; swap Android-only parts: feed fetching, HTML parsing, image loading, fold detection), alternative is a native SwiftUI app. Apple Developer Program is 99 USD/year (about ₹8,700), enrolled in India through the Apple Developer app; build on Mac/Xcode (or GitHub macOS runners); test devices: Mayank's iPhone 14 Pro Max plus Xcode simulator; TestFlight then App Review. Parked: Google Play first.
- **Amazon Appstore** — not an option (closed on Android devices in August 2025).

## Before wider distribution

- **Choose a licence** (MIT, Apache-2.0 or GPL-3.0) and add `LICENSE`.
- **Private release signing key** — the current sideload key is public in the repo, so anyone could sign a fake "update". Move release APKs to a private key kept in GitHub secrets (the Play upload-key path in the workflow already supports it). Existing installs need one uninstall/reinstall, so do it before sharing widely.
- **Privacy policy** — fill in the date and contact email in `docs/privacy-policy.md` and publish it at a public URL (e.g. GitHub Pages or cloudblogger.co.in).
- **Fastlane metadata** — `fastlane/metadata/android/en-US/` with title, short and full description, changelogs and phone/foldable screenshots.
- **Store screenshots** — folded and unfolded, front page, pages, picture viewer, Night theme.

## App ideas

- **Printing-press animation while the edition loads** (the "Printing today's edition… Fetching your sources." screen). Keep it light and calm: e.g. a small line drawing of a press whose roller turns slowly while a sheet slides out and the masthead "prints" onto it, ink colour following the theme (Paper / Sepia / Night). Small (around 120–160 dp), no continuous fast motion, stops as soon as the edition is ready, and replaced by the static text when the phone's animations are turned off. *Design approved (2026-12-20 demo):* line-drawn press, roller one turn per ~6 s, sheet slides out and the masthead plus column lines print onto it every ~5 s, pauses on "Your edition is ready".
- Keep-screen-on timeout as a choice (5 / 10 / 20 minutes / until closed) instead of a fixed 10 minutes.
- Swipe between pictures is in; consider swipe-down to close the picture viewer.
- Ruled tables on the page (HTML tables printed as newspaper tables).
- Drop caps for the first paragraph of a story.
- Optional OPML export of sources (to pair with the OPML import).
- Report feeds with broken picture addresses more clearly (the app already repairs doubled folders and leaves dead pictures out).
