package io.github.kourosh242.benevis

import android.content.Intent
import android.os.Bundle
import android.view.View

/** Hub for everything that is not the everyday screen: setup, settings, updates, about. */
class GeneralSettingsActivity : BaseActivity() {

    override val headerTitle = R.string.general_title

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_general_settings)
        openOn(R.id.setupRow, OnboardingActivity::class.java)
        openOn(R.id.settingsRow, SettingsActivity::class.java)
        openOn(R.id.updateRow, UpdateActivity::class.java)
        openOn(R.id.aboutRow, AboutActivity::class.java)
    }

    private fun openOn(viewId: Int, target: Class<*>) {
        findViewById<View>(viewId).setOnClickListener { startActivity(Intent(this, target)) }
    }
}
