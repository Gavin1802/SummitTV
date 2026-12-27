# Measuring SummitTV Lab

Install the SummitTV Lab APK beside the original SummitTV Preview. Open **SummitTV Lab → Settings → Developer Options**. The two installations have independent local settings. Select a rendering mode first, then reopen Developer Options. The benchmark preserves the requested mode and uses the same scene IDs in every run. It makes no changes to Home, wake or accessibility.

1. Open **Device and rendering**. Record the active display mode, app dimensions, decoded photo dimensions and refresh rate. A 4K display can have a 1080p app window.
2. Open **Pixel detail test**. Inspect the vertical and horizontal stripes up close, then press Back. A scaled emulator window can introduce artifacts. The stripes are one and two app pixels wide. This checks the current canvas only. A separate 4K surface still needs the [hardware test](rendering.md).
3. Select **Run benchmark → Start**. Allow about 2 minutes 40 seconds. Back cancels. Leaving the app also stops the test. Wait for **Benchmark complete** before collecting results. A cancelled run leaves the previous file in place.
4. Save the report before repeating. **Last result this session** reopens the summary. Keep the same emulator, acceleration, refresh rate, animation settings and host load. Compare three runs of each version if a difference looks small.

## Compare rendering modes

The summary reports requested → active mode when a fallback occurs. **Ultra → Balanced** counts as a Balanced run. In `shelf-1`, Performance decodes 11 HD photos and the higher modes request eight 4K and three HD photos. The workload still uses Nightfall even if 4K selects was open. The JSON includes `requestedMode`, `activeMode`, `fallback`, `controls`, `photoSurface`, `finalPhoto`, `uhdPhotos` and `renderInvalid`.

- Compare only runs from the same device, window and display. Archive the JSON before changing modes. Changing mode recreates the activity and clears its in-memory summary.
- The separate Balanced canvas submits frames outside Android window metrics. The CSV omits the P95 difference for wallpaper, idle and wake when Balanced participates. It labels those rows **window only** or **incomplete**. The JSON includes post count and longest canvas lock-through-post time in ns. Neither establishes displayed FPS.
- Each stage records peak sampled Java heap and process proportional set size (PSS), plus peak decoded photo bytes held in the two display slots. PSS is sampled off the UI thread about once a second, so brief peaks or short stages can be missed. Missing PSS stays blank. The three figures overlap and must not be added. They do not fully account for graphics driver or display buffers.

## Compare the motion preview

Both screenshots came from the same 1080p TV emulator. The initial Android 11 diagnostics showed hardware acceleration at 60 Hz with a 1920 × 1080 display, app view and decoded photo. These are single runs transcribed from the summaries. The raw reports were unavailable for callback and workload checks.

| Phase | Preview P95 | Motion P95 | Preview over budget | Motion over budget |
| --- | ---: | ---: | ---: | ---: |
| Navigation | 6.0 ms | 6.4 ms | 0 / 800 | 0 / 1000 |
| Rapid | 6.4 ms | 6.2 ms | 0 / 199 | 0 / 199 |
| Spotlight | 6.0 ms | 5.9 ms | 0 / 582 | 0 / 583 |
| Wallpapers | 6.6 ms | 5.9 ms | 15 / 691 | 0 / 691 |
| Idle | 5.8 ms | 5.7 ms | 0 / 3598 | 0 / 3598 |
| Wake | 5.5 ms | 5.1 ms | 0 / 23 | 0 / 23 |

The tester preferred the new typography and transitions and reported that scrolling stopped on release. Keep the 140 ms blend. Motion recorded zero over-budget frames across 6,094 samples. The wallpaper change needs repeat runs before drawing conclusions. Frame timing does not establish whether the correct title was displayed.

**Wraparound check.** The recording briefly showed Gaming PC focused while Netflix was still visible. To isolate a possible timing issue, press Left once from Netflix, pause, then press Right once. Repeat while holding Left and releasing at the wrap. The outline should move immediately, and the title and tint should match the final tile once the transition settles. Check the live view as well as the recording.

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
- Legacy reports only sampled Java heap at action boundaries. The CSV keeps missing memory fields empty.
