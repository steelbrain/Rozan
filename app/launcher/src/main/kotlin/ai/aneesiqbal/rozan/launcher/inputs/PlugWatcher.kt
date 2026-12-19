package ai.aneesiqbal.rozan.launcher.inputs

import android.content.Context
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Handler
import android.os.Looper

/**
 * Follows the TV's inputs and reports a device that becomes ready on an HDMI
 * port ([onPlugged]) and any input that stops being ready ([onUnplugged])
 * (docs/research/tv-inputs.md, 3 and 8.6). Only changes seen while it runs
 * count: a device that was already connected when it started is never
 * reported. Main thread.
 */
internal class PlugWatcher private constructor(
    private val manager: TvInputManager,
    private val onPlugged: (inputId: String) -> Unit,
    private val onUnplugged: (inputId: String) -> Unit,
) : AutoCloseable {
    private val states = HashMap<String, Int>()

    private val callback =
        object : TvInputManager.TvInputCallback() {
            override fun onInputAdded(inputId: String) {
                states[inputId] = manager.getInputState(inputId)
            }

            override fun onInputRemoved(inputId: String) {
                states.remove(inputId)
            }

            override fun onInputStateChanged(
                inputId: String,
                state: Int,
            ) {
                when (change(states.put(inputId, state), state)) {
                    Plug.IN -> if (isHdmiPort(manager.getTvInputInfo(inputId))) onPlugged(inputId)
                    Plug.OUT -> onUnplugged(inputId)
                    null -> Unit
                }
            }
        }

    override fun close() {
        manager.unregisterCallback(callback)
    }

    private fun begin() {
        manager.registerCallback(callback, Handler(Looper.getMainLooper()))
        // Callbacks run on this thread, so none can come between the registration and this read.
        for (info in manager.tvInputList) states[info.id] = manager.getInputState(info.id)
    }

    /** A change of state that the watcher reports. */
    internal enum class Plug {
        /** The input became connected. */
        IN,

        /** The input stopped being connected: unplugged, or the device behind it went to standby. */
        OUT,
    }

    companion object {
        /** Starts watching, or returns null on a device without the TV input service. */
        fun start(
            context: Context,
            onPlugged: (inputId: String) -> Unit,
            onUnplugged: (inputId: String) -> Unit,
        ): PlugWatcher? {
            val manager = context.getSystemService(TvInputManager::class.java) ?: return null
            return PlugWatcher(manager, onPlugged, onUnplugged).also { it.begin() }
        }

        /** What a change from [previous] (null: not seen before) to [now] means. */
        internal fun change(
            previous: Int?,
            now: Int,
        ): Plug? {
            val connected = TvInputManager.INPUT_STATE_CONNECTED
            return when {
                previous == null || previous == now -> null
                now == connected -> Plug.IN
                previous == connected -> Plug.OUT
                else -> null
            }
        }

        /** An HDMI port itself: not a device found over HDMI-CEC behind one, and not a tuner. */
        private fun isHdmiPort(info: TvInputInfo?): Boolean =
            info != null && info.type == TvInputInfo.TYPE_HDMI && info.isPassthroughInput && info.parentId == null
    }
}
