package com.mhmdwaelanwr.keyviora

/** Temporary overlay suppression never changes the user's persistent visibility choice. */
internal class ScreenshotSession {
    var active = false
        private set

    fun begin(): Boolean {
        if (active) return false
        active = true
        return true
    }

    fun finish() { active = false }

    fun shouldShowBubble(userWantsVisible: Boolean) = userWantsVisible && !active

    companion object {
        const val SETTLE_MS = 400L
        const val RESTORE_MS = 1600L
        const val SLOW_RESTORE_MS = 2600L
    }
}
