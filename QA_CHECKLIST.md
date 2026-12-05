# KEYVIORA 1.0.0-beta — HONOR / OPPO / realme / Android acceptance checklist

## Onboarding & recovery
- [ ] On first install, Home clearly offers **Enable accessibility**, and tapping it opens system settings.
- [ ] Returning to Home shows service running and floating button visible, without stale OFF status.
- [ ] Hiding the button changes the UI to HIDDEN; Show button restores it in one tap.
- [ ] The button's Reset position action places it at a reachable screen edge.
- [ ] Settings distinguish required Accessibility permission from optional flashlight permission.
- [ ] Camera denial/re-approval does not crash; the user sees useful feedback.

## Usability & accessibility
- [ ] Brand and status fit a narrow Android screen without being cut off.
- [ ] Floating menu stays scrollable in landscape and with system large text.
- [ ] Close/menu navigation and action tiles have comfortably sized touch targets.
- [ ] TalkBack announces navigation tab selection, color names and key actions.
- [ ] Preset gestures are explained, custom gestures persist and Reset restores defaults.
- [ ] Assigning Hide warns how to recover the button.
- [ ] Style preview reflects size/opacity/accent; button remains onscreen after resizing.
- [ ] Dragging remains smooth; position persists after screen rotation and service reconnect.

## New 0.6 ergonomics
- [ ] Turn Snap to edge on; drag near the left and right sides and confirm it snaps within reachable bounds.
- [ ] Turn Snap to edge off; confirm free placement persists after releasing the bubble.
- [ ] Change Style options while scrolled halfway down; the app must not jump to the top.
- [ ] Before enabling Accessibility, the Home volume shortcuts change media volume.
- [ ] Assign No action to a gesture; tapping/holding that gesture must do nothing.
- [ ] Reset all settings prompts for confirmation and restores a hidden floating bubble.
- [ ] On Android 15, Home content and bottom navigation do not overlap status or gesture navigation bars.

## 0.7 pinned shortcuts and recovery
- [ ] In Gestures, edit each of three pinned tools and verify the new icons and labels appear on the first row in More tools.
- [ ] Reset pinned tools to defaults; verify Wi-Fi, Notices and App return.
- [ ] If floating window creation fails, Home must not claim the bubble is ACTIVE, and restore must retry safely.
- [ ] Turn on TalkBack, navigate to the bubble and activate it using the accessibility click gesture.
- [ ] Confirm the bubble stays clear of top status bar and bottom gesture navigation zone when dragged or rotated.
- [ ] Assign None to a gesture and invoke it with the menu open; menu must stay open.
- [ ] Ensure device screen reader announcements and menu control labels remain understandable.

## 0.8 quick-grid and touch feedback
- [ ] Customize each of six primary quick-control tiles from Gestures; verify every selection appears in the floating menu.
- [ ] Assign NONE to a quick tile; pressing it must not trigger a system action.
- [ ] Restore the six recommended buttons and confirm independently pinned More Tools shortcuts remain as configured.
- [ ] Turn touch feedback off; gestures and overlay buttons must stop invoking haptic feedback.
- [ ] Turn touch feedback on; verify the device's system vibration preference is still honored.
- [ ] On compact and landscape displays, all six actions remain reachable by scrolling.
- [ ] Run the exact GitHub 0.8 commit's unit tests, debug APK build, lint and emulator launch.

## Function & safety
- [ ] Lock screen works; HONOR double-tap-to-wake (if supported) wakes it again.
- [ ] Volume buttons and sliders affect media sound; displayed percentages update.
- [ ] Screenshot works only where Android allows it.
- [ ] Flashlight toggles correctly even when Android's torch was toggled externally.
- [ ] Power first shows a warning and Cancel never opens the Android power menu.
- [ ] Home, Back, Recents, Notifications, Quick Settings and Wi-Fi/Bluetooth shortcuts work.
- [ ] No Internet permission, no analytics, no collection of app-window content.
- [ ] Long-term service stability with HONOR battery optimization restrictions reviewed.

**Never test a full shutdown on a device with a broken physical power button.**

## 0.9 device and screenshot acceptance (repeat on each real device)

Record model, Android version, OEM UI version and exact APK commit before testing.

| Model | Baseline | Hardware test |
| --- | --- | --- |
| HONOR 50 | Actual installed OS | Pending |
| OPPO Reno10 5G (CPH2531) | Android 13 / ColorOS | Pending |
| realme C21Y | Android 11 / realme UI | Pending |

- [ ] Install/upgrade without losing configured gestures and style.
- [ ] Setup displays correct manufacturer/model/OS; battery and App info links work or explain when unavailable.
- [ ] Enable Accessibility; lock and wake, volume, flashlight and navigation work on installed firmware.
- [ ] In a normal app, double-tap the bubble: screenshot contains neither bubble nor panel; bubble returns to its previous position and opacity.
- [ ] Repeat via the quick panel and Home Screenshot tile, including portrait/landscape, compact screens and larger system fonts.
- [ ] Repeat rapid screenshot requests; no duplicate capture while suppression is active.
- [ ] Hide the bubble manually, capture via Home, and confirm it stays hidden.
- [ ] Try slow screenshot mode if normal timing is insufficient. Verify temporary hiding only; no capture of protected content.
- [ ] Disable Accessibility during capture; re-enable it and check saved bubble state is respected.
- [ ] Leave device idle, switch apps and reboot; confirm service recovery with manufacturer battery settings as appropriate.
- [ ] Test native system screenshots separately; this is not a guarantee of bubble exclusion for hardware or OEM gestures.
- [ ] Verify CI APK and all three emulator artifacts correspond to the same commit.

## 1.0 experience regression
- [ ] Apply each preset; confirm only gesture and quick-grid assignments change. Cancel must preserve the prior settings.
- [ ] Easy tap opens the menu immediately; long press and drag remain functional. Switch back to a double-tap preset and confirm the double gesture triggers once.
- [ ] Add KEYVIORA Quick Settings tile on API 33+; add manually on API 30. Hide and restore the bubble; disable Accessibility and confirm tile opens setup instead of claiming active.
- [ ] Auto-dim after six seconds, then tap and hold; configured opacity returns with no smaller hit target. Disable Auto-dim and confirm it remains visible.
- [ ] One-hand menu fits the portrait screen, centers when landscape, and does not clip under nav/status bars.
- [ ] Adjust volume repeatedly from the panel; panel remains open and reflects system media volume. Confirm mute/unmute and media keys with an active player.
- [ ] Choose and search for a favorite app. Assign it to the gesture/grid and launch; uninstall the app and confirm graceful fallback.
- [ ] Tap delayed screenshot and cancel; no capture occurs and bubble restores. Repeat without cancel: timer/menu/bubble absent in image and bubble restores. Rotate during countdown and verify cancellation.
- [ ] Split-screen action works when exposed by Android; unsupported builds report unavailable.
- [ ] Verify Android 11, 13 and 15 smoke tests and physically test HONOR 50, OPPO Reno10 and realme C21Y.
