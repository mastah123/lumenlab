# Testing

## Automated (JUnit)

```bash
gradle testDebugUnitTest
```

Runs on the JVM, no phone needed. CI runs it before building the APKs.

| Test class | Covers |
|------------|--------|
| `SilhouetteMaskTest` | Finds the shape of a photo: dark shape on bright sky, bright shape on dark sky, flat photo and tiny speck have no shape, mask stays between 0 and 1 |
| `LongExposurePlanTest` | Exposure path verdict (hardware, stacking, auto boost, none, error), frame plan and SNR gain, brightness check, exposure text |
| `StackProgressTest` | Time-left text and progress text |
| `StarAlignTest` | Star matching with shift and turn, large turn search, resampling, edge margins |
| `FlatFieldTest` | Vignetting flattened, dust shadow removed, no colour shift, gain limits, wrong size ignored, exposure check |
| `TimelapseTest` | Frame and clip maths, video size in multiples of 16, bitrate limits, flicker gains, YUV colours, plane strides |
| `RawStackTest` | Average, outlier rejection from four frames, values above 32767, row stride, noise falls with frames, byte order, orientation, memory check |
| `QueuePolicyTest` | When work waits for each speed, thread priority, queue room, notification wording |
| `FolderCleanupTest` | Empty folders removed deepest first, filled folders kept, missing folder |
| `FocusStackTest` warp row | Warping a tall picture matches a plain copy shifted by whole pixels |
| `ParTest` | Parallel row loops visit every row once, small and empty ranges, ordered results |
| `SettleCheckTest` | Exposure/ISO match, focus scanning states, frames needed and time limit |
| `ExifPatchTest` | Orientation tag rewrite in little and big-endian EXIF, missing tag, non-JPEG |
| `CaptureFixesTest` | JPEG orientation from hold angle, standard vs full picture size choice |
| `SkyInfoTest` | Sunrise and sunset, new and full moon times, phase names, moonrise drift, dark and moonless time, advice text |
| `SessionPlanTest` | Frame count, time and storage numbers, storage, battery and heat warnings, duration and size text |
| `LightPaintTest` | Trail kept, no noise haze, brighter colour wins, preview size, photo count |
| `FocusStackTest` | Focus steps, merge takes the sharp parts, flat areas, shifting, detail measure |
| `SuperResTest` | Sub-pixel photo alignment, rejecting unrelated photos, merge beats single upscale, sharpness score |
| `StarExposureTest` | NPF and 500 rule, pixel size, clamping, exposure slider reverse mapping, focus sharpness measure |
| `ControlLimitsTest` | Exposure and ISO slider mapping, clamping, round trip |

Not covered by automated tests: Camera2 capture, stacking and double exposure image output, sensors, thermal readings, and all UI. Check those by hand.

## Manual checklist (on a phone)

