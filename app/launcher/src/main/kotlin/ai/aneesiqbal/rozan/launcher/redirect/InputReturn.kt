package ai.aneesiqbal.rozan.launcher.redirect

/**
 * When Rozan switched the TV to an HDMI port and the device on it goes away,
 * which app to go back to: the one in front before the switch. Only while the
 * TV's player for that switch is still in front. Windows before the player's
 * first one do not count (the app under the prompt regains focus when the
 * prompt closes); after it, any other activity (Rozan's home included) ends
 * the switch. Rozan's other screens, such as the prompt, are never the app
 * to go back to and never end a switch. Pure logic, fed every activity window
 * by the Home button service.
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

    /** The app in front. */
    private var current: String? = null

    /** The app that was in front when the switch started. */
    private var previous: String? = null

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
        previous = current
        shown = false
    }

    /** An activity window came to the front. */
    fun onActivity(window: ActivityId) {
        val app = window.packageName != rozanHome.packageName || window == rozanHome
        if (app) current = window.packageName
        when {
            input == null -> Unit
            window.packageName == player -> shown = true
            shown && app -> onSwitching(null, null)
        }
    }

    /**
     * [inputId] stopped being connected. Returns the package to bring back
     * now, Rozan's own when there is no other app to go back to, or null to
     * stay where the user is.
     */
    fun onUnplugged(
        inputId: String,
        activePackage: String?,
    ): String? {
        if (inputId != input) return null
        val back =
            if (shown && activePackage == player) {
                previous?.takeIf { it != player } ?: rozanHome.packageName
            } else {
                null
            }
        onSwitching(null, null)
        return back
    }
}
