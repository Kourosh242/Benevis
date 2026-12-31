package io.github.kourosh242.benevis

import android.os.Bundle
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader

class AboutActivity : BaseActivity() {

    override val headerTitle = R.string.about_title

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        val version = try {
            val info = packageManager.getPackageInfo(packageName, 0)
            info.versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }
        findViewById<TextView>(R.id.versionText).text =
            getString(R.string.about_version) + " " + localDigits(version)

        findViewById<TextView>(R.id.noticeText).text = readAsset("NOTICE.txt")
        findViewById<TextView>(R.id.thirdPartyText).text = readAsset("THIRD_PARTY_LICENSES.txt")
    }

    private fun readAsset(name: String): String {
        return try {
            BufferedReader(InputStreamReader(assets.open(name))).use { it.readText() }
        } catch (e: Exception) {
            ""
        }
    }
}
