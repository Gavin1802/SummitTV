# Commissioning and recovery

**Status • No TV or emulator results yet.** This procedure covers the regular preview. A future Home integration requires its own tested restoration procedure. A software change cannot guarantee warranty coverage.

## 1. Inspect and baseline

1. Complete normal setup and available updates. Inspect the panel, remote, picture, sound and wireless connection. Record the model, firmware, Fire OS build and date. Stop if there is an existing hardware fault.
2. With the original interface, sign into the streaming apps normally. Play known titles, verify the expected HDR format using the TV indicator, and note any app or audio problems before testing.
3. Connect the console and PC using the selected ports. Use the native input picker. Record ports, picture presets, game mode, available refresh rates, HDR, VRR, ALLM and CEC behavior. Use the PC display settings and TV information panel to confirm the active mode at both ends. Test only combinations supported by the connected devices.
4. Record Home from an app, a cold boot, a short sleep, and an overnight wake. Note whether the TV resumes a source or shows Amazon Home. Keep these observations for comparison.

## 2. Establish a temporary debugging connection

Use a trusted local network. See Amazon's [ADB instructions](https://developer.amazon.com/docs/fire-tv/connecting-adb-to-device) and [install documentation](https://developer.amazon.com/docs/fire-tv/installing-and-running-your-app). Install SDK Platform Tools. In Device & Software or My Fire TV, open About and select the device name seven times if Developer Options is hidden. Enable ADB debugging only for this session. If absent, blocked or unsupported, stop. Do not change firmware or disable system packages.

PowerShell examples below assume adb is on PATH. Use the actual address and port shown for this device. Verify the computer when the TV prompts. If the device is unauthorized, check the on-screen prompt. If offline, check the network and address. Do not proceed until the intended device is listed as device.

```powershell
$tv = Read-Host "TV IP and ADB port"
adb connect $tv
adb devices -l
adb -s $tv get-state
```

Create a private record in the ignored local directory. ADB reports can contain identifiers. Keep them off public issue trackers.

```powershell
$dir = "local/snapshot-$(Get-Date -Format yyyyMMdd-HHmmss)"
New-Item -ItemType Directory -Path $dir -Force | Out-Null
foreach ($property in 'ro.product.model','ro.product.device','ro.build.display.id','ro.build.version.sdk') {
    "$property = $(adb -s $tv shell getprop $property)" | Add-Content "$dir/device.txt"
}
adb -s $tv shell wm size > "$dir/display.txt"
adb -s $tv shell wm density >> "$dir/display.txt"
adb -s $tv shell cat /proc/meminfo > "$dir/memory.txt"
adb -s $tv shell pm list packages -f > "$dir/packages.txt"
adb -s $tv shell pm list packages -d > "$dir/disabled.txt"
adb -s $tv shell settings get secure enabled_accessibility_services > "$dir/services.txt"
adb -s $tv shell settings get secure accessibility_enabled > "$dir/accessibility.txt"
adb -s $tv shell settings get global alarm_manager_constants > "$dir/alarms.txt"
adb -s $tv shell dumpsys deviceidle whitelist > "$dir/idle.txt"
adb -s $tv shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME > "$dir/home.txt"
```

Treat unsupported commands or permission errors as unknown readings. Do not infer UI refresh from panel specifications. Record the reported display mode separately.

## 3. Compare launcher apps without changing Home

Capture the stock measurements first. For an optional upstream comparison, build the pinned revision locally after reviewing the source. Check that `adb -s $tv shell pm path tv.dumbtv.home` reports no existing package. Stop the upstream test if already installed. Use only the standalone APK, on a TV with no personalDNSfilter dependency. Upstream declares a boot receiver and can send filter wake broadcasts. Skip this comparison if those effects are unwanted.

```powershell
adb -s $tv install .\dumbtv-home.apk
adb -s $tv shell am start -W -n tv.dumbtv.home/.Home
```

Expect Success and a visible application. Decline default Home changes. Verify Amazon Home, test basic navigation and collect the measurements below. Remove only the newly installed comparison package with `adb -s $tv uninstall tv.dumbtv.home`. Verify Amazon Home and the prior service list before continuing. Never use upstream all.sh or install.sh here.

For SummitTV, check the package name and installed state first. If the preview is already present, stop and decide whether to update with its original signing key. Do not uninstall an existing copy to fix a signature mismatch without accounting for its saved bindings.

```powershell
$pkg = 'io.github.gavin1802.summittv.preview'
adb -s $tv shell pm path $pkg
Get-FileHash .\build\SummitTV-0.2.1-preview.apk -Algorithm SHA256
adb -s $tv install .\build\SummitTV-0.2.1-preview.apk
adb -s $tv shell am start -W -n "$pkg/.Home"
```

