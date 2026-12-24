package com.example

import android.app.Activity
import android.os.Bundle

/**
 * Translucent zero-chrome Activity triggered when the user long-presses the Android
 * Home button (or swipe-from-corner digital assistant gesture) when CRUST is selected
 * as the Default Digital Assistant.
 *
 * Immediately summons the floating white scalloped CRUST cloud with built-in mic,
 * starts live voice listening right over the current app/desktop, and finishes instantly.
 */
class CrustAssistActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as? CrustApplication)?.liveOperator?.summonFromHomeLongPress()
        overridePendingTransition(0, 0)
        finish()
    }
}
