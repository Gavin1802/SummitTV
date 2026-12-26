# Wake behavior and iPhone controls

The preview runs in the foreground. Its idle view only hides launcher controls. It cannot turn on a sleeping panel, change system standby policy or control HDMI-CEC. It deliberately allows the OS to start its own screensaver or sleep. No real device tests have been run.

| Trigger | Intended behavior | Hardware check |
| --- | --- | --- |
| Remote power | Reach the custom shelf after boot or standby if there is no external activation. | Check power-on preference and the active source after 30 seconds and overnight. Preview still uses stock behavior. |
| Home key | Return to the shelf if integration proves reliable and reversible. | Distinguish ordinary Home presses from power-on and input changes. Stock Home remains active today. |
| iPhone power | Wake the TV into the same state as the remote, unless an explicit source was requested. | Pair with Apple Home, try power using the Home app, then repeat after overnight standby. Test the remote and input selection independently. |
| iPhone casting | Keep the incoming stream on screen. | Start AirPlay playback when awake and from standby. Observe any prompt and where playback ends. |
| Nintendo Switch | CEC wakes the TV and selects the Switch. | Enable Match TV Power State in Switch TV Settings and the corresponding TV CEC control. Test dock, wake and sleep, including console wake while another app is playing. |
| Permanently connected computer | PC wake, resume and display hot-plug must leave a sleeping TV asleep and an active source alone. | Test PC restart, sleep, display timeout and resume. Repeat with the TV already on a different input. Check any per-port options before considering global changes. |
| Unknown activity | Preserve the current source, playback or system overlay. | No forced launch from screen-on alone. Avoid closing settings, volume and accessibility panels. |

If CEC and ordinary input detection both appear to trigger wake, isolate them with one source at a time. An HDMI signal is not evidence of a CEC command. Record what inputs the TV actually allows one to control. If a single global switch governs all devices, document the tradeoff before changing it. Software launched after wake cannot retroactively prevent that wake.

## iPhone test order

Start with the TV and an iPhone on the same local network. Try local controls before considering any extra hardware. Apple describes [home hubs](https://support.apple.com/en-us/102557) for remote access away from home, sharing and automations. Confirm the TV menus and firmware first. The Costco U65 Pro series PDF lists the 75-inch variant as 75U6SF-Pro, so verify the exact retail model on the panel.

1. The [Costco U65 Pro series specification](https://gdx-assets.costco.com/adobe/assets/urn%3Aaaid%3Aaem%3Acbdc0497-c6c6-40d7-bcee-0f654582f9f5/original/as/4201017794-Specifications.pdf) lists Apple HomeKit and AirPlay. On the TV look for Apple AirPlay and HomeKit. Use its setup code locally with Home → Add Accessory. Assign a room. Keep pairing codes private.
2. Use the same Wi-Fi network and try [Apple TV Remote in Control Center](https://support.apple.com/en-us/108778). Check navigation, selection, Back and volume separately. Accessory support on paper cannot establish which buttons or standby modes this firmware exposes.
3. Try the [Amazon Fire TV app](https://www.amazon.com/gp/help/customer/display.html?nodeId=GGKS6F6YNYGHK6YG) as a second route for navigation and text entry. Test Apple Home and the Fire TV app separately after prolonged sleep.
4. If Apple Home reliably offers power or input actions, try a Siri scene. A future companion editor could configure SummitTV over the local network while the TV is awake. Never use a permanently open debugging port for a remote.

See [Nintendo power synchronization](https://www.nintendo.com/my/support/qa/detail/34771) and [Android HDMI-CEC One Touch Play](https://source.android.com/docs/devices/tv/hdmi-cec).
