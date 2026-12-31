package com.example

import com.example.alarm.FlipMotionStateMachine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlipMotionStateMachineTest {

    @Test
    fun alreadyFaceDown_staysRingingIndefinitely() {
        val sm = FlipMotionStateMachine()
        sm.reset(0L)

        // Simulate lying face-down (with slight vibration jitter) for 60 seconds
        for (t in 0L..60_000L step 100L) {
            val jitter = if ((t / 100L) % 2L == 0L) -0.98f else -0.82f
            assertFalse("Must not dismiss at t=$t when never flipped", sm.onSample(jitter, t))
        }
    }

    @Test
    fun faceUpThenFlipDown_dismissesOnceAfterHold() {
        val sm = FlipMotionStateMachine()
        sm.reset(0L)

        // Hold face-up to arm (200ms+)
        assertFalse(sm.onSample(0.95f, 0L))
        assertFalse(sm.onSample(0.95f, 150L))
        assertFalse(sm.onSample(0.95f, 250L)) // armed now

        // Rotate past vertical and lay face-down after minRingDurationMs (800ms)
        assertFalse(sm.onSample(0.0f, 900L))
        assertFalse(sm.onSample(-0.85f, 1_000L))
        assertFalse(sm.onSample(-0.95f, 1_200L)) // only 200ms held
        assertTrue(sm.onSample(-0.95f, 1_310L)) // >= 300ms held -> dismiss!

        // Must never fire a second time
        assertFalse(sm.onSample(-0.95f, 2_000L))
    }

    @Test
    fun startFaceDown_thenPickUpFaceUp_thenFlipDown_dismisses() {
        val sm = FlipMotionStateMachine()
        sm.reset(0L)

        // Initially face-down for 3 seconds -> stays ringing
        for (t in 0L..3_000L step 100L) {
            assertFalse(sm.onSample(-0.96f, t))
        }

        // User picks phone up face-up and holds >= 200ms
        assertFalse(sm.onSample(0.85f, 3_100L))
        assertFalse(sm.onSample(0.90f, 3_350L)) // armed

        // User flips phone back face-down and holds >= 300ms
        assertFalse(sm.onSample(-0.90f, 3_600L))
        assertFalse(sm.onSample(-0.92f, 3_850L))
        assertTrue(sm.onSample(-0.92f, 3_920L))
    }

    @Test
    fun briefFlipBeforeMinRingDuration_waitsUntilElapsed() {
        val sm = FlipMotionStateMachine()
        sm.reset(0L)

        // Arm immediately
        assertFalse(sm.onSample(0.95f, 0L))
        assertFalse(sm.onSample(0.95f, 220L))

        // Face-down before 800ms elapsed must not dismiss yet
        assertFalse(sm.onSample(-0.95f, 300L))
        assertFalse(sm.onSample(-0.95f, 700L))

        // Still held after 800ms -> starts hold timer at >= 800ms, dismisses after +300ms
        assertFalse(sm.onSample(-0.95f, 820L))
        assertTrue(sm.onSample(-0.95f, 1_150L))
    }

    @Test
    fun interruptedFaceDown_resetsHoldTimer() {
        val sm = FlipMotionStateMachine()
        sm.reset(0L)

        assertFalse(sm.onSample(0.95f, 0L))
        assertFalse(sm.onSample(0.95f, 250L))

        // Briefly tilted face-down, then returned upright before 300ms
        assertFalse(sm.onSample(-0.85f, 1_000L))
        assertFalse(sm.onSample(-0.85f, 1_200L))
        assertFalse(sm.onSample(-0.10f, 1_250L)) // resets timer

        // Next face-down needs a fresh 300ms hold
        assertFalse(sm.onSample(-0.85f, 1_400L))
        assertFalse(sm.onSample(-0.85f, 1_650L))
        assertTrue(sm.onSample(-0.85f, 1_710L))
    }
}
