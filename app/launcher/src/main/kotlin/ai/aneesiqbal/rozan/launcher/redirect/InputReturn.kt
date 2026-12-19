package ai.aneesiqbal.rozan.launcher.redirect

/**
 * When Rozan switched the TV to an HDMI port and the device on it goes away,
 * whether to bring Rozan back. Only while the TV's player for that switch is
 * still in front. Windows before the player's first one do not count (the app
 * under the prompt regains focus when the prompt closes); after it, any other
 * activity (Rozan's home included) ends the switch. Rozan's other screens,
 * such as a later prompt, do not. Pure logic, fed by the Home button service.
 */
internal class InputReturn(
    private val rozanHome: ActivityId,
) {
    /** The input Rozan switched to, until the switch is over. */
    var input: String? = null
        private set

    /** The package of the TV's player for [input]. */
    private var player: String? = null

    /** The player has come to the front. */
    private var shown = false

    /**
     * Rozan is about to switch to [inputId], which [playerPackage] will show;
     * a null for either: it did not switch after all, or cannot tell the player.
     */
    fun onSwitching(
        inputId: String?,
        playerPackage: String?,
    ) {
        input = inputId?.takeIf { playerPackage != null }
        player = playerPackage
        shown = false
    }

    /** An activity window came to the front. */
    fun onActivity(window: ActivityId) {
        if (input == null) return
        when {
            window.packageName == player -> shown = true
            !shown -> Unit
            window.packageName != rozanHome.packageName || window == rozanHome -> onSwitching(null, null)
        }
    }

    /** [inputId] stopped being connected. Returns true when Rozan should come back now. */
    fun onUnplugged(
        inputId: String,
        activePackage: String?,
    ): Boolean {
        if (inputId != input) return false
        val back = shown && activePackage == player
        onSwitching(null, null)
        return back
    }
}
