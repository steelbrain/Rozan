package ai.aneesiqbal.rozan.launcher

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Fire OS's number for an HDMI port, from the port's system label (docs/research/tv-inputs.md, 8.6). */
class FireInputTypeTest {
    @Test
    fun `Amlogic labels without a space`() {
        // Fire TV Edition TV with com.droidlogic.tvinput.
        assertEquals(2, fireInputType("HDMI1"))
        assertEquals(3, fireInputType("HDMI2"))
        assertEquals(4, fireInputType("HDMI3"))
        assertEquals(10, fireInputType("HDMI4"))
    }

    @Test
    fun `MediaTek labels with a space`() {
        // TCL 85Q550F with com.mediatek.tis: Fire OS's type 3 opened the port labelled "HDMI 2".
        assertEquals(2, fireInputType("HDMI 1"))
        assertEquals(3, fireInputType("HDMI 2"))
        assertEquals(4, fireInputType("HDMI 3"))
        assertEquals(10, fireInputType("HDMI 4"))
    }

    @Test
    fun `case does not matter`() {
        assertEquals(3, fireInputType("hdmi2"))
    }

    @Test
    fun `other labels have no number`() {
        assertNull(fireInputType("HDMI 5"))
        assertNull(fireInputType("HDMI"))
        assertNull(fireInputType("AV"))
        assertNull(fireInputType(""))
    }
}
