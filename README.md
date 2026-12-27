# SummitTV

An offline-capable, remote-first home screen for Hisense Fire TVs. One row puts four streaming apps next to two HDMI shortcuts. Move left from Netflix to reach Gaming PC in one press.

**SummitTV Lab 0.3.1-preview** runs as an ordinary Android TV app. Remote Home, startup, accessibility services and device power behavior stay under the TV's control. Real Fire OS, HDMI and standby testing is pending.

Use **Settings → Developer Options** in Lab to choose Performance, Balanced or Ultra, see the app canvas, compare the [app and 4K surface charts](docs/rendering.md) and [benchmark six phases](docs/benchmark.md). Lab installs alongside 0.2.1 with its own settings. The PC preview remains at 0.2.1 and uses the same collection catalog. See the [incremental release plan](docs/roadmap.md).

## Try it on your computer

Open [prototype/index.html](prototype/index.html) after cloning, or run `python scripts/preview.py` and open `build/SummitTV-0.2.1.html`. No server, login or Android Studio is needed. The browser simulates launching apps and switching HDMI. The APK discovers real apps and uses their wide banners when available. If a banner is missing it shows a title on a colored tile.

| Control | Result |
| --- | --- |
| Left / Right | Wrap across the favorites. Each change starts a fresh two-second spotlight followed by a 350 ms fade. |
| Down / Up | Reach the shortcut row or return to the previous favorite. |
| Enter / Escape | Select or return. The first navigation key after idle restores the shelf without activation. |
| N / I | In the browser, advance to the next photo or preview idle mode. |
| Customize | In the browser, choose the collection, opening photo, timing, motion, sounds and optional weather. Export a profile for Android. |

**Nightfall** opens on Marina Bay in Singapore. It rotates through 16 scenes, including city lights, silhouettes and the Milky Way. Choose **Customize → Collection** on a computer or **Settings → Photo collection** in the Android preview. City lights, Night sky, Dusk & silhouettes and All photos are also available. Old profiles keep their opening scene in All photos.

All [28 photographs](scenes/CREDITS.md) are stored locally in 1080p SDR. Fourteen also have crops from the original files at 3840 × 2160. Choose **Settings → Photo collection → 4K selects** to cycle through that subset. Performance and the browser use the matching 1080p files. Balanced and Ultra request the high-resolution variants. The default scene and idle intervals are 60 seconds. Idle view advances every 30 seconds when rotation is enabled. It uses a slow zoom and fades, leaves system sleep enabled and stops when the launcher loses focus. Set motion off to keep the camera still. No video decoder is needed.

### Settings and privacy

The [Windows walkthrough](docs/windows.md) covers the browser, Android TV emulator and one-time profile transfer. Preview settings remain local. Android asks for confirmation before applying a sent profile. ADB is only needed during setup and testing. See the [iPhone and HDMI wake test plan](docs/wake.md).

Internet access is declared only for optional weather. Off is the default. Live mode uses the [Open-Meteo forecast API](https://open-meteo.com/en/docs) and the browser's [city search](https://open-meteo.com/en/docs/geocoding-api), powered by GeoNames. Search sends the city query. Forecast requests send approximate coordinates, units and standard connection metadata, with no GPS or account permission. Forecasts refresh at 30-minute intervals while the home screen is active. Demo readings are simulated. Keep exported profiles private. Weather data is provided by [Open-Meteo](https://open-meteo.com/) under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), rounded and represented with condition icons. Use of the free endpoint is subject to its [noncommercial terms](https://open-meteo.com/en/terms).

## Build the Android preview

Use JDK 17, Python 3.9+, Android SDK Platform 25 and Build Tools 34.0.0. Set `JAVA_HOME` and `ANDROID_HOME`. Android Studio's SDK Manager can install both SDK components. Select **Show Package Details** for older versions. From the checkout run the following.

```sh
python scripts/build.py
```

Run `python scripts/windows_kit.py` after building to bundle the [Windows 4K setup](docs/windows.md#second-emulator-for-4k) with the APK.

The script tests the shelf, compiles Java 8 bytecode, builds and signs the APK, verifies the signature and checks the final manifest. The output is `build/SummitTV-0.3.1-preview.apk`. It uses a disposable local preview key in `local/`. Never use that key for releases. Different machines generate different signing keys and won't update each other's APKs. Keep your key for test updates or remove the old preview before changing signers. Removal clears preview preferences.

Launch the preview from the TV app list. Press OK to open a matching app or bind an empty slot. Hold OK or press Menu to change a binding. Select the actual HDMI port for each device. Missing or ambiguous input handlers fall back to instructions for using the remote's input picker.

## Engineering notes

- [Technical audit and decisions](docs/architecture.md)
- [Ten-day plan and release gates](docs/roadmap.md)
- [Device checks, benchmarking and recovery](docs/commissioning.md)
- [Change history](CHANGELOG.md)

App and input discovery draw on [dumbtv](https://github.com/humblemuzzu/dumbtv/tree/c14a518e218da65fb9ad36e7f384ea6e88dcedf4/launcher). The [original MIT notice](third_party/dumbtv/LICENSE) accompanies the source and is included inside the APK. Third-party names and marks identify example destinations. SummitTV is independent of the TV manufacturer and streaming providers.

For optional desktop checks, install Playwright for Python and its Chromium browser, then run `python scripts/preview.py` followed by `python tests/remote.py` and `python tests/timing.py`. Run `python tests/profile.py` for profile validation checks. Set `CHROMIUM_PATH` to use a local executable.
