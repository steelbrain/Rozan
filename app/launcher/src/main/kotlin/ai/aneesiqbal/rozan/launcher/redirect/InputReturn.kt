package ai.aneesiqbal.rozan.launcher.redirect

/**
 * When Rozan switched the TV to an HDMI port and the device on it goes away,
 * whether to bring Rozan back. Only while the TV's player for that switch is
 * still in front: the first activity of another app after the switch is that
 * player, and once any other activity (Rozan's home included) has come in
 * front of it, the switch is over. Rozan's other screens, such as the prompt
 * that started the switch, do not count. Pure logic, fed by the Home button
 * service.
 */
internal class InputReturn(
    private val rozanHome: ActivityId,
) {
    /** The input Rozan switched to, until the switch is over. */
    var input: String? = null
        private set

    /** The package of the TV's player for [input], once it came to the front. */
    var player: String? = null
        private set

    /** Rozan is about to switch to [inputId]; null: it did not switch after all. */
    fun onSwitching(inputId: String?) {
        input = inputId
        player = null
    }

    /** An activity window came to the front. */
    fun onActivity(window: ActivityId) {
        if (input == null) return
        val current = player
        val rozan = window.packageName == rozanHome.packageName
        when {
            current == null -> if (!rozan) player = window.packageName
            window.packageName == current -> Unit
            !rozan || window == rozanHome -> onSwitching(null)
        }
    }

    /** [inputId] stopped being connected. Returns true when Rozan should come back now. */
    fun onUnplugged(
        inputId: String,
        activePackage: String?,
    ): Boolean {
        if (inputId != input) return false
        val back = player != null && activePackage == player
        onSwitching(null)
        return back
    }
}
