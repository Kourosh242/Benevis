package io.github.kourosh242.benevis

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards for mistakes that compile cleanly but break the app on a phone.
 * Unit tests run with the module directory (app/) as working directory.
 */
class ProjectGuardTest {

    private fun read(path: String) = File(path).readText()

    private val serviceConfig = read("src/main/res/xml/accessibility_service_config.xml")

    @Test
    fun serviceListensToEveryPackage() {
        // Even an empty packageNames attribute filters out all events.
        assertFalse(serviceConfig.contains("android:packageNames"))
    }

    @Test
    fun serviceSeesKeyboardWindowsAndCanCommitText() {
        for (needed in listOf("typeWindowsChanged", "flagRetrieveInteractiveWindows", "flagInputMethodEditor")) {
            assertTrue(needed, serviceConfig.contains(needed))
        }
    }

    @Test
    fun bubbleUsesOnlyFrameworkThemeAttributes() {
        assertFalse(read("src/main/res/layout/view_bubble.xml").contains("\"?attr/"))
    }

    @Test
    fun manifestRequestsNoNetwork() {
        assertFalse(read("src/main/AndroidManifest.xml").contains("android.permission.INTERNET"))
    }

    @Test
    fun persianAndEnglishStringsMatch() {
        fun strings(dir: String): Map<String, List<String>> =
            Regex("<string name=\"(\\w+)\"[^>]*>(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
                .findAll(read("src/main/res/$dir/strings.xml"))
                .associate { m ->
                    m.groupValues[1] to Regex("%(\\d+\\$)?[sd]").findAll(m.groupValues[2])
                        .map { it.value }.sorted().toList()
                }
        assertEquals(strings("values"), strings("values-en"))
    }

    @Test
    fun shippedNoticesMatchTheRepository() {
        for (name in listOf("NOTICE", "LICENSE", "THIRD_PARTY_LICENSES")) {
            assertEquals(name, read("../$name"), read("src/main/assets/$name.txt"))
        }
    }

    @Test
    fun workflowsPinActionsToCommits() {
        val external = Regex("uses:\\s+([^./\\s][^@\\s]*)@(\\S+)")
        for (file in File("../.github/workflows").listFiles().orEmpty()) {
            for (use in external.findAll(file.readText())) {
                assertTrue(use.value, use.groupValues[2].matches(Regex("[0-9a-f]{40}")))
            }
        }
    }

    @Test
    fun gradleDownloadIsChecksummed() {
        assertTrue(read("../gradle/wrapper/gradle-wrapper.properties").contains("distributionSha256Sum="))
    }
}
