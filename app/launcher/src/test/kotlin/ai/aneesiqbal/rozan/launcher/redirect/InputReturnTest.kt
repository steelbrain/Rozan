package ai.aneesiqbal.rozan.launcher.redirect

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * When Rozan comes back after the device it switched to goes away. Windows
 * are fed in the order the Home button service sees them.
 */
class InputReturnTest {
    private val rozan = ActivityId(ROZAN, "$ROZAN.HomeActivity")
    private val prompt = ActivityId(ROZAN, "$ROZAN.inputs.InputPromptActivity")
    private val firePlayer = ActivityId(FIRE_INPUTS, "$FIRE_INPUTS.player.PassthroughPlayerActivity")
    private val netflix = ActivityId("com.netflix.ninja", "com.netflix.ninja.MainActivity")

    private val inputReturn = InputReturn(rozan)

    @Test
    fun `comes back when the device goes away while its player is in front`() {
        inputReturn.onSwitching(HDMI2)
        // The prompt closes, and Rozan's home shows for a moment before the player.
        inputReturn.onActivity(rozan)
        inputReturn.onActivity(firePlayer)

        assertTrue(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
        assertNull(inputReturn.input)
    }

    @Test
    fun `stays when the player is no longer in front`() {
        inputReturn.onSwitching(HDMI2)
        inputReturn.onActivity(firePlayer)

        assertFalse(inputReturn.onUnplugged(HDMI2, "com.netflix.ninja"))
    }

    @Test
    fun `an app opened in front of the player ends the switch`() {
        inputReturn.onSwitching(HDMI2)
        inputReturn.onActivity(firePlayer)
        inputReturn.onActivity(netflix)
        // Back to the player later: still not Rozan's switch any more.
        inputReturn.onActivity(firePlayer)

        assertNull(inputReturn.input)
        assertFalse(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `Rozan's home in front of the player ends the switch`() {
        inputReturn.onSwitching(HDMI2)
        inputReturn.onActivity(firePlayer)
        inputReturn.onActivity(rozan)

        assertNull(inputReturn.input)
    }

    @Test
    fun `Rozan's other screens in front of the player do not end it`() {
        inputReturn.onSwitching(HDMI2)
        inputReturn.onActivity(firePlayer)
        // Another device was plugged in: its prompt shows over the player and is turned down.
        inputReturn.onActivity(prompt)
        inputReturn.onActivity(firePlayer)

        assertTrue(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `another input going away changes nothing`() {
        inputReturn.onSwitching(HDMI2)
        inputReturn.onActivity(firePlayer)

        assertFalse(inputReturn.onUnplugged(HDMI3, FIRE_INPUTS))
        assertEquals(HDMI2, inputReturn.input)
        assertEquals(FIRE_INPUTS, inputReturn.player)
    }

    @Test
    fun `stays when no player opened yet`() {
        inputReturn.onSwitching(HDMI2)

        assertFalse(inputReturn.onUnplugged(HDMI2, ROZAN))
        assertNull(inputReturn.input)
    }

    @Test
    fun `a switch that did not start is forgotten`() {
        inputReturn.onSwitching(HDMI2)
        inputReturn.onSwitching(null)
        // The next app the user opens is not taken for the player.
        inputReturn.onActivity(netflix)

        assertNull(inputReturn.player)
        assertFalse(inputReturn.onUnplugged(HDMI2, "com.netflix.ninja"))
    }

    @Test
    fun `nothing happens without a switch`() {
        inputReturn.onActivity(firePlayer)

        assertNull(inputReturn.player)
        assertFalse(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    private companion object {
        const val ROZAN = "ai.aneesiqbal.rozan.launcher"
        const val FIRE_INPUTS = "com.amazon.tv.inputpreference.service"
        const val HDMI2 = "com.droidlogic.tvinput/.services.Hdmi2InputService/HW6"
        const val HDMI3 = "com.droidlogic.tvinput/.services.Hdmi3InputService/HW7"
    }
}
