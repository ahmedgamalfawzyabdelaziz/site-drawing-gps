<div align="center">

<img src="docs/icon.png" width="112" alt="Ana Fein? icon">

# Ana Fein? — «أنا فين؟»

**Your GPS position on the AutoCAD drawing itself — a local, free, open-source Android app. Drawings are never uploaded anywhere.**

[![CI](https://github.com/ahmedgamalfawzyabdelaziz/site-drawing-gps/actions/workflows/release.yml/badge.svg)](https://github.com/ahmedgamalfawzyabdelaziz/site-drawing-gps/actions/workflows/release.yml)
[![Latest release](https://img.shields.io/github/v/release/ahmedgamalfawzyabdelaziz/site-drawing-gps)](https://github.com/ahmedgamalfawzyabdelaziz/site-drawing-gps/releases/latest)
[![License: GPL-3.0](https://img.shields.io/badge/license-GPL--3.0-blue.svg)](LICENSE)
[![Android 8+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](#install)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#for-developers)

[العربية](README.md) · **English** · [Releases](https://github.com/ahmedgamalfawzyabdelaziz/site-drawing-gps/releases) · [Changelog](CHANGELOG.md)

</div>

## Screenshots

Real app screens on an emulator with a synthetic sample drawing —
not a real project. The interface is Arabic-first.

<p align="center">
  <img src="docs/screenshots/gps-ar.png" width="24%" alt="GPS position point on the synthetic sample drawing with fix accuracy at the bottom">
  <img src="docs/screenshots/main-ar.png" width="24%" alt="Synthetic drawing in the dark engineering viewer with the side rail">
  <img src="docs/screenshots/layers-ar.png" width="24%" alt="Layers panel with search and on/off switches">
  <img src="docs/screenshots/compass-ar.png" width="24%" alt="Compass heading-up mode with the north indicator">
</p>

<p align="center">
  <sub>GPS point on the drawing · Viewer and side rail · Layers · Compass mode</sub>
</p>

## About the app

"Ana Fein?" ("Where am I?") shows where you are on a project
(AutoCAD) drawing while you stand on site: open the drawing from
your phone files inside the app, tie it to the ground once, then
tap "Locate me" and your GPS position appears on the drawing
itself, with an accuracy circle, moving as you walk.

### Install

1. Download the latest APK from
   [Releases](https://github.com/ahmedgamalfawzyabdelaziz/site-drawing-gps/releases/latest)
   and install it (Android 8 or newer). Installing from outside the
   store asks once to allow installs from your browser or file
   manager.
2. Every release ships a `.sha256` file to verify the download.
3. From v0.2.3 onward, the app checks for updates on open/resume and shows
   an in-app banner when a newer version exists, verifying SHA-256
   and the signing certificate before installing. Installing over
   the old version preserves calibration and settings.
4. Precise-location permission is required for the GPS point and is
   requested only once.

### How it works

A drawing alone is usually not tied to GPS; its coordinates are
local to the project. So it is tied to the ground once:

1. Open a DWG, DXF, PDF, or image drawing from the device file
   picker. DWG is converted inside the app by the bundled LibreDWG
   engine, with no internet; if that fails, export DXF from
   AutoCAD with `SAVEAS`.
2. Calibrate with 3 known points: stand at each point and record
   your GPS position, or type its coordinates. The tool computes
   north direction, drawing scale, and the GPS-to-drawing
   transform.
3. If the drawing is already drawn on real survey coordinates (for
   example the Egyptian Red Belt grid), the tie can be derived
   from that coordinate system itself, and one known ground check
   point is enough to confirm the fit.
4. After that, "Locate me" shows your point on the drawing, with
   an optional satellite layer for visual matching.

### Features

| Area | What you get |
|---|---|
| Drawing viewer | Touch pan/zoom, layers on/off with search, text and blocks, fit-to-screen |
| Measure & extract | Distance/area with corner/centre snapping, coordinate readout for any point (drawing + Red Belt + lat/lon), point extraction with CSV export |
| Live GPS | Live fixes only (never last-known shown as current), accuracy and fix age always visible, tracking while walking, direction arrow when you are off-screen or outside the drawing bounds |
| Compass | Optional heading-up mode rotating drawing, satellite, and GPS point with the phone; north-up is the default, tap the north indicator to return |
| Satellite | Optional Esri layer with an opacity slider; needs internet the first time you view an area, viewed imagery is cached on-device (up to 200 MB, oldest evicted) and then opens offline. Bulk pre-downloading an area is not available, because the imagery provider's terms prohibit tile harvesting |
| Tying & calibration | 3-point calibration or Red Belt EPSG:22992 tying with the official datum shift, plus a saved field check point |
| Auto-update | Check on open/resume with an in-app banner and a manual Tools button, hash and signature verification before install, no background notifications |
| Diagnostics | Lightweight local log (counters and states, no coordinates or drawing content) you can share yourself if you need support |

### Accuracy limits — read before relying on it

- Phone GPS accuracy is typically **3 to 10 metres** in the open,
  and weaker indoors or next to tall buildings.
- The tool tells you which building or part of the site you are
  at; it is **not a replacement for a total station or RTK GPS**,
  and must not be used alone for setting out excavation or works
  that need centimetre accuracy.
- A phone compass is unreliable near steel and rebar; compass mode
  is for general direction only, not setting out.
- Before relying on any drawing, verify with at least one known
  ground point (a clear building corner, for example); two distant
  points are better, to check shift, rotation, and scale together.

### Privacy

Drawings, calibration, and your location stay on your device. The
app never uploads drawings, does not record your coordinates, and
has no accounts or tracking. The only network use, both at your
choice, is satellite imagery (the provider sees the approximate
area requested) and the GitHub update check. An independent
project, not affiliated with or endorsed by any mapping or CAD
company.

## For developers

A single-module Android app, Arabic RTL first, with no map library
and no dependency-injection framework. Everything runs on-device:
drawing parsing, conversion, rendering, calibration, and location.
The network is optional and used only for satellite imagery and the
update check.

| Component | Details |
|---|---|
| Language & UI | Kotlin 2.0 + Jetpack Compose (Material 3), Arabic RTL first |
| Platform | Android 8.0+ (API 26), target API 35, compile SDK 35, JDK 17 |
| Drawing input | Custom DXF parser (layers/blocks/text/bulge arcs); DWG via the LibreDWG engine (WebAssembly bundled in the APK, runs locally with no network); PDF first page; PNG/JPG/WebP images |
| Coordinates | 3-point affine calibration, or tying to the Egyptian Red Belt grid EPSG:22992 with the official datum shift (Egypt 1907 ↔ WGS 84), verified against PROJ |
| Location | Platform `LocationManager`, no Play Services; live point + accuracy circle + tracking |
| Rendering | Canvas with touch pan/zoom, viewport culling and level-of-detail, measuring with corner/centre snapping |
| Satellite | Optional Esri World Imagery tiles; on-device cache of viewed imagery only (up to 200 MB) |
| Updates | GitHub Releases check on open, mandatory SHA-256 + signing-certificate verification, no embedded token |
| Tests | Unit tests twice + an Android 16 emulator gate (UI, gestures, injected GPS, compass, satellite) before any release |

### Build & test

Requires JDK 17 and Android SDK 35. The first build downloads the
pinned LibreDWG engine and verifies its SHA-256 before bundling it.

```bash
./gradlew assembleDebug          # debug APK
./gradlew testDebugUnitTest      # unit tests
./gradlew connectedDebugAndroidTest   # emulator gate (Android 16)
./gradlew assembleRelease        # signed only with your own keystore env vars
```

Architecture notes: [docs/architecture.md](docs/architecture.md)
(Arabic). Library and license evaluation:
[docs/libraries.md](docs/libraries.md) (Arabic). Per-release notes:
[docs/releases](docs/releases).

### Contributing

Contributions are welcome: small, focused changes, with a test for
non-trivial logic. Never commit real drawings, coordinates, signing
keys, or screenshots with real project data — synthetic samples only.

## License

Licensed under **GPL-3.0-or-later** (see [LICENSE](LICENSE) and
[NOTICE](NOTICE)), because the bundled DWG engine (LibreDWG) is
GPL-3.0. Third-party components keep their own licenses.
