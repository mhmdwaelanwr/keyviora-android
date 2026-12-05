package com.mhmdwaelanwr.keyviora

import org.junit.Assert.*
import org.junit.Test

class ScreenshotSessionTest {
    @Test fun suppressesOnlyDuringCapture() {
        val session = ScreenshotSession()
        assertTrue(session.shouldShowBubble(true))
        assertTrue(session.begin())
        assertFalse(session.shouldShowBubble(true))
        assertFalse(session.begin())
        session.finish()
        assertTrue(session.shouldShowBubble(true))
    }

    @Test fun respectsUserHidingWhileCaptureIsPending() {
        val session = ScreenshotSession()
        session.begin()
        session.finish()
        assertFalse(session.shouldShowBubble(false))
    }

    @Test fun respectsUserShowingDuringCapture() {
        val session = ScreenshotSession()
        session.begin()
        assertFalse(session.shouldShowBubble(true))
        session.finish()
        assertTrue(session.shouldShowBubble(true))
    }

    @Test fun restoreCanRunMultipleTimesSafely() {
        val session = ScreenshotSession()
        session.finish()
        session.finish()
        assertTrue(session.begin())
    }
}
