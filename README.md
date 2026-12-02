# Lumenlab

[![Build](https://github.com/mastah123/lumenlab/actions/workflows/build.yml/badge.svg?branch=master)](https://github.com/mastah123/lumenlab/actions/workflows/build.yml)

An Android astrophotography camera that uses what your phone's camera hardware can really do. It checks the device through the Camera2 API and shows the real limits before you shoot. Fully offline.

Version 0.54.0. See [CHANGELOG.md](CHANGELOG.md) for what changed in each release.

## Modes

The tab row holds PHOTO, ASTRO, TRAILS, NIGHT and MORE. MORE is a grid of the other modes and the tools; a mode opened from it shows as an extra tab.

| Mode | What it does |
|------|--------------|
| PHOTO | Plain auto camera |
| ASTRO | Manual camera with bursts and stacking |
| TRAILS | Timed shots merged into star trails |
| NIGHT | Handheld burst merged into a clean night photo |
| HDR | Darker and brighter photos blended |
| MOON | Burst of the Moon, sharpest photos merged |
| PANO | Turn the phone; photos are taken for you and stitched |
| SUPER | Handheld burst merged into a finer picture |
| FOCUS | Focus stacking |
| PAINT | Light painting |
| MILKY | Sharp ground plus star-aligned sky |
| METEOR | Long watch that keeps only photos with a streak |
| FLAT | Flat frame to remove vignetting and dust |
| DOUBLE | Two photos blended |
| LAPSE | Time-lapse saved as an MP4 |
| RAW | RAW frames averaged into one DNG |

Tools in MORE: Gallery, Stacking Studio, Queue, Moon and sky, Planner, Camera Tester and Settings.

## Main features

- Capability report for every camera (exposure and ISO range, manual focus, RAW, sensor size, hardware level) and a long exposure test that proves the real limit.
- Stacking with star alignment that follows the sky's rotation, dark and flat frames, hot pixel and satellite removal, and phone temperature protection.
- A job queue: merging runs in the background with a notification, so the preview stays on.
- The same layout in every mode: a 3:4 preview, details floating at the top left, one chip per setting along the bottom, and a quick bar for flash, timer and grid.
- Moon phase, rise and set times, dark hours and Milky Way visibility worked out on the phone, plus a session planner.
- Gallery with filters, share and delete. Dark interface with a red night mode.

## Build

Needs JDK 17 and Gradle 8.7 or newer, or Android Studio. Android 9 (API 28) or newer to run.

```bash
gradle assembleDebug      # debug APK
gradle assembleRelease    # release APK (signed if signing secrets are set)
gradle testDebugUnitTest  # unit tests
```

APKs are written to `app/build/outputs/apk/`.

## Continuous integration

`.github/workflows/build.yml` builds debug and release APKs on every push and pull request to `master` and uploads them as the `lumenlab-apks` artifact.

Release APKs are signed when these repository secrets exist (Settings, Secrets and variables, Actions): `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. `bash scripts/create-keystore.sh` makes a keystore and prints the Base64 value. Without the secrets the release APK is unsigned. Never commit the keystore.

## Project structure

```
app/src/main/java/com/lumenlab/app/
├── MainActivity.kt   Entry point and navigation
├── camera/           Camera2, stacking, merging, queue and reports
└── ui/               Compose screens and theme
app/src/test/         Unit tests (JUnit)
docs/TESTING.md       Test guide and manual checklist
```

## Tests

See [docs/TESTING.md](docs/TESTING.md) for what the unit tests cover and the manual checklist.
