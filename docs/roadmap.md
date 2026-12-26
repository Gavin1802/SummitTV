# Ten-day development plan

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
