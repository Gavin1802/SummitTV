# SummitTV rendering modes

**First hardware test · January 5, 2027 · Hisense 75U65SFC Pro**

Open **Settings → Developer Options → Rendering mode**. A change restarts the shelf and saves the request locally, independently of the PC profile. **Device and rendering** shows the active path, including any fallback. No mode changes the system display settings.

| Mode | Controls | Photos | 0.3.1 preview behavior |
| --- | --- | --- | --- |
| Performance (default) | Up to 1080p | 1080p | Standard Android image views with a capped shelf layer on large windows. |
| Balanced | Up to 1080p | Up to 4K | Request a fixed 3840 × 2160 SurfaceView behind the controls. Draw on a separate thread when photos change or move. |
| Ultra | Up to 4K | Up to 4K | Use native views when both the display and app allow a 3840 × 2160 layout. Otherwise request Balanced. |

Select **Settings → Photo collection → 4K selects** for the 14 scenes with both sizes. Other collections mix resolutions. The controls in this table are the SummitTV shelf, including Spotlight and the clock. Dialogs follow the OS. Banner detail depends on each installed app. Performance caps the shelf and photo sources even when Android composites the window at 4K.

If the 4K canvas fails or a high-resolution decode fails, the app returns to Performance and keeps the reason until you select a mode again. A runtime fallback can interrupt a benchmark. A missing 4K asset variant uses the existing HD photo without changing modes.

1080p means 1920 × 1080. 4K means 3840 × 2160. A 4K panel can upscale a lower-resolution home screen. Neither 4K video playback nor a 4K emulator proves that Fire OS preserves fine detail in a launcher. See [Amazon’s UI canvas guidance](https://developer.amazon.com/docs/fire-tv/display-and-layout) and [Android’s full-resolution surface guidance](https://developer.android.com/reference/android/view/Display.Mode).

## Static detail checks

The original Android 11 emulator had a 1080p display and app window. The one-pixel stripes in its 4K test buffer merged into gray.

On the separate API 30 x86 4K emulator, 0.3.1 reported a 3840 × 2160 display and a 1920 × 1080 app window at 320 dpi. Choosing Ultra activated Balanced. The decoded skyline and photo surface both measured 3840 × 2160. Android’s SurfaceFlinger confirmed the active 4K buffer. The controls stayed at 1080p. Native Ultra, frame pacing on hardware and physical panel detail remain unverified.

In **Settings → Developer Options**, open **Pixel detail test** for the normal app canvas. Press Back, then open **4K surface test**. It requests one fixed 3840 × 2160 SurfaceView and draws the same chart directly into its buffer. The header reports the active display mode, the view size and the actual drawing canvas. Save a screenshot of this header even if the test reports a smaller buffer or an error. Back closes the test. No display settings or benchmark reports change.

On a 1080p emulator the fine stripes can blur or disappear. A 4K buffer there only verifies allocation. On the TV compare the one-pixel stripes on the left with the two-pixel reference on the right in both directions. Use the physical screen at close range. This static test does not measure animated 4K performance.

## On delivery

- [ ] Record the model, firmware, Fire OS version, GPU, RAM, graphics limits, active display mode and refresh rate. Compare the physical panel, app window and actual rendering buffer dimensions.
- [ ] Measure the stock home screen and current SummitTV preview before changing system settings. Record any blocked or unavailable measurements.
- [ ] Test a native 4K image with alternating one-pixel lines beside a 1080p upscale of the same pattern. Inspect the panel up close. Check the background and UI separately. Record any downscaling or inconclusive results.
- [ ] As each mode becomes available, repeat rapid navigation, two-second Spotlight fades, photo crossfades, idle motion and return from idle. Compare input delay, dropped frames, frame times and peak memory. At 60 Hz each frame has 16.7 ms.
- [ ] Test 4K idle video and HDR separately. Check black levels, highlight detail and the transition back to SDR.

## Decision

Record the observed UI and background resolutions, performance results and recommended default in the [commissioning guide](commissioning.md). Prefer Ultra if it preserves detail and responsiveness. Choose Balanced if only the scenery benefits. Fall back to Performance if 4K adds lag, memory pressure or no visible improvement. Consider automatic mode selection after testing, with a manual override.
