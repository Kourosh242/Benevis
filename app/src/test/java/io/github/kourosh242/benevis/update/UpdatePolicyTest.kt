package io.github.kourosh242.benevis.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {

    private fun release(tag: String, draft: Boolean = false, prerelease: Boolean = false) =
        UpdatePolicy.RemoteRelease(tag, draft, prerelease)

    // ---- versions ----

    @Test
    fun versionParsingAcceptsPlainAndVPrefixed() {
        assertEquals(Version(0, 0, 2), Version.parse("v0.0.2"))
        assertEquals(Version(1, 10, 3), Version.parse("1.10.3"))
    }

    @Test
    fun versionParsingRejectsOtherTags() {
        for (tag in listOf("preview-abc1234", "v1.2", "1.2.3-beta", "v01.2.3", "", "release-1.0.0")) {
            assertNull(tag, Version.parse(tag))
        }
    }

    @Test
    fun versionsCompareNumerically() {
        assertTrue(Version.parse("0.0.10")!! > Version.parse("0.0.9")!!)
        assertTrue(Version.parse("1.0.0")!! > Version.parse("0.99.99")!!)
    }

    // ---- choosing the release ----

    @Test
    fun picksHighestOfficialVersion() {
        val releases = listOf(release("v0.0.1"), release("v0.0.3"), release("v0.0.2"))
        assertEquals("v0.0.3", UpdatePolicy.pickLatest(releases)?.tag)
    }

    @Test
    fun ignoresDraftsPrereleasesAndPreviewTags() {
        val releases = listOf(
            release("v0.0.5", draft = true),
            release("v0.0.4", prerelease = true),
            release("preview-abc1234"),
            release("v0.0.2"),
        )
        assertEquals("v0.0.2", UpdatePolicy.pickLatest(releases)?.tag)
        assertNull(UpdatePolicy.pickLatest(listOf(release("preview-abc1234"))))
    }

    @Test
    fun onlyStrictlyNewerVersionsAreOffered() {
        val candidate = UpdatePolicy.pickLatest(listOf(release("v0.0.2")))!!
        assertTrue(UpdatePolicy.isNewer(candidate, "0.0.1"))
        assertFalse(UpdatePolicy.isNewer(candidate, "0.0.2"))
        assertFalse(UpdatePolicy.isNewer(candidate, "0.0.3"))
        assertFalse(UpdatePolicy.isNewer(candidate, "garbage"))
    }

    // ---- URLs ----

    @Test
    fun releasePageIsOnThisRepository() {
        val candidate = UpdatePolicy.pickLatest(listOf(release("v1.0.1")))!!
        assertEquals("https://github.com/Kourosh242/Benevis/releases/tag/v1.0.1", candidate.pageUrl)
    }

    @Test
    fun apiUrlMustBeGithubApi() {
        assertTrue(UpdatePolicy.isAllowedApiUrl("https://api.github.com/repos/Kourosh242/Benevis/releases"))
        assertFalse(UpdatePolicy.isAllowedApiUrl("https://api.github.com.evil.example/x"))
        assertFalse(UpdatePolicy.isAllowedApiUrl("http://api.github.com/x"))
    }
}
