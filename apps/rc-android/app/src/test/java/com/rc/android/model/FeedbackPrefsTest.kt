package com.rc.android.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackPrefsTest {
    @Test
    fun defaultsMatchSpec() {
        val prefs = FeedbackPrefs()
        assertTrue(prefs.trackpadRipple)
        assertTrue(prefs.trackpadHoldRing)
        assertEquals(HapticLevel.MEDIUM, prefs.trackpadHaptic)
        assertEquals(TRACKPAD_SENSITIVITY_DEFAULT, prefs.trackpadSensitivity, 0f)
        assertTrue(prefs.directRipple)
        assertTrue(prefs.directHoldRing)
        assertEquals(HapticLevel.MEDIUM, prefs.directHaptic)
        assertEquals(DIRECT_LONG_PRESS_DEFAULT_MS, prefs.directLongPressMs)
        assertEquals(HapticLevel.MEDIUM, prefs.nativeTouchHaptic)
        assertEquals(HapticLevel.MEDIUM, prefs.keyboardWheelHaptic)
        assertEquals(HapticLevel.MEDIUM, prefs.uiHaptic)
        assertTrue(prefs.showScrollWheel)
        assertTrue(prefs.showPanWheel)
        assertTrue(prefs.threeFingerAutoIme)
        assertFalse(prefs.tapTextAutoIme)
        assertFalse(prefs.hasHoldCueWarning())
    }

    @Test
    fun hapticLevelCyclesInExpectedRing() {
        assertEquals(HapticLevel.LIGHT, HapticLevel.OFF.next())
        assertEquals(HapticLevel.MEDIUM, HapticLevel.LIGHT.next())
        assertEquals(HapticLevel.STRONG, HapticLevel.MEDIUM.next())
        assertEquals(HapticLevel.OFF, HapticLevel.STRONG.next())
    }

    @Test
    fun hapticLevelParsesValidAndUnknownPrefs() {
        assertEquals(HapticLevel.OFF, HapticLevel.fromPref("off"))
        assertEquals(HapticLevel.LIGHT, HapticLevel.fromPref("light"))
        assertEquals(HapticLevel.MEDIUM, HapticLevel.fromPref("medium"))
        assertEquals(HapticLevel.STRONG, HapticLevel.fromPref("strong"))
        assertEquals(HapticLevel.MEDIUM, HapticLevel.fromPref(null))
        assertEquals(HapticLevel.MEDIUM, HapticLevel.fromPref("unexpected"))
    }

    @Test
    fun prefMapRoundTripsAllFields() {
        val custom = FeedbackPrefs(
            trackpadRipple = false,
            trackpadHoldRing = false,
            trackpadHaptic = HapticLevel.OFF,
            trackpadSensitivity = 1.75f,
            directRipple = false,
            directHoldRing = true,
            directHaptic = HapticLevel.LIGHT,
            directLongPressMs = 140L,
            nativeTouchHaptic = HapticLevel.STRONG,
            keyboardWheelHaptic = HapticLevel.OFF,
            uiHaptic = HapticLevel.LIGHT,
            showScrollWheel = false,
            showPanWheel = false,
            threeFingerAutoIme = false,
            tapTextAutoIme = true,
        )
        val restored = FeedbackPrefs.fromPrefMap(custom.toPrefMap())
        assertEquals(custom, restored)
    }

    @Test
    fun inputTuningValuesClampAndRoundToSliderSteps() {
        assertEquals(TRACKPAD_SENSITIVITY_MIN, clampTrackpadSensitivity(-5f), 0f)
        assertEquals(TRACKPAD_SENSITIVITY_MAX, clampTrackpadSensitivity(99f), 0f)
        assertEquals(TRACKPAD_SENSITIVITY_DEFAULT, clampTrackpadSensitivity(Float.NaN), 0f)
        assertEquals(1.10f, roundTrackpadSensitivity(1.08f), 0f)

        assertEquals(DIRECT_LONG_PRESS_MIN_MS, clampDirectLongPressMs(-20L))
        assertEquals(DIRECT_LONG_PRESS_MAX_MS, clampDirectLongPressMs(999L))
        assertEquals(120L, roundDirectLongPressMs(113L))
    }

    @Test
    fun malformedInputTuningPrefsFallBackToDefaults() {
        val invalid = mapOf(
            FeedbackPrefs.KEY_TRACKPAD_SENSITIVITY to "NaN",
            FeedbackPrefs.KEY_DIRECT_LONG_PRESS_MS to "fast",
        )
        val defaults = FeedbackPrefs.fromPrefMap(invalid)
        assertEquals(TRACKPAD_SENSITIVITY_DEFAULT, defaults.trackpadSensitivity, 0f)
        assertEquals(DIRECT_LONG_PRESS_DEFAULT_MS, defaults.directLongPressMs)

        val clamped = FeedbackPrefs.fromPrefMap(
            mapOf(
                FeedbackPrefs.KEY_TRACKPAD_SENSITIVITY to "99",
                FeedbackPrefs.KEY_DIRECT_LONG_PRESS_MS to "-5",
            ),
        )
        assertEquals(TRACKPAD_SENSITIVITY_MAX, clamped.trackpadSensitivity, 0f)
        assertEquals(DIRECT_LONG_PRESS_MIN_MS, clamped.directLongPressMs)
    }

    @Test
    fun wheelVisibilityTogglesRoundTripAndReset() {
        val scrollOff = FeedbackPrefs(showScrollWheel = false)
        assertTrue(scrollOff != FeedbackPrefs())
        assertEquals(scrollOff, FeedbackPrefs.fromPrefMap(scrollOff.toPrefMap()))

        val panOff = FeedbackPrefs(showPanWheel = false)
        assertTrue(panOff != FeedbackPrefs())
        assertEquals(panOff, FeedbackPrefs.fromPrefMap(panOff.toPrefMap()))

        val reset = FeedbackPrefs()
        assertTrue(reset.showScrollWheel)
        assertTrue(reset.showPanWheel)
        assertEquals(reset, FeedbackPrefs.fromPrefMap(reset.toPrefMap()))
    }

    @Test
    fun threeFingerAutoImeToggleRoundTripsAndResets() {
        val defaults = FeedbackPrefs()
        val off = defaults.copy(threeFingerAutoIme = false)
        val saved = off.toPrefMap()
        assertEquals("false", saved[FeedbackPrefs.KEY_THREE_FINGER_AUTO_IME])
        assertEquals(off, FeedbackPrefs.fromPrefMap(saved))
        assertEquals(defaults, FeedbackPrefs.fromPrefMap(saved - FeedbackPrefs.KEY_THREE_FINGER_AUTO_IME))
    }

    @Test
    fun tapTextAutoImeToggleRoundTripsAndResets() {
        val defaults = FeedbackPrefs()
        assertFalse(defaults.tapTextAutoIme)
        val on = defaults.copy(tapTextAutoIme = true)
        val saved = on.toPrefMap()
        assertEquals("true", saved[FeedbackPrefs.KEY_TAP_TEXT_AUTO_IME])
        assertEquals(on, FeedbackPrefs.fromPrefMap(saved))
        assertEquals(defaults, FeedbackPrefs.fromPrefMap(saved - FeedbackPrefs.KEY_TAP_TEXT_AUTO_IME))
    }

    @Test
    fun emptyPrefMapFallsBackToDefaults() {
        assertEquals(FeedbackPrefs(), FeedbackPrefs.fromPrefMap(emptyMap()))
    }

    @Test
    fun holdCueWarningTriggersOnlyWhenBothRingAndHapticAreOff() {
        assertFalse(FeedbackPrefs(trackpadHoldRing = false, trackpadHaptic = HapticLevel.LIGHT).hasHoldCueWarning())
        assertFalse(FeedbackPrefs(trackpadHoldRing = true, trackpadHaptic = HapticLevel.OFF).hasHoldCueWarning())
        assertTrue(FeedbackPrefs(trackpadHoldRing = false, trackpadHaptic = HapticLevel.OFF).hasHoldCueWarning())
        assertFalse(FeedbackPrefs(directHoldRing = false, directHaptic = HapticLevel.MEDIUM).hasHoldCueWarning())
        assertFalse(FeedbackPrefs(directHoldRing = true, directHaptic = HapticLevel.OFF).hasHoldCueWarning())
        assertTrue(FeedbackPrefs(directHoldRing = false, directHaptic = HapticLevel.OFF).hasHoldCueWarning())
    }
}