Expect Success, then a visible row. Assign the console and PC to their physical input IDs using OK. Hold OK to reset an assignment. A missing or ambiguous handler should show a message. Use the remote's input button and record the limitation. If launch fails, stop and record the error. Do not grant extra permissions to force it through.

## 4. Benchmark

Complete the [rendering checklist](rendering.md) on the physical TV. Record results for Performance, Balanced and Ultra as each becomes available.

Use identical display settings and installed apps. Record the test APK digest and source revision. Run once to warm caches. Perform five trials of 20 left/right moves, five app round trips, then 60 seconds untouched. Use a fixed camera at 120 fps or better to measure from button press to visible focus and from Home to usable screen. Keep raw observations. Report sample count, median and 95th percentile. ADB activity time measures a different interval.

```powershell
# Substitute the actual foreground launcher package for each run.
$measure = $pkg
$trial = Read-Host "Trial number"
$prefix = "$dir/$measure-$trial"
adb -s $tv shell dumpsys gfxinfo $measure reset
# Perform the navigation sequence before collecting frames.
adb -s $tv shell dumpsys gfxinfo $measure framestats > "$prefix-frames.txt"
adb -s $tv shell dumpsys meminfo $measure > "$prefix-memory.txt"
adb -s $tv shell dumpsys cpuinfo > "$prefix-cpu.txt"
```

For process-cold start timing use `adb -s $tv shell am force-stop $pkg` followed by the preview start command. Only force-stop the test app. Record TotalTime, PSS after 60 seconds idle, and PSS after 20 app returns. Compare the active UI refresh period with valid frame durations. For a 60 Hz UI one frame is 16.7 ms. Do not interpret missing frame data as a perfect score. First targets are provisional until measured on the TV.

## 5. Acceptance matrix

Record each row as pass, fail, blocked, or not applicable with a reason. A fallback to manual input selection is partial functionality and cannot pass the direct-switch test.

| Test | Pass criterion |
| --- | --- |
| Preview cold launch | 5 of 5 render the shelf, median first usable screen within 1.5 s. |
| Direction and Back | 100 presses without lost focus, wrap in both directions, Back dismisses a dialog before exiting. |
| Focus and frames | 95th percentile visible response under 100 ms and at least 95% of valid animation frames within one UI refresh period. |
| Resources | No sustained idle activity above 1% of one core over 60 s. Investigate PSS growth over 10 MiB after 20 round trips and a settling interval. |
| Apps, installation and updates | Launch each installed favorite, authenticate, return, and repeat five times. New or updated apps appear after reopening. No login loss. |
| Offline | With internet unavailable the shelf works, opens local settings and handles unavailable services without hanging. Restore connectivity afterward. |
| HDMI | Five changes per connected device reach the intended source. Disconnecting a cable causes no crash. |
| PC and console | Every stock-supported mode tested retains resolution, refresh, HDR, VRR, ALLM, game mode, CEC and picture settings. |
| Playback and controls | Verified HDR10, HDR10+ and Dolby Vision content retains baseline formats where available. Volume, mute, power, audio routing, picture and sound controls still work. Check eARC only with suitable hardware. |
| Persistence | Port choices survive relaunch and reboot. Repeat with wallpaper, ordering and themes when implemented. |
| Home and wake | Preview leaves stock behavior intact. Future opt-in mode must reach SummitTV on 20 Home presses, 10 short wakes, one overnight wake and 3 cold boots without hijacking settings or ongoing playback. Record CEC conflicts. |
| Failure and recovery | Force-stop only the preview. Home stays usable. Remove and reinstall the preview, then repeat a full power cycle. Compare stock settings and services with the snapshot. |

## 6. Restore the preview baseline

Press Home. For a new test install only, remove the preview as follows. Its local assignments will be erased.

```powershell
adb -s $tv shell am force-stop $pkg
adb -s $tv uninstall $pkg
adb -s $tv shell pm path $pkg
adb -s $tv shell settings get secure enabled_accessibility_services
adb -s $tv shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb disconnect $tv
```

Expect Success, no package path, original services and the original Home handler. Use Manage Installed Applications to uninstall the preview if ADB is unavailable. Restore the prior debugging setting, normally off. Verify Home, sleep, wake, streaming and inputs again. Reinstall the preview only after stock checks pass.

**Future gate.** Never enable Home redirection from this plan. A separate integration build needs an independent off switch, saved pre-change values, explicit approval for each system change, read-back, preservation of intervening user changes, interruption tests and hardware recovery checks. If the service cannot be bound without unwanted changes, keep the ordinary app. No broad package changes, update blocking or DNS changes are part of this project.
