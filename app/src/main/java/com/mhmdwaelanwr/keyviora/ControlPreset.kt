package com.mhmdwaelanwr.keyviora

/** Presets only replace gesture and quick-grid assignments after an explicit user choice. */
internal data class ControlPreset(
    val title: String, val description: String, val gestures: List<String>, val quick: List<String>
)

internal object ControlPresets {
    val all = listOf(
        ControlPreset("Everyday", "Menu · screenshot · lock", listOf("MENU", "SCREENSHOT", "LOCK"),
            listOf("LOCK", "VOLUME_UP", "VOLUME_DOWN", "SCREENSHOT", "FLASHLIGHT", "POWER")),
        ControlPreset("Broken buttons", "Menu · power menu · lock", listOf("MENU", "POWER", "LOCK"),
            listOf("LOCK", "POWER", "VOLUME_UP", "VOLUME_DOWN", "SCREENSHOT", "FLASHLIGHT")),
        ControlPreset("Navigation", "Back · home · menu", listOf("BACK", "HOME", "MENU"),
            listOf("BACK", "HOME", "RECENTS", "NOTIFICATIONS", "QUICK_SETTINGS", "LOCK")),
        ControlPreset("Media", "Menu · play/pause · lock", listOf("MENU", "MEDIA_PLAY_PAUSE", "LOCK"),
            listOf("MEDIA_PLAY_PAUSE", "MEDIA_PREVIOUS", "MEDIA_NEXT", "VOLUME_UP", "VOLUME_DOWN", "MUTE")),
        ControlPreset("Easy tap", "Instant menu · no double tap · lock", listOf("MENU", "NONE", "LOCK"),
            listOf("LOCK", "SCREENSHOT", "VOLUME_UP", "VOLUME_DOWN", "FLASHLIGHT", "POWER"))
    )

    fun instantSingle(doubleAction: String?) = doubleAction == "NONE"
}
