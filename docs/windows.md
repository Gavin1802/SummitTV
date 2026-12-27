# Try the preview on Windows 11

## Start with the single HTML file

Open SummitTV-0.2.1.html in Edge, Chrome or Firefox. To generate the file from a checkout, run `py scripts/preview.py` or open `prototype/index.html` with its folders intact. The browser demo needs no Android Studio or device. Windows cannot run the APK directly.

- Try Left from Netflix. Gaming PC should be highlighted. Change tiles quickly, then pause. Only the most recent target should remain for two seconds before fading to the photo.
- Use Down to reach All apps, Inputs and Settings. Use Enter to select and Escape to go back. Browser actions are simulations.
- Press **N** for the next image. Press **I** for idle view. Press Enter once to restore the previous selection without opening anything. Use Full screen to hide the laptop controls.
- Select **Customize → Collection** to try Nightfall, City lights, Night sky, Dusk & silhouettes or All photos. Opening scene lists only the photos in that collection. Customize also controls timing and sounds. Set Weather to Live weather, search for a city, select the correct result and choose Apply. Fahrenheit is the default. Browser privacy settings may limit persistence for local files. Sample reading uses invented data for layout checks.
- Select **Export settings** to save the panel choices. The export includes approximate city coordinates only when live weather is selected. Keep it out of Git and public reports. To save the same choices in the browser, also select Apply.

## Optional Android TV emulator

Use one virtual TV for the first run. A physical TV, app subscriptions and a signed-in Google account are unnecessary for these tests. See Google's [Windows requirements](https://developer.android.com/studio/install) and [emulator acceleration guide](https://developer.android.com/studio/run/emulator-acceleration).

