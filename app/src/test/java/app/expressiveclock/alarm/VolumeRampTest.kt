package app.expressiveclock.alarm

import org.junit.Assert.*
import org.junit.Test

class VolumeRampTest {
    private val target = 1f
    private val start = VolumeRamp.startVolume(target)

    @Test fun rampIsMonotonicAndClamped() {
        val duration = 1_000L
        val values = (0L..duration step 25L).map {
            VolumeRamp.volumeAt(it, start, target, duration, 8)
        }
        assertEquals(start, values.first(), 1e-6f)
        assertTrue(values.zip(values.drop(1)).all { (a, b) -> b >= a })
        assertTrue(values.all { it in 0f..target })
    }

    @Test fun reachesTargetAtAndAfterDuration() {
        assertEquals(target, VolumeRamp.volumeAt(1_000L, start, target, 1_000L), 1e-6f)
        assertEquals(target, VolumeRamp.volumeAt(60_000L, start, target, 1_000L), 1e-6f)
    }

    @Test fun boundaryAtZeroAndDegenerateDurations() {
        assertEquals(start, VolumeRamp.volumeAt(0L, start, target, 1_000L), 1e-6f)
        assertEquals(start, VolumeRamp.volumeAt(-5L, start, target, 1_000L), 1e-6f)
        assertEquals(target, VolumeRamp.volumeAt(0L, start, target, 0L), 1e-6f)
        assertEquals(target, VolumeRamp.volumeAt(0L, start, target, -1L), 1e-6f)
        assertEquals(target, VolumeRamp.volumeAt(0L, start, target, 1_000L, 0), 1e-6f)
    }

    @Test fun clampsStartAndTargetToLegalRange() {
        assertEquals(1f, VolumeRamp.volumeAt(0L, 5f, 2f, 1_000L), 1e-6f)
        assertEquals(0f, VolumeRamp.volumeAt(0L, -3f, -1f, 1_000L), 1e-6f)
        assertEquals(0.5f, VolumeRamp.startVolume(1f, 0.5f), 1e-6f)
        assertEquals(0f, VolumeRamp.startVolume(1f, -1f), 1e-6f)
        assertEquals(1f, VolumeRamp.startVolume(1f, 4f), 1e-6f)
    }

    @Test fun stepsIncludeStartAndTarget() {
        val steps = VolumeRamp.steps(start, target, 1_000L, 4)
        assertEquals(5, steps.size)
        assertEquals(0L, steps.first().atMs)
        assertEquals(start, steps.first().volume, 1e-6f)
        assertEquals(1_000L, steps.last().atMs)
        assertEquals(target, steps.last().volume, 1e-6f)
        assertTrue(steps.zip(steps.drop(1)).all { (a, b) ->
            b.atMs > a.atMs && b.volume >= a.volume
        })
    }

    @Test fun zeroDurationScheduleIsASingleInstantStep() {
        assertEquals(listOf(VolumeStep(0L, target)), VolumeRamp.steps(start, target, 0L, 8))
    }
}
