# Lumenlab

[![Build](https://github.com/YOUR_USER/lumenlab/actions/workflows/build.yml/badge.svg?branch=master)](https://github.com/YOUR_USER/lumenlab/actions/workflows/build.yml)

An Android astrophotography camera that uses the real capabilities of your phone's camera hardware.

> Understand your camera. Unlock its capabilities. Capture the night sky.

Lumenlab does not assume every phone is the same. It inspects the device through the Camera2 API and shows what the hardware can actually do before you shoot.

## Status

Version 0.44.0 covers **Stages 1 to 5**, plus camera modes (NORMAL, ASTRO, TRAILS, DOUBLE, PANO, SUPER, FOCUS, HDR, NIGHT, MOON, PAINT, MILKY, METEOR, FLAT, LAPSE, RAW and MORE), a **Stacking Studio**, automatic stacking while capturing, storage-saving options and temperature protection. Earlier stages: capability detection, an experimental **long exposure probe**, a live preview with manual controls, and multi-frame capture with a self-timer. A **RAW capture test** checks whether the phone really supports RAW.

| Stage | Scope | State |
|-------|-------|-------|
| 1 | Capability detection and compatibility report | Done |
| 1.5 | Long exposure probe and software exposure plan | Done |
| 2 | Camera preview and manual controls | Done |
| 3 | Astrophotography capture mode (single frame, self-timer) | Done |
| 4 | Multi-frame capture and RAW test | Done |
| 5 | Image stacking | Done (alignment is translation only) |
| 6 | Gallery | Done |
| 7 | Optimization and device compatibility | Planned |

## Features

- Star alignment that follows the sky's rotation as well as the shift (Settings: Correct sky rotation)
- Star exposure helper (NPF and 500 rule) and a focus assist sharpness meter
- Gallery of everything you saved, with filters, full-screen viewer, multi-select, share and delete
- Moon and sky (MORE): also when the core of the Milky Way is up and dark; moon phase, how much is lit, next full and new moon, moonrise, moonset, sunrise, sunset and the dark and moonless hours for your place, worked out on the phone with no network
- Session planner (MORE): pick the total light and frame length and see the frames, time, finish time, storage and battery, with warnings; one button sets the frame count on the ASTRO tab
- Optional notification when a burst or star trails run of over a minute finishes while the app is not on screen (Settings, Notifications)
- Looks like a phone camera: black screen, yellow selected tab, white shutter. The tab row holds PHOTO, ASTRO, TRAILS, NIGHT and MORE; MORE is a grid of the other modes (PANO, DOUBLE, SUPER, FOCUS, HDR, MOON, PAINT, MILKY WAY, METEOR, FLAT FRAMES, TIME-LAPSE, RAW STACK) and the tools (Gallery, Studio, Moon and sky, Planner, Tester, Settings). A mode opened from the grid shows as an extra tab while in use.
- Modes: PHOTO (plain auto camera), ASTRO (manual camera with stacking), TRAILS (interval star trails), PANO (turn the phone to take a stitched panorama), SUPER (a burst of handheld photos merged into a finer picture), FOCUS (focus stacking for everything sharp), HDR (darker and brighter photos blended so shadows and highlights keep detail), NIGHT (a handheld burst of short photos merged into a clean night picture), MOON (the Moon tracked over a burst, the sharpest photos merged and sharpened), PAINT (light painting: moving lights leave trails), MILKY (Milky Way landscape: sharp ground and star-aligned sky joined at a horizon you set), METEOR (a long watch that keeps only photos with a meteor, satellite or aeroplane streak), FLAT (a flat frame that removes vignetting and dust shadows from stacks), DOUBLE (two photos blended) and MORE (Stacking Studio, Camera Tester, tests)
- Flash, timer (3, 5, 10 s) and grid overlays from the icon bar
- Noise reduction for dark scenes: outlier rejection, dark frames, 2×2 night mode and star-preserving denoising
- Interval Star Trails: timed shots merged into one image, for sessions up to 4 hours without capturing continuously
- Bursts of up to 1000 frames
- Experimental live stacking with a test that tells you whether your phone can handle it
- Automatic stacking during a burst (after, or every 5, 10 or 20 frames) with a choice to keep or delete the originals
- Phone temperature meter and protection that pauses or stops a burst before the phone overheats
- Stacking Studio: align and average frames, or make star trails
- Multi-frame capture (up to 100 frames) saved to a session folder with minimal processing
- Capture button with self-timer; photos saved to Pictures/Lumenlab with their settings logged
- Live preview with manual exposure, ISO and focus, limited to what the phone really does
- Detects every camera on the device, including logical and physical lenses
- Reports exposure range, ISO range, manual and infinity focus, RAW/DNG, sensor size, output formats and hardware level
- Readiness summary in the MORE tab
- Settings → Experimental → Long Exposure Test: requests real manual exposures from 1/100 s up to 5 minutes, confirms frames get brighter, and shows whether hardware or software (stacking) long exposure is possible
- Verified device profile: the real exposure limit per camera, how it was proven, shareable as JSON
- Shareable plain-text reports
- Dark interface with a red night-vision mode
- Fully offline. The camera permission is requested only when you run the Long Exposure Test

## Requirements

- Android 9 (API 28) or newer
- To build: JDK 17 and Gradle 8.7+, or Android Studio

## Build

```bash
gradle assembleDebug      # debug APK
gradle assembleRelease    # release APK (signed if signing variables are set)
```

APKs are written to `app/build/outputs/apk/`.

## Continuous integration

`.github/workflows/build.yml` builds debug and release APKs on every push and pull request to `master`, and uploads them as the `lumenlab-apks` artifact.

### Release signing

Release APKs are signed automatically when these repository secrets exist (Settings → Secrets and variables → Actions):

| Secret | Value |
|--------|-------|
| `KEYSTORE_BASE64` | Base64 of your `.jks` keystore |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias |
| `KEY_PASSWORD` | Key password |

Generate a keystore and get the Base64 value with:

```bash
bash scripts/create-keystore.sh
```

Without these secrets the release APK is built unsigned. Never commit the keystore.

## Project structure

```
app/src/main/java/com/lumenlab/app/
├── MainActivity.kt        Entry point and navigation
├── camera/                Camera2 detection, exposure probe, stacking, panorama, double exposure and reports
└── ui/                    Compose screens and theme
app/src/test/              Unit tests (JUnit)
docs/TESTING.md            Test guide and manual checklist
```

## Tests

```bash
gradle testDebugUnitTest
```

See [docs/TESTING.md](docs/TESTING.md) for what is covered and the manual checklist.

## Changelog

See [CHANGELOG.md](CHANGELOG.md). This project follows [Semantic Versioning](https://semver.org).
- **Timelapse (LAPSE):** a photo every 2 to 60 seconds, joined into an H.264 MP4 saved to Movies/Lumenlab, with optional locked exposure and flicker smoothing. Videos are not listed in the in-app Gallery yet.
- **RAW stack (RAW):** takes 4 to 32 RAW frames with fixed settings, averages them without losing the sensor data (the highest and lowest value per pixel are dropped from four frames up) and saves one DNG to Pictures/Lumenlab/RAWSTACK. Frames are not aligned, so use a tripod and short frames.
- Every camera screen shows the preview in the same 3:4 box. Details (mode hints, exposure, ISO, size) float over its top left, one per line, and the option chips and sliders sit over its bottom.
- Every mode with settings uses the same strip as ASTRO: one chip per setting along the bottom of the preview. Tapping a chip opens its slider over the preview, so the preview never changes size.
- **Queue (MORE, first tile):** FOCUS, HDR, NIGHT, MOON, SUPER and the TIME-LAPSE video no longer stop the preview while they merge. When the photos are taken the job goes into a queue and the preview stays on, so you can shoot again. Progress shows in a notification, kept alive by a foreground service, and in the Queue screen (cancel, open the result, clear finished). Up to 3 shots can wait at once.
- **Queue speed (Queue screen and Settings):** Fast starts at once, even while you shoot. Balanced works at a lower priority and waits while a photo is being taken. Battery saver waits until you stop shooting for 5 seconds, pauses when the phone is hot or the battery is under 20% and not charging, and works at the lowest priority.
- **Quick bar (top of every mode):** flash, timer and grid icons. Tapping one opens its choices in a small menu right below it. Flash (Off, Auto, On, Torch in PHOTO; Off or Torch in ASTRO and TRAILS) shows only where the camera has a flash. The timer counts down over the preview in every mode except METEOR and TRAILS, and tapping the shutter during the count cancels it. The grid (thirds, quarters, golden ratio, diagonals) is drawn over the preview in every mode.
