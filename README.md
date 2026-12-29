<p align="center">
  <img src=".github/assets/icon.png" alt="PocketTube open-source ad-free YouTube client for Android phones icon" width="112" />
</p>

<h1 align="center">PocketTube</h1>

<p align="center">
  <strong>An open-source, ad-free phone-first YouTube client for Android 7.0+ built on SmartTube and androidx Media3.</strong><br/>
  Background play &middot; Picture-in-Picture &middot; SponsorBlock &middot; DeArrow &middot; Return YouTube Dislike &middot; Offline downloads &middot; TV-style code sign-in
</p>

<p align="center">
  <a href="https://binolus.loc.cc/PocketTube/"><strong>Official Page (binolus.loc.cc/PocketTube)</strong></a> &middot;
  <a href="https://github.com/binolus/PocketTube/releases/latest"><strong>Download Latest APK</strong></a> &middot;
  <a href="https://binolus.loc.cc/"><strong>More by binolus</strong></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android%207.0%2B-171A20?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/UI-Touch%20Material-1E2A78?style=for-the-badge" alt="Touch Material UI" />
  <img src="https://img.shields.io/badge/Playback-Media3-FF6B00?style=for-the-badge" alt="androidx Media3" />
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/binolus/PocketTube?color=22C55E&style=for-the-badge" alt="MIT License" />
  </a>
</p>

## Quick Specifications

| Attribute | Details |
| :--- | :--- |
| **Platform** | Android 7.0+ (touch-first phone UI) |
| **Playback Engine** | [SmartTube](https://github.com/yuliskov/SmartTube) + androidx Media3 + SABR |
| **Privacy** | Zero ads, zero analytics, zero crash reporting, password-free TV code sign-in |
| **Official Page & Releases** | [binolus.loc.cc/PocketTube](https://binolus.loc.cc/PocketTube/) &middot; [GitHub Releases](https://github.com/binolus/PocketTube/releases/latest) |
| **License** | MIT License ([LICENSE](LICENSE)) |

---

## What Is PocketTube?

PocketTube is a phone-first YouTube client for Android, maintained by [@binolus](https://github.com/binolus)
as an independent fork. The engine underneath is [SmartTube](https://github.com/yuliskov/SmartTube) by
[@yuliskov](https://github.com/yuliskov) and contributors: it talks to YouTube, signs accounts in, and
brings SponsorBlock, DeArrow and Return YouTube Dislike. On top of it, the phone app is a touch UI
built around the player, the home feed, search, channels, comments, playlists and downloads.

No ads, no analytics, no crash reporting, no ad SDKs. Everything that is not YouTube or the
community services you switch on stays on the phone.

## Key Features

- **Code sign-in, TV-style**: sign in with a code on your phone like a TV would, so your password
  never touches the app.
- **Keeps playing**: background playback, Picture-in-Picture, a mini player, and a queue that
  follows the video.
- **Less noise**: SponsorBlock skips sponsors inside videos, DeArrow fixes clickbait titles and
  thumbnails, and Return YouTube Dislike brings back the dislike count.
- **Save for offline**: download videos in the quality you pick and watch them without a network.
- **Cast to your TV**: sends playback to SmartTube on the same network.
- **A real phone UI**: Material touch screens with light, dark and pure-black themes, UI scale,
  swipe gestures for brightness / volume / seek, playback speed, subtitles, chapters, comments and
  Shorts filtering.
- **Your own playlists and Watch later**, with a phone-side list that works signed out too.
- **In-app updates**: checks this repository's releases and installs the APK from inside the app.
- **Private by default**: no account is needed to browse, and nothing is collected by the app.

## Build

Requirements: JDK 21, the Android SDK, and the SDK environment variables Android Gradle expects.

```bash
# debug APK (signed with the same key as release when keystore.properties exists)
./gradlew :smarttubetv:assembleStmobileDebug

# release APK
./gradlew :smarttubetv:assembleStmobileRelease
# -> smarttubetv/build/outputs/renamed_apks/stmobileRelease/PocketTube_<version>_<abi>.apk
```

Release signing reads `keystore.properties` from the repository root (git-ignored):

```properties
storeFile=/path/to/pockettube_release.jks
storePassword=...
keyAlias=pockettube
keyPassword=...
```

Without it, debug builds fall back to the generated debug key. More details in
[docs/BUILDING.md](docs/BUILDING.md).

## Project Layout

| Path | What it holds |
| :--- | :--- |
| `smarttubetv/src/stmobile` | The phone app: activities, player, settings, downloads, casting |
| `common` | Shared presenters, preferences, playback controllers |
| `sabr-media3` | SABR playback support for media3 |
| `MediaServiceCore` | YouTube engine and InnerTube (submodule) |
| `SharedModules` | SmartTube shared modules (submodule) |

## Credits

| Project | By | Used for |
| :--- | :--- | :--- |
| [SmartTube](https://github.com/yuliskov/SmartTube) | [@yuliskov](https://github.com/yuliskov) and contributors | The engine, accounts and integrations |
| [androidx Media3](https://developer.android.com/media/media3) | Google (Apache-2.0) | Playback |
| [SponsorBlock](https://sponsor.ajay.app) &middot; [DeArrow](https://dearrow.ajay.app) | Ajay Ramachandran and contributors | Segment, title and thumbnail data (CC BY-NC-SA 4.0) |
| [Return YouTube Dislike](https://returnyoutubedislike.com) | RYD contributors | Dislike counts |

Full notices are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## License

[MIT](LICENSE) &copy; yuliskov (SmartTube), PocketTube contributors.

---

<p align="center">
  <em>PocketTube is an independent, unofficial project. It is not affiliated with, funded, authorized
  or endorsed by Google LLC, YouTube, or SmartTube's developer, and it hosts no content.</em>
</p>