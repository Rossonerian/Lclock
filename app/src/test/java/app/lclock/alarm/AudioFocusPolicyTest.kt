package app.lclock.alarm

import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFocusPolicyTest {
    @Test fun mayPlayAfterRequestAllowsRingingRegardlessOfResult() {
        assertTrue(mayPlayAfterRequest(AudioManager.AUDIOFOCUS_REQUEST_GRANTED, ringing = true))
        assertTrue(mayPlayAfterRequest(AudioManager.AUDIOFOCUS_REQUEST_FAILED, ringing = true))
        assertTrue(mayPlayAfterRequest(AudioManager.AUDIOFOCUS_REQUEST_DELAYED, ringing = true))
    }

    @Test fun mayPlayAfterRequestRequiresGrantForPreview() {
        assertTrue(mayPlayAfterRequest(AudioManager.AUDIOFOCUS_REQUEST_GRANTED, ringing = false))
        assertFalse(mayPlayAfterRequest(AudioManager.AUDIOFOCUS_REQUEST_FAILED, ringing = false))
        assertFalse(mayPlayAfterRequest(AudioManager.AUDIOFOCUS_REQUEST_DELAYED, ringing = false))
    }

    @Test fun focusChangeAllowsSoundHandlesAllBranches() {
        assertEquals(true, focusChangeAllowsSound(AudioManager.AUDIOFOCUS_GAIN, ringing = true))
        assertEquals(true, focusChangeAllowsSound(AudioManager.AUDIOFOCUS_GAIN, ringing = false))

        assertEquals(false, focusChangeAllowsSound(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, ringing = true))
        assertEquals(false, focusChangeAllowsSound(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, ringing = false))

        assertNull(focusChangeAllowsSound(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK, ringing = true))
        assertNull(focusChangeAllowsSound(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK, ringing = false))

        assertNull(focusChangeAllowsSound(AudioManager.AUDIOFOCUS_LOSS, ringing = true))
        assertEquals(false, focusChangeAllowsSound(AudioManager.AUDIOFOCUS_LOSS, ringing = false))

        assertNull(focusChangeAllowsSound(AudioManager.AUDIOFOCUS_NONE, ringing = true))
        assertNull(focusChangeAllowsSound(AudioManager.AUDIOFOCUS_NONE, ringing = false))
        assertNull(focusChangeAllowsSound(999, ringing = true))
        assertNull(focusChangeAllowsSound(999, ringing = false))
    }
}
