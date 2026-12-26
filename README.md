# SummitTV

An offline, remote-first home screen for Hisense Fire TVs. One row puts four streaming apps next to two HDMI shortcuts. Move left from Netflix to reach Gaming PC in one press.

**0.1.0-preview** runs as a regular Android TV app. Amazon Home, startup, accessibility, DNS, package states and system updates remain under the TV's control. Hardware validation is pending.

## Try the designs

Open [prototype/index.html](prototype/index.html) locally after cloning. For a standalone file, run `python scripts/preview.py` and open `build/SummitTV-Preview.html`. No server, account, or network connection is required.

| Key | Action |
| --- | --- |
| 1 / 2 / 3 | Alpine landscape, compact Grid or adaptive Spotlight |
| Left / Right | Move through favorites with wraparound |
| Down / Up | Reach the shortcuts and return to the shelf |
| Enter / Escape | Select or go back |

The browser simulates apps, settings and input handoff. Alpine is the lead design. The Android build uses simpler artwork and text tiles while the interaction model is under review.

## Build the Android preview

Use JDK 17, Python 3.9+, Android SDK Platform 25 and Build Tools 34.0.0. Set `JAVA_HOME` and `ANDROID_HOME`. Android Studio's SDK Manager can install both SDK components. Select **Show Package Details** for older versions. From the checkout run the following.

```sh
python scripts/build.py
```

The script tests the shelf, compiles Java 8 bytecode, builds and signs the APK, verifies the signature and checks the final manifest. The output is `build/SummitTV-0.1.0-preview.apk`. It uses a disposable local preview key in `local/`. Never use that key for releases. Different machines generate different signing keys and won't update each other's APKs. Keep your key for test updates or remove the old preview before changing signers. Removal clears preview preferences.

Launch the preview from the TV app list. Press OK to open a matching app or bind an empty slot. Hold OK or press Menu to change a binding. Select the actual HDMI port for each device. Missing or ambiguous input handlers fall back to instructions for using the remote's input picker.

## Engineering notes

- [Technical audit and decisions](docs/architecture.md)
- [Ten-day plan and release gates](docs/roadmap.md)
- [Device checks, benchmarking and recovery](docs/commissioning.md)
- [Change history](CHANGELOG.md)

App and input discovery draw on [dumbtv](https://github.com/humblemuzzu/dumbtv/tree/c14a518e218da65fb9ad36e7f384ea6e88dcedf4/launcher). The [original MIT notice](third_party/dumbtv/LICENSE) accompanies the source and is included inside the APK. Third-party names and marks identify example destinations. SummitTV is independent of the TV manufacturer and streaming providers.

For optional desktop checks, install Playwright for Python and its Chromium browser, then run `python scripts/preview.py` followed by `python tests/remote.py`. Set `CHROMIUM_PATH` to use a local executable.