1. On an Intel or AMD laptop, open **Task Manager → Performance → CPU**. Check that virtualization is enabled. Use **Turn Windows features on or off** to enable **Windows Hypervisor Platform** if needed. Restart if prompted. For a managed computer, check with the administrator before changing firmware or Windows features.
2. Download the Windows installer from [Android Studio](https://developer.android.com/studio) and complete Standard setup. From **More Actions → SDK Manager → SDK Tools** check **Android Emulator** and **Android SDK Platform-Tools**. No project import, Python or separate JDK is needed to try the APK.
3. On the welcome screen choose **More Actions → Virtual Device Manager**. In a project use **View → Tool Windows → Device Manager**. Select **+ → Create Virtual Device → TV** and a 1080p profile. On an Intel laptop, prefer **Android TV, Android 11, API 30, x86**. Google lists it as Android TV Intel x86 Atom System Image. Check the available images if it is missing from Recommended. Another supported TV image at API 25 or higher can exercise basic navigation. Record the API and leave graphics on Automatic.
4. Finish setup and start the device with its play button. Wait for the TV home screen to respond. [Drag the signed APK](https://developer.android.com/studio/run/emulator-install-add-files) onto the display, then open **SummitTV Lab** from Apps. The APK shows titles for missing apps or banners. Unassigned inputs and no HDMI ports are expected in an emulator.

## Second emulator for 4K

The test kit creates **SummitTV_4K** alongside your existing AVD. It uses Android TV API 30 x86 from SDK Manager, 3840 × 2160, 640 dpi, 4 cores, 2 GB RAM, 192 MB heap, 8 GB data storage and automatic graphics. It requires the exact installed system image, Emulator and Platform-Tools. It does not clone accounts, userdata, snapshots or saved settings. Close the 1080p device for comparable runs.

1. Extract the entire Windows ZIP to a writable local folder. Double-click **Start-SummitTV-4K.cmd**. The [PowerShell helper](../scripts/New-SummitTV4K.ps1) registers a fresh device in your AVD home, waits for boot and targets only that emulator by name. Reruns reuse its data. An unrelated or partial profile with the same name stops setup.
   The helper reads both physical and override metrics. Our Android TV API 30 x86 image advertised 3840 × 2160 at 640 dpi but initially applied 1920 × 1080 at 160 dpi. Android kept the 1080p limit after the size reset. On the kit's named 4K device, the helper requests the configured size, uses 640 dpi at 4K or 320 dpi at 1080p, then checks both values again. Use the reported app window to judge eligibility for Ultra.
2. For a custom location or configuration only, use `./New-SummitTV4K.ps1 -Sdk 'D:\Android\Sdk' -ConfigureOnly` from the extracted folder in PowerShell. Refresh Device Manager to see the device. Use a different manual AVD name if local policy blocks scripts. See [the kit instructions](windows-kit.txt).
3. Open **Settings → Developer Options → Rendering mode**. Choose Ultra. After the shelf restarts open **Device and rendering**. Record display, app, controls, photo and active mode. If the window is smaller than 4K, expect Ultra → Balanced. Keep the existing 1080p AVD unchanged.
4. Try **Settings → Photo collection → 4K selects**, then Next scene and Idle view. Compare all available modes on the same AVD with [the benchmark](benchmark.md). Verify details on the physical TV separately.

### First five checks

| Action | Expected result |
| --- | --- |
| Open the new preview with no existing settings | Marina Bay appears behind six favorites with Netflix selected. |
| Tap Left, Right and then Right again | Focus moves to Gaming PC, Netflix and Prime Video. Only the last selection holds for two seconds before the fade. |
| Choose Settings → Photo collection → Night sky | The first sky photo replaces the skyline. Next scene stays within the collection. Close and reopen the app to verify persistence. |
| Choose Settings → Idle view and press the center button once | The controls return to the previous selection. Nothing launches. |
| Press the emulator Home button | Android's stock home remains reachable. |

If the emulator will not start, run `& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -accel-check` in PowerShell with the default SDK location. Look for an installed and usable hypervisor. For a blank or corrupted display, edit the virtual device and try software graphics or a 720p TV profile.

See the [benchmark instructions](benchmark.md) for Developer Options and CSV comparisons.

### If the app is missing

Use these PowerShell commands if drag and drop fails or the app is missing from the launcher. Adjust the paths and emulator serial for your installation. Verify the serial belongs to the running emulator first.

```powershell
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
& $adb devices
$serial = 'emulator-5554'
$apk = Join-Path $env:USERPROFILE 'Downloads\SummitTV-0.3.1-preview.apk'
& $adb -s $serial install -r $apk
& $adb -s $serial shell am start -W -n io.github.gavin1802.summittv.lab/io.github.gavin1802.summittv.preview.Home
```

Expect Success on install. Check the displayed package if the app is missing. If a different signer exists, keep that installation intact until you have decided whether to discard its local assignments. Android Studio is optional on a desktop that only transfers profiles.

## Transfer settings once

The laptop sends a profile to an already authorized target with Android Platform Tools. No web service runs on the TV. The file travels as a command argument. Do this only on a trusted computer. Base64 is an encoding and provides no secrecy. Check the device identity every time. Do not put the TV on a public debugging network.

From the repository root with Python 3.9 or newer, use the same variables as above and run the command below. Keep [send_profile.py](../scripts/send_profile.py), scripts/catalog.py and prototype/scenes.js together in the checkout so the sender can validate the chosen scene.

```powershell
$settings = Join-Path $env:USERPROFILE 'Downloads\summittv-settings.json'
py scripts/send_profile.py --adb $adb --serial $serial $settings
```

The sender targets Lab by default. Add `--legacy` for 0.2.1. The prompt on the TV or emulator should show the chosen scene, times, sound and weather. Choose Apply only for a profile you sent. Cancel is the default. Check the clock, close and reopen the app, then confirm persistence. **Settings → Reset appearance** removes the city and restores the defaults without clearing app and input bindings. The profile does not program HDMI ports, change system settings or grant access to the computer.

For a real device use the [commissioning guide](commissioning.md) and disable debugging after testing. An Android TV emulator cannot validate the Fire OS Home key, overnight wake, streaming authentication, CEC or real HDMI video.

References include [Android virtual devices](https://developer.android.com/studio/run/managing-avds) and [TV apps](https://developer.android.com/training/tv/get-started/create).
