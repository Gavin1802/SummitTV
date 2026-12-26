# Feasibility and architecture

## Decision 1 • Start with a separate preview package

The [reviewed upstream revision](https://github.com/humblemuzzu/dumbtv/tree/c14a518e218da65fb9ad36e7f384ea6e88dcedf4) is pinned at `c14a518e218da65fb9ad36e7f384ea6e88dcedf4`. The [1.15 release](https://github.com/humblemuzzu/dumbtv/releases/tag/launcher-v1.15) points to `b5ca525fae0fc94061b650c54c3a43d783fdd0ab`. The reviewed revision includes later changes to Home, Input, Options and Config. Both identify as 1.15. Record the SHA when comparing builds.

The native Java launcher is MIT-licensed. Catalog.java adapts app and HDMI discovery, with the full notice in the repository and APK. The separate device database is [CC BY-SA 4.0](https://github.com/humblemuzzu/dumbtv/blob/c14a518e218da65fb9ad36e7f384ea6e88dcedf4/catalog/LICENSE). This project links to that evidence and ships no catalog, third-party apps, DNS lists or installation scripts from upstream.

| Approach | Evidence and tradeoff |
| --- | --- |
| Configure dumbtv | Existing apps, optional all-apps section, pin, move, hide, rename, icon packs and wallpapers make it a useful comparison. Home renders apps and inputs as distinct sections. A mixed shelf changes that model. |
| Fork the whole launcher | Preserves Guard and device-specific logic in one place, but also couples launch, artwork, legacy OS behavior, parental controls and filter maintenance. A differently signed build cannot update the published package. |
| Separate package with selective reuse | Chosen. A small Android Views activity, plain Java shelf policy, platform catalog, local bindings and isolated future Home integration. Both packages can be installed for comparison. Only one redirection service could ever be tested at a time. |
| [FLauncher](https://gitlab.com/flauncher/flauncher) and [Apex TV](https://github.com/Skyral1/Apex-TV) | Useful UI references. FLauncher documents remapping or disabling the stock launcher. Apex has input shortcuts. Both use Flutter. Neither reviewed README establishes Home behavior on this Hisense. No code imported. |

## Photo and settings update · 0.2

[The photo catalog](../prototype/scenes.js) defines stable, zero-based scene IDs and ordered collections. Append new photos to preserve profile compatibility. The build validates membership and generates Albums.java from the same source that the desktop editor and profile sender read. Schema 2 adds an optional collection identifier. An older profile containing a scene defaults to the full library. A fresh install opens Nightfall. Manual changes, timed changes and idle rotation share the same order.

The selection changes only which local file is read next. Bitmap decoding runs on a worker. The device keeps the foreground image and, during a transition, a second image. Leaving home stops idle animation and pending transitions. Each new focus cancels the prior fade. The browser editor exports plain JSON and Android validates the selected options before showing the approval dialog. This design needs no listening port. The weather client uses a fixed HTTPS endpoint and is off until a live profile is accepted. The network permission is the only manifest permission in this preview. See [Windows setup](windows.md) and [power behavior](wake.md).

## Decision 2 • Keep Home integration separate

The [device catalog](https://github.com/humblemuzzu/dumbtv/blob/c14a518e218da65fb9ad36e7f384ea6e88dcedf4/catalog/devices/fireos-hisense-aftcibfbd1.yaml) records a [75U65SFC Pro report](https://github.com/humblemuzzu/dumbtv/issues/253) on Fire OS 8.1.8.5. That report covered a larger installation. It establishes neither launcher-only reliability nor input quality on another firmware. Verify OS, build, API level, app launchability and debugging on the actual set.

- **Guard.java and res/xml/guard.xml** subscribe to window state changes without window-content retrieval. Fire OS handles Home first. When the Amazon home window appears, Guard covers it and schedules a launch. It tracks standby, repeat presses, visibility and settings exceptions. The wake logic can preserve an app. Forcing SummitTV after every wake needs an explicit policy and tests for CEC, playback, overlays and long standby.
- **Keeper.java** is the older Fire OS 6 usage-stats path. Exclude it from the Fire OS 8 design. **Filter.java**, **BootReceiver.java** and Home also handle an optional third-party DNS app, including periodic wake attempts. Exclude that functionality completely.
- **launcher/install.sh and scripts/home.sh** go beyond APK installation. They can change the idle whitelist, auto-start, preferred Home, global alarm minimum and accessibility state. The script briefly clears services and filters a Projectivy entry. Its undo resets some values to defaults. A prior custom value or service can be lost. Never run this installer as an initial step. The preview has no such code. A future opt-in integration must capture state, change one setting at a time, preserve unrelated services, verify binding, and support selective rollback even after a partial failure.
- **Input.java** can use a native activity or a TvView session. Prefer a single exported system handler. Amazon Live TV can open channel scan. Leave in-app video disabled pending comparison with the hardware input selector. Never infer VRR, HDR, ALLM or latency from a visible picture.
- **Catalog.java, Config.java, Tile.java, Grid.java and Home.java** show the split between discovery, user preferences, focus and image rendering. Use stable package/input IDs. Resolve TV activities before fallback apps. The preview uses exact label hints for initial selection, accepts manual assignment and never assumes a port number. A later artwork cache should bound decoded sizes and evict offscreen bitmaps. **FireSettings.java** shows why vendor shortcuts need fallbacks. The first build opens standard system settings.

## Regression evidence

Release 1.11 added Live TV, 1.12 added input startup options, 1.13 introduced art mode, 1.14 addressed [idle wake](https://github.com/humblemuzzu/dumbtv/issues/251), and 1.15 fixed [Appstore launch](https://github.com/humblemuzzu/dumbtv/issues/274) and [Ambient Experience navigation](https://github.com/humblemuzzu/dumbtv/issues/262). [Memory reports](https://github.com/humblemuzzu/dumbtv/issues/246) and [tuner failures](https://github.com/humblemuzzu/dumbtv/issues/279) on different hardware inform the tests. They do not establish Hisense performance.

## Build evidence

The reviewed upstream launcher tree and license were verified against GitHub blob IDs. The unmodified launcher built under Linux with OpenJDK 17.0.19, platform 25 and Build Tools 34.0.0. All 15 upstream host test programs passed. For reproduction, check out the pinned commit in a separate directory and run only `bash launcher/build.sh` with a dedicated development keystore. The upstream [validation workflow](https://github.com/humblemuzzu/dumbtv/blob/c14a518e218da65fb9ad36e7f384ea6e88dcedf4/.github/workflows/validate.yml) separates test stubs from the Android SDK classpath.

SummitTV uses the same compiler and SDK pair with a Python entry point for Windows and Linux. Minimum API 25 and target 28 match this baseline. Revisit package visibility and newer targets before broader distribution. Local signing and timestamps vary. These are repeatable build instructions, with no byte-for-byte guarantee. Windows execution, emulator behavior, Fire OS and HDMI remain unverified.
