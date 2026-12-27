# Measuring SummitTV Lab

Install the SummitTV Lab APK beside the original SummitTV Preview. Open **SummitTV Lab → Settings → Developer Options**. The two installations have independent local settings. This build uses standard Android views and the existing SDR collection. It makes no changes to Home, wake or accessibility.

1. Open **Device and rendering**. Record the active display mode, app dimensions, decoded photo dimensions and refresh rate. A 4K display can have a 1080p app window.
2. Open **Pixel detail test**. Inspect the vertical and horizontal stripes up close, then press Back. A scaled emulator window can introduce artifacts. The stripes are one and two app pixels wide. This checks the current canvas only. A separate 4K surface still needs the [hardware test](rendering.md).
3. Select **Run benchmark → Start**. Allow about 2 minutes 40 seconds. Back cancels. Leaving the app also stops the test. Wait for **Benchmark complete** before collecting results. A cancelled run leaves the previous file in place.
4. Save the report before repeating. **Last result this session** reopens the summary. Keep the same emulator, acceleration, refresh rate, animation settings and host load. Compare three runs of each version if a difference looks small.

## Compare the motion preview

The initial API 30 TV emulator run used hardware acceleration at 60 Hz. The display mode, app view and decoded photo each measured 1920 × 1080. This single 0.3.0-preview run is a reference for the same emulator only.

| Phase | P95 frame time | Over budget / measured |
| --- | ---: | ---: |
| Navigation | 6.0 ms | 0 / 800 |
| Rapid | 6.4 ms | 0 / 199 |
| Spotlight | 6.0 ms | 0 / 582 |
| Wallpapers | 6.6 ms | 15 / 691 |
| Idle | 5.8 ms | 0 / 3598 |
| Wake | 5.5 ms | 0 / 23 |

Save the baseline JSON first. Install 0.3.0-motion over Lab, then try single steps, a quick reversal and holding Right through a wrap. The outline should respond immediately. Check that the final name matches the tile and the photo returns after the configured delay. Repeat the benchmark and compare the first three phases. Track wallpaper timing separately.

## Collect on Windows

Run these commands in a checkout of this branch. Use the actual serial from the first command. Python 3.9+ and the Android SDK platform tools are required. Use a fresh filename after each run.

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
py scripts/benchmark.py collect emulator-5554 run-01.json
# After a second completed run
py scripts/benchmark.py collect emulator-5554 run-02.json
py scripts/benchmark.py compare run-01.json run-02.json | Set-Content -Encoding utf8 comparison.csv
```

The app stores the latest complete JSON locally in its external files directory. The report includes model, API level, version, time and display information. No city, serial number, account or app inventory is included. Some TV firmware may restrict ADB file reads. The on-screen summary works independently.

## Workload shelf-1

After a two-second warmup, focus advances 100 times at 200 ms intervals, then 50 times at 65 ms. Twenty slower steps allow the two-second Spotlight and fade to finish. Ten photo advances follow at two-second intervals, then 60 seconds of idle motion and one second of wake. Delays are scheduled on the UI thread and may stretch under load. The test uses a temporary Nightfall profile with default motion and no weather, automatic rotation or sound. It restores the active photo and settings afterward. It moves focus directly and never launches a tile. Remote latency needs a separate physical test.

The first instrumented baseline is 0.3.0. The 0.2.1 app remains useful for manual comparisons. Keep this workload stable across later builds. Bump the workload ID when the test changes.

- P95 is the frame duration at the 95th percentile. Lower is better. A negative change in milliseconds favors the second run.
- Over-budget frames exceed one refresh interval based on the start rate. Android FrameMetrics reports window rendering work. These counts cannot identify exactly how many frames the panel skipped. Reports are attributed by callback arrival and may straddle a phase boundary.
- Missing callbacks mark a comparison row incomplete. The tool rejects duplicate runs, mismatched display or workload conditions, refresh rate changes detected at the end and incomplete photo counts.
- Heap is the highest Java heap usage sampled at action boundaries. Native bitmap, GPU and total process memory require separate profiling.
