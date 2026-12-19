# Publishing The Hinge Times on Google Play

A checklist from a new developer account to the app being live. Allow about three weeks; most of it is the required 14-day closed test.

## 1. Developer account (once)

1. Register at https://play.google.com/console with a one-time US$25 fee. Choose a **personal** account.
2. Complete identity verification when asked.
3. Note: new personal accounts must run a closed test with at least 12 testers for 14 days in a row before they can publish to production (step 5).

## 2. Create the private upload key (once, on your computer)

The key in `signing/sideload.keystore` is public and is only for direct APK installs. Google Play needs a private upload key that never goes into the repo.

```bash
keytool -genkeypair -v -keystore hinge-times-upload.jks -storetype PKCS12 \
  -alias upload -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Mayank Goyal, O=imtrinity94, C=IN"
```

Choose a strong password when asked. Keep `hinge-times-upload.jks` and the password somewhere safe (a password manager plus an offline backup). If you lose the upload key, Google can reset it, but it takes time.

## 3. Add the key to GitHub as secrets (once)

Turn the key into text:

```bash
# macOS
base64 -i hinge-times-upload.jks | pbcopy
# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("hinge-times-upload.jks")) | Set-Clipboard
```

In the repo: **Settings › Secrets and variables › Actions › New repository secret**, add:

| Name | Value |
|---|---|
| `UPLOAD_KEYSTORE_BASE64` | the text you just copied |
| `UPLOAD_STORE_PASSWORD` | the keystore password |
| `UPLOAD_KEY_ALIAS` | `upload` |
| `UPLOAD_KEY_PASSWORD` | the key password (same as the keystore password unless you set another) |

From the next push on, every **Build APK** run also produces **TheHingeTimes-play-bundle**: an `.aab` signed with this key. It stays a private Actions artifact; it is not attached to the public release.

## 4. Create the app in Play Console

1. **Create app**: name *The Hinge Times*, default language English, type *App*, *Free*. Accept the declarations.
2. **Store listing**: copy everything from `listing.md`. Upload `icon-512.png`, `feature-graphic.png` and your screenshots.
3. **App content**: answer using `app-content-answers.md`. Publish `../privacy-policy.md` first (fill in the date and contact email) and use its URL.
4. **App signing**: keep the default, *Google-managed key* (Play App Signing). Google signs what users download; you only ever upload with your upload key.

## 5. Closed test (14 days)

1. **Testing › Closed testing › Create track**. Add testers as an email list or, easier, a Google Group they join.
2. **Create release**: download `TheHingeTimes-play-bundle` from the latest Actions run, unzip it and upload `TheHingeTimes-<version>.aab`. Paste the release notes from `listing.md`.
3. Send testers the opt-in link. They must opt in, install from Play and actually use the app.
4. Keep at least 12 testers opted in for 14 days in a row. Recruit 15–25, because if the count drops below 12 the clock can restart.
5. Ship fixes to the test track as needed (raise `versionCode` each time, see below).

## 6. Production

1. After 14 days, Play Console shows **Apply for production**. Answer the questions about your testing and the app.
2. Google usually decides within a couple of days; the first production review can take up to a week.
3. When approved: **Production › Create release**, upload the latest `.aab`, choose countries (all, or start with India) and roll out.

## Every update

1. Raise `versionCode` (must always go up) and `versionName` in `app/build.gradle.kts`.
2. Add the version's section at the top of `CHANGELOG.md`.
3. Push to `main`. GitHub builds the APKs (public release) and the `.aab` (Actions artifact).
4. Upload the `.aab` in Play Console and roll it out.

## Good to know

- **Play and GitHub installs are signed differently.** Google signs Play downloads with its own key, and GitHub APKs use the shared sideload key. Android won't update one with the other, so moving between them means uninstalling first. Once the app is on Play, point people to Play and keep the GitHub APK for those who can't use it.
- **Target API.** The app targets Android 16 (API 36), which Google Play requires for new apps and updates since 31 August 2026. Expect to raise it each year.
- **Developer verification for direct installs.** Google is rolling out developer verification for apps installed outside Play too (four countries from 30 September 2026, worldwide from 2027). Registering the app's package name and signing key under your verified account keeps the GitHub APK installable.
- **Full articles are opt-in.** The app only fetches whole articles from websites for sources where the reader switches it on, so by default it shows what each feed publishes and links to the original.
