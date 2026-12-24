package com.portfolio.spotlight

import android.app.Activity
import android.app.ActivityOptions
import android.os.Bundle

/**
 * Zero-UI launcher trampoline styled with @android:style/Theme.NoDisplay so OEM
 * launchers (OxygenOS/ColorOS) do not leave an expanded magnifying-glass icon
 * surface stuck behind the translucent overlay window.
 */
class SpotlightActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val options = ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle()
        startActivity(SpotlightOverlayActivity.createLaunchIntent(this), options)
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
        finish()
    }
}
