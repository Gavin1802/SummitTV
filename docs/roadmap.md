# Incremental release plan

| Version | Scope | How to check the change |
| --- | --- | --- |
| 0.3.0 | Visible Developer Options, app pixel test and [repeatable benchmark](benchmark.md) | Establish the first instrumented 1080p baseline. |
| 0.3.0-motion | Keep Manrope Bold, immediate focus and the interruptible 140 ms Spotlight blend. | [Two 1080p runs](benchmark.md#compare-the-motion-preview) and manual navigation feedback. |
| 0.3.1 | Test [4K surface allocation](rendering.md) first. Follow with original 4K assets and experimental Balanced and Ultra rendering. | Compare the app and surface charts, then run the same workload in each implemented mode. Inspect physical detail before selecting a default. |
| 0.3.2 | Add subtle controller artwork to the two HDMI favorites. Tune depth, focus motion and memory separately. | Compare one change at a time with the same images and rendering mode. |
| 0.3.3 | Restyle Settings to match the shelf. | Check readability from the couch and focus restoration after closing each section. |
| 0.4 | Paired PC collection manager | Create, rename, reorder and delete personal collections, upload photos and eventually video, preview and apply changes to the TV. Test offline playback and interrupted uploads. |

Keep the existing curated catalog and profile format readable. Reference personal media by stable IDs and keep uploads local. Plan for TV-approved pairing, storage limits and revocation. The current PC page exports settings for built-in collections. Direct uploads and network control are future work.

## 0.3.2 tile direction

- Nintendo Switch gets a fine outline of paired Joy-Con controllers. Gaming PC gets a gamepad outline.
- Use original vector drawings tone-on-tone behind the labels. Start around 8% opacity, offset toward a corner and fade toward the text. Keep the existing fills, Manrope Bold, dimensions and focus ring. Leave installed app banners alone.
- Compare focused and resting states at 1080p and 4K, against bright sunsets and night skies. The label and the focused tile should be clear at couch distance before the artwork catches the eye.

## Original planning notes (superseded)

December 26, 2026 through January 4, 2027. These are targets. Only the change history records completed work.

| Day | Deliverable | Evidence to collect |
| --- | --- | --- |
| Dec 26 | 0.1 baseline, discovery and shelf | Compare source revisions, compile both apps, verify permissions, run host tests. |
| Dec 27 | 0.2 design review | Compare Alpine, Grid and Spotlight from across the room. Record readability and presses to each favorite. |
| Dec 28 | Native visual pass | Bring the chosen composition into Android Views. Compare system UI sizes, overscan and reduced motion. |
| Dec 29 | 0.3 navigation | Add deterministic vertical neighbors and focus restoration. Check tap, hold and repeated-key sequences on an API 30 Android TV emulator. |
| Dec 30 | 0.4 personalization | Persist pins, order, visibility, custom labels and artwork. Exercise reinstall, missing apps, duplicate labels and input changes. |
| Dec 31 | Input and settings adapters | Mock no handlers, multiple handlers, disconnected ports and unavailable settings. Keep an input-picker fallback. |
| Jan 1 | 0.5 optional Home integration | Design a separate opt-in component with service-state checks, bounded recovery and an escape to stock. Specify Home and wake behavior, including CEC. |
| Jan 2 | Recovery rehearsal | Simulate interruption after each change. Reject changes that cannot be restored. Test updated app signatures and preserve user services. |
| Jan 3 | Candidate tests | Check the Windows build, emulated cold/warm launch, shelf ordering, settings, memory and offline behavior. Document mocked data and known failures. |
| Jan 4 | 0.9 candidate gate | Freeze source revision and build inputs. Verify APK, digest, installer and recovery checklist. Defer Home integration if the recovery rehearsal fails. |
| Jan 5 onward | Hardware validation | Run the [commissioning plan](commissioning.md). Release 1.0 only after required functions and return to stock are verified. |

A TV emulator can exercise Android activities, D-pad input, render sizes and lifecycle. It cannot prove Fire OS accessibility authorization, the Hisense input stack, display modes, streaming entitlements, or real standby behavior. Keep the device checklist open until actual observations are recorded.
