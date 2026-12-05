# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.64.0] - 2026-12-05
### Added
- Bluetooth remotes and the volume keys work as the shutter on every camera screen. Volume up, volume down, the camera key and Enter act like the shutter button, and they stop a running shot. A switch in Settings, Shutter keys, turns this off.

## [0.63.1] - 2026-12-05
### Added
- A release workflow: pushing a tag that starts with `v` publishes a GitHub release with the APKs attached.
- A new README with a download button and install steps.
### Changed
- Cleanup: removed 100+ unused imports and unused parameters. No change in behaviour.

## [0.63.0] - 2026-12-05
### Added
- A mode's options are remembered the next time you open the app (FOCUS, LAPSE, PAINT, RAW and SUPER).
- An arrow above the details hides or shows them, in every mode. The choice is remembered.
- SUPER: Auto or Manual, with Shutter and ISO chips in Manual.
- Settings, Camera details: the phone check (manual control and longest exposure).
### Changed
- PAINT and SUPER are tabs next to TRAILS.
- Opening a finished shot in Queue removes it from the list as well as its notification.
- SUPER takes 2 photos at least (it asked for 3 before).
### Removed
- The temperature chip and gear at the top of MORE, and the phone check card there.

## [0.62.0] - 2026-12-05
### Added
- SUPER: the Photos chip is a slider from 2 to 10. FOCUS: the Photos chip is a slider from 3 to 30.
- LAPSE: a 1 s interval, and details over the preview (interval, photo count, video length, fps, size, estimated file size).
- Details over the preview in FOCUS, SUPER, PAINT, DOUBLE and RAW, like STACK and TRAILS.
### Changed
- A big stack (20 or more frames per batch) is one queue entry that is updated as the batches finish, instead of one entry per batch and another to combine them.
- Opening a finished shot in Queue removes the "Queue finished" notification.
- The tile left of the shutter reads the newest photo again when you come back from the phone's gallery, so a deleted photo no longer stays in it.
### Removed
- The PANO and HDR modes, and the in-app Gallery. Photos open in the phone's own gallery.

## [0.61.1] - 2026-12-04
### Changed
- Cleanup: removed unused code (the long exposure test report text, two unused option layouts and an unused thumbnail). No change in behaviour.

## [0.61.0] - 2026-12-04
### Changed
- Stacking no longer gives up on a photo that cannot be lined up. In STACK, HDR, FOCUS and SUPER such a photo is stacked where it is (right on a tripod), and a shot is only dropped if nothing could be read. This removes the "could not be merged / blended" failures in the queue.

## [0.60.0] - 2026-12-04
### Added
- STACK: a stack of 20 or more frames per batch, or "After" with 20 or more frames, is handed to the queue. You can shoot again right away, the batches are stacked in the queue, and a last queued step combines them into one photo.
- HDR: a Grain chip (Off, Low, Medium, High, default Medium) smooths the grain out of the blended photo and keeps edges sharp.
### Changed
- The ASTRO mode is now called STACK, since it works well in any light.
- TRAILS opens in Auto like PHOTO. Switching CONTROLS to Manual brings the long exposure presets.
- The tile left of the shutter opens the newest photo in the phone's gallery, like a finished queue shot.
- Queue speed is a one-line selector in Queue and Settings.
### Fixed
- Tap to focus in PHOTO: the tap area now covers the whole preview and is matched to the picture.
### Reverted
- HDR is back to one photo per brightness. The several-photos-per-level version of 0.59.0 failed.

## [0.59.0] - 2026-12-04
### Changed
- HDR now stacks like ASTRO. It takes several photos at each brightness (Per level: 1, 3, 5 or 8, default 5), lines them up and averages them to remove the grain, then blends the levels. The Photos chip is now Levels.
### Removed
- The NIGHT, MOON, MILKY WAY and METEOR modes, including their tabs, tiles and screens. Moon and sky and the Planner stay.

## [0.58.0] - 2026-12-03
### Added
- PHOTO: tap the preview to focus. A ring shows the spot, and focus and the light measurement follow it.
- PHOTO: an Auto/Manual button right of the shutter. Manual is a pro camera with exposure, ISO and focus chips, one photo at a time and never stacked. It starts at 1/60 s and ISO 200.
- DOUBLE: the second photo follows the shape of the first. The app finds a dark shape on a bright background (or the other way round), the live view shows only inside the shape while you take the second photo, and the Shape blend fills only that shape. A View switch goes back to the plain ghost.

### Changed
- MORE: GALLERY now sits right after QUEUE.
- The blend called Silhouette is now called Shape and uses the real shape of the first photo instead of how dark each pixel is.
- Trails details no longer show "originals not kept" or the gaps text, and Astro details no longer show the 2×2 text.

### Removed
- The Dark and Boost buttons on the camera screens, the dark frame capture, the brightness boost switch in the Studio and the matching texts.

## [0.57.0] - 2026-12-03
### Changed
- The long exposure check runs by itself the first time the camera can be used, before any camera screen opens it. A screen says what is happening and has a Skip button; skipping asks again next time. It runs only once per camera. "Check again" in Settings, Camera details, runs it again.
- Wording pass over every screen: "photo" everywhere instead of a mix of "picture" and "photo", American spelling (airplane, canceled), clearer texts in Settings, and no more mentions of tests, experiments or Flat frames.
- Settings: "Device profile" is now "Camera details", with "Share details" and "Check again".

### Removed
- The Long exposure section and screen in Settings, the RAW capture result and the live stacking test result from the camera details.

## [0.56.0] - 2026-12-03
### Changed
- Every saved file now has the mode in its name, for example LUMEN_PHOTO_..., LUMEN_ASTRO_..., LUMEN_TRAILS_... and LUMEN_ASTRO_STACK_... for stacks. Merged results of the other modes already had it.
- 2×2 noise reduction and full-resolution photos are always on and have no switch. This also applies to the Stacking Studio.
- The long exposure check stays, in its own Long exposure section in Settings. Without it the camera is limited to 1/30 s.
- The Phone check in MORE and the camera reports show only the longest exposure. "Camera Tester" is now "Camera info".

### Removed
- Flat frames: the FLAT mode, the "Correct vignetting and dust" switch and the stored flat.
- Live stacking, the RAW capture test, the live stacking test and the whole "Tests and experiments" section.

## [0.55.0] - 2026-12-02
### Changed
- Panorama takes a photo after a much smaller turn (30% of the view instead of 60%), so even a short or slow movement adds photos while you move, and the photos overlap more, which stitches better. Up to 40 photos per panorama.
- The live strip is now the panorama building up: each photo adds only its new slice, edge to edge, instead of overlapping thumbnails.
- Joining the photos is faster: opening and bending frames, lining up neighbouring frames and blending all run on every core.

