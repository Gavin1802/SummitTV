# Changes

## 0.3.1-preview · SummitTV Lab

- Add persistent Performance, experimental Balanced and conditional native Ultra under Developer Options. Report the requested and active modes separately.
- Include 14 full-resolution 4K photo crops, an offline 4K selects collection and HD variants for every scene. Retain the existing Spotlight timing and font.
- Report sampled process memory, decoded photo memory and separate surface posts. Keep the existing benchmark workload and legacy JSON comparison.
- Add an isolated Android TV API 30 x86 Windows setup kit. Physical resolution, frame pacing and device-specific compatibility still require TV tests.

## 0.3.1-probe · SummitTV Lab

- Add a temporary 4K surface test under Developer Options. Compare the same stripe chart in the app window and in a separate drawing buffer.
- Keep the Motion home screen, 1080p photo collection and benchmark unchanged. Experimental rendering modes remain in development.
- Record the two emulator runs and the controller artwork plan for 0.3.2. The Android 11 emulator allocated the requested 4K test buffer on a 1080p display.

## 0.3.0-motion · SummitTV Lab

- Blend the Spotlight tint for 140 ms and fade through the title on favorite changes. Rapid presses retarget from the current frame. Tile focus stays immediate.
- Use [Manrope Bold](third_party/manrope/OFL.txt) for Spotlight and text favorites. Keep installed banners, layout, default two-second hold and 350 ms exit.
- Update Lab in place with the same signing key. Save the baseline report before rerunning the unchanged benchmark. The emulator run is recorded in docs/benchmark.md. TV testing remains open.

## 0.3.0-preview · SummitTV Lab

- Separate installation, visible Developer Options, device and app dimensions, stripe test and six-stage benchmark.
- Added local JSON output and PC comparison CSV. Reused the existing profile and collection catalog.
- No change to default rendering quality. Navigation and the first benchmark were checked on an Android 11 TV emulator. Physical TV testing is pending.

## 0.2.1-preview · 2026-12-26

- Made Nightfall the default for fresh installs. Added 12 photographs for a total of 28. Kept the existing tile dimensions and the two-second Spotlight.
- Added five photo collections to browser Customize and Android Settings. Older settings keep their chosen opening scene. New profiles include the collection.
- Checked offline browser navigation, idle timing, collection wraparound and photo decoding. Ran host tests for the Java shelf and collections, tested profile exports, and verified the APK signature, manifest and matching image assets. Android execution, power and HDMI behavior await device tests.
- Updated the Windows emulator walkthrough and iPhone test plan.

## 0.2.0-preview · 2026-12-26

- Combined Alpine and Spotlight. The unbranded shelf wraps between the first and last favorites. Focus changes reset a two-second timer.
- Added 16 local photos, quiet navigation feedback, idle motion and selectable intervals. The first navigation press restores the idle shelf.
- Added a desktop profile editor, opt-in city weather, one-time ADB profile handoff and confirmation on Android. The APK now declares only INTERNET.
- Added wide installed-app banners with text fallback, Windows instructions and a wake-source test plan.
- Verified browser navigation, timing and idle behavior, decoded all scenes, ran profile and Java host tests, and checked the APK signature and manifest. Android runtime and device tests are still outstanding.

## 0.1.0-preview · 2026-12-26

- Added a regular TV application with a wrapping six-slot shelf, dynamic discovery, local assignments and native settings shortcut.
- Added three offline browser concepts with keyboard navigation and simulated actions.
- Added build, signing, manifest and host checks, a source audit and device commissioning plan.
- Left Home and wake behavior unchanged pending a separate recovery test. No device results yet.
