package io.github.kourosh242.benevis.update

import org.json.JSONArray

/** Reads GitHub's release list (GET /repos/{owner}/{repo}/releases). Malformed entries are skipped. */
object GithubReleases {

    fun parse(json: String): List<UpdatePolicy.RemoteRelease> {
        val array = JSONArray(json)
        val out = ArrayList<UpdatePolicy.RemoteRelease>(array.length())
        for (i in 0 until array.length()) {
            val release = array.optJSONObject(i) ?: continue
            val tag = release.optString("tag_name", "")
            if (tag.isEmpty()) continue
            out.add(
                UpdatePolicy.RemoteRelease(
                    tag = tag,
                    draft = release.optBoolean("draft", false),
                    prerelease = release.optBoolean("prerelease", false),
                ),
            )
        }
        return out
    }
}
