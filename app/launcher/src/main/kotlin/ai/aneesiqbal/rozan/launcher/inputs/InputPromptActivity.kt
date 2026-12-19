package ai.aneesiqbal.rozan.launcher.inputs

import ai.aneesiqbal.rozan.launcher.Background
import ai.aneesiqbal.rozan.launcher.LocalizedActivity
import ai.aneesiqbal.rozan.launcher.R
import ai.aneesiqbal.rozan.launcher.SystemIntents
import ai.aneesiqbal.rozan.launcher.redirect.HomeSetupReader
import ai.aneesiqbal.rozan.launcher.redirect.RedirectClient
import ai.aneesiqbal.rozan.launcher.settings.LauncherSettings
import ai.aneesiqbal.rozan.ui.SettingsRowView
import android.content.Context
import android.content.Intent
import android.media.tv.TvInputManager
import android.os.Bundle
import android.os.Handler
import android.view.View
import android.widget.TextView
import android.widget.Toast
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Asks whether to switch the TV to an HDMI port that a device just became
 * ready on, over whatever is on screen; with "Switch automatically" on, it
 * switches without asking. The Home button service starts it ([PlugWatcher])
 * and, after a switch, brings Rozan back when the device goes away
 * (`redirect/InputReturn`). It closes by itself if the device goes away first.
 *
 * On Fire OS it switches through Fire OS's own input switch service, which
 * opens Fire OS's HDMI player; elsewhere through the passthrough intent that
 * the inputs menu sends (docs/research/tv-inputs.md, 6 and 8.6). Where Rozan
 * cannot switch to the port, it closes without showing anything.
 */
class InputPromptActivity : LocalizedActivity() {
    private val scope = MainScope()
    private var manager: TvInputManager? = null
    private lateinit var panel: View

    /** The input asked about; [target] once it was looked up. */
    private var inputId: String? = null
    private var target: Target? = null
    private var loading: Job? = null
    private var switching: Job? = null

    private val callback =
        object : TvInputManager.TvInputCallback() {
            override fun onInputStateChanged(
                inputId: String,
                state: Int,
            ) {
                if (inputId == this@InputPromptActivity.inputId && state != TvInputManager.INPUT_STATE_CONNECTED) {
                    finish()
                }
            }

            override fun onInputRemoved(inputId: String) {
                if (inputId == this@InputPromptActivity.inputId) finish()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_input_prompt)
        panel = findViewById(R.id.input_prompt_panel)
        findViewById<SettingsRowView>(R.id.input_prompt_switch).apply {
            title = getString(R.string.inputs_prompt_switch)
            setOnClickListener { target?.let(::switch) }
        }
        findViewById<SettingsRowView>(R.id.input_prompt_dismiss).apply {
            title = getString(R.string.inputs_prompt_not_now)
            setOnClickListener { finish() }
        }
        manager =
            getSystemService(TvInputManager::class.java)?.also { it.registerCallback(callback, Handler(mainLooper)) }
        load(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Another port became ready while this one was asked about: ask about the newer one.
        if (switching?.isActive != true) load(intent)
    }

    override fun onDestroy() {
        manager?.unregisterCallback(callback)
        scope.cancel()
        super.onDestroy()
    }

    /** Looks up the input that [intent] names, then asks about it, switches to it at once, or closes. */
    private fun load(intent: Intent) {
        val id = intent.getStringExtra(EXTRA_INPUT_ID)
        inputId = id
        target = null
        panel.visibility = View.INVISIBLE
        loading?.cancel()
        if (id == null) {
            finish()
            return
        }
        val app = applicationContext
        loading =
            scope.launch {
                val found = withContext(Background.work) { find(app, id) }
                when {
                    found == null -> finish()
                    found.automatic -> switch(found)
                    else -> show(found)
                }
            }
    }

    private fun show(found: Target) {
        target = found
        findViewById<TextView>(R.id.input_prompt_title).text = found.title
        panel.visibility = View.VISIBLE
        findViewById<View>(R.id.input_prompt_switch).requestFocus()
    }

    /**
     * Tells the Home button service first (binder calls, so off the main
     * thread) which app will show the input: Fire OS's input service shows it
     * in its own package, and elsewhere the first candidate is the system's TV
     * app. Then switches.
     */
    private fun switch(found: Target) {
        if (switching?.isActive == true) return
        val app = applicationContext
        switching =
            scope.launch {
                val fireSwitch = found.fireSwitch
                val candidates =
                    withContext(Background.work) {
                        val intents = fireSwitch?.let(::listOf) ?: SystemIntents.passthroughInput(app, found.id)
                        RedirectClient.switchesInput(app, found.id, intents.first().component?.packageName)
                        intents
                    }
                val started =
                    if (fireSwitch != null) {
                        SystemIntents.startForegroundService(app, fireSwitch)
                    } else {
                        SystemIntents.startFirst(this@InputPromptActivity, candidates)
                    }
                if (!started) {
                    // Not in this scope: finish() below cancels it.
                    Background.workExecutor.execute { RedirectClient.switchesInput(app, null, null) }
                    Toast.makeText(app, getString(R.string.inputs_switch_failed, found.title), Toast.LENGTH_LONG).show()
                }
                finish()
            }
    }

    /** An HDMI port that Rozan can switch to, and how. */
    private class Target(
        val id: String,
        val title: String,
        /** Fire OS's input switch for the port; null: the passthrough intent. */
        val fireSwitch: Intent?,
        /** Switch without asking. */
        val automatic: Boolean,
    )

    companion object {
        /** The id of the input to ask about. */
        const val EXTRA_INPUT_ID = "inputId"

        /** Off the main thread: binder calls to the TV input service and the settings file. */
        private fun find(
            context: Context,
            id: String,
        ): Target? {
            val record = SystemTvInputSource.read(context, id) ?: return null
            if (!isReadyPort(record)) return null
            val fireSwitch =
                if (HomeSetupReader.isFireOs(context)) {
                    SystemIntents.fireInputSwitch(context, record.label) ?: return null
                } else {
                    null
                }
            return Target(id, InputMenu.titleOf(record), fireSwitch, LauncherSettings(context).autoSwitchInputs)
        }

        /** A port the user has not hidden, with a device ready on it. */
        private fun isReadyPort(record: InputRecord): Boolean =
            record.kind == InputKind.HDMI &&
                record.passthrough &&
                record.parentId == null &&
                !record.hidden &&
                record.state == InputState.CONNECTED
    }
}
