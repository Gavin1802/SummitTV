# SummitTV rendering modes

**First hardware test · January 5, 2027 · Hisense 75U65SFC Pro**

Aim for native 4K detail and smooth 60 fps transitions with immediate remote response. Static scenes should redraw only when needed. The current preview uses 1080p SDR photos and the app window Fire OS provides. The modes below are design targets. No mode selector or native 4K output has been verified on this TV.

| Mode | Tiles, text and clock | Background and idle view | Approach |
| --- | --- | --- | --- |
| Performance | 1080p | 1080p | Use standard Android views as the baseline and fallback. |
| Balanced | 1080p | 4K | Test a separate full-resolution SurfaceView behind the controls. |
| Ultra | 4K | 4K | Test native app rendering first. If needed, try drawing the entire scene into a 4K surface with OpenGL ES. |

1080p means 1920 × 1080. 4K means 3840 × 2160. A 4K panel can upscale a lower-resolution home screen. Neither 4K video playback nor a 4K emulator proves that Fire OS preserves fine detail in a launcher. See [Amazon’s UI canvas guidance](https://developer.amazon.com/docs/fire-tv/display-and-layout) and [Android’s full-resolution surface guidance](https://developer.android.com/reference/android/view/Display.Mode).

## 0.3.1-probe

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
