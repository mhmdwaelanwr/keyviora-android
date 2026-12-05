# Fit-for-purpose open-source research

Inspected publicly documented functionality (no source copied or dependencies added):

- [Assistive Menu Tool](https://f-droid.org/packages/com.joaohouto.assistivemenutool/) (MIT): draggable, configurable floating accessibility button with edge snapping, common system actions and expandable menu. Reference for a compact and discoverable control panel.
- [Key Mapper](https://keymapper.app/): open-source core with configurable on-screen actions. Reference for configurable shortcuts, not for intercepting physical buttons or reading content.
- [android-4thbutton](https://github.com/stan0ne/android-4thbutton): documentation describes hiding its own overlay before screenshot capture. KEYVIORA uses its own timed suppression state and delegates to Android's built-in screenshot rather than accessing captured image data.

Official references:
- [AccessibilityService](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService): global screenshot action available from API 28; it reports dispatch, not screenshot completion. No screenshot-image capability is necessary for this implementation.
- [Android screenshot detection](https://developer.android.com/about/versions/14/features/screenshot-detection): Android 14 callback is per activity and does not enable global pre-capture detection.
- [realme C21Y specs](https://www.realme.com/mea-en/realme-c21-y/specs): Android 11, 720×1600 display.
- [OPPO Reno10 5G Egypt specs](https://www.oppo.com/eg-en/smartphones/series-reno/reno10/specs/): CPH2531, 1080×2412 display.

The app remains a lightweight native Kotlin Android application, minimum API 28.
No device-specific private API, screenshot storage permission, remote data collection,
or FLAG_SECURE workaround. Hardware support depends on available OEM system actions.
The normal capture timeline is 400 ms settling before dispatch, then 1600 ms before
restoration (2600 ms in slow mode). This is best-effort, not an OS capture callback.
Physical button and OEM gesture snapshots are not intercepted. OEM hardware verification is required.
