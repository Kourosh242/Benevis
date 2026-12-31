package io.github.kourosh242.benevis.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GithubReleasesTest {

    @Test
    fun readsTagFlagsAndAssets() {
        val json = """
            [{"tag_name":"v0.0.2","draft":false,"prerelease":false,"assets":[
              {"name":"benevis-release-universal.apk","browser_download_url":"https://github.com/Kourosh242/Benevis/releases/download/v0.0.2/benevis-release-universal.apk","size":115000000,"extra":1},
              {"name":"benevis-release-universal.apk.sha256","browser_download_url":"https://github.com/Kourosh242/Benevis/releases/download/v0.0.2/benevis-release-universal.apk.sha256","size":90}
            ]}]
        """.trimIndent()
        val releases = GithubReleases.parse(json)
        assertEquals(1, releases.size)
        val r = releases[0]
        assertEquals("v0.0.2", r.tag)
        assertFalse(r.draft)
        assertFalse(r.prerelease)
        assertEquals(2, r.assets.size)
        assertEquals(115_000_000L, r.assets[0].size)
    }

    @Test
    fun skipsEntriesWithoutTagOrAssetFields() {
        val json = """
            [
              {"draft":false,"assets":[]},
              "not an object",
              {"tag_name":"v0.0.3","prerelease":true,"assets":[{"name":"","browser_download_url":"x"},{"name":"a"}]}
            ]
        """.trimIndent()
        val releases = GithubReleases.parse(json)
        assertEquals(1, releases.size)
        assertTrue(releases[0].prerelease)
        assertTrue(releases[0].assets.isEmpty())
    }

    @Test
    fun missingAssetsArrayIsEmptyNotFatal() {
        val releases = GithubReleases.parse("""[{"tag_name":"v0.0.4"}]""")
        assertEquals(1, releases.size)
        assertTrue(releases[0].assets.isEmpty())
    }
}
