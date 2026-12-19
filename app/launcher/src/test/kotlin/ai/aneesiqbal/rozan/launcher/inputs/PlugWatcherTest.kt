package ai.aneesiqbal.rozan.launcher.inputs

import ai.aneesiqbal.rozan.launcher.inputs.PlugWatcher.Plug
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Which state changes of an input the watcher reports (`TvInputManager.INPUT_STATE_*`). */
class PlugWatcherTest {
    @Test
    fun `becoming connected is a device plugged in`() {
        assertEquals(Plug.IN, PlugWatcher.change(STANDBY, CONNECTED))
        assertEquals(Plug.IN, PlugWatcher.change(DISCONNECTED, CONNECTED))
    }

    @Test
    fun `no longer connected is a device unplugged`() {
        assertEquals(Plug.OUT, PlugWatcher.change(CONNECTED, STANDBY))
        assertEquals(Plug.OUT, PlugWatcher.change(CONNECTED, DISCONNECTED))
    }

    @Test
    fun `changes between the other states are not reported`() {
        assertNull(PlugWatcher.change(STANDBY, DISCONNECTED))
        assertNull(PlugWatcher.change(DISCONNECTED, STANDBY))
    }

    @Test
    fun `the same state again is not a change`() {
        assertNull(PlugWatcher.change(CONNECTED, CONNECTED))
        assertNull(PlugWatcher.change(STANDBY, STANDBY))
    }

    @Test
    fun `an input not seen before is never reported`() {
        assertNull(PlugWatcher.change(null, CONNECTED))
        assertNull(PlugWatcher.change(null, DISCONNECTED))
    }

    private companion object {
        const val CONNECTED = 0
        const val STANDBY = 1
        const val DISCONNECTED = 2
    }
}
