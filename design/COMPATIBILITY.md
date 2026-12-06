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

## 1.0 experience research

Reviewed public project documentation and GitHub repository search results, not an exhaustive audit of all repositories or a claim of market leadership. No external code copied.

- [Assistive Dot](https://github.com/abdallahnatsheh/AssistiveDotApp): gesture-first controls and inactivity peek. Adopted optional dimming without a smaller hit target.
- [Volume Button Mapper](https://github.com/aminganja66/volume-button-mapper): media shortcuts, app launch and customizable gestures. Adopted explicit on-screen media actions and favorite app; rejected hardware key interception and unrestricted package visibility.
- [Key Mapper](https://github.com/keymapperorg/KeyMapper): flexible triggers and actions. Adopted purpose-based presets rather than macro complexity.
- [4thButton](https://github.com/stan0ne/android-4thbutton): delayed screenshots with cancellation. Implemented a local three-second cancellable timer through the existing system screenshot flow.
- [Assistive Menu Tool](https://f-droid.org/packages/com.joaohouto.assistivemenutool/): small expandable panel and edge snapping. Adopted reach-friendly panel placement.
- [ShadowKeys Overlay](https://github.com/ChAbdulWahhab/shadowkeys-overlay): README is a generic React Native setup guide; insufficient evidence to use as a product benchmark.

The Quick Settings tile uses Android's public TileService API and the API 33 add-tile request. Favorite app visibility is scoped to launcher intents via manifest queries, not QUERY_ALL_PACKAGES. No network or screen-content permission added.

Additional review: [cutzhraa/AssistiveTouch-Android](https://github.com/cutzhraa/AssistiveTouch-Android) offers a favorites grid; we opted for one searchable favorite and assignable actions to avoid extra pages. [malharishiva/assistive-touch](https://github.com/malharishiva/assistive-touch) has notification controls and audio sliders; the system tile gives a smaller recovery path without a persistent notification or device-admin permission. [Senza](https://github.com/SenzaProject/AssistiveTouch2) documents blur/glass visuals; we retained solid native surfaces and brief system-respecting motion for lower-end devices. [NS Navigation Gesture](https://github.com/jainandhagopal/ns-navigation-gesture) documents edge gestures; intentionally avoided global edge interception that could conflict with Android navigation. [FloatMenu](https://github.com/Jehopss/AssistiveTouch) documents planned spring/press effects but is explicitly in early development. Several searched demos had no meaningful README and were not treated as verified product features.
