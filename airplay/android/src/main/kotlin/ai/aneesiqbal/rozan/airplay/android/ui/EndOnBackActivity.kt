package ai.aneesiqbal.rozan.airplay.android.ui

import ai.aneesiqbal.rozan.airplay.android.AirPlayRuntime
import android.annotation.SuppressLint
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.annotation.RequiresApi

/**
 * A session screen on which Back ends the AirPlay session: the mirroring
 * screen and the PIN screen. The receiver drops every connection and
 * withdraws the code on screen; a sender that tries again is asked for a new
 * code.
 */
internal abstract class EndOnBackActivity : Activity() {
    private var backCallback: Any? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) registerBackCallback()
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) unregisterBackCallback()
        super.onDestroy()
    }

    // Back gestures and keys go to the OnBackInvokedCallback registered on API 33+. Before API 33
    // (and for apps not opted in to predictive back) they arrive here instead; AndroidX's
    // OnBackPressedDispatcher would need androidx.activity, which these plain Activities avoid.
    @SuppressLint("GestureBackNavigation")
    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        endSession()
    }

    private fun endSession() {
        if (isFinishing) return
        AirPlayRuntime.get(this).endSessionOnBack()
        finish()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun registerBackCallback() {
        val callback = OnBackInvokedCallback { endSession() }
        onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
        backCallback = callback
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun unregisterBackCallback() {
        val callback = backCallback as? OnBackInvokedCallback ?: return
        onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
        backCallback = null
    }
}
