package io.github.kourosh242.benevis.update

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * The only HTTP client in Benevis. Used by the update check and nothing else.
 *
 * Redirects are followed by hand so that every hop is checked against [UpdatePolicy]. Automatic
 * redirects would let any host the server names receive the request.
 */
internal object SafeHttp {

    private const val MAX_REDIRECTS = 5
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val USER_AGENT = "Benevis-update-check"

    /**
     * Opens a GET to [url]. [firstHopAllowed] decides whether the original URL may be requested;
     * later hops must pass [UpdatePolicy.isAllowedRedirect]. The caller must disconnect the result.
     */
    fun get(url: String, accept: String, firstHopAllowed: (String) -> Boolean): HttpURLConnection {
        var current = url
        for (hop in 0..MAX_REDIRECTS) {
            val allowed = if (hop == 0) firstHopAllowed(current) else UpdatePolicy.isAllowedRedirect(current)
            if (!allowed) throw IOException("refusing untrusted URL on hop $hop")

            val conn = URL(current).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = false
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.requestMethod = "GET"
            conn.useCaches = false
            conn.setRequestProperty("Accept", accept)
            conn.setRequestProperty("User-Agent", USER_AGENT)

            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrEmpty()) throw IOException("redirect without Location")
                current = URL(URL(current), location).toString()
                continue
            }
            if (code != HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                throw IOException("HTTP $code")
            }
            return conn
        }
        throw IOException("too many redirects")
    }

    /** Reads at most [limit] bytes as UTF-8. Fails if the body is longer. */
    fun readText(conn: HttpURLConnection, limit: Int): String =
        conn.inputStream.use { readLimited(it, limit) }

    /** Reads the whole stream as UTF-8, failing as soon as it passes [limit] bytes. */
    fun readLimited(input: java.io.InputStream, limit: Int): String {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            if (out.size() + n > limit) throw IOException("response larger than $limit bytes")
            out.write(buf, 0, n)
        }
        return out.toString(Charsets.UTF_8.name())
    }
}
