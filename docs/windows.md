# Try the preview on Windows 11

## Start with the single HTML file

Open SummitTV-0.2.0.html in Edge, Chrome or Firefox. To generate the file from a checkout, run `py scripts/preview.py` or open `prototype/index.html` with its folders intact. The browser demo needs no Android Studio or device. Windows cannot run the APK directly.

- Try Left from Netflix. Gaming PC should be highlighted. Change tiles quickly, then pause. Only the most recent target should remain for two seconds before fading to the photo.
- Use Down to reach All apps, Inputs and Settings. Use Enter to select and Escape to go back. Browser actions are simulations.
- Press **N** for the next image. Press **I** for idle view. Press Enter once to restore the previous selection without opening anything. Use Full screen to hide the laptop controls.
- Select **Customize** to change timing and sounds. Set Weather to Live weather, search for a city, select the correct result and choose Apply. Fahrenheit is the default. Browser privacy settings may limit persistence for local files. Sample reading uses invented data for layout checks.
- Select **Export settings** to save the panel choices. The export includes approximate city coordinates only when live weather is selected. Keep it out of Git and public reports. To save the same choices in the browser, also select Apply.

## Optional Android TV emulator

1. Install [Android Studio](https://developer.android.com/studio) using its standard setup. Use SDK Manager to install Android SDK Platform-Tools and Android Emulator. No project import or JDK setup is needed to run an existing APK.
2. Open **More Actions → Virtual Device Manager** from the welcome screen, or **View → Tool Windows → Device Manager** in a project. Use **Create Virtual Device**, select **TV**, then a 1080p Android TV profile. Select Android 11 / API 30 if an image is available for the laptop architecture. An available TV image at API 25 or later also exercises navigation. Record the chosen API. A newer SDK changes behavior, so treat results as a separate test.
3. Start the virtual device. Wait until its home screen responds. Drag the signed preview APK into the running emulator window. Look for SummitTV Preview in the app list. If the APK is unavailable by drag and drop, use the PowerShell commands below. Substitute the paths and emulator serial shown by your installation.
4. Use the emulator D-pad to confirm focus, looping, settings and recovery from idle. It is normal to see unassigned tiles for missing streaming apps and no HDMI ports. The TV chooses banners from installed apps. Browser artwork illustrates the intent.

```powershell
$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
& $adb devices
$serial = 'emulator-5554'
$apk = Join-Path $env:USERPROFILE 'Downloads\SummitTV-0.2.0-preview.apk'
& $adb -s $serial install -r $apk
& $adb -s $serial shell am start -W -n io.github.gavin1802.summittv.preview/.Home
```

Expect Success on install. Check the displayed package if the app is missing. If a different signer exists, keep that installation intact until you have decided whether to discard its local assignments. Android Studio is optional on a desktop that only transfers profiles.

## Transfer settings once

The laptop sends a profile to an already authorized target with Android Platform Tools. No web service runs on the TV. The file travels as a command argument. Do this only on a trusted computer. Base64 is an encoding and provides no secrecy. Check the device identity every time. Do not put the TV on a public debugging network.

From the repository root with Python 3.9 or newer, use the same variables as above and run the command below. A single script, [send_profile.py](../scripts/send_profile.py), is sufficient for this step.

```powershell
$settings = Join-Path $env:USERPROFILE 'Downloads\summittv-settings.json'
py scripts/send_profile.py --adb $adb --serial $serial $settings
```

The prompt on the TV or emulator should show the chosen scene, times, sound and weather. Choose Apply only for a profile you sent. Cancel is the default. Check the clock, close and reopen the app, then confirm persistence. **Settings → Reset appearance** removes the city and restores the defaults without clearing app and input bindings. The profile does not program HDMI ports, change system settings or grant access to the computer.

For a real device use the [commissioning guide](commissioning.md) and disable debugging after testing. An Android TV emulator cannot validate the Fire OS Home key, overnight wake, streaming authentication, CEC or real HDMI video.

References include [Android virtual devices](https://developer.android.com/studio/run/managing-avds) and [TV apps](https://developer.android.com/training/tv/get-started/create).