## [0.54.0] - 2026-12-02
### Changed
- Queued processing is much faster, most of all Night handheld. Lining up photos (the slowest step), warping, merging, focus weighting and the Super resolution merge now use all processor cores, and the next photo is opened while the current one is being merged.
- Scoring and opening photos for Night and Super resolution run on all cores at once. Moon opens and searches the next photo while cropping the current one.
- Work on extra cores keeps the priority of the queue speed setting, so Balanced and Saver stay gentle on the phone.
- A cancelled queue job now stops cleanly even while it is running on several cores.

## [0.53.0] - 2026-12-02
### Fixed
- The queue showed no notification on Android 13 and later because the notification permission was only asked for in Settings. It is now asked the first time something is queued, and the Queue screen has a "Turn on notifications" button that opens the phone's notification settings if the permission was refused.
- The progress notification uses a new channel with default importance, so it appears in the main part of the notification shade instead of under silent notifications.
- The queue keeps the processor awake while it works (with a 30 minute safety limit), so merging goes on with the screen off or the app closed.
- When the app is not on screen, the "Queue finished" notification is shown even if the Settings switch is off.
### Notes
- The queue keeps working after you swipe the app away from recent apps. It cannot survive Force stop in Android settings, or a phone that kills background apps; the shots waiting then are lost.

## [0.52.0] - 2026-12-02
### Added
- TRAILS has its own timer in the top bar, starting at 5 seconds (Off, 2, 5, 10, 20, 30). It no longer uses a fixed 5 second count.
### Changed
- The tile beside the shutter is the same in every mode, including PHOTO, ASTRO and TRAILS: it shows the newest photo from any mode and opens the gallery.
- Deleting in the app, deleting originals after stacking, and every app start remove folders left empty under the Lumenlab folders.
- Back in DOUBLE starts the double exposure again instead of leaving the screen.

## [0.51.0] - 2026-12-02
### Changed
- README shortened to a modes table, a short feature list, build, CI and structure. The per-release feature notes live in the CHANGELOG. The build badge now points at the real repository.

## [0.50.0] - 2026-12-02
### Fixed
- Stop in NIGHT, MOON, FOCUS, SUPER and MILKY was ignored until 3 photos existed. It now works from 2 photos and processes what was taken.
- HDR grain: detail and colour are now judged on a blurred copy of each photo, so the noisiest (brightest, highest ISO) photo no longer wins in dark areas.
- PAINT lag: at most 300 photos, merged at a smaller size (1600 px), the live trail updates less often and is smaller, and shooting waits when more than 4 photos are waiting to be merged.
### Changed
- Stacking and HDR use all processor cores for the pixel work (new Par helper): stacking accumulation, HDR weights, pyramids and final image, and the light painting merge.

## [0.49.0] - 2026-12-01
### Changed
- PAINT options (Time, Each photo, ISO) use the same strip and slider over the preview as every other mode; the old chip block that changed the layout is gone.
- The Settings button is the same icon button in every mode's top bar (it was a larger, differently spaced button in most of them).

## [0.48.0] - 2026-12-01
### Changed
- Panorama is easier to shoot. A live strip over the preview shows the photos taken so far, placed as they will overlap, with a pace message ("Good pace" or "Slow down") and progress.
- New Angle option (Free, 90, 180, 270, 360 degrees): the panorama finishes by itself at the chosen angle, so no shutter press is needed to end it.
- Photos are taken when the phone has turned enough and is turning steadily, so they are sharper. If you turn well past the step, the photo is taken anyway so there is no gap.

## [0.47.0] - 2026-12-01
### Added
- A gallery tile left of the shutter in HDR, NIGHT, MOON, PAINT, MILKY, METEOR, SUPER, FOCUS and PANO. It shows the newest saved photo and opens the gallery. PHOTO, ASTRO and TRAILS already had a last-photo tile.
- HDR: Brightness option (-1, Auto, +1 EV).

## [0.46.0] - 2026-12-01
### Fixed
- HDR, Night, Moon, Paint, Milky Way, Meteor, Focus stack, Super resolution, Panorama, Flat and Lapse no longer shoot on a fixed short delay after changing exposure. They wait until the frames show the asked exposure and ISO (or auto exposure stopped searching) and focus has stopped scanning, with a time limit so a stuck camera cannot hang a session.
### Added
- Night: Brightness option (Auto, +1, +2, +3 EV, default +1) and a 1/4 shutter choice, because night scenes were metered too dark.

## [0.45.0] - 2026-12-01
### Fixed
- Back from MORE returns to the mode you were in before.
- Photo rotation: the camera is asked for an unrotated photo and the real rotation (sensor plus how the phone is held) is written into the photo's EXIF data by the app, so every phone gives the same result and every mode reads it the same way.
- Star trails: stopping mid-shot ends the shot early, and leaving the screen mid-run now still saves the trails taken so far.

## [0.44.0] - 2026-11-30
### Changed
- The planner is now an icon next to the grid icon in the Astro quick bar; the PLANNER tile is gone from MORE.
- Photos use the phone's standard picture size (up to about 16 MP) instead of the biggest full-sensor size, which is much less grainy. New Settings switch "Full-resolution photos" brings the biggest size back.
- Normal captures ask the camera for high-quality noise reduction when it supports it.
### Fixed
- Captured photos and processed results were rotated. Photos now carry the real hold orientation, and processing reads each photo's own orientation. RAW/DNG files get the same orientation.

## [0.43.0] - 2026-11-30

### Added
- Quick bar with flash, timer and grid at the top of every mode. Each icon opens a small menu below it with the current choice ticked, instead of cycling on every tap.
- Timer now works in FOCUS, HDR, NIGHT, MOON, SUPER, DOUBLE, PANO, PAINT, MILKY, FLAT, LAPSE and RAW, with the count shown over the preview. Tapping the shutter during the count cancels it. It uses the same timer setting as ASTRO and PHOTO.
- Grid shows over the preview in every mode.

### Removed
- The TIMER chip and slider in ASTRO's strip, since the timer is now in the quick bar.

### Known limits
- Flash stays in PHOTO, ASTRO and TRAILS, the modes that take a single exposure through the same camera path. No timer in METEOR (it watches for a long time) or TRAILS. Not seen on a phone.

## [0.42.0] - 2026-11-29

### Added
- Queue: after the photos of FOCUS, HDR, NIGHT, MOON, SUPER or a time-lapse are taken, merging, saving and video encoding go into a background queue and the preview stays on, so the next shot can start. Before, the screen sat on "Merging" and the shutter was off.
- Queue screen (MORE, first tile, with the number waiting): speed, every shot with progress, Cancel, Open and Clear finished.
- Notification with a progress bar while the queue works, a foreground service so a shot is not lost if you leave the app, and a "Queue finished" notification when "Tell me when a session finishes" is on.
- Queue speed setting (Queue screen and Settings): Fast, Balanced (default), Battery saver.
- Up to 3 shots can wait at once, because each holds its photos in memory. The shutter message says so when the queue is full.
- Pure logic with tests: QueuePolicy (when to wait, priority, notification text).

