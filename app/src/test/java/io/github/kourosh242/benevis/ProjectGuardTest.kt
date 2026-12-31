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
    fun manifestNetworkPermissionIsOnlyForTheUpdateCheck() {
        // INTERNET is declared for the update check. The rest of the app must not use it:
        // see networkCodeStaysInTheUpdatePackage.
        val manifest = read("src/main/AndroidManifest.xml")
        assertTrue(manifest.contains("android.permission.INTERNET"))
        assertTrue(manifest.contains("android.permission.REQUEST_INSTALL_PACKAGES"))
        assertFalse(manifest.contains("usesCleartextTraffic"))
    }

    @Test
    fun networkCodeStaysInTheUpdatePackage() {
        val networkApis = listOf(
            "java.net.", "HttpURLConnection", "HttpsURLConnection", "openConnection(",
            "javax.net", "okhttp", "WebView", "java.net.Socket", "DatagramSocket",
        )
        val root = File("src/main/java/io/github/kourosh242/benevis")
        val offenders = root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filterNot { it.path.contains("${File.separator}update${File.separator}") }
            .filter { file -> networkApis.any { file.readText().contains(it) } }
            .map { it.name }
            .toList()
        assertEquals(emptyList<String>(), offenders)
    }

    @Test
    fun updateFileProviderSharesOnlyTheUpdateFolder() {
        val paths = read("src/main/res/xml/update_paths.xml")
        assertTrue(paths.contains("cache-path"))
        assertFalse(paths.contains("root-path") || paths.contains("external-path") || paths.contains("files-path"))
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
