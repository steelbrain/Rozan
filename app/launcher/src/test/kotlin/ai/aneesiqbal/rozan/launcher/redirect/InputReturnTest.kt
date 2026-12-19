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
    private val netflix = ActivityId(NETFLIX, "$NETFLIX.MainActivity")

    private val inputReturn = InputReturn(rozan)

    @Test
    fun `comes back when the device goes away while its player is in front`() {
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        // The prompt closes, and Rozan's home shows for a moment before the player.
        inputReturn.onActivity(rozan)
        inputReturn.onActivity(firePlayer)

        assertTrue(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
        assertNull(inputReturn.input)
    }

    @Test
    fun `the app under the prompt regaining focus before the player is not taken for it`() {
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        // The prompt showed over Netflix; Netflix gets focus back before the player opens.
        inputReturn.onActivity(netflix)
        inputReturn.onActivity(firePlayer)

        assertTrue(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `stays when the player is no longer in front`() {
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        inputReturn.onActivity(firePlayer)

        assertFalse(inputReturn.onUnplugged(HDMI2, NETFLIX))
    }

    @Test
    fun `an app opened in front of the player ends the switch`() {
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        inputReturn.onActivity(firePlayer)
        inputReturn.onActivity(netflix)
        // Back to the player later: still not Rozan's switch any more.
        inputReturn.onActivity(firePlayer)

        assertNull(inputReturn.input)
        assertFalse(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `Rozan's home in front of the player ends the switch`() {
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        inputReturn.onActivity(firePlayer)
        inputReturn.onActivity(rozan)

        assertNull(inputReturn.input)
    }

    @Test
    fun `Rozan's other screens in front of the player do not end it`() {
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        inputReturn.onActivity(firePlayer)
        // Another device was plugged in: its prompt shows over the player and is turned down.
        inputReturn.onActivity(prompt)
        inputReturn.onActivity(firePlayer)

        assertTrue(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `another input going away changes nothing`() {
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        inputReturn.onActivity(firePlayer)

        assertFalse(inputReturn.onUnplugged(HDMI3, FIRE_INPUTS))
        assertEquals(HDMI2, inputReturn.input)
        assertTrue(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `stays when the player never opened`() {
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        inputReturn.onActivity(netflix)

        assertFalse(inputReturn.onUnplugged(HDMI2, NETFLIX))
        assertNull(inputReturn.input)
    }

    @Test
    fun `a switch that did not start is forgotten`() {
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        inputReturn.onSwitching(null, null)
        inputReturn.onActivity(firePlayer)

        assertNull(inputReturn.input)
        assertFalse(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `a switch without a known player is not followed`() {
        inputReturn.onSwitching(HDMI2, null)
        inputReturn.onActivity(netflix)

        assertNull(inputReturn.input)
        assertFalse(inputReturn.onUnplugged(HDMI2, NETFLIX))
    }

    @Test
    fun `nothing happens without a switch`() {
        inputReturn.onActivity(firePlayer)

        assertFalse(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    private companion object {
        const val ROZAN = "ai.aneesiqbal.rozan.launcher"
        const val FIRE_INPUTS = "com.amazon.tv.inputpreference.service"
        const val NETFLIX = "com.netflix.ninja"
        const val HDMI2 = "com.droidlogic.tvinput/.services.Hdmi2InputService/HW6"
        const val HDMI3 = "com.droidlogic.tvinput/.services.Hdmi3InputService/HW7"
    }
}
