package ai.aneesiqbal.rozan.launcher.redirect

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Which app comes back after the device Rozan switched to goes away. Windows
 * are fed in the order the Home button service sees them.
 */
class InputReturnTest {
    private val rozan = ActivityId(ROZAN, "$ROZAN.HomeActivity")
    private val prompt = ActivityId(ROZAN, "$ROZAN.inputs.InputPromptActivity")
    private val firePlayer = ActivityId(FIRE_INPUTS, "$FIRE_INPUTS.player.PassthroughPlayerActivity")
    private val netflix = ActivityId(NETFLIX, "$NETFLIX.MainActivity")
    private val youtube = ActivityId(YOUTUBE, "$YOUTUBE.MainActivity")

    private val inputReturn = InputReturn(rozan)

    /** The prompt shows over [under], Switch is pressed, the prompt closes and the player opens. */
    private fun switchFrom(under: ActivityId) {
        inputReturn.onActivity(under)
        inputReturn.onActivity(prompt)
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        // The app under the prompt regains focus before the player opens.
        inputReturn.onActivity(under)
        inputReturn.onActivity(firePlayer)
    }

    @Test
    fun `goes back to the app that was open before the switch`() {
        switchFrom(netflix)

        assertEquals(NETFLIX, inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
        assertNull(inputReturn.input)
    }

    @Test
    fun `goes back to Rozan's home when the switch started there`() {
        switchFrom(rozan)

        assertEquals(ROZAN, inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `goes back to Rozan's home from one input to another`() {
        // HDMI 1 was showing in the same player when HDMI 2 was plugged in.
        switchFrom(firePlayer)

        assertEquals(ROZAN, inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `goes back to Rozan's home when no app was seen before the switch`() {
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        inputReturn.onActivity(firePlayer)

        assertEquals(ROZAN, inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `stays when the player is no longer in front`() {
        switchFrom(netflix)

        assertNull(inputReturn.onUnplugged(HDMI2, NETFLIX))
    }

    @Test
    fun `an app opened in front of the player ends the switch`() {
        switchFrom(netflix)
        inputReturn.onActivity(youtube)
        // Back to the player later: still not Rozan's switch any more.
        inputReturn.onActivity(firePlayer)

        assertNull(inputReturn.input)
        assertNull(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `Rozan's home in front of the player ends the switch`() {
        switchFrom(netflix)
        inputReturn.onActivity(rozan)

        assertNull(inputReturn.input)
    }

    @Test
    fun `Rozan's other screens in front of the player do not end it`() {
        switchFrom(netflix)
        // Another device was plugged in: its prompt shows over the player and is turned down.
        inputReturn.onActivity(prompt)
        inputReturn.onActivity(firePlayer)

        assertEquals(NETFLIX, inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `the next switch goes back to the app open before it`() {
        switchFrom(netflix)
        inputReturn.onActivity(youtube)
        switchFrom(youtube)

        assertEquals(YOUTUBE, inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `another input going away changes nothing`() {
        switchFrom(netflix)

        assertNull(inputReturn.onUnplugged(HDMI3, FIRE_INPUTS))
        assertEquals(HDMI2, inputReturn.input)
        assertEquals(NETFLIX, inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `stays when the player never opened`() {
        inputReturn.onActivity(netflix)
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        inputReturn.onActivity(netflix)

        assertNull(inputReturn.onUnplugged(HDMI2, NETFLIX))
        assertNull(inputReturn.input)
    }

    @Test
    fun `a switch that did not start is forgotten`() {
        inputReturn.onActivity(netflix)
        inputReturn.onSwitching(HDMI2, FIRE_INPUTS)
        inputReturn.onSwitching(null, null)
        inputReturn.onActivity(firePlayer)

        assertNull(inputReturn.input)
        assertNull(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `a switch without a known player is not followed`() {
        inputReturn.onActivity(netflix)
        inputReturn.onSwitching(HDMI2, null)
        inputReturn.onActivity(firePlayer)

        assertNull(inputReturn.input)
        assertNull(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    @Test
    fun `nothing happens without a switch`() {
        inputReturn.onActivity(netflix)
        inputReturn.onActivity(firePlayer)

        assertNull(inputReturn.onUnplugged(HDMI2, FIRE_INPUTS))
    }

    private companion object {
        const val ROZAN = "ai.aneesiqbal.rozan.launcher"
        const val FIRE_INPUTS = "com.amazon.tv.inputpreference.service"
        const val NETFLIX = "com.netflix.ninja"
        const val YOUTUBE = "com.amazon.firetv.youtube"
        const val HDMI2 = "com.droidlogic.tvinput/.services.Hdmi2InputService/HW6"
        const val HDMI3 = "com.droidlogic.tvinput/.services.Hdmi3InputService/HW7"
    }
}