- [ ] Install, camera permission prompt appears, camera opens on PHOTO
- [ ] PHOTO: shutter saves one photo; flash, timer and grid icons work
- [ ] STACK: exposure, ISO and focus sliders change the preview; burst saves a session folder; auto stack
- [ ] STACK EXP panel: hint shows "Stars stay sharp up to about ..."; the Stars button moves the slider to that time (or the phone's limit)
- [ ] STACK FOCUS panel: Sharpness bar moves when you change focus on a bright light; Best appears near the peak; Reset works; the bar stops updating when the panel closes
- [ ] Sky rotation: shoot a 20 to 30 minute session on a tripod, stack it with Correct sky rotation on and off; with it on, stars near the corners stay round and sharp, with it off they smear into short arcs
- [ ] Settings, Stacking: Correct sky rotation switch is on by default and is respected by stacking while capturing, the final stack and the Stacking Studio
- [ ] TRAILS: interval run starts, stops and saves one merged image
- [ ] DOUBLE: first and second photo (camera and gallery), ghost slider, Blend/Lighten/Silhouette, saved to Pictures/Lumenlab/DOUBLE
- [ ] SUPER: preview opens; the Photos chip is a slider from 2 to 10; shutter takes the photos with a progress bar; merge shows progress; result saves to Pictures/Lumenlab/SUPERRES and appears in the Gallery (Results and Super res); compare against one normal photo of the same scene at 100% zoom
- [ ] SUPER on a tripod or a table: the message about too few usable photos or no gain is acceptable; handheld gives the best result
- [ ] FOCUS: on a phone with manual focus, shutter moves focus from near to far while taking photos; result saves to Pictures/Lumenlab/FOCUS; check that near and far objects are both sharp; Range chips change the distances shown; on a phone without manual focus the mode says so
- [ ] PAINT: on a support in a dark room, Time, Each photo and ISO chips work; shutter starts, the trails so far show over the preview, a second press finishes early; wave a phone torch or sparkler for a trail; result saves to Pictures/Lumenlab/PAINT and is listed in the Gallery (Results and Light paint); the dark background stays dark; phone without manual exposure says so
- [ ] MORE: Session planner tile opens the planner; chips change frames, time and finish time; ★ matches the suggestion on the STACK exposure; warnings appear for 4 h with low battery or low storage; the button sets the frame count on STACK; back arrow returns to the camera
- [ ] Settings, Notifications: turning the switch on asks for permission on Android 13+ and stays off if refused; start a 70 s or longer burst, leave the app, and a notification arrives when it finishes; tapping it opens the app; nothing shows if the app is on screen
- [ ] MORE: Moon and sky tile opens the screen; the phase and lit share match a moon app; "Use the phone's position" asks for permission and fills latitude and longitude (or says there is no saved position); typed position saves and the times update; sunrise, sunset and moonrise are within about 10 minutes of a trusted source; the dark and moonless lines look sensible; back arrow returns to the camera
- [ ] LAPSE: a 2 s interval for 10 min makes an MP4 in Movies/Lumenlab that plays, with correct colours and no flicker
- [ ] RAW: 8 frames of 4 s give a DNG in Pictures/Lumenlab/RAWSTACK that opens in a RAW editor, upright, with visibly less noise than one frame
- [ ] MORE shows a grid of icons; each mode opens, shows as an extra yellow tab, and the tabs return to PHOTO, STACK, TRAILS and MORE
- [ ] Every mode: the preview is the same size and place; details float top left, one per line; chips and sliders are over the bottom of the preview and nothing is hidden behind the tabs
- [ ] Every mode with settings: tapping a chip opens its slider over the preview, the slider steps between the listed values, and the preview does not change size
- [ ] Queue screen: Cancel works on a waiting and a running shot; Open shows the result; the speeds Fast, Balanced and Battery saver change when work starts (Battery saver waits about 5 s after the last photo)
- [ ] Leave the app while a shot is in the queue: it still finishes and "Queue finished" appears (with the setting on)
- [ ] Quick bar: tapping flash, timer or grid opens a menu right below the icon with the chosen item ticked; the choice sticks when you change mode
- [ ] Timer 5 s in any mode: a countdown shows over the preview, the shot starts after it, and tapping the shutter during it cancels
- [ ] Grid shows over the preview in every mode and STACK has no TIMER chip
- [ ] Astro quick bar shows a planner icon beside grid and opens the planner; MORE has no PLANNER tile
- [ ] Photos in portrait and landscape open upright in the gallery, in Stack and after processing (all modes)
- [ ] Photos always use the biggest size the camera offers; Settings has no resolution switch
- [ ] Open PHOTO, go to MORE, press back: PHOTO is shown again (same from STACK, TRAILS)
- [ ] Take a photo and a stack with the phone upright and on its side: gallery and processed results are upright
- [ ] Start a trails run, press stop mid-shot: the trails image is saved from the shots so far
- [ ] On a tripod, STACK, FOCUS and SUPER queue jobs finish (Done) even in a bright scene without stars; none shows "could not be merged"
- [ ] PHOTO: tap the preview in Auto; the ring shows and focus and brightness move to that spot (a close object versus a far one)
- [ ] TRAILS opens in Auto (CONTROLS shows Auto); switching to Manual sets the long exposure, Every panel and low-ISO presets
- [ ] STACK with 20 or more frames per batch (or Stack After with 20 or more frames): after the last frame the preview is free to shoot again, Queue shows the batch jobs and a combine job, and one stack is saved when they finish
- [ ] Tile left of the shutter opens the newest photo in the phone's gallery; delete that photo there and come back: the tile shows the next newest photo (or the empty icon) and not the deleted one
- [ ] Queue: tap Open on a finished shot; the "Queue finished" notification disappears
- [ ] STACK with 20 or more frames per batch: Queue shows one entry ("Stack · N frames") that is updated as batches finish and ends as one saved stack, not a separate combine entry
- [ ] FOCUS: the Photos chip is a slider from 3 to 30
- [ ] LAPSE: Every has 1 s; details show the interval, photo count, video length, fps, size and estimated MB
- [ ] FOCUS, SUPER, PAINT, DOUBLE, RAW show a details line over the preview with their settings
- [ ] MORE has no GALLERY, PANO or HDR tile and the tabs/tiles work
- [ ] Queue and Settings: Speed is a one-line selector with a drop-down list
- [ ] PAINT shows Time, Each photo and ISO in the option strip over the preview, and the preview keeps the same size as in other modes
- [ ] The Settings icon looks and sits the same in the top bar of every mode
- [ ] Press stop after 2 photos in FOCUS or SUPER: the photos taken so far are processed and saved
- [ ] PAINT does not lag during a 5 minute run, and finishing is quick afterwards
- [ ] Stacking a long STACK session is clearly faster than 0.49.0
- [ ] TRAILS shows a timer icon in the top bar with 5s by default; the run starts after that countdown
- [ ] Take photos in two different modes: the tile beside the shutter shows the newest of them in every mode and opens the gallery
- [ ] DOUBLE: take the first photo, press back: it starts again at the first photo
- [ ] Android 13 or later, fresh install: queue a FOCUS shot, the notification permission is asked once; the progress shows in the notification shade
- [ ] Refuse the permission, open MORE then Queue: "Turn on notifications" opens the phone's settings
- [ ] Queue a shot, switch the screen off or swipe the app away: the notification keeps counting and the photo is saved; "Queue finished" appears
- [ ] Every saved file name starts with LUMEN_ and the mode (PHOTO, STACK, TRAILS, ...), for single shots, frames, stacks and merged results
- [ ] Astro stacking and the Stacking Studio always combine four pixels into one (2×2) and have no switch for it
- [ ] Wording: all texts say "photo" (not "picture"), "canceled", "airplane"; no text mentions a test or experiments
- [ ] PHOTO: tap the preview to focus; a ring shows where and the focus and brightness follow the spot; no tap focus in Manual
- [ ] PHOTO: the Auto/Manual button sits right of the shutter; Manual shows only the EXP, ISO and FOCUS chips and starts at 1/60 s and ISO 200; photos are single and never stacked
- [ ] No Dark or Boost button on any camera screen, and the Studio has no brightness boost or dark frame text
- [ ] Trails details no longer show "originals not kept" or gaps; Astro details no longer show the 2×2 text
- [ ] DOUBLE: take a dark shape against a bright sky as the first photo; step 2 shows the live view only inside the shape and the first photo around it; View: Ghost switches to the old ghost; the blend is Shape by default and the saved photo has the second photo only inside the shape; a photo with no clear shape starts in Ghost view and Blend
- [ ] Tabs read PHOTO, STACK, TRAILS, PAINT, SUPER, MORE; PAINT and SUPER are no longer in MORE
- [ ] Options are remembered after closing and reopening the app: FOCUS photos and range, LAPSE every/for/fps/size, PAINT time/each photo/ISO, RAW, SUPER photos and Auto/Manual
- [ ] Settings, Camera details: Phone check lines (Manual control, Longest exposure) show
- [ ] Every mode with details: the arrow above them hides and shows them, and it stays that way in other modes and after reopening
- [ ] SUPER Mode chip: Auto and Manual; Manual shows Shutter and ISO chips and the preview follows them; photos use them
- [ ] Queue: after tapping Open on a finished shot, that entry leaves the list and its notification is gone
- [ ] Bluetooth remote or volume keys as shutter: in PHOTO, STACK, TRAILS, PAINT, SUPER, DOUBLE, FOCUS, LAPSE and RAW, volume up, volume down and the remote's button start the shot (and stop one that is running), and the phone volume does not change
- [ ] Settings, Shutter keys switch off: the volume keys change the volume again on the camera screens; in Queue and Settings the keys always behave as usual
- [ ] Mode tabs scroll sideways and the selected tab stays in view after switching mode
- [ ] MORE: Stacking Studio, Camera info and Settings tiles; no temperature chip or gear at the top, no Phone check card
- [ ] Settings: night mode (red), temperature protection, storage options
- [ ] First launch on a fresh install: the camera permission is asked, then "Getting your camera ready" appears for up to two minutes, then the camera opens; MORE, Phone check shows the longest exposure; Skip for now opens the camera and the check runs again at the next launch; Settings, Camera details, Check again runs it again
- [ ] Settings has no RAW test, live stacking test, experiments or Long exposure section
- [ ] Temperature chip shows below the settings icon
- [ ] All mode tabs are reachable by scrolling and readable
- [ ] STACK slider panel: title "Stack" on one line, originals button shows an icon and toggles
- [ ] Settings: sections in order Appearance, Stacking, Notifications, Queue speed, Safety, Camera details, Diagnostics; originals choice (ask/keep/delete) is respected by the next burst
- [ ] Every top bar has a working back arrow; share icons work on Camera info
- [ ] MORE tiles and "Settings" button open the right screens
- [ ] Version in Settings matches `versionName` in `app/build.gradle.kts`

## Version check

`versionName`/`versionCode` live only in `app/build.gradle.kts`. The newest entry in `CHANGELOG.md` and the README status line must match.
