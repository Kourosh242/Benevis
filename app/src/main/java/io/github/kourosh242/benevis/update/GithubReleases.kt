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
            val assetsJson = release.optJSONArray("assets") ?: JSONArray()
            val assets = ArrayList<UpdatePolicy.RemoteAsset>(assetsJson.length())
            for (j in 0 until assetsJson.length()) {
                val asset = assetsJson.optJSONObject(j) ?: continue
                val name = asset.optString("name", "")
                val url = asset.optString("browser_download_url", "")
                if (name.isEmpty() || url.isEmpty()) continue
                assets.add(UpdatePolicy.RemoteAsset(name, url, asset.optLong("size", 0L)))
            }
            out.add(
                UpdatePolicy.RemoteRelease(
                    tag = tag,
                    draft = release.optBoolean("draft", false),
                    prerelease = release.optBoolean("prerelease", false),
                    assets = assets,
                ),
            )
        }
        return out
    }
}
