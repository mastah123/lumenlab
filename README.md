<div align="center">

# Lumenlab

**An Android camera for night skies, long exposures and stacked photos.**

It reads what your phone's camera hardware can really do, shows the real limits before you shoot, and merges many frames into one clean picture. Fully offline, no account, no ads.

[![Download APK](https://img.shields.io/badge/Download-APK-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/mastah123/lumenlab/releases/latest)
&nbsp;
[![Build](https://github.com/mastah123/lumenlab/actions/workflows/build.yml/badge.svg?branch=master)](https://github.com/mastah123/lumenlab/actions/workflows/build.yml)
![Android 9+](https://img.shields.io/badge/Android-9%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)

</div>

## Install

1. Open the [latest release](https://github.com/mastah123/lumenlab/releases/latest) on your phone and download the `.apk` file.
2. Open the file. If Android asks, allow installs from your browser or files app.
3. Open Lumenlab and allow the camera. The first start checks your camera once, which takes a short while.

Requires Android 9 (API 28) or newer. Use the file without `unsigned` or `debug` in its name when the release has one; the debug file is for testing.

## Highlights

- **Knows your phone.** A capability report for every camera: exposure and ISO range, manual focus, RAW, sensor size and hardware level. An automatic long exposure check finds the real limit once.
- **Stacking that follows the sky.** Star alignment that follows the sky's rotation, hot pixel and satellite removal, and phone temperature protection.
- **Background queue.** Merging runs in the background with a notification, so the preview stays on and you can keep shooting.
- **One layout everywhere.** A 3:4 preview, details at the top left that you can hide, one chip per setting along the bottom, and a quick bar for flash, timer and grid.
- **Bluetooth shutter.** Volume keys and Bluetooth remotes trigger the shutter in every camera mode.
- **Remembers your options.** Each mode keeps its settings between launches.
- **Plans the night.** Moon phase, rise and set times, dark hours and Milky Way visibility worked out on the phone, plus a session planner.
- **Your gallery.** Photos are saved to `Pictures/Lumenlab` and open in the phone's own gallery. Dark interface with a red night mode.

## Modes

The tab row holds PHOTO, STACK, TRAILS, PAINT, SUPER and MORE. MORE is a grid of the other modes and the tools. A mode opened from it shows as an extra tab.

| Mode | What it does |
|------|--------------|
| PHOTO | Auto camera with tap to focus, or Manual like a pro camera app |
| STACK | Manual camera with bursts and star-aligned stacking |
| TRAILS | Timed shots merged into star trails |
| PAINT | Light painting: the brightest light of every frame is kept |
| SUPER | Handheld burst merged into a finer picture, Auto or Manual |
| DOUBLE | Two photos blended, the second can follow the shape of the first |
| FOCUS | Focus stacking from near to far |
| LAPSE | Time-lapse saved as an MP4 |
| RAW | RAW frames averaged into one DNG |

Tools in MORE: Stacking Studio, Queue, Moon and sky, Planner, Camera info and Settings.

## Build from source

Needs JDK 17 and Gradle 8.7 or newer, or Android Studio.

```bash
gradle assembleDebug      # debug APK
gradle assembleRelease    # release APK (signed if signing secrets are set)
gradle testDebugUnitTest  # unit tests
```

APKs are written to `app/build/outputs/apk/`.

## Releases and CI

- `.github/workflows/build.yml` runs the unit tests and builds the debug and release APKs on every push and pull request to `master`. The APKs are uploaded as the `lumenlab-apks` artifact.
- `.github/workflows/release.yml` publishes a GitHub release with the APKs attached when you push a tag that starts with `v`:

  ```bash
  git tag v0.64.0
  git push origin v0.64.0
  ```

- Release APKs are signed when these repository secrets exist: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. `bash scripts/create-keystore.sh` makes a keystore and prints the Base64 value. Without them the release APK is unsigned. Never commit the keystore.

## Project structure

```
app/src/main/java/com/lumenlab/app/
├── MainActivity.kt   Entry point and navigation
├── camera/           Camera2, stacking, merging, queue and reports
└── ui/               Compose screens and theme
app/src/test/         Unit tests (JUnit)
docs/TESTING.md       Test guide and manual checklist
scripts/              Keystore helper
```

## Testing and changes

- [docs/TESTING.md](docs/TESTING.md): what the unit tests cover and the manual checklist.
- [CHANGELOG.md](CHANGELOG.md): what changed in each release. Current version 0.64.0.