### Changed
- Time-lapse frames are kept in a folder per run, so a new time-lapse can be shot while the last video is still encoding.

### Known limits
- PAINT, METEOR, MILKY, FLAT, RAW and ASTRO still finish their own processing on screen. MILKY needs your horizon, RAW takes the camera for the whole burst, and the others finish while shooting.
- The queue is kept in memory: if the system kills the app, waiting shots are lost.
- Videos and queued pictures are opened from the Queue screen, not the in-app Gallery. Not tried on a phone: the service, notification and pausing need a real device.

## [0.41.0] - 2026-11-29

### Changed
- FOCUS, HDR, NIGHT, MOON, MILKY, METEOR, SUPER, LAPSE, RAW and DOUBLE now use the same settings strip as ASTRO and TRAILS: one chip per setting, and tapping it opens a slider over the preview. The rows of chips are gone.
- The slider for a setting with a few fixed values (for example photo count or exposure time) steps between those values.
- The Milky Way core time, the focus range distances, and the Lapse exposure and flicker notes show under the open slider.
- Lapse's strip scrolls sideways because it has six settings.

### Known limits
- FLAT keeps its one-line status bar (saved flat frame and Delete) because it has no settings. Untested on a phone.

## [0.40.0] - 2026-11-29

### Changed
- Every camera mode shows its preview in the same 3:4 box, in the same place.
- Details (hints, exposure, ISO, size, frame count) now float over the top left of the preview, one per line.
- Option chips and sliders in every mode (Astro's EXP, ISO, FOCUS, FRAMES, TIMER, STACK strip and its sliders, and the chips in HDR, NIGHT, MOON, PAINT, MILKY, METEOR, FLAT, FOCUS, SUPER, LAPSE and RAW) now sit over the bottom of the preview. Chip rows scroll sideways when they are wide.
- Double exposure's ghost slider is over the preview too.
- Messages and results shown after a shot (saved, errors) stay above the content outside the preview.

### Known limits
- Only seen as code, not on a phone: spacing, how much of the preview the floating text covers, and how tall the screen is on small phones may need tuning. Panorama's hint floats over its preview but it has no chips.

## [0.39.0] - 2026-11-29

### Changed
- The camera now looks like a phone camera app: pure black background, white text and shutter, yellow selected tab, bold tab labels without underlines.
- The tab row holds PHOTO (was NORMAL), ASTRO, TRAILS, NIGHT and MORE. The other modes moved into MORE.
- MORE is now a grid of icons with labels for the other modes and the tools. A mode opened from it appears as an extra tab while in use. The Phone check card stays below the grid.

### Known limits
- Screens were not redesigned one by one: the top bar and option chips keep their earlier layout. The flip-camera button and thumbnail on every screen are not added. Not yet seen on a real phone.

## [0.38.0] - 2026-11-28

### Added
- RAW mode: takes 4, 8, 16 or 32 RAW frames with fixed exposure and ISO, averages them in the RAW data and saves one DNG to Pictures/Lumenlab/RAWSTACK.
- Averaging drops the lowest and highest value of each pixel from four frames up, which removes satellites, planes and one-off hot pixels.
- The DNG keeps the camera's metadata and orientation, and the camera RAW size is checked against available memory before shooting.
- Pure logic with tests: RawStack.

### Known limits
- Frames are not aligned, so stars trail on long frames or without a tripod.
- The preview pauses while RAW frames are taken. DNG files do not show in the in-app Gallery. Untested on a real phone.

## [0.37.0] - 2026-11-28

### Added
- LAPSE mode: timelapse with a photo every 2, 5, 10, 30 or 60 s, shoot lengths from 10 min to until stopped, 24 or 30 fps, 720p or 1080p.
- Videos are encoded on the phone (H.264 MP4) and saved to Movies/Lumenlab, with a Play button and a finish notification.
- Optional exposure lock and flicker smoothing (brightness evened out between neighbouring frames).
- Pure logic with tests: LapsePlan, Deflicker, YuvConvert.

### Known limits
- Encoder and screen are untested on a real phone. Videos do not appear in the in-app Gallery.

## [0.36.0] - 2026-11-27

### Added
- FLAT mode (flat frames). Cover the lens with a white t-shirt or paper facing a bright light, or aim at an evenly lit white screen, and press the shutter. 16 photos are taken with the brightness picked by the camera and then held, averaged, and saved as a flat frame. The flat is refused with a message if the surface was too dark or too bright. One flat is kept, for the camera and picture size it was made with; a new one replaces it and Delete removes it.
- Flat correction in stacking. When a flat exists, every light frame is brightened by it before stacking, so the dark corners (vignetting) come up to the level of the centre and the shadows of dust specks disappear. It is applied in live stacking, batch stacking and the STACK screen, after the frame is read and with the dark frame treated the same way. ASTRO uses it only when it was made with the same camera; the STACK screen uses it when the picture size matches. Settings, Stacking, "Correct vignetting and dust" turns it off (on by default; it only has an effect when a flat exists).
- The flat is stored at a quarter of the picture size (small file, still shows dust rings) and enlarged smoothly when applied. Each colour is measured against its own level in the middle, so the centre of the picture is unchanged, no colour shift is added, and the correction is limited to between half and three times.
- Unit tests for flattening vignetting, removing a dust shadow, no colour shift in the centre, the gain limits and wrong sizes, and the exposure check.

### Notes
- Take the flat with the same camera, zoom and focus as the night photos, and do not move the lens cover or the phone's cleaning between the flat and the lights: dust moves.
- The phone's own picture processing already corrects part of the vignetting, so the flat mostly adds the rest and the dust.
- Flats made through the phone's JPEG processing cannot correct everything a RAW flat could; RAW stacking comes in a later release.
- If you change cameras, the flat of another camera is not used by ASTRO.

## [0.35.0] - 2026-11-27

### Added
- METEOR mode (meteor and satellite catcher). Put the phone on a support, preferably plugged in, facing a clear sky, choose how long to watch (10 min, 30 min, 1 h, 2 h or until you stop), the exposure (the longest time before stars smear, or 10, 15 or 20 s) and ISO, and press the shutter. Focus is at infinity and everything is fixed by hand. Each photo is checked while the next one is taken. A streak is a long, thin, bright line that was not in the previous photo, so round and slowly drifting stars, hot pixels, a lit ground or a glow are not counted. Only photos with a streak are saved, at full size, to Pictures/Lumenlab/METEOR. When the watch ends one more picture is made from all the caught photos, with the stars lined up and every streak kept. Listed in the gallery under Results and a new Meteor chip. The screen shows the photos checked, the streaks caught, the minutes watched and the last catches, with the last caught photo over the preview.
- A notification when the watch ends if the app is not on screen (Settings, Notifications).
- Unit tests for finding a long streak and its direction, ignoring stars and a bright ground, a streak that was already in the previous photo, short streaks, two streaks at once and growing a mask.

### Notes
- The mode cannot tell a meteor from a satellite or an aeroplane. It only finds streaks; you decide what they are.
- The first photo of a watch has nothing to compare with, so it is never counted.
- Long watches heat the phone and use the battery. The temperature chip is shown, and it is best to plug the phone in.
- Checking is done on a 1000 px copy of each photo, so very faint or very short streaks can be missed. The saved photos are full size.
- Needs manual exposure support; otherwise the mode says it is not available.

## [0.34.0] - 2026-11-26

### Added
- MILKY mode (Milky Way landscape). Put the phone on a support facing the Milky Way and press the shutter. 8, 12 or 20 photos are taken with focus at infinity and everything fixed by hand; the exposure is the longest time before stars smear (NPF or 500 rule, shown as Suggested) or 10, 15 or 20 s, at ISO 1600, 3200 or 6400. Every photo is used twice: the ground is a plain average (the ground did not move, so it stays sharp) and the sky is the star-aligned average, with sky rotation corrected (noise down, stars sharp). The two are joined along a horizon line. A guess puts the line where the brightness changes most; sliders then move the Horizon, change the Soft edge and set the Sky boost (black point, lifted mid tones, stronger colour, measured above the horizon only). Save writes the full size picture to Pictures/Lumenlab/MILKYWAY, listed in the gallery under Results and a new Milky Way chip. Photos are added one at a time while the next is taken.
- The ready screen shows when the core of the Milky Way is up and dark at your place (from the saved position), how high and in which direction, and whether the Moon is down.
- Moon and sky screen: a new Milky Way core card with the same information.
- Unit tests for the core's direction and height, July and December windows, compass names, the horizon blend, the sky tone, finding the horizon and shrinking pictures.

### Notes
- Needs manual exposure support; otherwise the mode says it is not available.
- Photos are read at 2000 px on the long side, so the result is about 3 MP. Fewer pixels also means fewer faint stars for alignment; if fewer than 8 stars are found the sky is a plain average and the message says so.
- The ground can only be sharp if the phone does not move. The sky and ground are cropped by the same amount, so the picture is slightly smaller than a single photo.
- The star detection and alignment from the Stacker are now shared with this mode (made internal); stacking itself is unchanged.

## [0.33.0] - 2026-11-26

### Added
- Moon and sky screen (MORE tab). Shows the Moon's phase with an emoji, how much of it is lit, its age, the next full and new moon, and advice on what the Moon does to faint objects. With your position it also lists the next 24 hours of sunrise, sunset, astronomical dusk and dawn, moonrise and moonset, and shows the dark hours and the dark and moonless hours, which are the best time for the Milky Way and nebulae.
- Everything is calculated on the phone from short series formulas, so it works with no network. Times use the phone's time zone.
- Position: "Use the phone's position" reads the last position the phone already knows (coarse location permission, asked only when the button is pressed; the GPS is not started). Or type latitude and longitude. The position is stored on the phone only.
- Unit tests against known events: London sunrise and sunset at the equinox, Manila sunrise, the April 2024 new and full moon, phase names and lit share, moonrise coming about 50 minutes later each day, and moonless dark time lying inside the dark hours.

### Notes
- The Sun is good to a few minutes and the Moon to about 10 minutes. This is for planning, not for eclipse timing.
- If the phone has no saved position (never used maps, location off), type it in.
- Near the poles there may be no sunrise or no dark in the next 24 hours; the screen says so.

## [0.32.0] - 2026-11-26

### Added
- Session planner (MORE tab). Choose the total light to collect (30 min to 4 h) and the length of each frame (the NPF or 500 rule value is marked ★). It shows the number of frames, how long the session takes including the camera's pause between frames, the time it would finish if started now, how much less noise than one frame, the storage the frames need against what is free, and a rough battery guess against what is left. Warnings appear when storage or battery will probably not last, when the session is over an hour (heat) or over 1000 frames. One button sets the frame count on the ASTRO tab.
- Notification when a session finishes. Settings, Notifications, "Tell me when a session finishes" (off by default). When on, a notification is shown when an ASTRO burst or a star trails run of over a minute finishes while the app is not on screen. Android 13 and later asks for permission when the switch is turned on; the switch stays off if it is refused.
- Unit tests for the frame count, time, storage and noise numbers, the warnings, and the duration and size text.

### Notes
- The battery figure is a fixed guess of 20% an hour, not a measurement.
- The planner sets only the frame count; the exposure is set on the ASTRO tab as before.
- The notification is for ASTRO bursts and star trails. The other modes finish in a minute or two with the app open.
- Settings order is now Appearance, Stacking, Notifications, Safety, Device profile, Tests and experiments, Diagnostics.

## [0.31.0] - 2026-11-25

### Added
- PAINT mode (light painting). Put the phone on a support in the dark and press the shutter. Photos are taken one after another with everything fixed by hand, and the brightest value of every pixel is kept, so a light moved through the scene leaves a trail while the background stays dark. Chips: Time (30 s, 1 min, 2 min, 5 min), Each photo (0.5 s, 1 s, 2 s) and ISO (100 to 800, kept inside what the camera allows). The trails so far are shown over the preview while photos are taken, and the shutter button finishes early. Saved to Pictures/Lumenlab/PAINT and listed in the gallery under Results and a new Light paint chip.
- Each photo is merged in the background while the next is taken, so only one photo at a time is held in memory and trails have few gaps. The original photos are not kept.
- A small level is taken off every photo before it is merged, so sensor noise in the dark does not build up into a haze.
- Unit tests for the trail, noise not building up, brighter colours winning, the preview size and the photo count.

### Notes
- The phone must not move at all. There is no alignment.
- A short gap between photos remains while the camera saves each one, so fast lights can leave dotted trails; longer photos give smoother trails.
- The result is about 3 MP. Needs manual exposure support; otherwise the mode says it is not available.

## [0.30.0] - 2026-11-25

### Added
- MOON mode. Aim at the Moon, lean the phone on something, choose its phase (Full, Gibbous, Quarter, Crescent) and press the shutter. The camera's own metering is fooled by the dark sky, so the exposure is set by hand from the phase at the lowest ISO, with Darker/Normal/Brighter (1 EV) chips, and focus is set to infinity. 8, 12 or 16 photos are taken. The Moon is found in each photo (the largest bright area, so a street lamp is ignored), each photo is cropped around it at full resolution and centred to a fraction of a pixel, the sharpest 60% are kept and averaged, then the black point is set to the sky level, the range is stretched and the picture is sharpened. Saved to Pictures/Lumenlab/MOON, listed in the gallery under Results and a new Moon chip. The shutter button stops the burst early once 3 photos are taken.
- Unit tests for finding the Moon (and ignoring a lamp, and an empty sky), the crop window and its offset, choosing the sharpest photos, the exposure by phase and brightness, and the finishing stretch.

### Notes
- The result is a square crop around the Moon, not the whole frame. How big it is depends on the lens: a wide lens gives a small Moon. There is no zoom control yet, so the longest lens the app can use gives the best result.
- The phase exposures are rough starting points; use the Brightness chips if the Moon looks grey or burnt out.
- Needs manual exposure support; otherwise the mode says it is not available.

## [0.29.0] - 2026-11-25

### Added
- NIGHT mode (night handheld). Hold the phone, press the shutter, and 8, 12 or 16 short photos are taken. The app reads the exposure the camera chose and shortens it to the Shutter chip (1/30, 1/15 or 1/8 s), raising ISO to make up the light; if ISO runs out the result is brightened by the missing amount (up to 4x). The sharpest photo becomes the reference, clearly blurrier photos are dropped, the rest are lined up to it and averaged. Parts that moved between photos are taken from the reference only, so people and leaves do not ghost. Saved to Pictures/Lumenlab/NIGHT and listed in the gallery under Results and a new Night chip. The shutter button stops the burst early once 3 photos are taken.
- Unit tests for noise averaging, moved parts staying out of the result, brightening, the exposure plan (time, ISO, gain, bright scenes) and reference and blur choice.

### Notes
- Needs manual exposure support; otherwise the mode says it is not available.
- The result is about 3 MP. Alignment corrects shift only, with no rotation.
- Very dark scenes get brighter but not noise-free; a support still beats hands.

## [0.28.0] - 2026-11-25

### Added
- HDR mode. Put the phone on a support and press the shutter. The app reads the exposure the camera chose, fixes focus, white balance and ISO/time by hand, and takes 3 or 5 photos darker and brighter than that (Strength chips: Mild 1 EV, Normal 1.5 EV, Strong 2 EV between photos). The exposure time is changed first; ISO covers what the time cannot reach. The photos are lined up to the middle one and blended with exposure fusion on layered detail, so each part comes mostly from the photo where it is well exposed, detailed and colourful, without visible joins. Saved to Pictures/Lumenlab/HDR and listed in the gallery under Results and a new HDR chip.
- Unit tests for the exposure plan, the blend (detail kept in dark and bright halves), a single photo coming back unchanged, pixel weights, layer sizes and brightness normalising for alignment.

### Notes
- Needs manual exposure support; otherwise the mode says it is not available.
- The result is about 3 MP (photos are read at 2000 px on the long side to fit in memory).
- Alignment corrects shift only. Moving subjects can ghost.

## [0.27.0] - 2026-11-25

### Added
- Star alignment now corrects the sky's rotation as well as the shift. The sky turns about 15° an hour, so a few minutes already leave the edges of a stack several pixels off when only the shift is fixed. Each frame's stars are matched with a small turn about the picture centre plus a shift; a frame that turned is resampled into the first frame's place before it is added. This applies to stacking while capturing, live stacking, final stacks, batch combining and the Stacking Studio.
- Settings, Stacking: Correct sky rotation (on by default). Turn it off for the old shift-only alignment, which is faster.
- Unit tests for the star matching (shift only, a small turn, a large turn found by searching, a negative turn with missing stars, unrelated fields, too few stars), the resampling and the edge margins.

### Changed
- Stacks are trimmed a little more at the edges when frames turned, so every pixel in the result is covered by every frame. The trimming grows with the turn.
- A turn too small to move even the far corner half a pixel is ignored, so short bursts keep the fast shift-only path.

### Notes
- Turned frames take longer to stack because each one is resampled. Expect a slower stack on long sessions.
- Turns up to about 12° from the first frame are found. Beyond that, frames are rejected as before.
- Stars must be detected: with fewer than 8 stars the frames are still stacked without alignment, as before.

## [0.26.0] - 2026-11-24

### Added
- FOCUS mode (focus stacking). Put the phone on a support, aim at something close and press the shutter. The app reads the exposure the camera chose, fixes it, then moves the focus from the nearest distance toward far while it takes 8, 12 or 16 photos. The photos are lined up to the middle one and merged, taking each part from the photo where it is sharpest. Range chips Close, Wide and Full choose how far the focus travels, with the distances shown. The result is saved to Pictures/Lumenlab/FOCUS and listed in the gallery under Results and a new Focus chip.
- Unit tests for the focus steps, the merge (sharp halves of two photos combine into one sharp picture), flat areas, shifting and the detail measure.

### Changed
- The mode tabs now scroll sideways and keep the chosen tab in view, because eight tabs no longer fit.
- Photos taken with manual exposure can now lock white balance too, so colours match across a burst.

### Notes
- Needs a camera that can move focus by hand. Otherwise the mode says so and the shutter is off.
- Photos are read at about 2000 pixels on the long side to keep memory safe.
- Only shifting is corrected. Focusing changes the picture's size a little on some phones, which can leave soft edges around objects. A support helps a lot.

## [0.25.0] - 2026-11-24

### Added
- SUPER mode (super resolution). Hold the phone in your hands and press the shutter. It takes 6, 8 or 10 photos with exposure and white balance locked, lines them up to the sharpest one (to a fraction of a pixel), and drops every pixel onto a grid twice as fine. The tiny shake of your hands is what adds the extra detail, so do not use a tripod. Photos that do not line up are left out. A light sharpening step follows. The result is saved to Pictures/Lumenlab/SUPERRES and shown in the gallery under Results and a new Super res chip.
- Unit tests for the alignment (sub-pixel shift, rejecting unrelated photos), the merge (it must beat a single upscaled photo), the sharpness score and the gallery's new category.

### Changed
- Mode tabs use a slightly smaller font so seven tabs fit.
- Settings icon on the PANO and DOUBLE screens, like the other screens.

### Notes
- The photos are read at about 2000 pixels on the long side, so the result is about 4000 × 3000 on a 12 MP phone. Expect less noise and some recovered detail, not a true 4×.
- Aligning and merging takes tens of seconds on a phone.
- Shift only: photos that turned or moved a lot are skipped.

## [0.24.0] - 2026-11-23

### Added
- Star exposure helper. The EXP slider panel now says how long an exposure can be before stars smear into trails, worked out from the camera's focal length, aperture and sensor size (the NPF rule, or the 500 rule when the pixel size is unknown). A Stars button sets the slider to that time, kept inside what the phone can really do.
- Focus assist. While the FOCUS slider is open, the live preview is checked a few times a second and a Sharpness bar shows how tight the brightest points are, with Best when you are near the sharpest value seen. Reset starts the comparison again. Point at a bright star or a far light and move the slider until the bar peaks.
- Unit tests for the star exposure maths, the exposure slider mapping and the sharpness measure.

### Notes
- The suggested time is a guide, not a promise: phone lens data is not always reported correctly, and the sky's position changes how fast stars move.

## [0.23.0] - 2026-11-23

### Added
- Gallery, opened from a new tile in the MORE tab. It lists everything saved under Pictures/Lumenlab as a thumbnail grid grouped by day.
  - Filter chips with counts: Results (photos, stacks, panoramas and double exposures), Photos, Stacked, Panorama, Double, Frames (burst frames and stack batches) and Other. Results hides burst frames so a 500 frame burst does not bury the stacked picture.
  - Tap a picture to view it full screen and swipe between pictures. Share, delete and an Open in another app button (for zooming) are in the viewer.
  - Long press to select several pictures, then share or delete them together. Deleting asks first.
  - Android 10 and newer read pictures through the media store; Android 9 reads the app's own Pictures folder and shares through a file provider.
- Unit tests for the gallery's folder categories, filters, size and date text.

### Notes
- Android may refuse to delete pictures made by an earlier install of the app. The gallery says how many could not be deleted.

## [0.22.0] - 2026-11-23

### Changed
- Slider panels over the preview no longer squash the title when a button is shown: the "Stack" title was drawn one letter per line. Titles and values stay on one line.
- Mode tabs share the width equally, so all six fit on narrow phones. Strip chip labels and values stay on one line.
- The MODE chip next to the shutter is now CONTROLS (Manual or Auto), so it is not confused with the mode tabs.
- Icons instead of text or symbols: back arrow and share icon in every top bar, settings icon and tile icons in MORE, section icons in Settings, torch icon, a photo icon in the empty thumbnail, and icons on test, share, clear and originals buttons.
- Settings regrouped: Appearance, Stacking, Safety, Device profile, Tests and experiments, Diagnostics. The app version is shown once, at the bottom.
- Wording made consistent: "Tests and experiments", "Long exposure test", "RAW capture test", "Live stacking test", "Share log" and "Clear log", "Reset profile", focus buttons "Auto" and "Infinity". The details line reads "timer 10 s", "2×2 noise cut", "dark frame on", "stack every 5 frames".

### Removed
- The Settings list of stack batch sizes and its leftover notes (the STACK slider on the camera screen does this). The unneeded Lumenlab title card in Settings.
- The two overlapping switches "Delete originals" and "Ask each time" in Settings, replaced by one choice of Ask each time, Always keep or Always delete. The Delete/Keep button on the STACK slider also turns off Ask.

## [0.21.0] - 2026-11-23

### Added
- Unit tests for the long exposure planner and brightness check, the progress and time-left text, and the manual control limits (`app/src/test`). The build workflow now runs them before building the APKs.
- `docs/TESTING.md`: how to run the automated tests and a manual checklist for every mode.

### Changed
- README brought up to date: current version, the NORMAL, ASTRO, TRAILS, PANO, DOUBLE and MORE modes, project structure and testing.

### Fixed
- The exposure slider could stop 1 ns short of the maximum at its far end, and the ISO slider could stop one step short, because the value was truncated instead of rounded.

## [0.20.0] - 2026-11-05

### Added
- Panorama mode, in a new PANO tab. Hold the phone upright, press the shutter and turn slowly. Photos are taken automatically at the right spacing, using the rotation sensor, with exposure and white balance locked. Press the shutter again to finish.
- Stitching: frames are warped onto a cylinder, placed from the recorded turn, fine-tuned by matching the overlap, and blended with soft seams. The result is saved to Pictures/Lumenlab/PANORAMA and shown as a swipeable strip.
- Up to 16 photos per panorama, and the picture is kept under about 9000 pixels wide.
- Phones without a rotation sensor use an Add photo button instead.

### Changed
- Mode tabs are slightly tighter to fit six tabs.

## [0.19.0] - 2026-11-05

### Added
- Double exposure mode, in a new DOUBLE tab between TRAILS and MORE.
  - Take a first photo, or pick one from the gallery. It then shows as a ghost over the live view so the second photo can be lined up with it, with a slider for the ghost's visibility.
  - Take the second photo or pick it from the gallery, then choose how they blend: Blend (an even mix), Lighten (the brighter parts of both) or Silhouette (the second photo shows through the dark parts of the first), with a strength slider.
  - The blend previews live at reduced size and is saved at full size to Pictures/Lumenlab/DOUBLE.

### Removed
- The old `com.astrocam.app` source folder, which was left behind by the rename, and the unused Home screen.

## [0.18.0] - 2026-11-05

### Added
- Mode tabs above the shutter, like a phone camera: NORMAL, ASTRO, TRAILS and MORE. The camera opens on NORMAL.
- NORMAL is a plain auto camera: one photo, with flash, timer and grid. It has no stacking controls.
- ASTRO is the manual camera with boost, dark frames, frames, timer and stacking. TRAILS is the interval star trails mode.
- MORE replaces Home: Stacking Studio (manual stacking), Camera Tester, the Phone Check summary and a shortcut to the tests.
- Icon bar over the preview: flash, timer, grid and settings, with the temperature below the settings icon.
- Flash: off, auto, on and torch in NORMAL; off and torch in the other modes. Shown only if the camera has a flash. The torch is turned off when you switch back to NORMAL.
- Timer steps of off, 3, 5 and 10 seconds from the icon bar.
- Grid overlays: off, thirds, quarters, golden ratio and diagonals.

### Removed
- The Home screen and the Back button on the camera screen. Use the tabs and the system back button.

## [0.17.0] - 2026-11-05

### Changed
- The app is now called Lumenlab. The display name, package and application ID (`com.lumenlab.app`), project name, theme, screen titles, report and share titles, gallery folder (`Pictures/Lumenlab`), file name prefix (`LUMEN_`) and the build artifact (`lumenlab-apks`) were renamed.
- Because the application ID changed, Android treats this as a new app. Uninstall the old one first; settings, the device profile and dark frames are not carried over.
- The temperature chip on Home sits below the Settings button.
- The launcher icon is unchanged. The release signing secrets are unchanged.

## [0.16.0] - 2026-11-05

### Added
- Outlier rejection: with five or more frames, the highest and lowest value of every pixel are dropped before averaging. This removes hot pixels, satellites and aircraft trails.
- Dark frames: cover the lens and tap Dark on the preview. 16 frames at the current exposure and ISO are averaged into a dark picture, which is subtracted from stacks made at those settings. Each exposure and ISO keeps its own dark. Studio and the camera screen show whether one is in use.
- Night noise reduction (2×2) in Settings and Stacking Studio: four pixels become one, roughly halving the noise at a quarter of the size.
- Stronger denoising of dark pictures: besides smoothing colour noise, brightness noise that is too weak to be a star is flattened, while anything that stands out is left alone.

### Changed
- Alignment is stricter: star detection needs a clearer peak above the noise, and at least 8 stars and 8 matches, so noise is no longer mistaken for stars. A picture with too few stars is stacked without alignment, as for a tripod.
- Dark frames and 2×2 mode apply to bursts, batches, live stacking and Stacking Studio.

## [0.15.0] - 2026-11-05

### Added
- Boost button over the live preview. It brightens the viewfinder so you can aim in the dark, and the same switch brightens the final stack. It affects only what you see until a stack is made; the photos themselves are not changed.

### Removed
- The stacking method choice in Settings. Normal bursts always line up the stars and average. Star trails are made from Star Trails on Home, or per stack in Stacking Studio.
- The Trails toggle on the camera screen. Star Trails mode is entered from Home, and the camera screen shows a ★ Trails label while it is on.
- The Brightness boost switch in Settings. It moved to the live preview.

### Changed
- Boost is off by default. An earlier saved on setting is not carried over, so the viewfinder is not blown out in daylight.

## [0.14.1] - 2026-11-05

### Fixed
- Brightness boost turned dark stacks pink and amplified the noise. It used one stretch curve for all three colours, built from a very small brightness range.
  - Each colour now has its own black point, taken from its background level, which removes the colour cast.
  - The gain is capped for dark pictures so a nearly black image is not blown up into noise.
  - Dark pictures get their colour noise smoothed before the stretch. Brightness is left alone, so stars stay sharp.
- Gamma of the boost lowered from 0.6 to 0.7 so the background is not lifted to mid-grey.

## [0.14.0] - 2026-11-05

### Added
- Interval star trails. In Star Trails mode the phone takes a short shot, merges it into one running trails image, waits, and repeats for the chosen time, so it does not have to capture continuously.
- Three new sliders in Star Trails mode: SHOT (frames averaged per shot, 1 to 5), EVERY (continuous, 5 s to 5 min) and FOR (5 minutes to 4 hours), each with a snapping ruler.
- Details line for trails: number of shots, interval, duration, estimated trail length in pixels, whether the trails will have gaps, and the storage used if the frames are kept.
- Trail length and gap estimates use the sensor size and focal length to work out how fast stars drift across the picture.
- Screen dims while a trails session runs and is restored afterwards.
- A checkpoint image is saved every 10 shots, so a crash or a stopped session keeps most of the night. The older checkpoint is removed once a new one is checked.
- The thumbnail shows the trails image growing after every shot.
- Tapping the shutter during a session finishes and saves what has been captured instead of discarding it.
- Temperature protection pauses a session when the phone is hot and ends it if it gets too hot.

### Changed
- Star Trails mode no longer changes your frame count or stack setting. Those controls are replaced by the trails sliders while the mode is on.
- Frames of a trails session are only saved to the gallery when you keep originals; otherwise each shot is merged and dropped.

## [0.13.0] - 2026-11-05

### Added
- Home redesigned around what you are doing: a large Camera card with your newest photo, Star Trails and Stacking Studio tiles (Stacking Studio shows how many captures are ready), and a Phone Check card with manual control, exposure, RAW and live stacking status plus buttons for the Camera Tester and the tests.
- Settings and the temperature chip moved to the top of Home.
- Stacking progress with percentage and an estimated time left, in the camera screen details and in Stacking Studio. Estimates start after the first few frames.
- Batch stacking shows "Batch 2 of 4" with overall progress, and live stacking shows how many frames are stacked so far.
- The shutter ring fills with the stacking progress and turns into a check mark with a short vibration when stacking is done.
- Stacking Studio shows "Done" with a short vibration when finished.
- A "Saving and checking" step so the last part of a stack is not silent.

### Changed
- Home buttons grouped by task instead of a list of equal buttons.

## [0.12.0] - 2026-11-05

### Added
- Live stacking (Settings, Experimental): each frame is aligned and added to a running stack while the next one is captured. If stacking falls behind, capture waits instead of dropping frames.
- Live Stacking Test: shoots a short burst twice, capture only and capture with live stacking, and reports time per frame, waiting, queue length, peak memory, temperature and a verdict (handles live stacking, use batches, or not recommended). The result is stored in the device profile and shared with it.
- Delete originals after stacking is now a simple on/off toggle in Settings, with a separate Ask each time toggle. The Stack slider also has a Keep/Delete originals button.
- Estimated total time and storage size are shown in Auto mode as well as Manual.

### Changed
- Details moved to sit directly under the Back button.
- Details no longer show saved file names or stacking results. Only progress and problems appear, and problems clear themselves after a few seconds and when you return from the gallery.
- Stacking code now shares one finishing step between normal and live stacking.

## [0.11.0] - 2026-11-05

### Added
- Star Trails button on Home: opens the camera in star trails mode (manual, longest verified exposure, infinity focus, 100 or more frames, stacked every 20 frames, brightest pixels kept). A Trails toggle on the camera screen turns the mode on or off.
- Frames, Timer and Stack are sliders like Exposure, ISO and Focus.
- Frames go up to 1000, with an estimate of the storage they use.
- Snapping ruler under every slider. Sliders move freely and only pull onto a marked position when the thumb is close, with a small tick of feedback.
- AF button in the focus slider: continuous autofocus while exposure and ISO stay manual. The infinity button sits beside it.
- The newest saved photo is shown next to the shutter when the camera opens.

### Changed
- The app opens on the camera, in Auto mode, with the controls hidden. Home is reached with Back.
- The thumbnail beside the shutter opens the photo in the gallery instead of Stacking Studio. Stacking Studio is on Home.
- Stack choice is a batch size: off, after the burst, or every N frames. Settings lists common sizes; the slider covers more.
- Stacking uses integer sums so bursts above 257 frames cannot overflow, and handles up to 1200 inputs.

## [0.10.0] - 2026-11-05

### Added
- Stack while capturing: off, after the burst, or every 5, 10 or 20 frames. Each batch is stacked, then capturing continues, and the batches are combined at the end, weighted by frame count.
- Original frames after stacking: ask each time, always keep, or always delete. Originals are deleted only after the stacked image has been saved and read back successfully; frames that could not be used are kept.
- Temperature meter on the camera screen (battery temperature, with a charging mark) and a details dialog.
- Temperature protection with Cautious, Normal and Relaxed presets: warns when warm, pauses and vibrates when hot, stops the burst when too hot, and asks before resuming after cooling.
- Battery temperature and thermal status recorded for every frame in the capture log, and in the shared compatibility report.
- Diagnostics in Settings: live temperature and thermal readout, plus Share last crash and Clear.
- Crash and error log kept on the device.
- Settings are remembered: red mode, frame count, timer and stacking choices.
- Camera-style screen: slim top readout, preview with the open slider over it, one chip strip, then thumbnail, shutter with a progress ring, and Manual/Auto. The thumbnail opens Stacking Studio.

### Fixed
- App closed when Medium or Strong brightness boost was chosen. The single-frame comparison image was edited in place although Android decodes it as read-only.
- Stacking errors now show a message instead of closing the app.

### Changed
- Brightness boost is a single On or Off switch.
- Stacking Studio follows the original-frames setting after a manual stack.

## [0.9.0] - 2026-11-05

### Added
- Stacking Studio: pick a multi-frame capture, then align and average it, or build a star-trails image.
- Star-based alignment: finds stars in each frame and lines the frames up by voting on the shift (translation only).
- Brightness boost (off, medium, strong) with the same stretch applied to the stack and to a single frame, so the two compare fairly.
- Single frame versus stacked view for comparing the result.
- Results saved to Pictures/Lumenlab/STACKED and shown with how many frames were used or rejected.
- Version number and build number card at the top of Settings.

### Changed
- App requests a large memory heap so full-size frames can be stacked.
- Removed the small version line at the bottom of Settings.

## [0.8.0] - 2026-11-05

### Added
- Multi-frame capture: choose 1, 5, 10, 20, 50 or 100 frames, all taken with the same settings.
- Frame counter, progress bar and a stop button during a sequence; the total exposure is shown before you start.
- Each sequence is saved in its own folder, Pictures/Lumenlab/SESSION_<time>, with numbered frames.
- Frames are saved in the background while the next one is captured.
- Minimal processing for multi-frame manual captures (noise reduction and edge enhancement off, white balance locked where the phone allows it) so frames stack more consistently.
- RAW Capture Test in Settings, Experimental: takes a real RAW photo, checks the pixels, and saves a DNG.
- RAW capture result stored in the device profile, shown in the Camera Tester, the shared report and the profile JSON.
- Sequence details (session, frame number, total) in the private capture log.

### Changed
- Reset limits in Settings also clears the RAW result.

## [0.7.0] - 2026-11-05

### Added
- Capture button with a self-timer (off, 2, 5 or 10 seconds) and an on-screen countdown; tap the shutter during the countdown to cancel.
- Photos are saved as JPEG to Pictures/Lumenlab with the settings in the file name.
- Private capture log (captures.jsonl) recording the requested and camera-reported exposure, ISO and focus for every photo.
- Fallback to a preview-only session when a camera cannot run preview and photo streams together.

### Changed
- Exposure, ISO and focus controls now sit over the lower edge of the preview. Tap a value to bring up its slider, so nothing needs scrolling.
- Shutter, timer and Manual/Auto switch sit under the preview.

## [0.6.1] - 2026-11-05

### Fixed
- Lumenlab preview scrolled away with the controls. It now stays fixed at the top while only the controls scroll.

## [0.6.0] - 2026-11-05

### Added
- Lumenlab screen with a live Camera2 preview.
- Manual exposure, ISO and focus controls, with an Infinity button for focus.
- Exposure slider capped at the verified limit from the device profile; an unverified camera is capped at 1/30 s.
- Live readout of the exposure, ISO and frame time the camera reports.
- Auto exposure and focus mode.
- Camera permission request, and preview stops and restarts with the app lifecycle.

### Changed
- App is locked to portrait orientation.
- Home screen opens Lumenlab first.

## [0.5.0] - 2026-11-05

### Added
- Verified device profile: each camera keeps its proven long exposure limit, the request mode that proved it, and how it was proven (elapsed time, sensor timestamps, brightness or metadata only).
- Stronger evidence replaces weaker evidence when merging test results.
- Device profile card in Settings with Share (JSON) and Reset.
- Verified exposure row in the Camera Tester and in the compatibility report.
- Home screen shows the verified or unverified exposure limit and how it was proven.

### Fixed
- Brightness check missed a false pass when frames got darker at a longer exposure. Any drop of more than 10% now rejects the step.
- Dark room mode showed "NoData"; it now reads "Skipped".

### Changed
- Previous saved limits are replaced by the profile. Re-run the test once to fill it.

## [0.4.0] - 2026-11-05

### Added
- Dark room mode switch: skips brightness checks so the test works with no light.
- Camera2 request mode switch: Standard, Manual template and Repeating stream.
- Repeating mode verifies exposure using sensor frame timestamps.
- Vendor extension detection (Night, HDR, Bokeh) in the compatibility report.
- Home screen shows "timing verified" when the limit was proven by timing.

### Changed
- Brightness check is skipped automatically in dark room mode.

## [0.3.2] - 2026-11-05

### Fixed
- Long Exposure Test accepted sub-second exposures that were not applied. It now also rejects a step when the reported frame time is shorter than the exposure, or when the picture does not get brighter as exposure rises.
- Previously saved tested limits are ignored again.

### Changed
- Test ladder has finer steps (50 ms, 200 ms) to locate the real limit.
- Each result shows the reason a step was rejected and the reported frame time.

## [0.3.1] - 2026-11-05

### Fixed
- Brightness check reported "confirmed" on noisy, clipped data. It now treats near-white frames as clipped and requires steadily rising brightness.
- Long Exposure Test trusted capture metadata alone. It now measures real elapsed time and rejects exposures that finish too fast to be real.
- Previously saved tested limits are ignored, since they were measured without the timing check.
- "1 frames" wording in the software plan.

## [0.3.0] - 2026-11-05

### Added
- Settings screen with an Experimental section.
- Test depth choice for the Long Exposure Test: Quick (8 s), Extended (30 s), Deep (2 min) and Extreme (5 min).
- Brightness check that confirms longer exposures produce brighter frames.
- Cancel button and keep-screen-on while a test runs.
- Tested exposure limit saved on the device and shown on the home screen.

### Changed
- Long Exposure Test moved from the home screen to Settings, Experimental.
- Red night-vision toggle moved to Settings.
- Software plan now includes a 5 minute total.
- Result summary says whether the highest tested value was reached or where the camera stopped honoring requests.

## [0.2.0] - 2026-11-05

### Added
- Long Exposure Test that sends real manual exposure and ISO requests and compares them with the camera's capture results.
- Auto night-boost test (maximum exposure compensation, lowest frame rate).
- Software long exposure plan: frames needed for 10, 30 and 60 second totals and the expected noise improvement.
- Shareable long exposure report.
- Camera permission, requested only when the test is run.

### Changed
- Compatibility report marks exposure and ISO ranges as "reported only" when manual sensor control is not advertised.
- Compatibility report flags RAW as unconfirmed when the format is listed but the capability is not advertised.

## [0.1.0] - 2026-11-05

### Added
- Android project in Kotlin with Jetpack Compose (minSdk 28).
- Camera2 capability detection for every camera on the device.
- Camera Compatibility Report with exposure, ISO, focus, RAW/DNG, sensor, format and hardware-level details.
- Home screen with camera readiness status.
- Share action for the compatibility report as plain text.
- Dark theme and red night-vision theme.
- GitHub Actions workflow building debug and release APKs on `master`.
- Release signing driven by GitHub Secrets.
- Helper script to create a keystore and its Base64 secret value.
